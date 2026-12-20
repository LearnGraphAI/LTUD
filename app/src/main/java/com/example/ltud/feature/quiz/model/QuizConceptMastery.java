package com.example.ltud.feature.quiz.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.Objects;

/**
 * Concept mastery snapshot recorded for a completed quiz attempt.
 */
public final class QuizConceptMastery {

    public enum StatusTag {
        NEEDS_REVIEW,
        STRONG,
        INSUFFICIENT_DATA
    }

    @NonNull
    private final String conceptTitle;
    @Nullable
    private final Integer beforePercent;
    @Nullable
    private final Integer afterPercent;
    @NonNull
    private final StatusTag statusTag;

    public QuizConceptMastery(
            @NonNull String conceptTitle,
            @Nullable Integer beforePercent,
            @Nullable Integer afterPercent,
            @NonNull StatusTag statusTag
    ) {
        this.conceptTitle = Objects.requireNonNull(conceptTitle, "conceptTitle");
        this.beforePercent = beforePercent;
        this.afterPercent = afterPercent;
        this.statusTag = Objects.requireNonNull(statusTag, "statusTag");
    }

    @NonNull
    public String getConceptTitle() {
        return conceptTitle;
    }

    @Nullable
    public Integer getBeforePercent() {
        return beforePercent;
    }

    @Nullable
    public Integer getAfterPercent() {
        return afterPercent;
    }

    @NonNull
    public StatusTag getStatusTag() {
        return statusTag;
    }
}
