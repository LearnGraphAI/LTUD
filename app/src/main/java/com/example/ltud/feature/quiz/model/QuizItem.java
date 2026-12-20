package com.example.ltud.feature.quiz.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/**
 * Immutable quiz entity in the Quiz AI library.
 * One QuizItem holds its fixed question set and all attempts (at most one active inProgress attempt).
 */
public final class QuizItem {

    @NonNull
    private final String id;
    @NonNull
    private final String title;
    private final long subjectId;
    @NonNull
    private final String subjectCode;
    @NonNull
    private final String subjectName;
    @NonNull
    private final QuizSourceType sourceType;
    @NonNull
    private final QuizDifficulty difficulty;
    @NonNull
    private final List<String> conceptTitles;
    @NonNull
    private final List<QuizQuestion> questions;
    @NonNull
    private final List<QuizAttempt> attempts;
    @NonNull
    private final Instant createdAt;

    public QuizItem(
            @NonNull String id,
            @NonNull String title,
            long subjectId,
            @NonNull String subjectCode,
            @NonNull String subjectName,
            @NonNull QuizSourceType sourceType,
            @NonNull QuizDifficulty difficulty,
            @NonNull List<String> conceptTitles,
            @NonNull List<QuizQuestion> questions,
            @NonNull List<QuizAttempt> attempts,
            @NonNull Instant createdAt
    ) {
        this.id = Objects.requireNonNull(id, "id");
        this.title = Objects.requireNonNull(title, "title");
        this.subjectId = subjectId;
        this.subjectCode = Objects.requireNonNull(subjectCode, "subjectCode");
        this.subjectName = Objects.requireNonNull(subjectName, "subjectName");
        this.sourceType = Objects.requireNonNull(sourceType, "sourceType");
        this.difficulty = Objects.requireNonNull(difficulty, "difficulty");
        this.conceptTitles = Collections.unmodifiableList(
                new ArrayList<>(Objects.requireNonNull(conceptTitles, "conceptTitles")));
        this.questions = Collections.unmodifiableList(
                new ArrayList<>(Objects.requireNonNull(questions, "questions")));
        this.attempts = Collections.unmodifiableList(
                new ArrayList<>(Objects.requireNonNull(attempts, "attempts")));
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt");
    }

    @NonNull
    public String getId() {
        return id;
    }

    @NonNull
    public String getTitle() {
        return title;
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
    public QuizDifficulty getDifficulty() {
        return difficulty;
    }

    @NonNull
    public List<String> getConceptTitles() {
        return conceptTitles;
    }

    @NonNull
    public List<QuizQuestion> getQuestions() {
        return questions;
    }

    @NonNull
    public List<QuizAttempt> getAttempts() {
        return attempts;
    }

    @NonNull
    public Instant getCreatedAt() {
        return createdAt;
    }

    @Nullable
    public QuizAttempt getActiveAttempt() {
        for (QuizAttempt attempt : attempts) {
            if (attempt.isInProgress()) {
                return attempt;
            }
        }
        return null;
    }

    @NonNull
    public List<QuizAttempt> getCompletedAttemptsNewestFirst() {
        List<QuizAttempt> completed = new ArrayList<>();
        for (QuizAttempt attempt : attempts) {
            if (!attempt.isInProgress()) {
                completed.add(attempt);
            }
        }
        completed.sort(Comparator.comparingInt(QuizAttempt::getAttemptNumber).reversed());
        return Collections.unmodifiableList(completed);
    }

    @Nullable
    public QuizAttempt getLatestCompletedAttempt() {
        List<QuizAttempt> completed = getCompletedAttemptsNewestFirst();
        return completed.isEmpty() ? null : completed.get(0);
    }

    @Nullable
    public QuizAttempt findAttemptById(@NonNull String attemptId) {
        for (QuizAttempt attempt : attempts) {
            if (attempt.getId().equals(attemptId)) {
                return attempt;
            }
        }
        return null;
    }

    @NonNull
    public QuizLibraryStatus getLibraryStatus() {
        if (getActiveAttempt() != null) {
            return QuizLibraryStatus.IN_PROGRESS;
        }
        if (!getCompletedAttemptsNewestFirst().isEmpty()) {
            return QuizLibraryStatus.COMPLETED;
        }
        return QuizLibraryStatus.NOT_STARTED;
    }

    public boolean isActiveRetry() {
        return getActiveAttempt() != null && !getCompletedAttemptsNewestFirst().isEmpty();
    }

    public int getNextAttemptNumber() {
        int max = 0;
        for (QuizAttempt attempt : attempts) {
            if (attempt.getAttemptNumber() > max) {
                max = attempt.getAttemptNumber();
            }
        }
        return max + 1;
    }

    public int getMcqCount() {
        int count = 0;
        for (QuizQuestion q : questions) {
            if (q.getType() == QuizQuestionType.MULTIPLE_CHOICE) {
                count++;
            }
        }
        return count;
    }

    public int getEssayCount() {
        int count = 0;
        for (QuizQuestion q : questions) {
            if (q.getType() == QuizQuestionType.ESSAY) {
                count++;
            }
        }
        return count;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof QuizItem)) return false;
        QuizItem other = (QuizItem) o;
        return id.equals(other.id)
                && title.equals(other.title)
                && subjectCode.equals(other.subjectCode)
                && attempts.size() == other.attempts.size()
                && getLibraryStatus() == other.getLibraryStatus()
                && Objects.equals(getActiveAttempt() != null ? getActiveAttempt().getAnsweredCount() : -1,
                other.getActiveAttempt() != null ? other.getActiveAttempt().getAnsweredCount() : -1);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, title, subjectCode, attempts.size(), getLibraryStatus());
    }
}
