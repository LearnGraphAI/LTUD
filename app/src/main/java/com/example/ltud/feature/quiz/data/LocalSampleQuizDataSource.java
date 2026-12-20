package com.example.ltud.feature.quiz.data;

import androidx.annotation.NonNull;

import com.example.ltud.feature.quiz.model.QuizAttempt;
import com.example.ltud.feature.quiz.model.QuizConceptMastery;
import com.example.ltud.feature.quiz.model.QuizDifficulty;
import com.example.ltud.feature.quiz.model.QuizGenerationRequest;
import com.example.ltud.feature.quiz.model.QuizItem;
import com.example.ltud.feature.quiz.model.QuizQuestion;
import com.example.ltud.feature.quiz.model.QuizQuestionAnswer;
import com.example.ltud.feature.quiz.model.QuizQuestionType;
import com.example.ltud.feature.quiz.model.QuizSourceType;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * In-memory sample implementation of QuizDataSource until Quiz AI REST endpoints are contracted.
 */
public final class LocalSampleQuizDataSource implements QuizDataSource {

    private static volatile LocalSampleQuizDataSource instance;

    private final List<QuizItem> quizzes = new ArrayList<>();

    public LocalSampleQuizDataSource() {
        seedSampleQuizzes();
    }

    @NonNull
    public static LocalSampleQuizDataSource getInstance() {
        LocalSampleQuizDataSource current = instance;
        if (current == null) {
            synchronized (LocalSampleQuizDataSource.class) {
                current = instance;
                if (current == null) {
                    current = new LocalSampleQuizDataSource();
                    instance = current;
                }
            }
        }
        return current;
    }

    @Override
    public synchronized void loadLibrary(@NonNull Callback<List<QuizItem>> callback) {
        callback.onSuccess(Collections.unmodifiableList(new ArrayList<>(quizzes)));
    }

    @Override
    public synchronized void getQuiz(@NonNull String quizId, @NonNull Callback<QuizItem> callback) {
        QuizItem item = findQuizOrNull(quizId);
        if (item == null) {
            callback.onError("Quiz not found");
            return;
        }
        callback.onSuccess(item);
    }

    @Override
    public synchronized void createQuiz(
            @NonNull QuizGenerationRequest request,
            @NonNull Callback<QuizItem> callback
    ) {
        if (!request.isIncludeMcq() && !request.isIncludeEssay()) {
            callback.onError("Select at least one question type");
            return;
        }
        int count = request.getQuestionCount() == 5 ? 5 : 10;
        String id = "quiz-" + UUID.randomUUID().toString().substring(0, 8);
        List<QuizQuestion> questions = buildGeneratedQuestions(id, request, count);
        List<String> concepts = extractUniqueConcepts(questions);
        String title = buildGeneratedTitle(request);

        QuizItem created = new QuizItem(
                id,
                title,
                request.getSubjectId(),
                request.getSubjectCode(),
                request.getSubjectName(),
                request.getSourceType(),
                request.getDifficulty(),
                concepts,
                questions,
                Collections.emptyList(),
                Instant.now()
        );
        quizzes.add(0, created);
        callback.onSuccess(created);
    }

    @Override
    public synchronized void renameQuiz(
            @NonNull String quizId,
            @NonNull String newTitle,
            @NonNull Callback<QuizItem> callback
    ) {
        String trimmed = newTitle.trim();
        if (trimmed.isEmpty()) {
            callback.onError("Quiz title cannot be blank");
            return;
        }
        int idx = findQuizIndex(quizId);
        if (idx < 0) {
            callback.onError("Quiz not found");
            return;
        }
        QuizItem cur = quizzes.get(idx);
        QuizItem updated = new QuizItem(
                cur.getId(),
                trimmed,
                cur.getSubjectId(),
                cur.getSubjectCode(),
                cur.getSubjectName(),
                cur.getSourceType(),
                cur.getDifficulty(),
                cur.getConceptTitles(),
                cur.getQuestions(),
                cur.getAttempts(),
                cur.getCreatedAt()
        );
        quizzes.set(idx, updated);
        callback.onSuccess(updated);
    }

    @Override
    public synchronized void deleteQuiz(@NonNull String quizId, @NonNull Callback<Void> callback) {
        int idx = findQuizIndex(quizId);
        if (idx < 0) {
            callback.onError("Quiz not found");
            return;
        }
        quizzes.remove(idx);
        callback.onSuccess(null);
    }

