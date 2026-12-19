package com.example.ltud.feature.auth;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;

import com.example.ltud.R;

/** Immutable registration form snapshot with UI-independent validation rules. */
final class RegistrationForm {
    enum Field {
        FULL_NAME,
        EMAIL,
        PASSWORD,
        CONFIRM_PASSWORD,
        UNIVERSITY,
        MAJOR,
        TERMS
    }

    static final class ValidationError {
        @NonNull final Field field;
        @StringRes final int messageResId;

        ValidationError(@NonNull Field field, @StringRes int messageResId) {
            this.field = field;
            this.messageResId = messageResId;
        }
    }

    @NonNull final String name;
    @NonNull final String email;
    @NonNull final String password;
    @NonNull final String confirmation;
    @Nullable final String university;
    @Nullable final String major;
    final boolean termsAccepted;

    RegistrationForm(
            @NonNull String name,
            @NonNull String email,
            @NonNull String password,
            @NonNull String confirmation,
            @Nullable String university,
            @Nullable String major,
            boolean termsAccepted
    ) {
        this.name = name;
        this.email = email;
        this.password = password;
        this.confirmation = confirmation;
        this.university = university;
        this.major = major;
        this.termsAccepted = termsAccepted;
    }

    @Nullable
    ValidationError validate() {
        if (name.isEmpty()) {
            return new ValidationError(Field.FULL_NAME, R.string.auth_error_name_required);
        }
        Integer emailError = AuthFormValidator.validateEmail(email);
        if (emailError != null) {
            return new ValidationError(Field.EMAIL, emailError);
        }
        if (password.isEmpty()) {
            return new ValidationError(Field.PASSWORD, R.string.auth_error_password_required);
        }
        if (!AuthFormValidator.isValidNewPassword(password)) {
            return new ValidationError(Field.PASSWORD, R.string.auth_error_password_requirements);
        }
        if (!password.equals(confirmation)) {
            return new ValidationError(Field.CONFIRM_PASSWORD, R.string.auth_error_password_mismatch);
        }
        if (!AuthFormValidator.isValidOptionalProfileField(university)) {
            return new ValidationError(Field.UNIVERSITY, R.string.auth_error_profile_field_too_long);
        }
        if (!AuthFormValidator.isValidOptionalProfileField(major)) {
            return new ValidationError(Field.MAJOR, R.string.auth_error_profile_field_too_long);
        }
        if (!termsAccepted) {
            return new ValidationError(Field.TERMS, R.string.auth_error_terms_required);
        }
        return null;
    }
}
