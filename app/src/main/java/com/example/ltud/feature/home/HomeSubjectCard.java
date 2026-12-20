package com.example.ltud.feature.home;

import androidx.annotation.NonNull;

import java.util.Objects;

/**
 * Immutable display model for a single subject card shown on the Home dashboard.
 */
final class HomeSubjectCard {

    static final long NO_SUBJECT_ID = -1L;
    private static final int MIN_COVERAGE_PERCENT = 0;
    private static final int MAX_COVERAGE_PERCENT = 100;

    private final long subjectId;
    @NonNull
    private final String title;
    @NonNull
    private final String subtitle;
    private final int coveragePercent;

    private HomeSubjectCard(
            long subjectId,
            @NonNull String title,
            @NonNull String subtitle,
            int coveragePercent
    ) {
        this.subjectId = subjectId > 0L ? subjectId : NO_SUBJECT_ID;
        this.title = Objects.requireNonNull(title, "title");
        this.subtitle = Objects.requireNonNull(subtitle, "subtitle");
        this.coveragePercent = clampCoverage(coveragePercent);
    }

    @NonNull
    static HomeSubjectCard forRemote(
            long subjectId,
            @NonNull String title,
            @NonNull String subtitle,
            int coveragePercent
    ) {
        return new HomeSubjectCard(subjectId, title, subtitle, coveragePercent);
    }

    long getSubjectId() {
        return subjectId;
    }

    boolean hasSubjectId() {
        return subjectId > 0L;
    }

    @NonNull
    String getTitle() {
        return title;
    }

    @NonNull
    String getSubtitle() {
        return subtitle;
    }

    int getCoveragePercent() {
        return coveragePercent;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof HomeSubjectCard)) {
            return false;
        }
        HomeSubjectCard that = (HomeSubjectCard) other;
        return subjectId == that.subjectId
                && coveragePercent == that.coveragePercent
                && title.equals(that.title)
                && subtitle.equals(that.subtitle);
    }

    @Override
    public int hashCode() {
        return Objects.hash(subjectId, title, subtitle, coveragePercent);
    }

    private static int clampCoverage(int coveragePercent) {
        return Math.max(MIN_COVERAGE_PERCENT, Math.min(MAX_COVERAGE_PERCENT, coveragePercent));
    }
}
