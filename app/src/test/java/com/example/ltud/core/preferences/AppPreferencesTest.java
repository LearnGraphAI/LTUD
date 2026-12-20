package com.example.ltud.core.preferences;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class AppPreferencesTest {

    @Test
    public void normalizeDailyGoalMinutes_preservesSupportedOptions() {
        assertEquals(15, AppPreferences.normalizeDailyGoalMinutes(15));
        assertEquals(30, AppPreferences.normalizeDailyGoalMinutes(30));
        assertEquals(45, AppPreferences.normalizeDailyGoalMinutes(45));
    }

    @Test
    public void normalizeDailyGoalMinutes_fallsBackToDefaultForUnsupportedValues() {
        assertEquals(AppPreferences.DEFAULT_DAILY_GOAL_MINUTES,
                AppPreferences.normalizeDailyGoalMinutes(0));
        assertEquals(AppPreferences.DEFAULT_DAILY_GOAL_MINUTES,
                AppPreferences.normalizeDailyGoalMinutes(-10));
        assertEquals(AppPreferences.DEFAULT_DAILY_GOAL_MINUTES,
                AppPreferences.normalizeDailyGoalMinutes(20));
        assertEquals(AppPreferences.DEFAULT_DAILY_GOAL_MINUTES,
                AppPreferences.normalizeDailyGoalMinutes(60));
    }

    @Test
    public void languageNormalization_followsExpectedDefaults() {
        assertEquals(AppPreferences.LANGUAGE_EN, AppPreferences.normalizeLanguageTag("en"));
        assertEquals(AppPreferences.LANGUAGE_EN, AppPreferences.normalizeLanguageTag("EN"));
        assertEquals(AppPreferences.LANGUAGE_VI, AppPreferences.normalizeLanguageTag("vi"));
        assertEquals(AppPreferences.LANGUAGE_VI, AppPreferences.normalizeLanguageTag(null));
        assertEquals(AppPreferences.LANGUAGE_VI, AppPreferences.normalizeLanguageTag("fr"));
    }
}
