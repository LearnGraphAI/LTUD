package com.example.ltud.feature.profile;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Pure formatting and parsing helpers for Profile & Settings display text. */
public final class ProfileDisplayHelper {
    private static final String DELIMITER = " - ";
    private static final String COMPACT_SEPARATOR = " • ";
    private static final Pattern PARENTHETICAL_CODE = Pattern.compile("\\(([^)]+)\\)");

    /** Immutable university/major pair extracted from a combined affiliation field. */
    static final class AffiliationParts {
        @Nullable
        private final String university;
        @Nullable
        private final String major;

        AffiliationParts(@Nullable String university, @Nullable String major) {
            this.university = university;
            this.major = major;
        }

        @Nullable
        String getUniversity() {
            return university;
        }

        @Nullable
        String getMajor() {
            return major;
        }

        @Override
        public boolean equals(Object other) {
            if (this == other) {
                return true;
            }
            if (!(other instanceof AffiliationParts)) {
                return false;
            }
            AffiliationParts that = (AffiliationParts) other;
            return Objects.equals(university, that.university)
                    && Objects.equals(major, that.major);
        }

        @Override
        public int hashCode() {
            return Objects.hash(university, major);
        }
    }

    private ProfileDisplayHelper() {
    }

    /**
     * Converts a combined "School (CODE) - Major" string into a compact "Major • CODE" subtitle.
     * Falls back cleanly when no delimiter or acronym is present.
     */
    @NonNull
    public static String formatCompactAffiliation(
            @Nullable String schoolMajor,
            @NonNull String fallback
    ) {
        Objects.requireNonNull(fallback, "fallback");
        if (schoolMajor == null || schoolMajor.trim().isEmpty()) {
            return fallback;
        }
        String trimmed = schoolMajor.trim();
        int dashIndex = trimmed.lastIndexOf(DELIMITER);
        if (dashIndex <= 0 || dashIndex + DELIMITER.length() >= trimmed.length()) {
            return trimmed;
        }
        String schoolPart = trimmed.substring(0, dashIndex).trim();
        String majorPart = trimmed.substring(dashIndex + DELIMITER.length()).trim();
        if (schoolPart.isEmpty() || majorPart.isEmpty()) {
            return trimmed;
        }
        String compactSchool = extractParentheticalCode(schoolPart);
        if (compactSchool == null) {
            compactSchool = schoolPart;
        }
        return majorPart + COMPACT_SEPARATOR + compactSchool;
    }

    @NonNull
    static String combineAffiliation(@Nullable String university, @Nullable String major) {
        String normalizedUniversity = normalizeOptionalText(university);
        String normalizedMajor = normalizeOptionalText(major);
        if (normalizedUniversity != null && normalizedMajor != null) {
            return normalizedUniversity + DELIMITER + normalizedMajor;
        }
        if (normalizedUniversity != null) {
            return normalizedUniversity;
        }
        return normalizedMajor != null ? normalizedMajor : "";
    }

    @NonNull
    static AffiliationParts splitAffiliation(@Nullable String combined) {
        String trimmed = normalizeOptionalText(combined);
        if (trimmed == null) {
            return new AffiliationParts(null, null);
        }
        int dashIndex = trimmed.lastIndexOf(DELIMITER);
        if (dashIndex < 0) {
            return new AffiliationParts(trimmed, null);
        }
        String university = normalizeOptionalText(trimmed.substring(0, dashIndex));
        String major = normalizeOptionalText(trimmed.substring(dashIndex + DELIMITER.length()));
        return new AffiliationParts(university, major);
    }

    @Nullable
    private static String normalizeOptionalText(@Nullable String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    @Nullable
    private static String extractParentheticalCode(@NonNull String text) {
        Matcher matcher = PARENTHETICAL_CODE.matcher(text);
        if (matcher.find()) {
            return normalizeOptionalText(matcher.group(1));
        }
        return null;
    }
}
