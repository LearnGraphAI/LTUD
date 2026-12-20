package com.example.ltud.feature.quiz.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.example.ltud.feature.quiz.model.QuizAttempt;
import com.example.ltud.feature.quiz.model.QuizQuestion;
import com.example.ltud.feature.quiz.model.QuizQuestionAnswer;
import com.example.ltud.feature.quiz.model.QuizQuestionType;

import org.junit.Test;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class QuizScoreCalculatorTest {

    @Test
    public void equalWeightScoreMatchesPlanExample820OutOf1000() {
        List<QuizQuestion> questions = new ArrayList<>();
        Map<String, QuizQuestionAnswer> answers = new LinkedHashMap<>();
        for (int i = 1; i <= 10; i++) {
            String qid = "q" + i;
            questions.add(new QuizQuestion(
                    qid, i, QuizQuestionType.MULTIPLE_CHOICE, "DP", null,
                    "Stem " + i, Collections.singletonList("A"), 0, "Exp", "Ref"
            ));
            int score = i == 9 ? 20 : (i == 3 ? 0 : 100);
            answers.put(qid, new QuizQuestionAnswer(qid, 0, null, score, true, null, null, Instant.now()));
        }

        QuizAttempt attempt = new QuizAttempt(
                "att-3", 3, "quiz-1", false, Instant.now().minusSeconds(300),
                Instant.now(), answers, Collections.emptyList()
        );

        assertEquals(820, QuizScoreCalculator.totalPoints(attempt, questions));
        assertEquals(1000, QuizScoreCalculator.maxPoints(questions));
        assertEquals(8.2, QuizScoreCalculator.scoreOutOf10(attempt, questions), 0.001);
        assertEquals(8, QuizScoreCalculator.fullCorrectCount(attempt, questions));
        assertEquals(1, QuizScoreCalculator.partialCorrectCount(attempt, questions));
        assertEquals(1, QuizScoreCalculator.wrongCount(attempt, questions));
        assertEquals("8,2", QuizScoreCalculator.formatScore(8.2, new Locale("vi", "VN")));
        assertEquals("8.2", QuizScoreCalculator.formatScore(8.2, Locale.US));
    }

    @Test
    public void needsReviewMatchesWrongAndPartialOnly() {
        QuizQuestionAnswer full = new QuizQuestionAnswer("q1", 0, null, 100, true, null, null, Instant.now());
        QuizQuestionAnswer partial = new QuizQuestionAnswer("q2", -1, "txt", 20, true, "ok", "miss", Instant.now());
        QuizQuestionAnswer wrong = new QuizQuestionAnswer("q3", 1, null, 0, true, null, null, Instant.now());

        assertFalse(QuizScoreCalculator.isNeedsReview(full));
        assertTrue(QuizScoreCalculator.isNeedsReview(partial));
        assertTrue(QuizScoreCalculator.isNeedsReview(wrong));
        assertTrue(QuizScoreCalculator.isNeedsReview(null));
    }
}
