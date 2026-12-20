package com.example.ltud.core.components;

import android.content.Context;
import android.util.AttributeSet;

import com.example.ltud.core.preferences.AppPreferences;
import com.example.ltud.core.ui.LocaleHelper;
import com.google.android.material.button.MaterialButton;

/** Switches between the two app languages from an entry-screen header. */
public final class LanguageSwitchButton extends MaterialButton {
    public LanguageSwitchButton(Context context, AttributeSet attrs) {
        super(context, attrs);
        setOnClickListener(view -> {
            String language = getResources().getConfiguration().getLocales().get(0).getLanguage();
            String target = AppPreferences.LANGUAGE_EN.equals(language)
                    ? AppPreferences.LANGUAGE_VI : AppPreferences.LANGUAGE_EN;
            LocaleHelper.applyAndSaveLocale(new AppPreferences(getContext()), target);
        });
    }
}
