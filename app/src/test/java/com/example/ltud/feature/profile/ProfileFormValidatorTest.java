package com.example.ltud.feature.profile;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.example.ltud.R;
import com.example.ltud.core.preferences.AppPreferences;
import com.example.ltud.feature.profile.ProfileFormValidator.Field;
import com.example.ltud.feature.profile.ProfileFormValidator.ValidationError;

import org.junit.Test;

public class ProfileFormValidatorTest {

    @Test
    public void accountMode_resolvesAndExposesExpectedCapabilities() {
        ProfileAccountMode authenticated = ProfileAccountMode.resolve(true);
        ProfileAccountMode localOnly = ProfileAccountMode.resolve(false);

        assertEquals(ProfileAccountMode.AUTHENTICATED, authenticated);
        assertEquals(ProfileAccountMode.LOCAL_ONLY, localOnly);

        assertFalse(authenticated.canEditEmail());
        assertTrue(authenticated.supportsRemoteStats());
        assertTrue(authenticated.supportsBiometricEnrollment());

        assertTrue(localOnly.canEditEmail());
        assertFalse(localOnly.supportsRemoteStats());
        assertFalse(localOnly.supportsBiometricEnrollment());
    }

    @Test
    public void profileEditDraft_trimsFieldsNormalizesGoalAndSupportsEquality() {
        ProfileEditDraft first = new ProfileEditDraft("  Minh Tri  ", "  tri@ptit.edu.vn ", "  PTIT - CNTT ", 999);
        ProfileEditDraft identical = new ProfileEditDraft("Minh Tri", "tri@ptit.edu.vn", "PTIT - CNTT", AppPreferences.DEFAULT_DAILY_GOAL_MINUTES);
        ProfileEditDraft differentGoal = new ProfileEditDraft("Minh Tri", "tri@ptit.edu.vn", "PTIT - CNTT", 30);

        assertEquals("Minh Tri", first.getFullName());
        assertEquals("tri@ptit.edu.vn", first.getEmail());
        assertEquals("PTIT - CNTT", first.getSchoolMajor());
        assertEquals(AppPreferences.DEFAULT_DAILY_GOAL_MINUTES, first.getDailyGoalMinutes());
        assertEquals(first, identical);
        assertEquals(first.hashCode(), identical.hashCode());
        assertNotEquals(first, differentGoal);
    }

    @Test
    public void validate_returnsNullForValidDraft() {
        ProfileEditDraft draft = new ProfileEditDraft("Minh Tri", "tri@ptit.edu.vn", "PTIT - CNTT", 30);

        assertNull(ProfileFormValidator.validate(draft));
    }

    @Test
    public void validate_reportsFieldErrorsInPriorityOrder() {
        ValidationError missingName = ProfileFormValidator.validate(
                new ProfileEditDraft("   ", "bad-email", "", 15));
        assertEquals(new ValidationError(Field.FULL_NAME, R.string.auth_error_name_required), missingName);

        ValidationError missingEmail = ProfileFormValidator.validate(
                new ProfileEditDraft("Minh Tri", "  ", "", 15));
        assertEquals(new ValidationError(Field.EMAIL, R.string.auth_error_email_required), missingEmail);

        ValidationError invalidEmail = ProfileFormValidator.validate(
                new ProfileEditDraft("Minh Tri", "not-an-email", "", 15));
        assertEquals(new ValidationError(Field.EMAIL, R.string.auth_error_email_invalid), invalidEmail);

        ValidationError missingSchool = ProfileFormValidator.validate(
                new ProfileEditDraft("Minh Tri", "tri@ptit.edu.vn", "  ", 15));
        assertEquals(
                new ValidationError(Field.SCHOOL_MAJOR, R.string.profile_edit_error_school_required),
                missingSchool
        );
    }
}
