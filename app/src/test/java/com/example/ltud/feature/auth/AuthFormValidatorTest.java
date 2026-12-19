package com.example.ltud.feature.auth;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.example.ltud.R;
import com.example.ltud.feature.auth.AuthFormValidator.PasswordChecklist;
import com.example.ltud.feature.auth.AuthFormValidator.PasswordEvaluation;
import com.example.ltud.feature.auth.AuthFormValidator.PasswordStrength;

import org.junit.Test;

public class AuthFormValidatorTest {

    @Test
    public void validateEmail_checksRequiredAndFormat() {
        assertEquals(Integer.valueOf(R.string.auth_error_email_required),
                AuthFormValidator.validateEmail(null));
        assertEquals(Integer.valueOf(R.string.auth_error_email_required),
                AuthFormValidator.validateEmail("  "));
        assertEquals(Integer.valueOf(R.string.auth_error_email_invalid),
                AuthFormValidator.validateEmail("invalid-email"));
        assertEquals(Integer.valueOf(R.string.auth_error_email_invalid),
                AuthFormValidator.validateEmail("user@domain"));
        assertNull(AuthFormValidator.validateEmail("student@university.edu.vn"));
        assertNull(AuthFormValidator.validateEmail("  student@university.edu.vn  "));
    }

    @Test
    public void isValidEmail_matchesTrimmedEmailsConsistently() {
        assertFalse(AuthFormValidator.isValidEmail(null));
        assertFalse(AuthFormValidator.isValidEmail("   "));
        assertFalse(AuthFormValidator.isValidEmail("invalid@"));
        assertTrue(AuthFormValidator.isValidEmail("  user.name+1@example.com  "));
    }

    @Test
    public void isValidOtp_requiresExactlySixAsciiDigits() {
        assertFalse(AuthFormValidator.isValidOtp(null));
        assertFalse(AuthFormValidator.isValidOtp(""));
        assertFalse(AuthFormValidator.isValidOtp("12345"));
        assertFalse(AuthFormValidator.isValidOtp("1234567"));
        assertFalse(AuthFormValidator.isValidOtp("12345a"));
        assertFalse(AuthFormValidator.isValidOtp("123 456"));
        assertFalse(AuthFormValidator.isValidOtp(" 123456"));
        assertTrue(AuthFormValidator.isValidOtp("012345"));
        assertTrue(AuthFormValidator.isValidOtp("987654"));
    }

    @Test
    public void evaluatePasswordChecklist_tracksAllFiveRequirementsDynamically() {
        PasswordChecklist empty = AuthFormValidator.evaluatePasswordChecklist("");
        assertFalse(empty.hasMinLength);
        assertFalse(empty.hasUppercase);
        assertFalse(empty.hasLowercase);
        assertFalse(empty.hasDigit);
        assertFalse(empty.hasSpecialChar);
        assertFalse(empty.isAllSatisfied());

        PasswordChecklist missingSpecial = AuthFormValidator.evaluatePasswordChecklist("Abcdefg1");
        assertTrue(missingSpecial.hasMinLength);
        assertTrue(missingSpecial.hasUppercase);
        assertTrue(missingSpecial.hasLowercase);
        assertTrue(missingSpecial.hasDigit);
        assertFalse(missingSpecial.hasSpecialChar);
        assertFalse(missingSpecial.isAllSatisfied());

        PasswordChecklist allSatisfied = AuthFormValidator.evaluatePasswordChecklist("Abcdefg1!");
        assertTrue(allSatisfied.hasMinLength);
        assertTrue(allSatisfied.hasUppercase);
        assertTrue(allSatisfied.hasLowercase);
        assertTrue(allSatisfied.hasDigit);
        assertTrue(allSatisfied.hasSpecialChar);
        assertTrue(allSatisfied.isAllSatisfied());
    }

    @Test
    public void isValidNewPassword_acceptsEightTo128Characters() {
        assertFalse(AuthFormValidator.isValidNewPassword(null));
        assertFalse(AuthFormValidator.isValidNewPassword(""));
        assertFalse(AuthFormValidator.isValidNewPassword("1234567"));
        assertTrue(AuthFormValidator.isValidNewPassword("12345678"));
        assertTrue(AuthFormValidator.isValidNewPassword("Abcdefg1"));
        assertTrue(AuthFormValidator.isValidNewPassword("Abcdefg1!"));
        assertFalse(AuthFormValidator.isValidNewPassword("a".repeat(129)));
        assertTrue(AuthFormValidator.isValidNewPassword("😀".repeat(8)));
        assertTrue(AuthFormValidator.isValidNewPassword(" aaaaaa "));
        assertFalse(AuthFormValidator.isValidNewPassword("😀".repeat(129)));
    }

    @Test
    public void optionalProfileFields_trimBlankAndCountUnicodeCodePoints() {
        assertNull(AuthFormValidator.normalizeOptionalProfileField("  "));
        assertEquals("Đại học Bách Khoa",
                AuthFormValidator.normalizeOptionalProfileField("  Đại học Bách Khoa  "));
        assertTrue(AuthFormValidator.isValidOptionalProfileField(null));
        assertTrue(AuthFormValidator.isValidOptionalProfileField("😀".repeat(255)));
        assertFalse(AuthFormValidator.isValidOptionalProfileField("😀".repeat(256)));
    }

    @Test
    public void passwordsMatch_requiresValidPolicyAndExactEquality() {
        assertFalse(AuthFormValidator.passwordsMatch(null, null));
        assertFalse(AuthFormValidator.passwordsMatch("short1!", "short1!"));
        assertFalse(AuthFormValidator.passwordsMatch("ValidPass1!", "ValidPass2!"));
        assertTrue(AuthFormValidator.passwordsMatch("ValidPass1!", "ValidPass1!"));
    }

    @Test
    public void evaluatePasswordStrength_classifiesAllTiersAndShortComplexPasswords() {
        PasswordEvaluation empty = AuthFormValidator.evaluatePasswordStrength("");
        assertEquals(0, empty.getScore());
        assertEquals(PasswordStrength.EMPTY, empty.getStrength());
        assertFalse(empty.getStrength().isAcceptable());

        PasswordEvaluation shortWithVariety = AuthFormValidator.evaluatePasswordStrength("Aa1!");
        assertEquals(3, shortWithVariety.getScore());
        assertEquals(PasswordStrength.WEAK, shortWithVariety.getStrength());
        assertFalse(shortWithVariety.getStrength().isAcceptable());

        PasswordEvaluation medium = AuthFormValidator.evaluatePasswordStrength("abcdefg1");
        assertEquals(2, medium.getScore());
        assertEquals(PasswordStrength.MEDIUM, medium.getStrength());
        assertTrue(medium.getStrength().isAcceptable());

        PasswordEvaluation ready = AuthFormValidator.evaluatePasswordStrength("Abcdefg1");
        assertEquals(3, ready.getScore());
        assertEquals(PasswordStrength.READY, ready.getStrength());
        assertTrue(ready.getStrength().isAcceptable());

        PasswordEvaluation strong = AuthFormValidator.evaluatePasswordStrength("Abcdefg1!");
        assertEquals(4, strong.getScore());
        assertEquals(PasswordStrength.STRONG, strong.getStrength());
        assertTrue(strong.getStrength().isAcceptable());
    }
}
