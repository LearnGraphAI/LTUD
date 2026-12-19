package com.example.ltud.feature.auth;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;

import com.example.ltud.R;
import com.example.ltud.core.ui.FormValidator;
import com.example.ltud.core.ui.SimpleTextWatcher;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.nio.charset.StandardCharsets;
import java.util.regex.Pattern;

public final class AuthFormValidator {
    public static final int MIN_PASSWORD_LENGTH = 8;
    public static final int MAX_PASSWORD_LENGTH = 128;
    public static final int MAX_PASSWORD_UTF8_BYTES = 1024;
    public static final int MAX_PROFILE_FIELD_LENGTH = 255;
    public static final int STRENGTH_SEGMENT_COUNT = 4;

    private static final Pattern EMAIL_PATTERN = Pattern.compile(
            "[a-zA-Z0-9+._%\\-]{1,256}@[a-zA-Z0-9][a-zA-Z0-9\\-]{0,64}"
                    + "(\\.[a-zA-Z0-9][a-zA-Z0-9\\-]{0,25})+");
    private static final Pattern UPPERCASE_PATTERN = Pattern.compile(".*[A-Z].*");
    private static final Pattern LOWERCASE_PATTERN = Pattern.compile(".*[a-z].*");
    private static final Pattern DIGIT_PATTERN = Pattern.compile(".*[0-9].*");
    private static final Pattern SYMBOL_PATTERN = Pattern.compile(".*[^A-Za-z0-9].*");
    private static final Pattern OTP_PATTERN = Pattern.compile("[0-9]{6}");

    public enum PasswordStrength {
        EMPTY(0, R.string.auth_strength_default, false),
        WEAK(1, R.string.auth_strength_weak, false),
        MEDIUM(2, R.string.auth_strength_medium, true),
        READY(3, R.string.auth_strength_ready, true),
        STRONG(4, R.string.auth_strength_strong, true);

        private final int defaultScore;
        @StringRes
        private final int labelResId;
        private final boolean acceptable;

        PasswordStrength(int defaultScore, @StringRes int labelResId, boolean acceptable) {
            this.defaultScore = defaultScore;
            this.labelResId = labelResId;
            this.acceptable = acceptable;
        }

        public int getDefaultScore() {
            return defaultScore;
        }

        @StringRes
        public int getLabelResId() {
            return labelResId;
        }

        public boolean isAcceptable() {
            return acceptable;
        }
    }

    public static final class PasswordEvaluation {
        private final int score;
        @NonNull
        private final PasswordStrength strength;

        PasswordEvaluation(int score, @NonNull PasswordStrength strength) {
            this.score = score;
            this.strength = strength;
        }

        public int getScore() {
            return score;
        }

        @NonNull
        public PasswordStrength getStrength() {
            return strength;
        }
    }

    public static final class PasswordChecklist {
        public final boolean hasMinLength;
        public final boolean hasUppercase;
        public final boolean hasLowercase;
        public final boolean hasDigit;
        public final boolean hasSpecialChar;

        PasswordChecklist(
                boolean hasMinLength,
                boolean hasUppercase,
                boolean hasLowercase,
                boolean hasDigit,
                boolean hasSpecialChar
        ) {
            this.hasMinLength = hasMinLength;
            this.hasUppercase = hasUppercase;
            this.hasLowercase = hasLowercase;
            this.hasDigit = hasDigit;
            this.hasSpecialChar = hasSpecialChar;
        }

        public boolean isAllSatisfied() {
            return hasMinLength && hasUppercase && hasLowercase && hasDigit && hasSpecialChar;
        }

        public int satisfiedCount() {
            int count = 0;
            if (hasMinLength) count++;
            if (hasUppercase) count++;
            if (hasLowercase) count++;
            if (hasDigit) count++;
            if (hasSpecialChar) count++;
            return count;
        }
    }

    private AuthFormValidator() {
    }

