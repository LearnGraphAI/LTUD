package com.example.ltud.feature.quiz;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentActivity;

import com.example.ltud.feature.quiz.model.QuizSourceType;

import java.util.Objects;

/**
 * Navigation contract exposed by QuizHostActivity to Quiz AI fragments.
 */
public interface QuizNavigator {

    @FunctionalInterface
    interface Action {
        void execute(@NonNull QuizNavigator navigator);
    }

    void openLibrary();

    void openCreate(@Nullable QuizSourceType preselectedSource, long preselectedSubjectId);

    void openReady(long subjectId, @NonNull String quizId);

    void openSession(long subjectId, @NonNull String quizId, long sessionId);

    void openResult(long subjectId, @NonNull String quizId, long sessionId);

    void openKnowledgeGraph(long subjectId, @Nullable String subjectName);

    void openFlashcards();

    static void withNavigator(@NonNull Fragment fragment, @NonNull Action action) {
        Objects.requireNonNull(fragment, "fragment");
        Objects.requireNonNull(action, "action");
        FragmentActivity host = fragment.getActivity();
        if (host instanceof QuizNavigator) {
            action.execute((QuizNavigator) host);
        }
    }
}