    @Override
    public synchronized void startOrResumeAttempt(
            @NonNull String quizId,
            boolean forceNewAttempt,
            @NonNull Callback<QuizAttempt> callback
    ) {
        int idx = findQuizIndex(quizId);
        if (idx < 0) {
            callback.onError("Quiz not found");
            return;
        }
        QuizItem cur = quizzes.get(idx);
        QuizAttempt active = cur.getActiveAttempt();
        if (active != null) {
            // Invariant: at most one in-progress attempt per quiz.
            callback.onSuccess(active);
            return;
        }
        int nextNumber = cur.getNextAttemptNumber();
        QuizAttempt newAttempt = new QuizAttempt(
                cur.getId() + "-att-" + nextNumber,
                nextNumber,
                cur.getId(),
                true,
                Instant.now(),
                null,
                Collections.emptyMap(),
                Collections.emptyList()
        );
        List<QuizAttempt> nextAttempts = new ArrayList<>(cur.getAttempts());
        nextAttempts.add(newAttempt);
        quizzes.set(idx, withAttempts(cur, nextAttempts));
        callback.onSuccess(newAttempt);
    }

    @Override
    public synchronized void submitMcqAnswer(
            @NonNull String quizId,
            @NonNull String attemptId,
            @NonNull String questionId,
            int selectedOptionIndex,
            @NonNull Callback<QuizQuestionAnswer> callback
    ) {
        int idx = findQuizIndex(quizId);
        if (idx < 0) {
            callback.onError("Quiz not found");
            return;
        }
        QuizItem cur = quizzes.get(idx);
        QuizAttempt attempt = cur.findAttemptById(attemptId);
        if (attempt == null || !attempt.isInProgress()) {
            callback.onError("Active attempt not found");
            return;
        }
        QuizQuestion question = findQuestion(cur, questionId);
        if (question == null || question.getType() != QuizQuestionType.MULTIPLE_CHOICE) {
            callback.onError("Multiple-choice question not found");
            return;
        }
        QuizQuestionAnswer existing = attempt.getAnswer(questionId);
        if (existing != null && existing.isGraded()) {
            callback.onError("Question already graded in this attempt");
            return;
        }
        int score = selectedOptionIndex == question.getCorrectOptionIndex() ? 100 : 0;
        QuizQuestionAnswer answer = new QuizQuestionAnswer(
                questionId,
                selectedOptionIndex,
                null,
                score,
                true,
                null,
                null,
                Instant.now()
        );
        updateAttemptAnswer(idx, cur, attempt, answer);
        callback.onSuccess(answer);
    }

    @Override
    public synchronized void submitEssayAnswer(
            @NonNull String quizId,
            @NonNull String attemptId,
            @NonNull String questionId,
            @NonNull String answerText,
            @NonNull Callback<QuizQuestionAnswer> callback
    ) {
        String trimmed = answerText.trim();
        if (trimmed.isEmpty()) {
            callback.onError("Answer text is required");
            return;
        }
        int idx = findQuizIndex(quizId);
        if (idx < 0) {
            callback.onError("Quiz not found");
            return;
        }
        QuizItem cur = quizzes.get(idx);
        QuizAttempt attempt = cur.findAttemptById(attemptId);
        if (attempt == null || !attempt.isInProgress()) {
            callback.onError("Active attempt not found");
            return;
        }
        QuizQuestion question = findQuestion(cur, questionId);
        if (question == null || question.getType() != QuizQuestionType.ESSAY) {
            callback.onError("Essay question not found");
            return;
        }
        QuizQuestionAnswer existing = attempt.getAnswer(questionId);
        if (existing != null && existing.isGraded()) {
            callback.onError("Question already graded in this attempt");
            return;
        }

        int score;
        String correctParts;
        String missingParts;
        if (trimmed.length() >= 80) {
            score = 80;
            correctParts = "Nêu được luận điểm cốt lõi và cơ chế chính của khái niệm " + question.getConceptTitle() + ".";
            missingParts = "Có thể bổ sung thêm ví dụ minh họa hoặc trường hợp biên để đạt điểm tối đa.";
        } else if (trimmed.length() >= 30) {
            score = 60;
            correctParts = "Đề cập đúng hướng khái niệm " + question.getConceptTitle() + ".";
            missingParts = "Chưa giải thích đầy đủ điều kiện áp dụng và ví dụ cụ thể.";
        } else {
            score = 20;
            correctParts = "Nhắc tới từ khóa liên quan đến " + question.getConceptTitle() + ".";
            missingParts = "Cần trình bày rõ nguyên lý hoạt động và lý do dẫn đến kết quả.";
        }

        QuizQuestionAnswer answer = new QuizQuestionAnswer(
                questionId,
                -1,
                trimmed,
                score,
                true,
                correctParts,
                missingParts,
                Instant.now()
        );
        updateAttemptAnswer(idx, cur, attempt, answer);
        callback.onSuccess(answer);
    }

