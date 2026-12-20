package com.example.ltud.feature.home;

import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentActivity;

import com.example.ltud.data.remote.dto.FlashcardDto;
import com.example.ltud.feature.review.CreateFlashcardFragment;

import java.util.Objects;

/**
 * Navigation contract exposed by the main tab host to hosted fragments.
 */
public interface MainNavigator {

    @FunctionalInterface
    interface Action {
        void execute(@NonNull MainNavigator navigator);
    }

    void pulseBackground(@NonNull View source);

    void deferBackgroundDrift();

    void selectTab(@NonNull MainTab tab);

    void openKnowledgeGraph(long subjectId, @Nullable String subjectName);

    default void openKnowledgeGraphNode(long subjectId, @Nullable String subjectName, long nodeId) {
        openKnowledgeGraph(subjectId, subjectName);
    }

    void openSubjectCards(long subjectId);

    void openFlashcardDetail(@NonNull FlashcardDto card, @NonNull String subjectName);

    void openFlashcardForm(@NonNull CreateFlashcardFragment form);

    void openReviewSession(long firstCardId, @Nullable Long subjectId);

    void openSlideScanner();

    static void prioritizeScrolling(@NonNull Fragment owner, @NonNull View scrollingView) {
        scrollingView.setOnScrollChangeListener((view, x, y, oldX, oldY) ->
                withNavigator(owner, MainNavigator::deferBackgroundDrift));
    }

    void openQuizAi();

    default void openQuizForConcept(long subjectId, long nodeId) {
        openQuizAi();
    }

    static void withNavigator(@NonNull Fragment fragment, @NonNull Action action) {
        Objects.requireNonNull(fragment, "fragment");
        Objects.requireNonNull(action, "action");
        FragmentActivity hostActivity = fragment.getActivity();
        if (hostActivity instanceof MainNavigator) {
            action.execute((MainNavigator) hostActivity);
        }
    }
}
