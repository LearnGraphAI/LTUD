package com.example.ltud.feature.profile;

import androidx.annotation.NonNull;

import java.util.Objects;

/**
 * Immutable snapshot of study summary metrics displayed on the Profile screen.
 */
final class ProfileStats {
    private static final int MIN_PERCENT = 0;
    private static final int MAX_PERCENT = 100;
    private static final ProfileStats PENDING =
            new ProfileStats(0, 0, 0, false);

    private final int streakDays;
    private final int masteryPercent;
    private final int conceptsCount;
    private final boolean loaded;

    private ProfileStats(int streakDays, int masteryPercent, int conceptsCount, boolean loaded) {
        this.streakDays = Math.max(0, streakDays);
        this.masteryPercent = clampPercent(masteryPercent);
        this.conceptsCount = Math.max(0, conceptsCount);
        this.loaded = loaded;
    }

    @NonNull
    static ProfileStats pending() {
        return PENDING;
    }

    @NonNull
    static ProfileStats fromAnalytics(
            int streakDays,
            double averageRetentionPercent,
            int reviewedConceptsCount
    ) {
        int roundedMastery = (int) Math.round(averageRetentionPercent);
        return new ProfileStats(streakDays, roundedMastery, reviewedConceptsCount, true);
    }

    int getStreakDays() {
        return streakDays;
    }

    int getMasteryPercent() {
        return masteryPercent;
    }

    int getConceptsCount() {
        return conceptsCount;
    }

    boolean isLoaded() {
        return loaded;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof ProfileStats)) {
            return false;
        }
        ProfileStats that = (ProfileStats) other;
        return streakDays == that.streakDays
                && masteryPercent == that.masteryPercent
                && conceptsCount == that.conceptsCount
                && loaded == that.loaded;
    }

    @Override
    public int hashCode() {
        return Objects.hash(streakDays, masteryPercent, conceptsCount, loaded);
    }

    private static int clampPercent(int percent) {
        return Math.max(MIN_PERCENT, Math.min(MAX_PERCENT, percent));
    }
}
