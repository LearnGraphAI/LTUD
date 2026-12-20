package com.example.ltud.feature.quiz.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Immutable question belonging to a Quiz AI set.
 * Content, order, and options remain fixed across retries of the same quiz.
 */
public final class QuizQuestion {

    @NonNull
    private final String id;
    private final int orderIndex;
    @NonNull
    private final QuizQuestionType type;
    @NonNull
    private final String conceptTitle;
    @Nullable
    private final String documentTitle;
    @NonNull
    private final String stem;
    @NonNull
    private final List<String> options;
    private final int correctOptionIndex;
    @NonNull
    private final String explanation;
    @NonNull
    private final String referenceAnswer;

    public QuizQuestion(
            @NonNull String id,
            int orderIndex,
            @NonNull QuizQuestionType type,
            @NonNull String conceptTitle,
            @Nullable String documentTitle,
            @NonNull String stem,
            @NonNull List<String> options,
            int correctOptionIndex,
            @NonNull String explanation,
            @NonNull String referenceAnswer
    ) {
        this.id = Objects.requireNonNull(id, "id");
        this.orderIndex = orderIndex;
        this.type = Objects.requireNonNull(type, "type");
        this.conceptTitle = Objects.requireNonNull(conceptTitle, "conceptTitle");
        this.documentTitle = documentTitle;
        this.stem = Objects.requireNonNull(stem, "stem");
        this.options = Collections.unmodifiableList(new ArrayList<>(Objects.requireNonNull(options, "options")));
        this.correctOptionIndex = correctOptionIndex;
        this.explanation = Objects.requireNonNull(explanation, "explanation");
        this.referenceAnswer = Objects.requireNonNull(referenceAnswer, "referenceAnswer");
    }

    @NonNull
    public String getId() {
        return id;
    }

    public int getOrderIndex() {
        return orderIndex;
    }

    @NonNull
    public QuizQuestionType getType() {
        return type;
    }

    @NonNull
    public String getConceptTitle() {
        return conceptTitle;
    }

    @Nullable
    public String getDocumentTitle() {
        return documentTitle;
    }

    @NonNull
    public String getStem() {
        return stem;
    }

    @NonNull
    public List<String> getOptions() {
        return options;
    }

    public int getCorrectOptionIndex() {
        return correctOptionIndex;
    }

    @NonNull
    public String getExplanation() {
        return explanation;
    }

    @NonNull
    public String getReferenceAnswer() {
        return referenceAnswer;
    }
}
