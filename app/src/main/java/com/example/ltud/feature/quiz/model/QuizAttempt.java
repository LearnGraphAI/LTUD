package com.example.ltud.feature.quiz.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Immutable attempt belonging to a QuizItem.
 * Answers and feedback are scoped strictly to this attempt.
 */
public final class QuizAttempt {

    @NonNull
    private final String id;
    private final int attemptNumber;
    @NonNull
    private final String quizId;
    private final boolean inProgress;
    @NonNull
    private final Instant startedAt;
    @Nullable
    private final Instant completedAt;
    @NonNull
    private final Map<String, QuizQuestionAnswer> answersByQuestionId;
    @NonNull
    private final List<QuizConceptMastery> conceptMasteries;

    public QuizAttempt(
            @NonNull String id,
            int attemptNumber,
            @NonNull String quizId,
            boolean inProgress,
            @NonNull Instant startedAt,
            @Nullable Instant completedAt,
            @NonNull Map<String, QuizQuestionAnswer> answersByQuestionId,
            @NonNull List<QuizConceptMastery> conceptMasteries
    ) {
        this.id = Objects.requireNonNull(id, "id");
        this.attemptNumber = attemptNumber;
        this.quizId = Objects.requireNonNull(quizId, "quizId");
        this.inProgress = inProgress;
        this.startedAt = Objects.requireNonNull(startedAt, "startedAt");
        this.completedAt = completedAt;
        this.answersByQuestionId = Collections.unmodifiableMap(
                new LinkedHashMap<>(Objects.requireNonNull(answersByQuestionId, "answersByQuestionId")));
        this.conceptMasteries = Collections.unmodifiableList(
                new ArrayList<>(Objects.requireNonNull(conceptMasteries, "conceptMasteries")));
    }

    @NonNull
    public String getId() {
        return id;
    }

    public int getAttemptNumber() {
        return attemptNumber;
    }

    @NonNull
    public String getQuizId() {
        return quizId;
    }

    public boolean isInProgress() {
        return inProgress;
    }

    @NonNull
    public Instant getStartedAt() {
        return startedAt;
    }

    @Nullable
    public Instant getCompletedAt() {
        return completedAt;
    }

    @NonNull
    public Map<String, QuizQuestionAnswer> getAnswersByQuestionId() {
        return answersByQuestionId;
    }

    @NonNull
    public List<QuizConceptMastery> getConceptMasteries() {
        return conceptMasteries;
    }

    public int getAnsweredCount() {
        int count = 0;
        for (QuizQuestionAnswer answer : answersByQuestionId.values()) {
            if (answer.isGraded()) {
                count++;
            }
        }
        return count;
    }

    @Nullable
    public QuizQuestionAnswer getAnswer(@NonNull String questionId) {
        return answersByQuestionId.get(questionId);
    }

    public int getFirstUnansweredIndex(@NonNull List<QuizQuestion> questions) {
        for (int i = 0; i < questions.size(); i++) {
            QuizQuestionAnswer answer = answersByQuestionId.get(questions.get(i).getId());
            if (answer == null || !answer.isGraded()) {
                return i;
            }
        }
        return Math.max(0, questions.size() - 1);
    }

    public boolean areAllQuestionsGraded(@NonNull List<QuizQuestion> questions) {
        if (questions.isEmpty()) {
            return false;
        }
        for (QuizQuestion q : questions) {
            QuizQuestionAnswer answer = answersByQuestionId.get(q.getId());
            if (answer == null || !answer.isGraded()) {
                return false;
            }
        }
        return true;
    }
}
