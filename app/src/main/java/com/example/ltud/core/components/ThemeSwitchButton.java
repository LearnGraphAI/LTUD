package com.example.ltud.core.components;

import android.content.Context;
import android.content.res.Configuration;
import android.util.AttributeSet;

import com.example.ltud.R;
import com.example.ltud.core.preferences.AppPreferences;
import com.example.ltud.core.ui.ThemeModeHelper;
import com.google.android.material.button.MaterialButton;

/** Offers the opposite of the currently rendered DayNight theme. */
public final class ThemeSwitchButton extends MaterialButton {
    public ThemeSwitchButton(Context context, AttributeSet attrs) {
        super(context, attrs);
        int mode = getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
        boolean darkTarget = mode != Configuration.UI_MODE_NIGHT_YES;
        setText(darkTarget ? R.string.theme_switch_dark : R.string.theme_switch_light);
        setContentDescription(getResources().getString(darkTarget
                ? R.string.theme_switch_dark_description : R.string.theme_switch_light_description));
        setOnClickListener(view -> ThemeModeHelper.applyAndSaveThemeMode(
                new AppPreferences(getContext()), darkTarget));
    }
}
