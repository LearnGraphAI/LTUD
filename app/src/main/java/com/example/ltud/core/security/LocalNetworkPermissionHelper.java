package com.example.ltud.core.security;

import android.app.Activity;
import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.activity.ComponentActivity;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.example.ltud.data.remote.ApiConfig;

import java.util.Objects;

/**
 * Centralizes Android 16+/17+ debug local-network permission checks and Activity result gating.
 * <p>
 * Keeps SDK-level, debuggable-flag, and permission-string details out of feature screens while
 * allowing Activities to run an action only once local-network access is available.
 */
public final class LocalNetworkPermissionHelper {
    // Literal avoids Android Lint InlinedApi warning because ACCESS_LOCAL_NETWORK targets SDK 37+.
    public static final String PERMISSION_LOCAL_NETWORK = "android.permission.ACCESS_LOCAL_NETWORK";
    static final int MIN_SDK = 36;

    private LocalNetworkPermissionHelper() {
    }

    /**
     * Returns true when this build and device environment can require the local-network permission.
     */
    public static boolean isEnvironmentEligible(@NonNull Context context) {
        Objects.requireNonNull(context, "context");
        boolean isDebuggable =
                (context.getApplicationInfo().flags & ApplicationInfo.FLAG_DEBUGGABLE) != 0;
        return isEnvironmentEligible(
                ApiConfig.USES_LOCAL_NETWORK_BACKEND,
                isDebuggable,
                Build.VERSION.SDK_INT
        );
    }

    /**
     * Returns true when the local-network permission must be requested before a local backend call.
     */
    public static boolean isPermissionRequired(@NonNull Context context) {
        Objects.requireNonNull(context, "context");
        boolean isDebuggable =
                (context.getApplicationInfo().flags & ApplicationInfo.FLAG_DEBUGGABLE) != 0;
        boolean alreadyGranted = ContextCompat.checkSelfPermission(context, PERMISSION_LOCAL_NETWORK)
                == PackageManager.PERMISSION_GRANTED;
        return shouldRequestPermission(
                ApiConfig.USES_LOCAL_NETWORK_BACKEND,
                isDebuggable,
                Build.VERSION.SDK_INT,
                alreadyGranted
        );
    }

    /**
     * Requests the local-network permission through the legacy {@link Activity#requestPermissions}
     * API for application-level lifecycle hooks outside {@link ComponentActivity} result launchers.
     */
    public static void requestPermission(@NonNull Activity activity, int requestCode) {
        Objects.requireNonNull(activity, "activity");
        activity.requestPermissions(new String[]{PERMISSION_LOCAL_NETWORK}, requestCode);
    }

    /**
     * Registers an Activity-scoped permission gate during {@code onCreate} before {@code STARTED}.
     */
    @NonNull
    public static Gate registerGate(
            @NonNull ComponentActivity activity,
            @NonNull Runnable onDenied
    ) {
        Objects.requireNonNull(activity, "activity");
        Objects.requireNonNull(onDenied, "onDenied");
        return new Gate(activity, onDenied);
    }

    static boolean isEnvironmentEligible(
            boolean usesLocalNetworkBackend,
            boolean isDebuggable,
            int sdkInt
    ) {
        return usesLocalNetworkBackend && isDebuggable && sdkInt >= MIN_SDK;
    }

    static boolean shouldRequestPermission(
            boolean usesLocalNetworkBackend,
            boolean isDebuggable,
            int sdkInt,
            boolean alreadyGranted
    ) {
        return isEnvironmentEligible(usesLocalNetworkBackend, isDebuggable, sdkInt)
                && !alreadyGranted;
    }

    /**
     * Lifecycle-aware Activity gate that prompts for local-network access only when required
     * before executing the caller's action.
     */
    public static final class Gate {
        private final ComponentActivity activity;
        private final Runnable onDenied;
        private final ActivityResultLauncher<String> launcher;
        @Nullable
        private Runnable pendingAction;

        private Gate(
                @NonNull ComponentActivity activity,
                @NonNull Runnable onDenied
        ) {
            this.activity = activity;
            this.onDenied = onDenied;
            this.launcher = activity.registerForActivityResult(
                    new ActivityResultContracts.RequestPermission(),
                    granted -> {
                        Runnable action = pendingAction;
                        pendingAction = null;
                        if (granted) {
                            if (action != null) {
                                action.run();
                            }
                        } else {
                            this.onDenied.run();
                        }
                    }
            );
        }

        public boolean hasPendingAction() {
            return pendingAction != null;
        }

        public void runWithPermission(@NonNull Runnable onGranted) {
            Objects.requireNonNull(onGranted, "onGranted");
            if (!isPermissionRequired(activity)) {
                onGranted.run();
                return;
            }
            if (pendingAction != null) {
                return;
            }
            pendingAction = onGranted;
            launcher.launch(PERMISSION_LOCAL_NETWORK);
        }
    }
}
