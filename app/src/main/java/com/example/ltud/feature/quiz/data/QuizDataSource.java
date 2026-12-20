package com.example.ltud.feature.quiz.data;

import androidx.annotation.NonNull;

import com.example.ltud.feature.quiz.model.QuizAttempt;
import com.example.ltud.feature.quiz.model.QuizGenerationRequest;
import com.example.ltud.feature.quiz.model.QuizItem;
import com.example.ltud.feature.quiz.model.QuizQuestionAnswer;

import java.util.List;

/**
 * Data boundary for Quiz AI library, generation, attempt execution, grading, and history.
 */
public interface QuizDataSource {

    interface Callback<T> {
        void onSuccess(@NonNull T data);

        void onError(@NonNull String errorMessage);
    }

    void loadLibrary(@NonNull Callback<List<QuizItem>> callback);

    void getQuiz(@NonNull String quizId, @NonNull Callback<QuizItem> callback);

    void createQuiz(@NonNull QuizGenerationRequest request, @NonNull Callback<QuizItem> callback);

    void renameQuiz(@NonNull String quizId, @NonNull String newTitle, @NonNull Callback<QuizItem> callback);

    void deleteQuiz(@NonNull String quizId, @NonNull Callback<Void> callback);

    void startOrResumeAttempt(
            @NonNull String quizId,
            boolean forceNewAttempt,
            @NonNull Callback<QuizAttempt> callback
    );

    void submitMcqAnswer(
            @NonNull String quizId,
            @NonNull String attemptId,
            @NonNull String questionId,
            int selectedOptionIndex,
            @NonNull Callback<QuizQuestionAnswer> callback
    );

    void submitEssayAnswer(
            @NonNull String quizId,
            @NonNull String attemptId,
            @NonNull String questionId,
            @NonNull String answerText,
            @NonNull Callback<QuizQuestionAnswer> callback
    );

    void completeAttempt(
            @NonNull String quizId,
            @NonNull String attemptId,
            @NonNull Callback<QuizAttempt> callback
    );
}
