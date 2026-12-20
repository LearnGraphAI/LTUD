package com.example.ltud.feature.quiz;

import android.content.Context;
import android.content.Intent;
import android.view.LayoutInflater;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;

import com.example.ltud.R;
import com.example.ltud.core.base.BaseActivity;
import com.example.ltud.core.ui.SystemBarInsets;
import com.example.ltud.databinding.ActivityQuizHostBinding;
import com.example.ltud.feature.home.MainActivity;
import com.example.ltud.feature.home.MainTab;
import com.example.ltud.feature.quiz.model.QuizSourceType;
import com.example.ltud.feature.tutor.AiTutorChatActivity;

/**
 * Host Activity for the 6-screen Quiz AI flow (06.Q, 06.T1, 06.T2, 06.Q1/Q2, 06.Q3).
 */
public final class QuizHostActivity extends BaseActivity<ActivityQuizHostBinding> implements QuizNavigator {

    public static final String EXTRA_PRESELECTED_SOURCE = "com.example.ltud.EXTRA_QUIZ_SOURCE";

    @NonNull
    public static Intent createIntent(@NonNull Context context) {
        return new Intent(context, QuizHostActivity.class);
    }

    @NonNull
    public static Intent createWeakPracticeIntent(@NonNull Context context) {
        Intent intent = new Intent(context, QuizHostActivity.class);
        intent.putExtra(EXTRA_PRESELECTED_SOURCE, QuizSourceType.WEAK_CONCEPTS.name());
        return intent;
    }

    @NonNull
    @Override
    protected ActivityQuizHostBinding createBinding(@NonNull LayoutInflater inflater) {
        return ActivityQuizHostBinding.inflate(inflater);
    }

    @Override
    protected void initViews() {
        SystemBarInsets.applyToPadding(getBinding().quizHostRoot);
    }

    @Override
    protected void loadData() {
        if (getInitialSavedInstanceState() != null) {
            return;
        }
        String preselected = getIntent().getStringExtra(EXTRA_PRESELECTED_SOURCE);
        if (QuizSourceType.WEAK_CONCEPTS.name().equals(preselected)) {
            showRoot(QuizLibraryFragment.newInstance());
            openCreate(QuizSourceType.WEAK_CONCEPTS);
        } else {
            showRoot(QuizLibraryFragment.newInstance());
        }
    }

    @Override
    public void openLibrary() {
        FragmentManager fm = getSupportFragmentManager();
        fm.popBackStack(null, FragmentManager.POP_BACK_STACK_INCLUSIVE);
        Fragment current = fm.findFragmentById(R.id.quizFragmentContainer);
        if (!(current instanceof QuizLibraryFragment)) {
            showRoot(QuizLibraryFragment.newInstance());
        }
    }

    @Override
    public void openCreate(@Nullable QuizSourceType preselectedSource) {
        pushFragment(QuizCreateFragment.newInstance(preselectedSource));
    }

    @Override
    public void openReady(@NonNull String quizId) {
        pushFragment(QuizReadyFragment.newInstance(quizId));
    }

    @Override
    public void openSession(@NonNull String quizId, @NonNull String attemptId) {
        pushFragment(QuizSessionFragment.newInstance(quizId, attemptId));
    }

    @Override
    public void openResult(@NonNull String quizId, @Nullable String attemptId) {
        pushFragment(QuizResultFragment.newInstance(quizId, attemptId));
    }

    @Override
    public void openKnowledgeGraph() {
        startActivity(MainActivity.createTabIntent(this, MainTab.SUBJECTS));
        finish();
    }

    @Override
    public void openFlashcards() {
        startActivity(MainActivity.createTabIntent(this, MainTab.REVIEW));
        finish();
    }

    @Override
    public void openAiTutor() {
        startActivity(new Intent(this, AiTutorChatActivity.class));
    }

    private void showRoot(@NonNull Fragment fragment) {
        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.quizFragmentContainer, fragment)
                .commit();
    }

    private void pushFragment(@NonNull Fragment fragment) {
        getSupportFragmentManager()
                .beginTransaction()
                .setReorderingAllowed(true)
                .replace(R.id.quizFragmentContainer, fragment)
                .addToBackStack(null)
                .commit();
    }
}
