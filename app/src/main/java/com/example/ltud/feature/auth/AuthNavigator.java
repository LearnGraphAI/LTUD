package com.example.ltud.feature.auth;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.provider.Settings;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.ltud.data.repository.AuthRepository;
import com.example.ltud.feature.home.MainActivity;
import com.example.ltud.feature.welcome.WelcomeActivity;

/** Centralizes screen transitions and AuthFlowState hand-offs across the authentication flow. */
final class AuthNavigator {
    private static final String PACKAGE_URI_PREFIX = "package:";

    private AuthNavigator() {
    }

    static void openMainCleared(@NonNull Activity activity) {
        openCleared(activity, MainActivity.class);
    }

    static void openLoginCleared(@NonNull Activity activity) {
        openCleared(activity, LoginActivity.class);
    }

    static void openForgotPassword(@NonNull Activity activity, @Nullable String prefillEmail) {
        Intent intent = new Intent(activity, ForgotPasswordActivity.class);
        if (prefillEmail != null && !prefillEmail.isEmpty()) {
            intent.putExtra(ForgotPasswordActivity.EXTRA_PREFILL_EMAIL, prefillEmail);
        }
        activity.startActivity(intent);
    }

    static void openRegister(@NonNull Activity activity) {
        activity.startActivity(new Intent(activity, RegisterActivity.class));
    }

    static void openIntroduction(@NonNull Activity activity) {
        activity.startActivity(WelcomeActivity.createReplayIntent(activity));
    }

    static void openOtpChallenge(
            @NonNull Activity activity,
            @NonNull AuthFlowState flowState,
            @NonNull AuthFlowState.Purpose purpose,
            @NonNull AuthRepository.Challenge challenge
    ) {
        flowState.begin(purpose, challenge);
        activity.startActivity(OtpActivity.intent(activity, purpose));
    }

    static void openResetPassword(
            @NonNull Activity activity,
            @NonNull AuthFlowState flowState,
            @NonNull AuthRepository.ResetGrant grant
    ) {
        flowState.setResetGrant(grant);
        activity.startActivity(new Intent(activity, ResetPasswordActivity.class));
        activity.finish();
    }

    static void openAppSettings(@NonNull Activity activity) {
        Intent intent = new Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.parse(PACKAGE_URI_PREFIX + activity.getPackageName())
        );
        activity.startActivity(intent);
    }

    private static void openCleared(@NonNull Activity activity, @NonNull Class<?> targetActivity) {
        Intent intent = new Intent(activity, targetActivity);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        activity.startActivity(intent);
        activity.finish();
    }
}