    @Override
    public synchronized void completeAttempt(
            @NonNull String quizId,
            @NonNull String attemptId,
            @NonNull Callback<QuizAttempt> callback
    ) {
        int idx = findQuizIndex(quizId);
        if (idx < 0) {
            callback.onError("Quiz not found");
            return;
        }
        QuizItem cur = quizzes.get(idx);
        QuizAttempt attempt = cur.findAttemptById(attemptId);
        if (attempt == null) {
            callback.onError("Attempt not found");
            return;
        }
        if (!attempt.isInProgress()) {
            callback.onSuccess(attempt);
            return;
        }
        if (!attempt.areAllQuestionsGraded(cur.getQuestions())) {
            callback.onError("All questions must be graded before completing");
            return;
        }

        List<QuizConceptMastery> masteries = buildConceptMasteries(cur, attempt);
        QuizAttempt completed = new QuizAttempt(
                attempt.getId(),
                attempt.getAttemptNumber(),
                attempt.getQuizId(),
                false,
                attempt.getStartedAt(),
                Instant.now(),
                attempt.getAnswersByQuestionId(),
                masteries
        );

        List<QuizAttempt> nextAttempts = new ArrayList<>();
        for (QuizAttempt a : cur.getAttempts()) {
            nextAttempts.add(a.getId().equals(attemptId) ? completed : a);
        }
        quizzes.set(idx, withAttempts(cur, nextAttempts));
        callback.onSuccess(completed);
    }

    private void updateAttemptAnswer(
            int quizIndex,
            @NonNull QuizItem cur,
            @NonNull QuizAttempt attempt,
            @NonNull QuizQuestionAnswer answer
    ) {
        Map<String, QuizQuestionAnswer> nextMap = new LinkedHashMap<>(attempt.getAnswersByQuestionId());
        nextMap.put(answer.getQuestionId(), answer);
        QuizAttempt nextAttempt = new QuizAttempt(
                attempt.getId(),
                attempt.getAttemptNumber(),
                attempt.getQuizId(),
                attempt.isInProgress(),
                attempt.getStartedAt(),
                attempt.getCompletedAt(),
                nextMap,
                attempt.getConceptMasteries()
        );
        List<QuizAttempt> nextAttempts = new ArrayList<>();
        for (QuizAttempt a : cur.getAttempts()) {
            nextAttempts.add(a.getId().equals(attempt.getId()) ? nextAttempt : a);
        }
        quizzes.set(quizIndex, withAttempts(cur, nextAttempts));
    }

    @NonNull
    private QuizItem withAttempts(@NonNull QuizItem cur, @NonNull List<QuizAttempt> attempts) {
        return new QuizItem(
                cur.getId(),
                cur.getTitle(),
                cur.getSubjectId(),
                cur.getSubjectCode(),
                cur.getSubjectName(),
                cur.getSourceType(),
                cur.getDifficulty(),
                cur.getConceptTitles(),
                cur.getQuestions(),
                attempts,
                cur.getCreatedAt()
        );
    }

    private int findQuizIndex(@NonNull String quizId) {
        for (int i = 0; i < quizzes.size(); i++) {
            if (quizzes.get(i).getId().equals(quizId)) {
                return i;
            }
        }
        return -1;
    }

    private QuizItem findQuizOrNull(@NonNull String quizId) {
        int idx = findQuizIndex(quizId);
        return idx >= 0 ? quizzes.get(idx) : null;
    }

    private QuizQuestion findQuestion(@NonNull QuizItem quiz, @NonNull String questionId) {
        for (QuizQuestion q : quiz.getQuestions()) {
            if (q.getId().equals(questionId)) {
                return q;
            }
        }
        return null;
    }

    @NonNull
    private List<QuizConceptMastery> buildConceptMasteries(
            @NonNull QuizItem quiz,
            @NonNull QuizAttempt attempt
    ) {
        Map<String, List<Integer>> scoresByConcept = new LinkedHashMap<>();
        for (QuizQuestion q : quiz.getQuestions()) {
            QuizQuestionAnswer ans = attempt.getAnswer(q.getId());
            int score = ans != null && ans.isGraded() ? ans.getScoreOutOf100() : 0;
            scoresByConcept.computeIfAbsent(q.getConceptTitle(), k -> new ArrayList<>()).add(score);
        }
        List<QuizConceptMastery> list = new ArrayList<>();
        for (Map.Entry<String, List<Integer>> entry : scoresByConcept.entrySet()) {
            List<Integer> scores = entry.getValue();
            if (scores.size() < 2) {
                list.add(new QuizConceptMastery(
                        entry.getKey(), null, null, QuizConceptMastery.StatusTag.INSUFFICIENT_DATA));
            } else {
                int sum = 0;
                for (int s : scores) sum += s;
                int avg = Math.round(sum / (float) scores.size());
                int before = Math.max(20, Math.min(75, avg - 14));
                QuizConceptMastery.StatusTag tag = avg >= 75
                        ? QuizConceptMastery.StatusTag.STRONG
                        : QuizConceptMastery.StatusTag.NEEDS_REVIEW;
                list.add(new QuizConceptMastery(entry.getKey(), before, avg, tag));
            }
        }
        return list;
    }

