package com.example.ltud.data.remote.dto;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Transport DTOs for LTUD-BE Practice Quizzes (/api/v1/quizzes and /api/v1/subjects/{id}/quizzes).
 */
public final class QuizDtos {

    private QuizDtos() {
    }

    public static final class PaginationDto {
        public final int page;
        public final int limit;
        public final int totalItems;
        public final int totalPages;
        public final boolean hasNext;
        public final boolean hasPrevious;

        public PaginationDto(int page, int limit, int totalItems, int totalPages,
                             boolean hasNext, boolean hasPrevious) {
            this.page = page;
            this.limit = limit;
            this.totalItems = totalItems;
            this.totalPages = totalPages;
            this.hasNext = hasNext;
            this.hasPrevious = hasPrevious;
        }

        @NonNull
        public static PaginationDto fromMeta(@Nullable JSONObject meta) throws JSONException {
            if (meta == null || !meta.has("pagination") || meta.isNull("pagination")) {
                return new PaginationDto(1, 20, 0, 0, false, false);
            }
            JSONObject p = meta.getJSONObject("pagination");
            return new PaginationDto(
                    p.optInt("page", 1),
                    p.optInt("limit", 20),
                    p.optInt("total_items", 0),
                    p.optInt("total_pages", 0),
                    p.optBoolean("has_next", false),
                    p.optBoolean("has_previous", false)
            );
        }
    }

    public static final class SessionSummaryDto {
        public final long sessionId;
        public final int number;
        @NonNull public final String status;
        @NonNull public final Instant startedAt;
        @Nullable public final Instant completedAt;
        @Nullable public final Double score;

        public SessionSummaryDto(long sessionId, int number, @NonNull String status,
                                 @NonNull Instant startedAt, @Nullable Instant completedAt,
                                 @Nullable Double score) {
            this.sessionId = sessionId;
            this.number = number;
            this.status = Objects.requireNonNull(status, "status");
            this.startedAt = Objects.requireNonNull(startedAt, "startedAt");
            this.completedAt = completedAt;
            this.score = score;
        }

        public boolean isCompleted() {
            return "COMPLETED".equals(status);
        }

        @NonNull
        public static SessionSummaryDto fromJson(@NonNull JSONObject json) throws JSONException {
            return new SessionSummaryDto(
                    json.getLong("session_id"),
                    json.getInt("number"),
                    json.getString("status"),
                    JsonHelper.requiredTimestamp(json, "started_at"),
                    JsonHelper.nullableTimestamp(json, "completed_at"),
                    JsonHelper.optNullableDouble(json, "score")
            );
        }
    }

    public static final class LibraryEntryDto {
        @NonNull public final String quizId;
        @NonNull public final String title;
        @NonNull public final String sourceType;
        public final int difficulty;
        public final int questionCount;
        @NonNull public final Instant createdAt;
        @NonNull public final String status;
        public final long subjectId;
        @NonNull public final String subjectName;
        @Nullable public final String subjectCode;
        public final int mcqCount;
        public final int openCount;
        public final int completedSessionCount;
        public final int answeredCount;
        public final int sessionCount;
        @Nullable public final SessionSummaryDto latestSession;
        @Nullable public final Double bestScore;
        @Nullable public final Double changeFromFirst;

        public LibraryEntryDto(
                @NonNull String quizId, @NonNull String title, @NonNull String sourceType,
                int difficulty, int questionCount, @NonNull Instant createdAt,
                @NonNull String status, long subjectId, @NonNull String subjectName,
                @Nullable String subjectCode, int mcqCount, int openCount,
                int completedSessionCount, int answeredCount, int sessionCount,
                @Nullable SessionSummaryDto latestSession, @Nullable Double bestScore,
                @Nullable Double changeFromFirst) {
            this.quizId = quizId;
            this.title = title;
            this.sourceType = sourceType;
            this.difficulty = difficulty;
            this.questionCount = questionCount;
            this.createdAt = createdAt;
            this.status = status;
            this.subjectId = subjectId;
            this.subjectName = subjectName;
            this.subjectCode = subjectCode;
            this.mcqCount = mcqCount;
            this.openCount = openCount;
            this.completedSessionCount = completedSessionCount;
            this.answeredCount = answeredCount;
            this.sessionCount = sessionCount;
            this.latestSession = latestSession;
            this.bestScore = bestScore;
            this.changeFromFirst = changeFromFirst;
        }

