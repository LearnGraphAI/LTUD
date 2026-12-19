package com.example.ltud.feature.auth;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import com.example.ltud.R;
import com.example.ltud.feature.auth.RegistrationForm.Field;
import com.example.ltud.feature.auth.RegistrationForm.ValidationError;

import org.junit.Test;

public class RegistrationFormTest {

    @Test
    public void validate_returnsNullForValidForm() {
        RegistrationForm form = validForm();
        assertNull(form.validate());
    }

    @Test
    public void validate_checksRequiredNameFirst() {
        RegistrationForm form = new RegistrationForm(
                "", "bad-email", "", "", null, null, false);
        assertError(form.validate(), Field.FULL_NAME, R.string.auth_error_name_required);
    }

    @Test
    public void validate_checksEmailRequiredAndFormat() {
        RegistrationForm missingEmail = new RegistrationForm(
                "Nguyen Van A", "  ", "ValidPass1!", "ValidPass1!", null, null, true);
        assertError(missingEmail.validate(), Field.EMAIL, R.string.auth_error_email_required);

        RegistrationForm invalidEmail = new RegistrationForm(
                "Nguyen Van A", "invalid@domain", "ValidPass1!", "ValidPass1!", null, null, true);
        assertError(invalidEmail.validate(), Field.EMAIL, R.string.auth_error_email_invalid);
    }

    @Test
    public void validate_checksPasswordRequiredLengthAndConfirmation() {
        RegistrationForm emptyPassword = new RegistrationForm(
                "Nguyen Van A", "student@university.edu.vn", "", "", null, null, true);
        assertError(emptyPassword.validate(), Field.PASSWORD, R.string.auth_error_password_required);

        RegistrationForm shortPassword = new RegistrationForm(
                "Nguyen Van A", "student@university.edu.vn", "1234567", "1234567", null, null, true);
        assertError(shortPassword.validate(), Field.PASSWORD, R.string.auth_error_password_requirements);

        RegistrationForm mismatch = new RegistrationForm(
                "Nguyen Van A", "student@university.edu.vn", "ValidPass1!", "ValidPass2!", null, null, true);
        assertError(mismatch.validate(), Field.CONFIRM_PASSWORD, R.string.auth_error_password_mismatch);
    }

    @Test
    public void validate_checksOptionalProfileFieldBoundaries() {
        String tooLong = "a".repeat(AuthFormValidator.MAX_PROFILE_FIELD_LENGTH + 1);
        RegistrationForm badUniversity = new RegistrationForm(
                "Nguyen Van A", "student@university.edu.vn", "ValidPass1!", "ValidPass1!",
                tooLong, null, true);
        assertError(badUniversity.validate(), Field.UNIVERSITY, R.string.auth_error_profile_field_too_long);

        RegistrationForm badMajor = new RegistrationForm(
                "Nguyen Van A", "student@university.edu.vn", "ValidPass1!", "ValidPass1!",
                null, tooLong, true);
        assertError(badMajor.validate(), Field.MAJOR, R.string.auth_error_profile_field_too_long);
    }

    @Test
    public void validate_requiresTermsAcceptance() {
        RegistrationForm unaccepted = new RegistrationForm(
                "Nguyen Van A", "student@university.edu.vn", "ValidPass1!", "ValidPass1!",
                "HCMUT", "Computer Science", false);
        assertError(unaccepted.validate(), Field.TERMS, R.string.auth_error_terms_required);
    }

    private static RegistrationForm validForm() {
        return new RegistrationForm(
                "Nguyen Van A",
                "student@university.edu.vn",
                "ValidPass1!",
                "ValidPass1!",
                "HCMUT",
                "Computer Science",
                true
        );
    }

    private static void assertError(ValidationError error, Field expectedField, int expectedResId) {
        assertEquals(expectedField, error.field);
        assertEquals(expectedResId, error.messageResId);
    }
}