    @NonNull
    private List<QuizQuestion> buildGeneratedQuestions(
            @NonNull String quizId,
            @NonNull QuizGenerationRequest req,
            int count
    ) {
        List<QuizQuestion> out = new ArrayList<>();
        int essayTarget = 0;
        if (req.isIncludeMcq() && req.isIncludeEssay()) {
            essayTarget = count == 10 ? 2 : 1;
        } else if (req.isIncludeEssay()) {
            essayTarget = count;
        }
        int mcqTarget = count - essayTarget;

        String docLabel = req.getSourceType() == QuizSourceType.PDF_SLIDE ? "Slide Ch.06" : null;
        String[] concepts = req.getSourceType() == QuizSourceType.WEAK_CONCEPTS
                ? new String[]{"Balo 0/1", "Quy hoạch động (DP)", "Cây khung nhỏ nhất"}
                : new String[]{"Quy hoạch động (DP)", "Balo 0/1", "Công thức truy hồi"};

        for (int i = 0; i < mcqTarget; i++) {
            String concept = concepts[i % concepts.length];
            out.add(new QuizQuestion(
                    quizId + "-q" + (i + 1),
                    i + 1,
                    QuizQuestionType.MULTIPLE_CHOICE,
                    concept,
                    docLabel,
                    "Câu " + (i + 1) + " (" + req.getSubjectCode() + "): Tính chất cốt lõi nào đúng với " + concept + "?",
                    Arrays.asList(
                            "A. Chỉ áp dụng cho đồ thị có chu trình âm",
                            "B. Kết hợp cấu trúc con tối ưu và lưu trữ trạng thái trung gian",
                            "C. Bắt buộc duyệt ngẫu nhiên không theo thứ tự",
                            "D. Không phụ thuộc vào bài toán con"
                    ),
                    1,
                    "Cấu trúc con tối ưu và tái sử dụng kết quả bài toán con là nền tảng của " + concept + ".",
                    "B. Kết hợp cấu trúc con tối ưu và lưu trữ trạng thái trung gian"
            ));
        }

        for (int j = 0; j < essayTarget; j++) {
            int order = mcqTarget + j + 1;
            String concept = concepts[(mcqTarget + j) % concepts.length];
            out.add(new QuizQuestion(
                    quizId + "-q" + order,
                    order,
                    QuizQuestionType.ESSAY,
                    concept,
                    docLabel,
                    "Câu " + order + ": Giải thích nguyên lý hoạt động và điều kiện áp dụng của " + concept + ".",
                    Collections.emptyList(),
                    -1,
                    "Cần nêu rõ điều kiện áp dụng, cách chuyển trạng thái và một ví dụ minh họa.",
                    "Trình bày cấu trúc bài toán, công thức/nguyên lý chuyển trạng thái và ví dụ minh họa cụ thể cho " + concept + "."
            ));
        }
        return out;
    }

    @NonNull
    private String buildGeneratedTitle(@NonNull QuizGenerationRequest req) {
        switch (req.getSourceType()) {
            case WEAK_CONCEPTS:
                return "Ôn kiến thức yếu · " + req.getSubjectCode();
            case PDF_SLIDE:
                return "Quiz từ tài liệu · " + req.getSubjectCode();
            case ALL_SUBJECT:
                return "Tổng ôn " + req.getSubjectCode();
            case KNOWLEDGE_GRAPH:
            default:
                return "Quy hoạch động & Balo 0/1 (Mới)";
        }
    }

    @NonNull
    private List<String> extractUniqueConcepts(@NonNull List<QuizQuestion> questions) {
        List<String> list = new ArrayList<>();
        for (QuizQuestion q : questions) {
            if (!list.contains(q.getConceptTitle())) {
                list.add(q.getConceptTitle());
            }
        }
        return list;
    }

