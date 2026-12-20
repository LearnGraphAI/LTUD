package com.example.ltud.feature.quiz.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.time.Instant;
import java.util.Objects;

/**
 * Immutable answer and grading feedback for one question within a specific attempt.
 */
public final class QuizQuestionAnswer {

    @NonNull
    private final String questionId;
    private final int selectedOptionIndex;
    @Nullable
    private final String essayAnswer;
    private final int scoreOutOf100;
    private final boolean graded;
    @Nullable
    private final String correctParts;
    @Nullable
    private final String missingParts;
    @Nullable
    private final Instant gradedAt;

    public QuizQuestionAnswer(
            @NonNull String questionId,
            int selectedOptionIndex,
            @Nullable String essayAnswer,
            int scoreOutOf100,
            boolean graded,
            @Nullable String correctParts,
            @Nullable String missingParts,
            @Nullable Instant gradedAt
    ) {
        this.questionId = Objects.requireNonNull(questionId, "questionId");
        this.selectedOptionIndex = selectedOptionIndex;
        this.essayAnswer = essayAnswer;
        this.scoreOutOf100 = Math.max(0, Math.min(100, scoreOutOf100));
        this.graded = graded;
        this.correctParts = correctParts;
        this.missingParts = missingParts;
        this.gradedAt = gradedAt;
    }

    @NonNull
    public String getQuestionId() {
        return questionId;
    }

    public int getSelectedOptionIndex() {
        return selectedOptionIndex;
    }

    @Nullable
    public String getEssayAnswer() {
        return essayAnswer;
    }

    public int getScoreOutOf100() {
        return scoreOutOf100;
    }

    public boolean isGraded() {
        return graded;
    }

    @Nullable
    public String getCorrectParts() {
        return correctParts;
    }

    @Nullable
    public String getMissingParts() {
        return missingParts;
    }

    @Nullable
    public Instant getGradedAt() {
        return gradedAt;
    }
}
