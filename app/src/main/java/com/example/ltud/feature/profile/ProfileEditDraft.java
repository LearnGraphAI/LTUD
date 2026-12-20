package com.example.ltud.feature.profile;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.ltud.core.preferences.AppPreferences;

import java.util.Objects;

/**
 * Immutable argument object representing normalized profile edit form values.
 */
final class ProfileEditDraft {
    @NonNull
    private final String fullName;
    @NonNull
    private final String email;
    @NonNull
    private final String schoolMajor;
    private final int dailyGoalMinutes;

    ProfileEditDraft(
            @Nullable String fullName,
            @Nullable String email,
            @Nullable String schoolMajor,
            int dailyGoalMinutes
    ) {
        this.fullName = trimOrEmpty(fullName);
        this.email = trimOrEmpty(email);
        this.schoolMajor = trimOrEmpty(schoolMajor);
        this.dailyGoalMinutes = AppPreferences.normalizeDailyGoalMinutes(dailyGoalMinutes);
    }

    @NonNull
    String getFullName() {
        return fullName;
    }

    @NonNull
    String getEmail() {
        return email;
    }

    @NonNull
    String getSchoolMajor() {
        return schoolMajor;
    }

    int getDailyGoalMinutes() {
        return dailyGoalMinutes;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof ProfileEditDraft)) {
            return false;
        }
        ProfileEditDraft that = (ProfileEditDraft) other;
        return dailyGoalMinutes == that.dailyGoalMinutes
                && fullName.equals(that.fullName)
                && email.equals(that.email)
                && schoolMajor.equals(that.schoolMajor);
    }

    @Override
    public int hashCode() {
        return Objects.hash(fullName, email, schoolMajor, dailyGoalMinutes);
    }

    @NonNull
    private static String trimOrEmpty(@Nullable String value) {
        return value == null ? "" : value.trim();
    }
}
