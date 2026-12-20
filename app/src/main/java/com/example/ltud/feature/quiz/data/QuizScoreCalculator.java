package com.example.ltud.feature.quiz.data;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.ltud.data.remote.dto.QuizDtos;

import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;

/**
 * Pure equal-weight score and breakdown calculations for Quiz AI DTOs.
 */
public final class QuizScoreCalculator {

    private QuizScoreCalculator() {
    }

    public static int totalPoints(@NonNull List<QuizDtos.PracticeQuestionDto> questions) {
        int total = 0;
        for (QuizDtos.PracticeQuestionDto q : questions) {
            if (q.attempt != null) {
                total += q.attempt.score;
            }
        }
        return total;
    }

    public static int maxPoints(@NonNull List<QuizDtos.PracticeQuestionDto> questions) {
        return questions.size() * 100;
    }

    public static double scoreOutOf10(@NonNull List<QuizDtos.PracticeQuestionDto> questions) {
        if (questions.isEmpty()) {
            return 0.0;
        }
        double averageOutOf100 = totalPoints(questions) / (double) questions.size();
        double rawOutOf10 = averageOutOf100 / 10.0;
        return Math.round(rawOutOf10 * 10.0) / 10.0;
    }

    public static boolean isNeedsReview(@Nullable QuizDtos.PracticeAttemptDto attempt) {
        return attempt == null || attempt.score < 100;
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
