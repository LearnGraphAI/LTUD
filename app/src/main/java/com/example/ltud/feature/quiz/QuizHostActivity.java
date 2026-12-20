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

/**
 * Host Activity for the 6-screen Quiz AI flow (06.Q, 06.T1, 06.T2, 06.Q1/Q2, 06.Q3).
 */
public final class QuizHostActivity extends BaseActivity<ActivityQuizHostBinding> implements QuizNavigator {

    public static final String EXTRA_PRESELECTED_SOURCE = "com.example.ltud.EXTRA_QUIZ_SOURCE";
    public static final String EXTRA_PRESELECTED_SUBJECT_ID = "com.example.ltud.EXTRA_QUIZ_SUBJECT_ID";
    public static final String EXTRA_PRESELECTED_NODE_ID = "com.example.ltud.EXTRA_QUIZ_NODE_ID";

    @NonNull
    public static Intent createIntent(@NonNull Context context) {
        return new Intent(context, QuizHostActivity.class);
    }

    @NonNull
    public static Intent createWeakPracticeIntent(@NonNull Context context, long subjectId) {
        Intent intent = new Intent(context, QuizHostActivity.class);
        intent.putExtra(EXTRA_PRESELECTED_SOURCE, QuizSourceType.WEAK_CONCEPTS.name());
        intent.putExtra(EXTRA_PRESELECTED_SUBJECT_ID, subjectId);
        return intent;
    }

    @NonNull
    public static Intent createConceptPracticeIntent(@NonNull Context context, long subjectId, long nodeId) {
        Intent intent = new Intent(context, QuizHostActivity.class);
        intent.putExtra(EXTRA_PRESELECTED_SOURCE, QuizSourceType.KNOWLEDGE_GRAPH.name());
        intent.putExtra(EXTRA_PRESELECTED_SUBJECT_ID, subjectId);
        if (nodeId > 0) {
            intent.putExtra(EXTRA_PRESELECTED_NODE_ID, nodeId);
        }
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
        long subjectId = getIntent().getLongExtra(EXTRA_PRESELECTED_SUBJECT_ID, 0L);
        long nodeId = getIntent().getLongExtra(EXTRA_PRESELECTED_NODE_ID, 0L);
        if (QuizSourceType.WEAK_CONCEPTS.name().equals(preselected)) {
            showRoot(QuizLibraryFragment.newInstance());
            openCreate(QuizSourceType.WEAK_CONCEPTS, subjectId);
        } else if (QuizSourceType.KNOWLEDGE_GRAPH.name().equals(preselected)) {
            showRoot(QuizLibraryFragment.newInstance());
            pushFragment(QuizCreateFragment.newInstance(QuizSourceType.KNOWLEDGE_GRAPH, subjectId, nodeId));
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
    public void openCreate(@Nullable QuizSourceType preselectedSource, long preselectedSubjectId) {
        pushFragment(QuizCreateFragment.newInstance(preselectedSource, preselectedSubjectId));
    }

    @Override
    public void openReady(long subjectId, @NonNull String quizId) {
        pushFragment(QuizReadyFragment.newInstance(subjectId, quizId));
    }

    @Override
    public void openSession(long subjectId, @NonNull String quizId, long sessionId) {
        pushFragment(QuizSessionFragment.newInstance(subjectId, quizId, sessionId));
    }

    @Override
    public void openResult(long subjectId, @NonNull String quizId, long sessionId) {
        pushFragment(QuizResultFragment.newInstance(subjectId, quizId, sessionId));
    }

    @Override
    public void openKnowledgeGraph(long subjectId, @Nullable String subjectName) {
        startActivity(MainActivity.createTabIntent(this, MainTab.SUBJECTS));
        finish();
    }

    @Override
    public void openFlashcards() {
        startActivity(MainActivity.createTabIntent(this, MainTab.REVIEW));
        finish();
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
