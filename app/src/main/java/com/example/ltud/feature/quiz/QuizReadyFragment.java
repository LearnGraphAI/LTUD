package com.example.ltud.feature.quiz;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;

import com.example.ltud.R;
import com.example.ltud.core.base.BaseFragment;
import com.example.ltud.data.remote.dto.QuizDtos;
import com.example.ltud.databinding.FragmentQuizReadyBinding;
import com.google.android.material.chip.Chip;
import com.google.android.material.snackbar.Snackbar;

import java.util.LinkedHashSet;
import java.util.Set;

/**
 * 06.T2 — Quiz ready summary screen backed by QuizDetailDto.
 */
public final class QuizReadyFragment extends BaseFragment<FragmentQuizReadyBinding> {

    private static final String ARG_SUBJECT_ID = "arg_subject_id";
    private static final String ARG_QUIZ_ID = "arg_quiz_id";

    private QuizFlowViewModel viewModel;
    private long subjectId;
    private String quizId;

    @NonNull
    public static QuizReadyFragment newInstance(long subjectId, @NonNull String quizId) {
        QuizReadyFragment fragment = new QuizReadyFragment();
        Bundle args = new Bundle();
        args.putLong(ARG_SUBJECT_ID, subjectId);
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
        subjectId = requireArguments().getLong(ARG_SUBJECT_ID, 0L);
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
        QuizDtos.QuizDetailDto cached = viewModel.getCachedDetail(quizId);
        if (cached != null) {
            renderQuiz(cached);
            return;
        }
        viewModel.getQuizDetail(subjectId, quizId, result -> {
            if (!hasBinding()) return;
            if (result.isSuccess() && result.value != null) {
                renderQuiz(result.value);
            } else {
                Snackbar.make(getBinding().getRoot(),
                        QuizErrorMapper.message(requireContext(), result), Snackbar.LENGTH_SHORT).show();
            }
        });
    }

    private void renderQuiz(@NonNull QuizDtos.QuizDetailDto item) {
        FragmentQuizReadyBinding b = getBinding();
        b.tvReadyQuizTitle.setText(item.title);
        b.tvReadySubject.setText(item.displaySubjectLabel());
        b.tvReadySource.setText(sourceLabel(item.sourceType));
        b.tvReadyDifficulty.setText(difficultyLabel(item.difficulty));
        b.tvReadySummary.setText(getString(
                R.string.quiz_ready_summary_format,
                item.questionCount,
                item.mcqCount,
                item.openCount
        ));

        Set<String> concepts = new LinkedHashSet<>();
        for (QuizDtos.PracticeQuestionDto q : item.questions) {
            if (!q.nodeTitle.isEmpty()) concepts.add(q.nodeTitle);
        }
        b.chipGroupReadyConcepts.removeAllViews();
        for (String concept : concepts) {
            Chip chip = new Chip(requireContext());
            chip.setText(concept);
            chip.setClickable(false);
            chip.setCheckable(false);
            b.chipGroupReadyConcepts.addView(chip);
        }
    }

    private void startAttempt() {
        getBinding().btnStartQuiz.setEnabled(false);
        viewModel.startOrResumeSession(subjectId, quizId, result -> {
            if (!hasBinding()) return;
            getBinding().btnStartQuiz.setEnabled(true);
            if (result.isSuccess() && result.value != null && result.value.session != null) {
                long sessionId = result.value.session.sessionId;
                QuizNavigator.withNavigator(QuizReadyFragment.this,
                        nav -> nav.openSession(subjectId, quizId, sessionId));
            } else {
                Snackbar.make(getBinding().getRoot(),
                        QuizErrorMapper.message(requireContext(), result), Snackbar.LENGTH_SHORT).show();
            }
        });
    }

    @NonNull
    private String sourceLabel(@NonNull String sourceType) {
        switch (sourceType) {
            case "SUBJECT":
                return getString(R.string.quiz_source_all_subject);
            case "DOCUMENT":
                return getString(R.string.quiz_source_pdf);
            case "KNOWLEDGE_GAPS":
                return getString(R.string.quiz_source_weak);
            case "CONCEPT":
            default:
                return getString(R.string.quiz_source_kg);
        }
    }

    @NonNull
    private String difficultyLabel(int difficulty) {
        if (difficulty == 1) return getString(R.string.quiz_difficulty_basic);
        if (difficulty == 3) return getString(R.string.quiz_difficulty_advanced);
        return getString(R.string.quiz_difficulty_medium);
    }
}
