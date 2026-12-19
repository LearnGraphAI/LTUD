package com.example.ltud;

import android.Manifest;
import android.app.Activity;
import android.app.Application;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.content.Intent;

import com.example.ltud.core.preferences.AppPreferences;
import com.example.ltud.core.ui.LocaleHelper;
import com.example.ltud.core.ui.ThemeModeHelper;
import com.example.ltud.data.remote.ApiConfig;
import com.example.ltud.core.security.AuthSessionStore;
import com.example.ltud.feature.auth.LoginActivity;
import com.example.ltud.feature.welcome.WelcomeActivity;

/** Initializes application-wide saved theme mode and locale before any Activity renders. */
public class LearnGraphApplication extends Application {
    private boolean localNetworkPermissionRequested;

    @Override
    public void onCreate() {
        super.onCreate();
        AppPreferences preferences = new AppPreferences(this);
        ThemeModeHelper.applySavedThemeMode(preferences);
        LocaleHelper.applySavedLocale(preferences);
        registerActivityLifecycleCallbacks(new ActivityLifecycleCallbacks() {
            @Override public void onActivityResumed(Activity activity) {
                if (activity instanceof LoginActivity || activity instanceof WelcomeActivity
                        || activity.getClass().getName().startsWith("com.example.ltud.feature.auth.")) return;
                AuthSessionStore session = new AuthSessionStore(activity);
                if (!new AppPreferences(activity).isGuestSelected()
                        && session.hasBiometricCredential() && session.getTokenPair() == null) {
                    Intent intent = new Intent(activity, LoginActivity.class);
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    activity.startActivity(intent);
                    activity.finish();
                }
            }
            @Override public void onActivityCreated(Activity activity, Bundle state) { }
            @Override public void onActivityStarted(Activity activity) { }
            @Override public void onActivityPaused(Activity activity) { }
            @Override public void onActivityStopped(Activity activity) { }
            @Override public void onActivitySaveInstanceState(Activity activity, Bundle state) { }
            @Override public void onActivityDestroyed(Activity activity) { }
        });
        if (Build.VERSION.SDK_INT >= 37 && ApiConfig.USES_LOCAL_NETWORK_BACKEND
                && (getApplicationInfo().flags & ApplicationInfo.FLAG_DEBUGGABLE) != 0) {
            registerActivityLifecycleCallbacks(new ActivityLifecycleCallbacks() {
                @Override public void onActivityResumed(Activity activity) {
                    if (localNetworkPermissionRequested || activity.checkSelfPermission(
                            Manifest.permission.ACCESS_LOCAL_NETWORK) == PackageManager.PERMISSION_GRANTED)
                        return;
                    localNetworkPermissionRequested = true;
                    activity.requestPermissions(
                            new String[]{Manifest.permission.ACCESS_LOCAL_NETWORK}, 1);
                }

                @Override public void onActivityCreated(Activity activity, Bundle state) { }
                @Override public void onActivityStarted(Activity activity) { }
                @Override public void onActivityPaused(Activity activity) { }
                @Override public void onActivityStopped(Activity activity) { }
                @Override public void onActivitySaveInstanceState(Activity activity, Bundle state) { }
                @Override public void onActivityDestroyed(Activity activity) { }
            });
        }
    }
}