    private void seedSampleQuizzes() {
        // 1. Quy hoạch động & Balo 0/1 (Completed, 3 attempts: #3=8.2, #2=7.4, #1=6.8)
        List<QuizQuestion> dpQuestions = buildDpKnapsackQuestions();
        List<QuizAttempt> dpAttempts = Arrays.asList(
                buildDpAttempt("dp-att-1", 1, "2026-12-16T07:10:00.000Z", dpQuestions,
                        new int[]{100, 100, 0, 100, 0, 100, 0, 100, 80, 100}, // 680/1000 = 6.8
                        Arrays.asList(
                                new QuizConceptMastery("Quy hoạch động (DP)", 28, 42, QuizConceptMastery.StatusTag.NEEDS_REVIEW),
                                new QuizConceptMastery("Balo 0/1", 15, 30, QuizConceptMastery.StatusTag.NEEDS_REVIEW),
                                new QuizConceptMastery("Tối ưu không gian 1D", null, null, QuizConceptMastery.StatusTag.INSUFFICIENT_DATA)
                        )),
                buildDpAttempt("dp-att-2", 2, "2026-12-18T02:30:00.000Z", dpQuestions,
                        new int[]{100, 100, 0, 100, 100, 100, 0, 100, 40, 100}, // 740/1000 = 7.4
                        Arrays.asList(
                                new QuizConceptMastery("Quy hoạch động (DP)", 42, 56, QuizConceptMastery.StatusTag.NEEDS_REVIEW),
                                new QuizConceptMastery("Balo 0/1", 30, 35, QuizConceptMastery.StatusTag.NEEDS_REVIEW),
                                new QuizConceptMastery("Tối ưu không gian 1D", null, null, QuizConceptMastery.StatusTag.INSUFFICIENT_DATA)
                        )),
                buildDpAttempt("dp-att-3", 3, "2026-12-19T13:15:00.000Z", dpQuestions,
                        new int[]{100, 100, 0, 100, 100, 100, 100, 100, 20, 100}, // 820/1000 = 8.2
                        Arrays.asList(
                                new QuizConceptMastery("Quy hoạch động (DP)", 42, 68, QuizConceptMastery.StatusTag.NEEDS_REVIEW),
                                new QuizConceptMastery("Balo 0/1", 30, 38, QuizConceptMastery.StatusTag.NEEDS_REVIEW),
                                new QuizConceptMastery("Tối ưu không gian 1D", null, null, QuizConceptMastery.StatusTag.INSUFFICIENT_DATA)
                        ))
        );
        quizzes.add(new QuizItem(
                "quiz-dp-knapsack",
                "Quy hoạch động & Balo 0/1",
                1L, "CS202", "Cấu trúc Dữ liệu & Giải thuật",
                QuizSourceType.KNOWLEDGE_GRAPH,
                QuizDifficulty.MEDIUM,
                Arrays.asList("Quy hoạch động (DP)", "Balo 0/1", "Công thức truy hồi", "Tối ưu không gian 1D"),
                dpQuestions,
                dpAttempts,
                Instant.parse("2026-12-15T08:00:00.000Z")
        ));

        // 2. Đồ thị & Thuật toán Dijkstra (In progress first time: Attempt #1, 4/10 answered)
        List<QuizQuestion> dijkstraQuestions = buildDijkstraQuestions();
        Map<String, QuizQuestionAnswer> dijkstraAnswers = new LinkedHashMap<>();
        for (int i = 0; i < 4; i++) {
            QuizQuestion q = dijkstraQuestions.get(i);
            dijkstraAnswers.put(q.getId(), new QuizQuestionAnswer(
                    q.getId(),
                    i == 2 ? 0 : q.getCorrectOptionIndex(),
                    null,
                    i == 2 ? 0 : 100,
                    true,
                    null,
                    null,
                    Instant.parse("2026-12-20T09:00:00.000Z")
            ));
        }
        QuizAttempt dijkstraActive = new QuizAttempt(
                "dijk-att-1", 1, "quiz-dijkstra", true,
                Instant.parse("2026-12-20T08:50:00.000Z"), null,
                dijkstraAnswers, Collections.emptyList()
        );
        quizzes.add(new QuizItem(
                "quiz-dijkstra",
                "Đồ thị & Thuật toán Dijkstra",
                1L, "CS202", "Cấu trúc Dữ liệu & Giải thuật",
                QuizSourceType.WEAK_CONCEPTS,
                QuizDifficulty.MEDIUM,
                Arrays.asList("Thuật toán Dijkstra", "Hàng đợi ưu tiên", "Cạnh trọng số âm"),
                dijkstraQuestions,
                Collections.singletonList(dijkstraActive),
                Instant.parse("2026-12-20T08:45:00.000Z")
        ));

        // 3. Cây khung nhỏ nhất (MST) (Active retry: 3 completed + Attempt #4 with 2/10 answered)
        List<QuizQuestion> mstQuestions = buildMstQuestions();
        Map<String, QuizQuestionAnswer> mstActiveAnswers = new LinkedHashMap<>();
        for (int i = 0; i < 2; i++) {
            QuizQuestion q = mstQuestions.get(i);
            mstActiveAnswers.put(q.getId(), new QuizQuestionAnswer(
                    q.getId(), q.getCorrectOptionIndex(), null, 100, true,
                    null, null, Instant.parse("2026-12-20T10:00:00.000Z")
            ));
        }
        List<QuizAttempt> mstAttempts = Arrays.asList(
                buildDpAttempt("mst-att-1", 1, "2026-12-14T06:00:00.000Z", mstQuestions,
                        new int[]{100, 0, 100, 100, 0, 100, 100, 0, 60, 100}, Collections.emptyList()),
                buildDpAttempt("mst-att-2", 2, "2026-12-16T06:00:00.000Z", mstQuestions,
                        new int[]{100, 100, 100, 0, 100, 100, 100, 0, 80, 100}, Collections.emptyList()),
                buildDpAttempt("mst-att-3", 3, "2026-12-18T06:00:00.000Z", mstQuestions,
                        new int[]{100, 100, 100, 100, 100, 100, 0, 100, 80, 100}, Collections.emptyList()),
                new QuizAttempt("mst-att-4", 4, "quiz-mst", true,
                        Instant.parse("2026-12-20T09:50:00.000Z"), null,
                        mstActiveAnswers, Collections.emptyList())
        );
        quizzes.add(new QuizItem(
                "quiz-mst",
                "Cây khung nhỏ nhất (MST)",
                1L, "CS202", "Cấu trúc Dữ liệu & Giải thuật",
                QuizSourceType.ALL_SUBJECT,
                QuizDifficulty.MEDIUM,
                Arrays.asList("Kruskal", "Prim", "Disjoint Set (DSU)"),
                mstQuestions,
                mstAttempts,
                Instant.parse("2026-12-14T05:30:00.000Z")
        ));

        // 4. Ma trận Hiệp phương sai (MATH204, NOT_STARTED)
        quizzes.add(new QuizItem(
                "quiz-covariance",
                "Ma trận Hiệp phương sai",
                2L, "MATH204", "Xác suất Thống kê",
                QuizSourceType.PDF_SLIDE,
                QuizDifficulty.MEDIUM,
                Arrays.asList("Hiệp phương sai", "Ma trận đối xứng", "PCA"),
                buildCovarianceQuestions(),
                Collections.emptyList(),
                Instant.parse("2026-12-19T15:00:00.000Z")
        ));
    }

