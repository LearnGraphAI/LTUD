package com.example.ltud.feature.quiz.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import androidx.annotation.NonNull;

import com.example.ltud.feature.quiz.model.QuizAttempt;
import com.example.ltud.feature.quiz.model.QuizDifficulty;
import com.example.ltud.feature.quiz.model.QuizGenerationRequest;
import com.example.ltud.feature.quiz.model.QuizItem;
import com.example.ltud.feature.quiz.model.QuizLibraryStatus;
import com.example.ltud.feature.quiz.model.QuizQuestion;
import com.example.ltud.feature.quiz.model.QuizQuestionAnswer;
import com.example.ltud.feature.quiz.model.QuizQuestionType;
import com.example.ltud.feature.quiz.model.QuizSourceType;

import org.junit.Test;

import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

public class LocalSampleQuizDataSourceTest {

    @Test
    public void seededLibraryCoversAllFourQuizCardStates() {
        LocalSampleQuizDataSource ds = new LocalSampleQuizDataSource();
        AtomicReference<List<QuizItem>> ref = new AtomicReference<>();
        ds.loadLibrary(new QuizDataSource.Callback<List<QuizItem>>() {
            @Override public void onSuccess(@NonNull List<QuizItem> data) { ref.set(data); }
            @Override public void onError(@NonNull String errorMessage) { fail(errorMessage); }
        });

        List<QuizItem> items = ref.get();
        assertNotNull(items);
        assertEquals(4, items.size());

        // Completed quiz: 3 attempts, latest 8.2
        QuizItem dp = items.get(0);
        assertEquals(QuizLibraryStatus.COMPLETED, dp.getLibraryStatus());
        assertEquals(3, dp.getCompletedAttemptsNewestFirst().size());
        assertFalse(dp.isActiveRetry());

        // Active first attempt: 4/10
        QuizItem dijk = items.get(1);
        assertEquals(QuizLibraryStatus.IN_PROGRESS, dijk.getLibraryStatus());
        assertFalse(dijk.isActiveRetry());
        assertNotNull(dijk.getActiveAttempt());
        assertEquals(4, dijk.getActiveAttempt().getAnsweredCount());

        // Active retry attempt #4: belongs to IN_PROGRESS, preserves 3 completed
        QuizItem mst = items.get(2);
        assertEquals(QuizLibraryStatus.IN_PROGRESS, mst.getLibraryStatus());
        assertTrue(mst.isActiveRetry());
        assertEquals(3, mst.getCompletedAttemptsNewestFirst().size());
        assertEquals(4, mst.getActiveAttempt().getAttemptNumber());

        // Not started
        QuizItem cov = items.get(3);
        assertEquals(QuizLibraryStatus.NOT_STARTED, cov.getLibraryStatus());
        assertNull(cov.getActiveAttempt());
    }

    @Test
    public void retryCreatesCleanNextAttemptWithoutOverwritingHistory() {
        LocalSampleQuizDataSource ds = new LocalSampleQuizDataSource();
        AtomicReference<QuizAttempt> attemptRef = new AtomicReference<>();
        ds.startOrResumeAttempt("quiz-dp-knapsack", true, new QuizDataSource.Callback<QuizAttempt>() {
            @Override public void onSuccess(@NonNull QuizAttempt data) { attemptRef.set(data); }
            @Override public void onError(@NonNull String errorMessage) { fail(errorMessage); }
        });

        QuizAttempt att4 = attemptRef.get();
        assertNotNull(att4);
        assertEquals(4, att4.getAttemptNumber());
        assertTrue(att4.isInProgress());
        assertEquals(0, att4.getAnsweredCount());

        // Calling startOrResumeAttempt again returns the same active attempt #4 (single active attempt invariant)
        AtomicReference<QuizAttempt> secondRef = new AtomicReference<>();
        ds.startOrResumeAttempt("quiz-dp-knapsack", true, new QuizDataSource.Callback<QuizAttempt>() {
            @Override public void onSuccess(@NonNull QuizAttempt data) { secondRef.set(data); }
            @Override public void onError(@NonNull String errorMessage) { fail(errorMessage); }
        });
        assertEquals(att4.getId(), secondRef.get().getId());

        // Prior 3 completed attempts remain untouched
        AtomicReference<QuizItem> quizRef = new AtomicReference<>();
        ds.getQuiz("quiz-dp-knapsack", new QuizDataSource.Callback<QuizItem>() {
            @Override public void onSuccess(@NonNull QuizItem data) { quizRef.set(data); }
            @Override public void onError(@NonNull String errorMessage) { fail(errorMessage); }
        });
        assertEquals(3, quizRef.get().getCompletedAttemptsNewestFirst().size());
        assertTrue(quizRef.get().isActiveRetry());
    }

    @Test
    public void createAndGradeFlowPreventsDuplicateSubmissionInSameAttempt() {
        LocalSampleQuizDataSource ds = new LocalSampleQuizDataSource();
        QuizGenerationRequest req = new QuizGenerationRequest(
                1L, "CS202", "DSA", QuizSourceType.WEAK_CONCEPTS,
                "Balo 0/1", 5, QuizDifficulty.MEDIUM, true, true
        );
        AtomicReference<QuizItem> createdRef = new AtomicReference<>();
        ds.createQuiz(req, new QuizDataSource.Callback<QuizItem>() {
            @Override public void onSuccess(@NonNull QuizItem data) { createdRef.set(data); }
            @Override public void onError(@NonNull String errorMessage) { fail(errorMessage); }
        });
        QuizItem created = createdRef.get();
        assertEquals(5, created.getQuestions().size());
        assertEquals(QuizLibraryStatus.NOT_STARTED, created.getLibraryStatus());

        AtomicReference<QuizAttempt> attRef = new AtomicReference<>();
        ds.startOrResumeAttempt(created.getId(), false, new QuizDataSource.Callback<QuizAttempt>() {
            @Override public void onSuccess(@NonNull QuizAttempt data) { attRef.set(data); }
            @Override public void onError(@NonNull String errorMessage) { fail(errorMessage); }
        });
        QuizAttempt att = attRef.get();
        assertEquals(1, att.getAttemptNumber());

        QuizQuestion q1 = created.getQuestions().get(0);
        assertEquals(QuizQuestionType.MULTIPLE_CHOICE, q1.getType());

        AtomicReference<QuizQuestionAnswer> ansRef = new AtomicReference<>();
        ds.submitMcqAnswer(created.getId(), att.getId(), q1.getId(), 1, new QuizDataSource.Callback<QuizQuestionAnswer>() {
            @Override public void onSuccess(@NonNull QuizQuestionAnswer data) { ansRef.set(data); }
            @Override public void onError(@NonNull String errorMessage) { fail(errorMessage); }
        });
        assertTrue(ansRef.get().isGraded());

        // Re-submitting the same question in the same attempt must fail
        AtomicReference<String> errRef = new AtomicReference<>();
        ds.submitMcqAnswer(created.getId(), att.getId(), q1.getId(), 0, new QuizDataSource.Callback<QuizQuestionAnswer>() {
            @Override public void onSuccess(@NonNull QuizQuestionAnswer data) { fail("Expected rejection"); }
            @Override public void onError(@NonNull String errorMessage) { errRef.set(errorMessage); }
        });
        assertNotNull(errRef.get());
    }
}