    /**
     * Attaches reusable blur + live-clear email validation to any auth email field.
     */
    public static void bindEmailValidation(
            @NonNull TextInputLayout layout,
            @NonNull TextInputEditText editText
    ) {
        editText.setOnFocusChangeListener((v, hasFocus) -> {
            if (!hasFocus) {
                Integer errorRes = validateEmail(FormValidator.getTrimmedText(editText));
                layout.setError(errorRes != null ? layout.getContext().getString(errorRes) : null);
            }
        });

        editText.addTextChangedListener(new SimpleTextWatcher() {
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (layout.getError() != null
                        && validateEmail(FormValidator.getTrimmedText(editText)) == null) {
                    layout.setError(null);
                }
            }
        });
    }

    @Nullable
    @StringRes
    public static Integer validateEmail(@Nullable String email) {
        if (isBlank(email)) {
            return R.string.auth_error_email_required;
        }
        if (!isValidEmail(email)) {
            return R.string.auth_error_email_invalid;
        }
        return null;
    }

    static boolean isValidEmail(@Nullable String email) {
        return !isBlank(email) && EMAIL_PATTERN.matcher(email.trim()).matches();
    }

    public static boolean isValidOtp(@Nullable String otp) {
        return otp != null && OTP_PATTERN.matcher(otp).matches();
    }

    @NonNull
    public static PasswordChecklist evaluatePasswordChecklist(@Nullable String password) {
        if (password == null || password.isEmpty()) {
            return new PasswordChecklist(false, false, false, false, false);
        }
        return new PasswordChecklist(
                password.codePointCount(0, password.length()) >= MIN_PASSWORD_LENGTH,
                UPPERCASE_PATTERN.matcher(password).matches(),
                LOWERCASE_PATTERN.matcher(password).matches(),
                DIGIT_PATTERN.matcher(password).matches(),
                SYMBOL_PATTERN.matcher(password).matches()
        );
    }

    static boolean isValidNewPassword(@Nullable String password) {
        if (password == null) return false;
        int length = password.codePointCount(0, password.length());
        return length >= MIN_PASSWORD_LENGTH && length <= MAX_PASSWORD_LENGTH
                && password.getBytes(StandardCharsets.UTF_8).length <= MAX_PASSWORD_UTF8_BYTES;
    }

    @Nullable
    static String normalizeOptionalProfileField(@Nullable String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    static boolean isValidOptionalProfileField(@Nullable String value) {
        String normalized = normalizeOptionalProfileField(value);
        return normalized == null || normalized.codePointCount(0, normalized.length())
                <= MAX_PROFILE_FIELD_LENGTH;
    }

    static boolean passwordsMatch(@Nullable String password, @Nullable String confirmation) {
        return isValidNewPassword(password) && password.equals(confirmation);
    }

    @NonNull
    static PasswordEvaluation evaluatePasswordStrength(@Nullable String password) {
        if (password == null || password.isEmpty()) {
            return new PasswordEvaluation(0, PasswordStrength.EMPTY);
        }
        PasswordChecklist checklist = evaluatePasswordChecklist(password);
        int satisfied = checklist.satisfiedCount();
        int score = Math.min(STRENGTH_SEGMENT_COUNT, satisfied == 5 ? 4 : Math.max(1, satisfied - 1));

        if (checklist.isAllSatisfied()) {
            return new PasswordEvaluation(STRENGTH_SEGMENT_COUNT, PasswordStrength.STRONG);
        }
        if (checklist.hasMinLength && satisfied >= 4) {
            return new PasswordEvaluation(3, PasswordStrength.READY);
        }
        if (checklist.hasMinLength && satisfied >= 3) {
            return new PasswordEvaluation(2, PasswordStrength.MEDIUM);
        }
        return new PasswordEvaluation(score, PasswordStrength.WEAK);
    }

    private static boolean isBlank(@Nullable String value) {
        return value == null || value.trim().isEmpty();
    }
}
