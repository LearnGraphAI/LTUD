package com.example.ltud.feature.profile;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;

import com.example.ltud.R;
import com.example.ltud.feature.auth.AuthFormValidator;

import java.util.Objects;

/**
 * Pure Java validator for {@link ProfileEditDraft} form submissions.
 */
final class ProfileFormValidator {

    enum Field {
        FULL_NAME,
        EMAIL,
        SCHOOL_MAJOR
    }

    static final class ValidationError {
        @NonNull
        private final Field field;
        @StringRes
        private final int messageResId;

        ValidationError(@NonNull Field field, @StringRes int messageResId) {
            this.field = Objects.requireNonNull(field, "field");
            this.messageResId = messageResId;
        }

        @NonNull
        Field getField() {
            return field;
        }

        @StringRes
        int getMessageResId() {
            return messageResId;
        }

        @Override
        public boolean equals(Object other) {
            if (this == other) {
                return true;
            }
            if (!(other instanceof ValidationError)) {
                return false;
            }
            ValidationError that = (ValidationError) other;
            return messageResId == that.messageResId && field == that.field;
        }

        @Override
        public int hashCode() {
            return Objects.hash(field, messageResId);
        }
    }

    private ProfileFormValidator() {
    }

    @Nullable
    static ValidationError validate(@NonNull ProfileEditDraft draft) {
        Objects.requireNonNull(draft, "draft");
        if (draft.getFullName().isEmpty()) {
            return new ValidationError(Field.FULL_NAME, R.string.auth_error_name_required);
        }
        Integer emailError = AuthFormValidator.validateEmail(draft.getEmail());
        if (emailError != null) {
            return new ValidationError(Field.EMAIL, emailError);
        }
        if (draft.getSchoolMajor().isEmpty()) {
            return new ValidationError(Field.SCHOOL_MAJOR, R.string.profile_edit_error_school_required);
        }
        return null;
    }
}