    private QuizAttempt buildDpAttempt(
            String attemptId,
            int attemptNumber,
            String completedIso,
            List<QuizQuestion> questions,
            int[] scores,
            List<QuizConceptMastery> masteries
    ) {
        Instant completedAt = Instant.parse(completedIso);
        Map<String, QuizQuestionAnswer> map = new LinkedHashMap<>();
        for (int i = 0; i < questions.size(); i++) {
            QuizQuestion q = questions.get(i);
            int score = scores[i];
            if (q.getType() == QuizQuestionType.MULTIPLE_CHOICE) {
                int selected = score == 100
                        ? q.getCorrectOptionIndex()
                        : (q.getCorrectOptionIndex() == 0 ? 1 : 0);
                map.put(q.getId(), new QuizQuestionAnswer(
                        q.getId(), selected, null, score, true, null, null, completedAt
                ));
            } else {
                String essayText = score == 100
                        ? "Dijkstra dùng chiến lược tham lam chốt đỉnh có d[u] nhỏ nhất và giả định không có cạnh âm làm giảm tổng đường đi sau đó."
                        : "Dùng bảng dp lưu kết quả con.";
                String ok = score == 100
                        ? "Nêu đúng giả định tham lam và tác động của cạnh âm."
                        : "Đề cập đúng ý tưởng dùng bảng lưu kết quả bài toán con.";
                String miss = score == 100
                        ? null
                        : "Cần nêu đủ cấu trúc con tối ưu và bài toán con gối nhau.";
                map.put(q.getId(), new QuizQuestionAnswer(
                        q.getId(), -1, essayText, score, true, ok, miss, completedAt
                ));
            }
        }
        return new QuizAttempt(
                attemptId, attemptNumber, questions.get(0).getId().split("-q")[0],
                false, completedAt.minusSeconds(600), completedAt, map, masteries
        );
    }

