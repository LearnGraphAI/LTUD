package com.example.ltud.feature.quiz.data;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.ltud.feature.quiz.model.QuizAttempt;
import com.example.ltud.feature.quiz.model.QuizQuestion;
import com.example.ltud.feature.quiz.model.QuizQuestionAnswer;

import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;

/**
 * Pure equal-weight score and breakdown calculations for Quiz AI attempts.
 */
public final class QuizScoreCalculator {

    private QuizScoreCalculator() {
    }

    public static int totalPoints(@NonNull QuizAttempt attempt, @NonNull List<QuizQuestion> questions) {
        int total = 0;
        for (QuizQuestion question : questions) {
            QuizQuestionAnswer answer = attempt.getAnswer(question.getId());
            if (answer != null && answer.isGraded()) {
                total += answer.getScoreOutOf100();
            }
        }
        return total;
    }

    public static int maxPoints(@NonNull List<QuizQuestion> questions) {
        return questions.size() * 100;
    }

    public static double scoreOutOf10(@NonNull QuizAttempt attempt, @NonNull List<QuizQuestion> questions) {
        if (questions.isEmpty()) {
            return 0.0;
        }
        double averageOutOf100 = totalPoints(attempt, questions) / (double) questions.size();
        double rawOutOf10 = averageOutOf100 / 10.0;
        return Math.round(rawOutOf10 * 10.0) / 10.0;
    }

    public static int fullCorrectCount(@NonNull QuizAttempt attempt, @NonNull List<QuizQuestion> questions) {
        int count = 0;
        for (QuizQuestion question : questions) {
            QuizQuestionAnswer answer = attempt.getAnswer(question.getId());
            if (answer != null && answer.isGraded() && answer.getScoreOutOf100() == 100) {
                count++;
            }
        }
        return count;
    }

    public static int partialCorrectCount(@NonNull QuizAttempt attempt, @NonNull List<QuizQuestion> questions) {
        int count = 0;
        for (QuizQuestion question : questions) {
            QuizQuestionAnswer answer = attempt.getAnswer(question.getId());
            if (answer != null && answer.isGraded()
                    && answer.getScoreOutOf100() > 0 && answer.getScoreOutOf100() < 100) {
                count++;
            }
        }
        return count;
    }

    public static int wrongCount(@NonNull QuizAttempt attempt, @NonNull List<QuizQuestion> questions) {
        int count = 0;
        for (QuizQuestion question : questions) {
            QuizQuestionAnswer answer = attempt.getAnswer(question.getId());
            if (answer == null || !answer.isGraded() || answer.getScoreOutOf100() == 0) {
                count++;
            }
        }
        return count;
    }

    public static boolean isNeedsReview(@Nullable QuizQuestionAnswer answer) {
        return answer == null || !answer.isGraded() || answer.getScoreOutOf100() < 100;
    }

    @NonNull
    public static String formatScore(double scoreOutOf10, @NonNull Locale locale) {
        NumberFormat nf = NumberFormat.getNumberInstance(locale);
        nf.setMinimumFractionDigits(1);
        nf.setMaximumFractionDigits(1);
        return nf.format(scoreOutOf10);
    }

    @NonNull
    public static String formatInteger(int value, @NonNull Locale locale) {
        return NumberFormat.getIntegerInstance(locale).format(value);
    }
}
