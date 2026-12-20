package com.example.ltud.core.ui;

import android.app.LocaleManager;
import android.content.Context;
import android.os.Build;
import android.os.LocaleList;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.os.LocaleListCompat;

import com.example.ltud.core.preferences.AppPreferences;

/** Applies and persists the user's selected application locale across restarts. */
public final class LocaleHelper {

    private LocaleHelper() {
    }

    public static void applySavedLocale(
            @NonNull Context context,
            @NonNull AppPreferences preferences
    ) {
        String languageTag = preferences.getLanguageTag();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            // AppCompat needs an active delegate to find LocaleManager on Android 13+.
            context.getSystemService(LocaleManager.class)
                    .setApplicationLocales(LocaleList.forLanguageTags(languageTag));
        } else {
            applyLocale(languageTag);
        }
    }

    public static void applyAndSaveLocale(
            @NonNull AppPreferences preferences,
            @NonNull String languageTag
    ) {
        String normalized = AppPreferences.normalizeLanguageTag(languageTag);
        preferences.setLanguageTag(normalized);
        applyLocale(normalized);
    }

    private static void applyLocale(@NonNull String languageTag) {
        AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(languageTag));
    }
}
