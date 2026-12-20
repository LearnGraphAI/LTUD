package com.example.ltud.feature.home;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentActivity;

import java.util.Objects;

/**
 * Navigation contract exposed by the main tab host to hosted fragments.
 */
public interface MainNavigator {

    @FunctionalInterface
    interface Action {
        void execute(@NonNull MainNavigator navigator);
    }

    void selectTab(@NonNull MainTab tab);

    void openKnowledgeGraph(long subjectId, @Nullable String subjectName);

    default void openKnowledgeGraphNode(long subjectId, @Nullable String subjectName, long nodeId) {
        openKnowledgeGraph(subjectId, subjectName);
    }

    void openCreateFlashcard();

    void openSpacedRepetition();

    void openSlideScanner();

    void openAiTutor();

    void openMicroSession();

    static void withNavigator(@NonNull Fragment fragment, @NonNull Action action) {
        Objects.requireNonNull(fragment, "fragment");
        Objects.requireNonNull(action, "action");
        FragmentActivity hostActivity = fragment.getActivity();
        if (hostActivity instanceof MainNavigator) {
            action.execute((MainNavigator) hostActivity);
        }
    }
}
