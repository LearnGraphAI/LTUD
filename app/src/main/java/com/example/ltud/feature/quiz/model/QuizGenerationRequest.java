package com.example.ltud.feature.quiz.model;

import androidx.annotation.NonNull;

import java.util.Objects;

/**
 * Immutable configuration payload submitted from 06.T1 to generate a quiz.
 */
public final class QuizGenerationRequest {

    private final long subjectId;
    @NonNull
    private final String subjectCode;
    @NonNull
    private final String subjectName;
    @NonNull
    private final QuizSourceType sourceType;
    @NonNull
    private final String sourceDetail;
    private final int questionCount;
    @NonNull
    private final QuizDifficulty difficulty;
    private final boolean includeMcq;
    private final boolean includeEssay;

    public QuizGenerationRequest(
            long subjectId,
            @NonNull String subjectCode,
            @NonNull String subjectName,
            @NonNull QuizSourceType sourceType,
            @NonNull String sourceDetail,
            int questionCount,
            @NonNull QuizDifficulty difficulty,
            boolean includeMcq,
            boolean includeEssay
    ) {
        this.subjectId = subjectId;
        this.subjectCode = Objects.requireNonNull(subjectCode, "subjectCode");
        this.subjectName = Objects.requireNonNull(subjectName, "subjectName");
        this.sourceType = Objects.requireNonNull(sourceType, "sourceType");
        this.sourceDetail = Objects.requireNonNull(sourceDetail, "sourceDetail");
        this.questionCount = questionCount;
        this.difficulty = Objects.requireNonNull(difficulty, "difficulty");
        this.includeMcq = includeMcq;
        this.includeEssay = includeEssay;
    }

    public long getSubjectId() {
        return subjectId;
    }

    @NonNull
    public String getSubjectCode() {
        return subjectCode;
    }

    @NonNull
    public String getSubjectName() {
        return subjectName;
    }

    @NonNull
    public QuizSourceType getSourceType() {
        return sourceType;
    }

    @NonNull
    public String getSourceDetail() {
        return sourceDetail;
    }

    public int getQuestionCount() {
        return questionCount;
    }

    @NonNull
    public QuizDifficulty getDifficulty() {
        return difficulty;
    }

    public boolean isIncludeMcq() {
        return includeMcq;
    }

    public boolean isIncludeEssay() {
        return includeEssay;
    }
}