    private List<QuizQuestion> buildDpKnapsackQuestions() {
        List<QuizQuestion> list = new ArrayList<>();
        list.add(new QuizQuestion("quiz-dp-knapsack-q1", 1, QuizQuestionType.MULTIPLE_CHOICE,
                "Quy hoạch động (DP)", "Slide Ch.06",
                "Điều kiện cần và đủ để áp dụng Quy hoạch động cho một bài toán tối ưu là gì?",
                Arrays.asList("A. Đồ thị liên thông & không chu trình", "B. Cấu trúc con tối ưu & bài toán con gối nhau",
                        "C. Trọng số luôn dương", "D. Dữ liệu đã sắp xếp tăng dần"),
                1, "Quy hoạch động yêu cầu cấu trúc con tối ưu và các bài toán con gối nhau để tái sử dụng kết quả.",
                "B. Cấu trúc con tối ưu & bài toán con gối nhau"));
        list.add(new QuizQuestion("quiz-dp-knapsack-q2", 2, QuizQuestionType.MULTIPLE_CHOICE,
                "Công thức truy hồi", "Slide Ch.06",
                "Trong Balo 0/1, mỗi vật phẩm i có thể được chọn tối đa bao nhiêu lần?",
                Arrays.asList("A. Tối đa 1 lần", "B. Vô hạn lần", "C. Tối đa 2 lần", "D. Tùy thuộc vào tổng giá trị"),
                0, "Bài toán Balo 0/1 quy định mỗi vật chỉ được chọn (1) hoặc không chọn (0).",
                "A. Tối đa 1 lần"));
        list.add(new QuizQuestion("quiz-dp-knapsack-q3", 3, QuizQuestionType.MULTIPLE_CHOICE,
                "Balo 0/1", "Slide Ch.06",
                "Vì sao duyệt xuôi sức chứa khi cập nhật mảng dp một chiều làm sai bài toán Balo 0/1?",
                Arrays.asList("A. Vì mỗi vật sẽ bị bỏ qua", "B. Vì một vật có thể được dùng nhiều lần",
                        "C. Vì sức chứa tự tăng", "D. Vì cần sắp xếp theo giá trị"),
                1, "Duyệt xuôi làm tái sử dụng vật phẩm nhiều lần trong cùng lượt lặp i.",
                "B. Vì một vật có thể được dùng nhiều lần"));
        list.add(new QuizQuestion("quiz-dp-knapsack-q4", 4, QuizQuestionType.MULTIPLE_CHOICE,
                "Quy hoạch động (DP)", "Slide Ch.06",
                "Khi chuyển công thức truy hồi Balo 0/1 sang mảng 1 chiều dp[w], thứ tự duyệt w nào giữ đúng ràng buộc mỗi vật chọn tối đa 1 lần?",
                Arrays.asList("A. Duyệt xuôi từ 0 đến W", "B. Duyệt ngược từ W về weight[i]",
                        "C. Duyệt ngẫu nhiên theo giá trị val[i]", "D. Duyệt xuôi và nhân đôi mảng dp"),
                1, "Duyệt ngược đảm bảo dp[w - weight[i]] vẫn là kết quả của lượt i-1, tránh chọn lặp lại cùng một vật phẩm.",
                "B. Duyệt ngược từ W về weight[i]"));
        for (int i = 5; i <= 8; i++) {
            list.add(new QuizQuestion("quiz-dp-knapsack-q" + i, i, QuizQuestionType.MULTIPLE_CHOICE,
                    i % 2 == 0 ? "Balo 0/1" : "Tối ưu không gian 1D", "Slide Ch.06",
                    "Câu " + i + ": Độ phức tạp thời gian chuẩn của bài toán Balo 0/1 với N vật và sức chứa W là gì?",
                    Arrays.asList("A. O(N + W)", "B. O(N × W)", "C. O(N log N)", "D. O(2^N)"),
                    1, "Bảng quy hoạch động có N hàng và W cột nên độ phức tạp thời gian là O(N × W).",
                    "B. O(N × W)"));
        }
        list.add(new QuizQuestion("quiz-dp-knapsack-q9", 9, QuizQuestionType.ESSAY,
                "Quy hoạch động (DP)", "Slide Ch.06",
                "Nêu hai tính chất bắt buộc để áp dụng Quy hoạch động và giải thích ngắn gọn.",
                Collections.emptyList(), -1,
                "Cần nêu đủ cấu trúc con tối ưu và bài toán con gối nhau.",
                "Cần nêu đủ cấu trúc con tối ưu và bài toán con gối nhau."));
        list.add(new QuizQuestion("quiz-dp-knapsack-q10", 10, QuizQuestionType.ESSAY,
                "Balo 0/1", "Slide Ch.06",
                "Giải thích vì sao tối ưu không gian 1D của Balo 0/1 phải duyệt w từ W về weight[i].",
                Collections.emptyList(), -1,
                "Duyệt ngược giữ nguyên giá trị dp[w - weight[i]] của hàng i-1.",
                "Duyệt ngược giữ nguyên giá trị dp[w - weight[i]] ở hàng trước để mỗi vật chỉ chọn tối đa 1 lần."));
        return list;
    }

    private List<QuizQuestion> buildDijkstraQuestions() {
        List<QuizQuestion> list = new ArrayList<>();
        for (int i = 1; i <= 8; i++) {
            list.add(new QuizQuestion("quiz-dijkstra-q" + i, i, QuizQuestionType.MULTIPLE_CHOICE,
                    "Thuật toán Dijkstra", "Slide Ch.05",
                    "Câu " + i + ": Cấu trúc dữ liệu nào giúp Dijkstra đạt độ phức tạp O((V + E) log V)?",
                    Arrays.asList("A. Ngăn xếp (Stack)", "B. Hàng đợi ưu tiên (Min-Heap)",
                            "C. Danh sách liên kết đơn", "D. Bảng băm"),
                    1, "Min-Heap cho phép lấy đỉnh có khoảng cách nhỏ nhất trong O(log V).",
                    "B. Hàng đợi ưu tiên (Min-Heap)"));
        }
        list.add(new QuizQuestion("quiz-dijkstra-q9", 9, QuizQuestionType.ESSAY,
                "Thuật toán Dijkstra", "Slide Ch.05",
                "Phân tích vì sao thuật toán Dijkstra có thể cho kết quả sai khi đồ thị tồn tại cạnh có trọng số âm?",
                Collections.emptyList(), -1,
                "Nêu giả định tham lam khi chốt đỉnh ngắn nhất và ví dụ minh họa.",
                "Dijkstra chốt đỉnh u có d[u] nhỏ nhất với giả định không có đường đi ngắn hơn qua đỉnh chưa duyệt. Với cạnh âm phía sau, tổng đường đi qua nhánh khác có thể nhỏ hơn nhưng không được cập nhật."));
        list.add(new QuizQuestion("quiz-dijkstra-q10", 10, QuizQuestionType.ESSAY,
                "Cạnh trọng số âm", "Slide Ch.05",
                "Khi đồ thị có cạnh âm nhưng không có chu trình âm, nên dùng thuật toán nào thay cho Dijkstra?",
                Collections.emptyList(), -1,
                "Thuật toán Bellman-Ford xử lý được cạnh âm và phát hiện chu trình âm.",
                "Dùng Bellman-Ford với O(V × E) để nới lỏng toàn bộ cạnh qua V-1 lượt."));
        return list;
    }

