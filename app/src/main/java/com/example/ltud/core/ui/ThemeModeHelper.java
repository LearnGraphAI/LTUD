package com.example.ltud.core.ui;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatDelegate;

import com.example.ltud.core.preferences.AppPreferences;

/** Applies the persisted DayNight mode via AppCompatDelegate. */
public final class ThemeModeHelper {
    private ThemeModeHelper() {
    }

    public static void applySavedThemeMode(@NonNull AppPreferences preferences) {
        if (preferences.hasDarkModePreference()) {
            applyThemeMode(preferences.isDarkModeEnabled());
        }
    }

    public static void applyThemeMode(boolean darkModeEnabled) {
        AppCompatDelegate.setDefaultNightMode(
                darkModeEnabled
                        ? AppCompatDelegate.MODE_NIGHT_YES
                        : AppCompatDelegate.MODE_NIGHT_NO
        );
    }

    public static void applyAndSaveThemeMode(@NonNull AppPreferences preferences, boolean enabled) {
        preferences.setDarkModeEnabled(enabled);
        applyThemeMode(enabled);
    }
}