        @NonNull
        public String displaySubjectLabel() {
            if (subjectCode != null && !subjectCode.trim().isEmpty()) {
                return subjectCode.trim();
            }
            return subjectName;
        }

        @NonNull
        public static LibraryEntryDto fromJson(@NonNull JSONObject json) throws JSONException {
            SessionSummaryDto latest = json.has("latest_session") && !json.isNull("latest_session")
                    ? SessionSummaryDto.fromJson(json.getJSONObject("latest_session"))
                    : null;
            int answered = json.has("answered_count") && !json.isNull("answered_count")
                    ? json.optInt("answered_count", 0)
                    : 0;
            return new LibraryEntryDto(
                    json.getString("quiz_id"),
                    json.getString("title"),
                    json.getString("source_type"),
                    json.getInt("difficulty"),
                    json.getInt("question_count"),
                    JsonHelper.requiredTimestamp(json, "created_at"),
                    json.getString("status"),
                    json.getLong("subject_id"),
                    json.getString("subject_name"),
                    JsonHelper.optNullableString(json, "subject_code"),
                    json.optInt("mcq_count", 0),
                    json.optInt("open_count", 0),
                    json.optInt("completed_session_count", 0),
                    answered,
                    json.optInt("session_count", 0),
                    latest,
                    JsonHelper.optNullableDouble(json, "best_score"),
                    JsonHelper.optNullableDouble(json, "change_from_first")
            );
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof LibraryEntryDto)) return false;
            LibraryEntryDto that = (LibraryEntryDto) o;
            return quizId.equals(that.quizId)
                    && title.equals(that.title)
                    && status.equals(that.status)
                    && answeredCount == that.answeredCount
                    && completedSessionCount == that.completedSessionCount
                    && sessionCount == that.sessionCount;
        }

        @Override
        public int hashCode() {
            return Objects.hash(quizId, title, status, answeredCount, completedSessionCount, sessionCount);
        }
    }

    public static final class LibraryPageDto {
        @NonNull public final List<LibraryEntryDto> items;
        @NonNull public final PaginationDto pagination;

        public LibraryPageDto(@NonNull List<LibraryEntryDto> items, @NonNull PaginationDto pagination) {
            this.items = Collections.unmodifiableList(new ArrayList<>(items));
            this.pagination = pagination;
        }

        @NonNull
        public static LibraryPageDto fromResponse(@NonNull JSONArray array, @Nullable JSONObject meta)
                throws JSONException {
            List<LibraryEntryDto> list = new ArrayList<>(array.length());
            for (int i = 0; i < array.length(); i++) {
                list.add(LibraryEntryDto.fromJson(array.getJSONObject(i)));
            }
            return new LibraryPageDto(list, PaginationDto.fromMeta(meta));
        }
    }

    public static final class SessionHistoryPageDto {
        @NonNull public final List<SessionSummaryDto> sessions;
        @NonNull public final PaginationDto pagination;

        public SessionHistoryPageDto(@NonNull List<SessionSummaryDto> sessions,
                                     @NonNull PaginationDto pagination) {
            this.sessions = Collections.unmodifiableList(new ArrayList<>(sessions));
            this.pagination = pagination;
        }

        @NonNull
        public static SessionHistoryPageDto fromResponse(@NonNull JSONArray array, @Nullable JSONObject meta)
                throws JSONException {
            List<SessionSummaryDto> list = new ArrayList<>(array.length());
            for (int i = 0; i < array.length(); i++) {
                list.add(SessionSummaryDto.fromJson(array.getJSONObject(i)));
            }
            return new SessionHistoryPageDto(list, PaginationDto.fromMeta(meta));
        }
    }

    public static final class SourceDocumentDto {
        public final long scanId;
        @NonNull public final String title;

        public SourceDocumentDto(long scanId, @NonNull String title) {
            this.scanId = scanId;
            this.title = title;
        }

        @NonNull
        public static SourceDocumentDto fromJson(@NonNull JSONObject json) throws JSONException {
            return new SourceDocumentDto(json.getLong("scan_id"), json.getString("title"));
        }
    }

    public static final class PracticeAttemptDto {
        public final long attemptId;
        public final long questionId;
        @NonNull public final String userAnswer;
        public final boolean isCorrect;
        public final int score;
        @NonNull public final String aiFeedback;
        @NonNull public final List<String> strengths;
        @NonNull public final List<String> missingPoints;
        @NonNull public final Instant timestamp;

        public PracticeAttemptDto(long attemptId, long questionId, @NonNull String userAnswer,
                                  boolean isCorrect, int score, @NonNull String aiFeedback,
                                  @NonNull List<String> strengths, @NonNull List<String> missingPoints,
                                  @NonNull Instant timestamp) {
            this.attemptId = attemptId;
            this.questionId = questionId;
            this.userAnswer = userAnswer;
            this.isCorrect = isCorrect;
            this.score = score;
            this.aiFeedback = aiFeedback;
            this.strengths = Collections.unmodifiableList(new ArrayList<>(strengths));
            this.missingPoints = Collections.unmodifiableList(new ArrayList<>(missingPoints));
            this.timestamp = timestamp;
        }

        @NonNull
        public static PracticeAttemptDto fromJson(@NonNull JSONObject json) throws JSONException {
            return new PracticeAttemptDto(
                    json.getLong("attempt_id"),
                    json.getLong("question_id"),
                    json.getString("user_answer"),
                    json.getBoolean("is_correct"),
                    json.getInt("score"),
                    json.optString("ai_feedback", ""),
                    readStringList(json.optJSONArray("strengths")),
                    readStringList(json.optJSONArray("missing_points")),
                    JsonHelper.requiredTimestamp(json, "timestamp")
            );
        }
    }

    public static final class PracticeQuestionDto {
        public final long questionId;
        public final long nodeId;
        @Nullable public final Long parentQuestionId;
        @NonNull public final String questionType;
        @NonNull public final String questionText;
        @NonNull public final List<String> options;
        public final int difficulty;
        public final boolean isArchived;
        @NonNull public final String nodeTitle;
        @NonNull public final List<SourceDocumentDto> sourceDocuments;
        @Nullable public final PracticeAttemptDto attempt;
        @Nullable public final String correctAnswer;
        @Nullable public final String explanation;

        public PracticeQuestionDto(
                long questionId, long nodeId, @Nullable Long parentQuestionId,
                @NonNull String questionType, @NonNull String questionText,
                @NonNull List<String> options, int difficulty, boolean isArchived,
                @NonNull String nodeTitle, @NonNull List<SourceDocumentDto> sourceDocuments,
                @Nullable PracticeAttemptDto attempt, @Nullable String correctAnswer,
                @Nullable String explanation) {
            this.questionId = questionId;
            this.nodeId = nodeId;
            this.parentQuestionId = parentQuestionId;
            this.questionType = questionType;
            this.questionText = questionText;
            this.options = Collections.unmodifiableList(new ArrayList<>(options));
            this.difficulty = difficulty;
            this.isArchived = isArchived;
            this.nodeTitle = nodeTitle;
            this.sourceDocuments = Collections.unmodifiableList(new ArrayList<>(sourceDocuments));
            this.attempt = attempt;
            this.correctAnswer = correctAnswer;
            this.explanation = explanation;
        }

        public boolean isMcq() {
            return "MCQ".equals(questionType);
        }

        @NonNull
        public static PracticeQuestionDto fromJson(@NonNull JSONObject json) throws JSONException {
            List<String> opts = json.has("options_json") && !json.isNull("options_json")
                    ? readStringList(json.getJSONArray("options_json"))
                    : Collections.emptyList();
            List<SourceDocumentDto> docs = new ArrayList<>();
            JSONArray docArr = json.optJSONArray("source_documents");
            if (docArr != null) {
                for (int i = 0; i < docArr.length(); i++) {
                    docs.add(SourceDocumentDto.fromJson(docArr.getJSONObject(i)));
                }
            }
            PracticeAttemptDto attempt = json.has("attempt") && !json.isNull("attempt")
                    ? PracticeAttemptDto.fromJson(json.getJSONObject("attempt"))
                    : null;
            return new PracticeQuestionDto(
                    json.getLong("question_id"),
                    json.getLong("node_id"),
                    JsonHelper.optNullableLong(json, "parent_question_id"),
                    json.getString("question_type"),
                    json.getString("question_text"),
                    opts,
                    json.optInt("difficulty", 2),
                    json.optBoolean("is_archived", false),
                    json.optString("node_title", ""),
                    docs,
                    attempt,
                    JsonHelper.optNullableString(json, "correct_answer"),
                    JsonHelper.optNullableString(json, "explanation")
            );
        }
    }

    public static final class MasterySnapshotDto {
        public final long nodeId;
        @NonNull public final String title;
        public final int before;
        public final int after;
        @NonNull public final String statusBefore;
        @NonNull public final String statusAfter;
        @Nullable public final Integer evidenceCount;
        @Nullable public final Boolean hasSufficientEvidence;

        public MasterySnapshotDto(long nodeId, @NonNull String title, int before, int after,
                                  @NonNull String statusBefore, @NonNull String statusAfter,
                                  @Nullable Integer evidenceCount,
                                  @Nullable Boolean hasSufficientEvidence) {
            this.nodeId = nodeId;
            this.title = title;
            this.before = before;
            this.after = after;
            this.statusBefore = statusBefore;
            this.statusAfter = statusAfter;
            this.evidenceCount = evidenceCount;
            this.hasSufficientEvidence = hasSufficientEvidence;
        }

        @NonNull
        public static MasterySnapshotDto fromJson(@NonNull JSONObject json) throws JSONException {
            Integer evCount = json.has("evidence_count") && !json.isNull("evidence_count")
                    ? json.getInt("evidence_count") : null;
            Boolean sufficient = json.has("has_sufficient_evidence") && !json.isNull("has_sufficient_evidence")
                    ? json.getBoolean("has_sufficient_evidence") : null;
            return new MasterySnapshotDto(
                    json.getLong("node_id"),
                    json.getString("title"),
                    json.getInt("before"),
                    json.getInt("after"),
                    json.getString("status_before"),
                    json.getString("status_after"),
                    evCount,
                    sufficient
            );
        }
    }

    public static final class TotalsDto {
        public final int correct;
        public final int partial;
        public final int incorrect;
        public final int unanswered;

        public TotalsDto(int correct, int partial, int incorrect, int unanswered) {
            this.correct = correct;
            this.partial = partial;
            this.incorrect = incorrect;
            this.unanswered = unanswered;
        }

        @NonNull
        public static TotalsDto fromJson(@NonNull JSONObject json) {
            return new TotalsDto(
                    json.optInt("correct", 0),
                    json.optInt("partial", 0),
                    json.optInt("incorrect", 0),
                    json.optInt("unanswered", 0)
            );
        }
    }

    public static final class QuizDetailDto {
        @NonNull public final String quizId;
        @NonNull public final String title;
        @NonNull public final String sourceType;
        public final int difficulty;
        public final int questionCount;
        @NonNull public final Instant createdAt;
        public final long subjectId;
        @NonNull public final String subjectName;
        @Nullable public final String subjectCode;
        public final int mcqCount;
        public final int openCount;
        @Nullable public final SessionSummaryDto session;
        @NonNull public final List<PracticeQuestionDto> questions;
        @NonNull public final TotalsDto totals;
        @NonNull public final List<MasterySnapshotDto> mastery;

        public QuizDetailDto(
                @NonNull String quizId, @NonNull String title, @NonNull String sourceType,
                int difficulty, int questionCount, @NonNull Instant createdAt,
                long subjectId, @NonNull String subjectName, @Nullable String subjectCode,
                int mcqCount, int openCount, @Nullable SessionSummaryDto session,
                @NonNull List<PracticeQuestionDto> questions, @NonNull TotalsDto totals,
                @NonNull List<MasterySnapshotDto> mastery) {
            this.quizId = quizId;
            this.title = title;
            this.sourceType = sourceType;
            this.difficulty = difficulty;
            this.questionCount = questionCount;
            this.createdAt = createdAt;
            this.subjectId = subjectId;
            this.subjectName = subjectName;
            this.subjectCode = subjectCode;
            this.mcqCount = mcqCount;
            this.openCount = openCount;
            this.session = session;
            this.questions = Collections.unmodifiableList(new ArrayList<>(questions));
            this.totals = totals;
            this.mastery = Collections.unmodifiableList(new ArrayList<>(mastery));
        }

        @NonNull
        public String displaySubjectLabel() {
            if (subjectCode != null && !subjectCode.trim().isEmpty()) {
                return subjectCode.trim();
            }
            return subjectName;
        }

        public int getAnsweredCount() {
            int count = 0;
            for (PracticeQuestionDto q : questions) {
                if (q.attempt != null) count++;
            }
            return count;
        }

        public int getFirstUnansweredIndex() {
            for (int i = 0; i < questions.size(); i++) {
                if (questions.get(i).attempt == null) return i;
            }
            return Math.max(0, questions.size() - 1);
        }

        public boolean areAllQuestionsAnswered() {
            if (questions.isEmpty()) return false;
            for (PracticeQuestionDto q : questions) {
                if (q.attempt == null) return false;
            }
            return true;
        }

        @NonNull
        public static QuizDetailDto fromJson(@NonNull JSONObject json) throws JSONException {
            SessionSummaryDto session = json.has("session") && !json.isNull("session")
                    ? SessionSummaryDto.fromJson(json.getJSONObject("session"))
                    : null;
            List<PracticeQuestionDto> questions = new ArrayList<>();
            JSONArray qArr = json.getJSONArray("questions");
            for (int i = 0; i < qArr.length(); i++) {
                questions.add(PracticeQuestionDto.fromJson(qArr.getJSONObject(i)));
            }
            List<MasterySnapshotDto> mastery = new ArrayList<>();
            JSONArray mArr = json.optJSONArray("mastery");
            if (mArr != null) {
                for (int i = 0; i < mArr.length(); i++) {
                    mastery.add(MasterySnapshotDto.fromJson(mArr.getJSONObject(i)));
                }
            }
            TotalsDto totals = json.has("totals") && !json.isNull("totals")
                    ? TotalsDto.fromJson(json.getJSONObject("totals"))
                    : new TotalsDto(0, 0, 0, questions.size());

            return new QuizDetailDto(
                    json.getString("quiz_id"),
                    json.getString("title"),
                    json.getString("source_type"),
                    json.getInt("difficulty"),
                    json.getInt("question_count"),
                    JsonHelper.requiredTimestamp(json, "created_at"),
                    json.getLong("subject_id"),
                    json.getString("subject_name"),
                    JsonHelper.optNullableString(json, "subject_code"),
                    json.optInt("mcq_count", 0),
                    json.optInt("open_count", 0),
                    session,
                    questions,
                    totals,
                    mastery
            );
        }
    }

    public static final class QuizInfoDto {
        @NonNull public final String quizId;
        @NonNull public final String title;
        @NonNull public final String sourceType;
        public final int difficulty;
        public final int questionCount;
        @NonNull public final Instant createdAt;

        public QuizInfoDto(@NonNull String quizId, @NonNull String title, @NonNull String sourceType,
                           int difficulty, int questionCount, @NonNull Instant createdAt) {
            this.quizId = quizId;
            this.title = title;
            this.sourceType = sourceType;
            this.difficulty = difficulty;
            this.questionCount = questionCount;
            this.createdAt = createdAt;
        }

        @NonNull
        public static QuizInfoDto fromJson(@NonNull JSONObject json) throws JSONException {
            return new QuizInfoDto(
                    json.getString("quiz_id"),
                    json.getString("title"),
                    json.getString("source_type"),
                    json.getInt("difficulty"),
                    json.getInt("question_count"),
                    JsonHelper.requiredTimestamp(json, "created_at")
            );
        }
    }

    public static final class SubmitAnswerResultDto {
        public final long sessionId;
        @NonNull public final PracticeAttemptDto attempt;
        @NonNull public final String correctAnswer;
        @NonNull public final String explanation;
        public final long nodeId;
        @NonNull public final String masteryStatus;
        public final int masteryScore;
        public final int coveragePercent;

        public SubmitAnswerResultDto(long sessionId, @NonNull PracticeAttemptDto attempt,
                                     @NonNull String correctAnswer, @NonNull String explanation,
                                     long nodeId, @NonNull String masteryStatus,
                                     int masteryScore, int coveragePercent) {
            this.sessionId = sessionId;
            this.attempt = attempt;
            this.correctAnswer = correctAnswer;
            this.explanation = explanation;
            this.nodeId = nodeId;
            this.masteryStatus = masteryStatus;
            this.masteryScore = masteryScore;
            this.coveragePercent = coveragePercent;
        }

        @NonNull
        public static SubmitAnswerResultDto fromJson(@NonNull JSONObject json) throws JSONException {
            return new SubmitAnswerResultDto(
                    json.getLong("session_id"),
                    PracticeAttemptDto.fromJson(json.getJSONObject("attempt")),
                    json.optString("correct_answer", ""),
                    json.optString("explanation", ""),
                    json.getLong("node_id"),
                    json.optString("mastery_status", "UNEXPLORED"),
                    json.optInt("mastery_score", 0),
                    json.optInt("coverage_percent", 0)
            );
        }
    }

    @NonNull
    private static List<String> readStringList(@Nullable JSONArray arr) throws JSONException {
        if (arr == null) return Collections.emptyList();
        List<String> out = new ArrayList<>(arr.length());
        for (int i = 0; i < arr.length(); i++) {
            out.add(arr.getString(i));
        }
        return out;
    }
}