    private List<QuizQuestion> buildMstQuestions() {
        List<QuizQuestion> list = new ArrayList<>();
        for (int i = 1; i <= 8; i++) {
            list.add(new QuizQuestion("quiz-mst-q" + i, i, QuizQuestionType.MULTIPLE_CHOICE,
                    i % 2 == 0 ? "Kruskal" : "Prim", null,
                    "Câu " + i + ": Cây khung nhỏ nhất của đồ thị vô hướng liên thông V đỉnh có bao nhiêu cạnh?",
                    Arrays.asList("A. V cạnh", "B. V - 1 cạnh", "C. V + 1 cạnh", "D. E / 2 cạnh"),
                    1, "Mọi cây có V đỉnh đều có đúng V - 1 cạnh và không chứa chu trình.",
                    "B. V - 1 cạnh"));
        }
        list.add(new QuizQuestion("quiz-mst-q9", 9, QuizQuestionType.ESSAY,
                "Disjoint Set (DSU)", null,
                "Vai trò của Disjoint Set (Union-Find) trong thuật toán Kruskal là gì?",
                Collections.emptyList(), -1,
                "Kiểm tra nhanh hai đỉnh có thuộc cùng thành phần liên thông để tránh tạo chu trình.",
                "DSU kiểm tra nhanh xem cạnh đang xét có tạo chu trình hay không trong gần O(1) nhờ path compression và union by rank."));
        list.add(new QuizQuestion("quiz-mst-q10", 10, QuizQuestionType.ESSAY,
                "Prim", null,
                "Khi nào thuật toán Prim thường hiệu quả hơn Kruskal?",
                Collections.emptyList(), -1,
                "Khi đồ thị dày (E gần V^2).",
                "Prim phù hợp hơn với đồ thị dày (nhiều cạnh), còn Kruskal phù hợp với đồ thị thưa."));
        return list;
    }

    private List<QuizQuestion> buildCovarianceQuestions() {
        List<QuizQuestion> list = new ArrayList<>();
        for (int i = 1; i <= 8; i++) {
            list.add(new QuizQuestion("quiz-cov-q" + i, i, QuizQuestionType.MULTIPLE_CHOICE,
                    "Hiệp phương sai", "Slide Ch.04",
                    "Câu " + i + ": Phần tử nằm trên đường chéo chính (i, i) của ma trận hiệp phương sai biểu diễn đại lượng nào?",
                    Arrays.asList("A. Kỳ vọng của biến X_i", "B. Phương sai của biến X_i",
                            "C. Hệ số tương quan Pearson", "D. Giá trị riêng lớn nhất"),
                    1, "Cov(X_i, X_i) chính là Var(X_i), tức phương sai của biến X_i.",
                    "B. Phương sai của biến X_i"));
        }
        list.add(new QuizQuestion("quiz-cov-q9", 9, QuizQuestionType.ESSAY,
                "Ma trận đối xứng", "Slide Ch.04",
                "Vì sao ma trận hiệp phương sai luôn đối xứng và nửa xác định dương?",
                Collections.emptyList(), -1,
                "Cov(X, Y) = Cov(Y, X) và v^T Σ v = Var(v^T X) >= 0.",
                "Vì Cov(X_i, X_j) = Cov(X_j, X_i) nên ma trận đối xứng, và với mọi vector v ta có v^T Σ v = Var(v^T X) >= 0."));
        list.add(new QuizQuestion("quiz-cov-q10", 10, QuizQuestionType.ESSAY,
                "PCA", "Slide Ch.04",
                "Ý nghĩa của vector riêng ứng với giá trị riêng lớn nhất của ma trận hiệp phương sai trong PCA là gì?",
                Collections.emptyList(), -1,
                "Là phương chiếu giữ lại phương sai lớn nhất của dữ liệu.",
                "Vector riêng đó là thành phần chính thứ nhất, xác định phương mà dữ liệu phân tán lớn nhất."));
        return list;
    }
}
