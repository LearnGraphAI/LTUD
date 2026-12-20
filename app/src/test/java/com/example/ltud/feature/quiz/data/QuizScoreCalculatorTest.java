package com.example.ltud.feature.quiz.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.example.ltud.data.remote.dto.QuizDtos;

import org.junit.Test;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

public class QuizScoreCalculatorTest {

    @Test
    public void equalWeightScoreMatchesPlanExample820OutOf1000() {
        List<QuizDtos.PracticeQuestionDto> questions = new ArrayList<>();
        for (int i = 1; i <= 10; i++) {
            int score = i == 9 ? 20 : (i == 3 ? 0 : 100);
            QuizDtos.PracticeAttemptDto attempt = new QuizDtos.PracticeAttemptDto(
                    100L + i, i, "B", score == 100, score, "Feedback",
                    Collections.emptyList(), Collections.emptyList(), Instant.now()
            );
            questions.add(new QuizDtos.PracticeQuestionDto(
                    i, 1L, null, "MCQ", "Stem " + i, Collections.singletonList("A"),
                    2, false, "DP", Collections.emptyList(), attempt, "B", "Exp"
            ));
        }

        assertEquals(820, QuizScoreCalculator.totalPoints(questions));
        assertEquals(1000, QuizScoreCalculator.maxPoints(questions));
        assertEquals(8.2, QuizScoreCalculator.scoreOutOf10(questions), 0.001);
        assertEquals("8,2", QuizScoreCalculator.formatScore(8.2, new Locale("vi", "VN")));
        assertEquals("8.2", QuizScoreCalculator.formatScore(8.2, Locale.US));
    }

    @Test
    public void needsReviewMatchesWrongAndPartialOnly() {
        QuizDtos.PracticeAttemptDto full = new QuizDtos.PracticeAttemptDto(
                1L, 1L, "B", true, 100, "", Collections.emptyList(), Collections.emptyList(), Instant.now());
        QuizDtos.PracticeAttemptDto partial = new QuizDtos.PracticeAttemptDto(
                2L, 2L, "txt", false, 20, "", Collections.emptyList(), Collections.emptyList(), Instant.now());
        QuizDtos.PracticeAttemptDto wrong = new QuizDtos.PracticeAttemptDto(
                3L, 3L, "A", false, 0, "", Collections.emptyList(), Collections.emptyList(), Instant.now());

        assertFalse(QuizScoreCalculator.isNeedsReview(full));
        assertTrue(QuizScoreCalculator.isNeedsReview(partial));
        assertTrue(QuizScoreCalculator.isNeedsReview(wrong));
        assertTrue(QuizScoreCalculator.isNeedsReview(null));
    }
}
