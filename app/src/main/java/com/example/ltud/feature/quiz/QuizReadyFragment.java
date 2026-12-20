package com.example.ltud.feature.quiz;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;

import com.example.ltud.R;
import com.example.ltud.core.base.BaseFragment;
import com.example.ltud.databinding.FragmentQuizReadyBinding;
import com.example.ltud.feature.quiz.data.QuizDataSource;
import com.example.ltud.feature.quiz.model.QuizAttempt;
import com.example.ltud.feature.quiz.model.QuizItem;
import com.google.android.material.chip.Chip;
import com.google.android.material.snackbar.Snackbar;

/**
 * 06.T2 — Quiz ready summary screen.
 */
public final class QuizReadyFragment extends BaseFragment<FragmentQuizReadyBinding> {

    private static final String ARG_QUIZ_ID = "arg_quiz_id";

    private QuizFlowViewModel viewModel;
    private String quizId;

    @NonNull
    public static QuizReadyFragment newInstance(@NonNull String quizId) {
        QuizReadyFragment fragment = new QuizReadyFragment();
        Bundle args = new Bundle();
        args.putString(ARG_QUIZ_ID, quizId);
        fragment.setArguments(args);
        return fragment;
    }

    @NonNull
    @Override
    protected FragmentQuizReadyBinding createBinding(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container
    ) {
        return FragmentQuizReadyBinding.inflate(inflater, container, false);
    }

    @Override
    protected void initViews() {
        viewModel = new ViewModelProvider(requireActivity()).get(QuizFlowViewModel.class);
        quizId = requireArguments().getString(ARG_QUIZ_ID, "");
    }

    @Override
    protected void initListeners() {
        FragmentQuizReadyBinding b = getBinding();
        b.headerTopBar.setOnBackClickListener(v -> getParentFragmentManager().popBackStack());
        b.btnBackLibrary.setOnClickListener(v ->
                QuizNavigator.withNavigator(this, QuizNavigator::openLibrary));
        b.btnStartQuiz.setOnClickListener(v -> startAttempt());
    }

    @Override
    protected void loadData() {
        viewModel.loadQuiz(quizId, new QuizDataSource.Callback<QuizItem>() {
            @Override
            public void onSuccess(@NonNull QuizItem data) {
                if (!hasBinding()) return;
                renderQuiz(data);
            }

            @Override
            public void onError(@NonNull String errorMessage) {
                if (!hasBinding()) return;
                Snackbar.make(getBinding().getRoot(), errorMessage, Snackbar.LENGTH_SHORT).show();
            }
        });
    }

    private void renderQuiz(@NonNull QuizItem item) {
        FragmentQuizReadyBinding b = getBinding();
        b.tvReadyQuizTitle.setText(item.getTitle());
        b.tvReadySubject.setText(item.getSubjectCode());
        b.tvReadySource.setText(sourceLabel(item));
        b.tvReadyDifficulty.setText(difficultyLabel(item));
        b.tvReadySummary.setText(getString(
                R.string.quiz_ready_summary_format,
                item.getQuestions().size(),
                item.getMcqCount(),
                item.getEssayCount()
        ));

        b.chipGroupReadyConcepts.removeAllViews();
        for (String concept : item.getConceptTitles()) {
            Chip chip = new Chip(requireContext());
            chip.setText(concept);
            chip.setClickable(false);
            chip.setCheckable(false);
            b.chipGroupReadyConcepts.addView(chip);
        }
    }

    private void startAttempt() {
        viewModel.startOrResumeAttempt(quizId, false, new QuizDataSource.Callback<QuizAttempt>() {
            @Override
            public void onSuccess(@NonNull QuizAttempt attempt) {
                if (!hasBinding()) return;
                QuizNavigator.withNavigator(QuizReadyFragment.this,
                        nav -> nav.openSession(quizId, attempt.getId()));
            }

            @Override
            public void onError(@NonNull String errorMessage) {
                if (!hasBinding()) return;
                Snackbar.make(getBinding().getRoot(), errorMessage, Snackbar.LENGTH_SHORT).show();
            }
        });
    }

    @NonNull
    private String sourceLabel(@NonNull QuizItem item) {
        switch (item.getSourceType()) {
            case ALL_SUBJECT:
                return getString(R.string.quiz_source_all_subject);
            case PDF_SLIDE:
                return getString(R.string.quiz_source_pdf);
            case WEAK_CONCEPTS:
                return getString(R.string.quiz_source_weak);
            case KNOWLEDGE_GRAPH:
            default:
                return getString(R.string.quiz_source_kg);
        }
    }

    @NonNull
    private String difficultyLabel(@NonNull QuizItem item) {
        switch (item.getDifficulty()) {
            case BASIC:
                return getString(R.string.quiz_difficulty_basic);
            case ADVANCED:
                return getString(R.string.quiz_difficulty_advanced);
            case MEDIUM:
            default:
                return getString(R.string.quiz_difficulty_medium);
        }
    }
}
