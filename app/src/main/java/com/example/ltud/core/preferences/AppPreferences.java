package com.example.ltud.core.preferences;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/** Stores entry choices, isolated guest/user profile metadata, and lightweight user settings. */
public final class AppPreferences {
    private static final String PREFS_NAME = "learngraph_entry";
    private static final String KEY_GUEST_SELECTED = "guest_selected";
    private static final String KEY_ONBOARDING_COMPLETED = "onboarding_completed";

    private static final String KEY_PROFILE_NAME = "profile_name";
    private static final String KEY_PROFILE_EMAIL = "profile_email";
    private static final String KEY_PROFILE_SCHOOL_MAJOR = "profile_school_major";
    private static final String KEY_PROFILE_UNIVERSITY = "profile_university";
    private static final String KEY_PROFILE_MAJOR = "profile_major";
    private static final String KEY_PROFILE_AVATAR_PATH = "profile_avatar_path";
    private static final String KEY_PROFILE_AVATAR_URL = "profile_avatar_url";
    private static final String KEY_PROFILE_OWNER = "profile_owner";
    private static final String KEY_GUEST_PROFILE_NAME = "guest_profile_name";
    private static final String KEY_GUEST_PROFILE_SCHOOL_MAJOR = "guest_profile_school_major";
    private static final String KEY_GUEST_PROFILE_AVATAR_PATH = "guest_profile_avatar_path";

    private static final String KEY_DAILY_GOAL_MINUTES = "daily_goal_minutes";
    private static final String KEY_SPACED_REPETITION_REMINDER = "spaced_repetition_reminder";
    private static final String KEY_SOCRATIC_AI_ENABLED = "socratic_ai_enabled";
    private static final String KEY_DARK_MODE_CONFIGURED = "dark_mode_configured";
    private static final String KEY_DARK_MODE_ENABLED = "dark_mode_enabled";
    private static final String KEY_LANGUAGE_TAG = "app_language_tag";

    public static final String GUEST_USER_ID = "guest_local";
    public static final String GUEST_DISPLAY_NAME = "John Doe";
    public static final String GUEST_EMAIL = "guest@local.offline";
    public static final String LANGUAGE_VI = "vi";
    public static final String LANGUAGE_EN = "en";
    public static final int DEFAULT_DAILY_GOAL_MINUTES = 15;
    public static final int[] DAILY_GOAL_OPTIONS = {15, 30, 45};

    private final SharedPreferences preferences;

    public AppPreferences(Context context) {
        preferences = context.getApplicationContext()
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public boolean isGuestSelected() {
        return preferences.getBoolean(KEY_GUEST_SELECTED, false);
    }

    @NonNull
    public String getActiveUserId(@NonNull String authenticatedUserId) {
        return isGuestSelected() ? GUEST_USER_ID : authenticatedUserId;
    }

    public void selectGuest() {
        preferences.edit()
                .putBoolean(KEY_ONBOARDING_COMPLETED, true)
                .putBoolean(KEY_GUEST_SELECTED, true)
                .apply();
    }

    public void clearSession() {
        preferences.edit()
                .putBoolean(KEY_GUEST_SELECTED, false)
                .apply();
    }

    public boolean isOnboardingCompleted() {
        return preferences.getBoolean(KEY_ONBOARDING_COMPLETED, false);
    }

    public void completeOnboarding() {
        preferences.edit().putBoolean(KEY_ONBOARDING_COMPLETED, true).apply();
    }

    @NonNull
    public String getProfileName(@NonNull String fallback) {
        if (isGuestSelected()) {
            return preferences.getString(KEY_GUEST_PROFILE_NAME, GUEST_DISPLAY_NAME);
        }
        return preferences.getString(KEY_PROFILE_NAME, fallback);
    }

    @NonNull
    public String getProfileEmail(@NonNull String fallback) {
        if (isGuestSelected()) {
            return GUEST_EMAIL;
        }
        return preferences.getString(KEY_PROFILE_EMAIL, fallback);
    }

    @NonNull
    public String getProfileSchoolMajor(@NonNull String fallback) {
        if (isGuestSelected()) {
            return preferences.getString(KEY_GUEST_PROFILE_SCHOOL_MAJOR, fallback);
        }
        return preferences.getString(KEY_PROFILE_SCHOOL_MAJOR,
                preferences.contains(KEY_PROFILE_OWNER) ? "" : fallback);
    }

    @Nullable
    public String getProfileAvatarPath() {
        if (isGuestSelected()) {
            return preferences.getString(KEY_GUEST_PROFILE_AVATAR_PATH, null);
        }
        return preferences.getString(KEY_PROFILE_AVATAR_PATH, null);
    }

    @Nullable
    public String getProfileAvatarUrl() {
        return isGuestSelected() ? null : preferences.getString(KEY_PROFILE_AVATAR_URL, null);
    }

    @Nullable
    public String getProfileUniversity() {
        return isGuestSelected() ? null : preferences.getString(KEY_PROFILE_UNIVERSITY, null);
    }

    @Nullable
    public String getProfileMajor() {
        return isGuestSelected() ? null : preferences.getString(KEY_PROFILE_MAJOR, null);
    }

    public int getDailyGoalMinutes() {
        return normalizeDailyGoalMinutes(
                preferences.getInt(KEY_DAILY_GOAL_MINUTES, DEFAULT_DAILY_GOAL_MINUTES));
    }

    public void setDailyGoalMinutes(int minutes) {
        preferences.edit()
                .putInt(KEY_DAILY_GOAL_MINUTES, normalizeDailyGoalMinutes(minutes))
                .apply();
    }

    public void saveProfile(
            @NonNull String name,
            @NonNull String email,
            @NonNull String schoolMajor,
            int dailyGoalMinutes,
            @Nullable String avatarPath
    ) {
        SharedPreferences.Editor editor = preferences.edit()
                .putInt(KEY_DAILY_GOAL_MINUTES, normalizeDailyGoalMinutes(dailyGoalMinutes));
        if (isGuestSelected()) {
            editor.putString(KEY_GUEST_PROFILE_NAME, name)
                    .putString(KEY_GUEST_PROFILE_SCHOOL_MAJOR, schoolMajor);
            if (avatarPath != null) {
                editor.putString(KEY_GUEST_PROFILE_AVATAR_PATH, avatarPath);
            }
        } else {
            editor.putString(KEY_PROFILE_NAME, name)
                    .putString(KEY_PROFILE_EMAIL, email)
                    .putString(KEY_PROFILE_SCHOOL_MAJOR, schoolMajor)
                    .remove(KEY_PROFILE_UNIVERSITY).remove(KEY_PROFILE_MAJOR);
            if (avatarPath != null) {
                editor.putString(KEY_PROFILE_AVATAR_PATH, avatarPath);
            }
        }
        editor.apply();
    }

    /** Keeps authenticated profile cache scoped to the backend user, never the guest profile. */
    public void syncAuthenticatedProfile(@NonNull String userId, @Nullable String name,
                                         @Nullable String email, boolean universityPresent,
                                         @Nullable String university, boolean majorPresent,
                                         @Nullable String major) {
        SharedPreferences.Editor editor = preferences.edit();
        String priorOwner = preferences.getString(KEY_PROFILE_OWNER, null);
        boolean sameOwner = userId.equals(priorOwner);
        if (!sameOwner) {
            editor.remove(KEY_PROFILE_NAME).remove(KEY_PROFILE_EMAIL)
                    .remove(KEY_PROFILE_SCHOOL_MAJOR).remove(KEY_PROFILE_UNIVERSITY)
                    .remove(KEY_PROFILE_MAJOR).remove(KEY_PROFILE_AVATAR_PATH)
                    .remove(KEY_PROFILE_AVATAR_URL);
        }
        editor.putString(KEY_PROFILE_OWNER, userId);
        if (name != null) editor.putString(KEY_PROFILE_NAME, name);
        if (email != null) editor.putString(KEY_PROFILE_EMAIL, email);
        String currentUniversity = sameOwner
                ? preferences.getString(KEY_PROFILE_UNIVERSITY, null) : null;
        String currentMajor = sameOwner ? preferences.getString(KEY_PROFILE_MAJOR, null) : null;
        if (universityPresent) {
            currentUniversity = university;
            if (university == null) editor.remove(KEY_PROFILE_UNIVERSITY);
            else editor.putString(KEY_PROFILE_UNIVERSITY, university);
        }
        if (majorPresent) {
            currentMajor = major;
            if (major == null) editor.remove(KEY_PROFILE_MAJOR);
            else editor.putString(KEY_PROFILE_MAJOR, major);
        }
        if (universityPresent || majorPresent || !sameOwner) {
            String combined = currentUniversity == null ? currentMajor
                    : currentMajor == null ? currentUniversity
                    : currentUniversity + " - " + currentMajor;
            if (combined == null) editor.remove(KEY_PROFILE_SCHOOL_MAJOR);
            else editor.putString(KEY_PROFILE_SCHOOL_MAJOR, combined);
        }
        editor.apply();
    }

    public void syncAuthenticatedAvatarUrl(boolean present, @Nullable String avatarUrl) {
        if (!present) {
            return;
        }
        SharedPreferences.Editor editor = preferences.edit();
        if (avatarUrl == null || avatarUrl.trim().isEmpty()) {
            editor.remove(KEY_PROFILE_AVATAR_URL);
        } else {
            editor.putString(KEY_PROFILE_AVATAR_URL, avatarUrl.trim());
        }
        editor.apply();
    }

    public void clearAuthenticatedProfile() {
        preferences.edit().remove(KEY_PROFILE_OWNER).remove(KEY_PROFILE_NAME)
                .remove(KEY_PROFILE_EMAIL).remove(KEY_PROFILE_SCHOOL_MAJOR)
                .remove(KEY_PROFILE_UNIVERSITY).remove(KEY_PROFILE_MAJOR)
                .remove(KEY_PROFILE_AVATAR_PATH).remove(KEY_PROFILE_AVATAR_URL).apply();
    }

    public void syncGuestProfile(@NonNull String name, @Nullable String university,
                                 @Nullable String major) {
        String combined = university == null ? major
                : major == null ? university : university + " - " + major;
        SharedPreferences.Editor editor = preferences.edit().putString(KEY_GUEST_PROFILE_NAME, name);
        if (combined == null) editor.remove(KEY_GUEST_PROFILE_SCHOOL_MAJOR);
        else editor.putString(KEY_GUEST_PROFILE_SCHOOL_MAJOR, combined);
        editor.apply();
    }

    public void clearGuestProfile() {
        preferences.edit().remove(KEY_GUEST_PROFILE_NAME)
                .remove(KEY_GUEST_PROFILE_SCHOOL_MAJOR)
                .remove(KEY_GUEST_PROFILE_AVATAR_PATH).apply();
    }

    public static int normalizeDailyGoalMinutes(int minutes) {
        for (int option : DAILY_GOAL_OPTIONS) {
            if (option == minutes) {
                return minutes;
            }
        }
        return DEFAULT_DAILY_GOAL_MINUTES;
    }

    public boolean isSpacedRepetitionReminderEnabled() {
        return preferences.getBoolean(KEY_SPACED_REPETITION_REMINDER, true);
    }

    public void setSpacedRepetitionReminderEnabled(boolean enabled) {
        preferences.edit().putBoolean(KEY_SPACED_REPETITION_REMINDER, enabled).apply();
    }

    public boolean isSocraticAiEnabled() {
        return preferences.getBoolean(KEY_SOCRATIC_AI_ENABLED, true);
    }

    public void setSocraticAiEnabled(boolean enabled) {
        preferences.edit().putBoolean(KEY_SOCRATIC_AI_ENABLED, enabled).apply();
    }

    public boolean hasDarkModePreference() {
        return preferences.getBoolean(KEY_DARK_MODE_CONFIGURED, false);
    }

    public boolean isDarkModeEnabled() {
        return preferences.getBoolean(KEY_DARK_MODE_ENABLED, false);
    }

    public void setDarkModeEnabled(boolean enabled) {
        preferences.edit()
                .putBoolean(KEY_DARK_MODE_CONFIGURED, true)
                .putBoolean(KEY_DARK_MODE_ENABLED, enabled)
                .apply();
    }

    @NonNull
    public String getLanguageTag() {
        return normalizeLanguageTag(preferences.getString(KEY_LANGUAGE_TAG, LANGUAGE_VI));
    }

    public void setLanguageTag(@NonNull String languageTag) {
        preferences.edit()
                .putString(KEY_LANGUAGE_TAG, normalizeLanguageTag(languageTag))
                .apply();
    }

    @NonNull
    public static String normalizeLanguageTag(@Nullable String languageTag) {
        if (languageTag != null && LANGUAGE_EN.equalsIgnoreCase(languageTag.trim())) {
            return LANGUAGE_EN;
        }
        return LANGUAGE_VI;
    }
}
