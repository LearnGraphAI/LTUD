package com.example.ltud.feature.quiz;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.ViewModelProvider;

import com.example.ltud.R;
import com.example.ltud.core.base.BaseFragment;
import com.example.ltud.core.state.UiState;
import com.example.ltud.databinding.FragmentQuizCreateBinding;
import com.example.ltud.feature.quiz.model.QuizDifficulty;
import com.example.ltud.feature.quiz.model.QuizGenerationRequest;
import com.example.ltud.feature.quiz.model.QuizItem;
import com.example.ltud.feature.quiz.model.QuizSourceType;
import com.google.android.material.card.MaterialCardView;

/**
 * 06.T1 — Create quiz with AI screen.
 */
public final class QuizCreateFragment extends BaseFragment<FragmentQuizCreateBinding> {

    private static final String ARG_SOURCE = "arg_source";

    private QuizFlowViewModel viewModel;
    private QuizSourceType selectedSource = QuizSourceType.KNOWLEDGE_GRAPH;
    private boolean navigatedToReady;

    @NonNull
    public static QuizCreateFragment newInstance(@Nullable QuizSourceType preselectedSource) {
        QuizCreateFragment fragment = new QuizCreateFragment();
        if (preselectedSource != null) {
            Bundle args = new Bundle();
            args.putString(ARG_SOURCE, preselectedSource.name());
            fragment.setArguments(args);
        }
        return fragment;
    }

    @NonNull
    @Override
    protected FragmentQuizCreateBinding createBinding(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container
    ) {
        return FragmentQuizCreateBinding.inflate(inflater, container, false);
    }

    @Override
    protected void initViews() {
        viewModel = new ViewModelProvider(requireActivity()).get(QuizFlowViewModel.class);
        viewModel.resetCreateState();
        navigatedToReady = false;

        Bundle args = getArguments();
        if (args != null && args.containsKey(ARG_SOURCE)) {
            try {
                selectedSource = QuizSourceType.valueOf(args.getString(ARG_SOURCE));
            } catch (IllegalArgumentException ignored) {
                selectedSource = QuizSourceType.KNOWLEDGE_GRAPH;
            }
        }
        renderSourceSelection();
        updateSubmitEnabled();
    }

    @Override
    protected void initListeners() {
        FragmentQuizCreateBinding b = getBinding();
        b.headerTopBar.setOnBackClickListener(v -> getParentFragmentManager().popBackStack());

        b.cardSourceAll.setOnClickListener(v -> selectSource(QuizSourceType.ALL_SUBJECT));
        b.cardSourcePdf.setOnClickListener(v -> selectSource(QuizSourceType.PDF_SLIDE));
        b.cardSourceKg.setOnClickListener(v -> selectSource(QuizSourceType.KNOWLEDGE_GRAPH));
        b.cardSourceWeak.setOnClickListener(v -> selectSource(QuizSourceType.WEAK_CONCEPTS));

        b.chipTypeMcq.setOnCheckedChangeListener((btn, checked) -> updateSubmitEnabled());
        b.chipTypeEssay.setOnCheckedChangeListener((btn, checked) -> updateSubmitEnabled());

        View.OnClickListener submitAction = v -> submitCreate();
        b.btnGenerateQuiz.setOnClickListener(submitAction);
        b.btnRetryCreate.setOnClickListener(submitAction);
    }

    @Override
    protected void observeData() {
        viewModel.getCreateState().observe(getViewLifecycleOwner(), this::renderCreateState);
    }

    private void selectSource(@NonNull QuizSourceType source) {
        selectedSource = source;
        renderSourceSelection();
    }

    private void renderSourceSelection() {
        if (!hasBinding()) return;
        FragmentQuizCreateBinding b = getBinding();
        styleSourceCard(b.cardSourceAll, b.tvSourceAllTitle, selectedSource == QuizSourceType.ALL_SUBJECT);
        styleSourceCard(b.cardSourcePdf, b.tvSourcePdfTitle, selectedSource == QuizSourceType.PDF_SLIDE);
        styleSourceCard(b.cardSourceKg, b.tvSourceKgTitle, selectedSource == QuizSourceType.KNOWLEDGE_GRAPH);
        styleSourceCard(b.cardSourceWeak, b.tvSourceWeakTitle, selectedSource == QuizSourceType.WEAK_CONCEPTS);

        switch (selectedSource) {
            case ALL_SUBJECT:
                b.tvSelectedSourceDetail.setText(R.string.quiz_source_selected_all);
                break;
            case PDF_SLIDE:
                b.tvSelectedSourceDetail.setText(R.string.quiz_source_selected_pdf);
                break;
            case WEAK_CONCEPTS:
                b.tvSelectedSourceDetail.setText(R.string.quiz_source_selected_weak);
                break;
            case KNOWLEDGE_GRAPH:
            default:
                b.tvSelectedSourceDetail.setText(R.string.quiz_source_selected_kg);
                break;
        }
    }

    private void styleSourceCard(
            @NonNull MaterialCardView card,
            @NonNull TextView title,
            boolean active
    ) {
        int bg = ContextCompat.getColor(
                requireContext(), active ? R.color.surface_pill_blue : R.color.surface_subtle);
        int stroke = ContextCompat.getColor(
                requireContext(), active ? R.color.color_primary : R.color.lg_border_subtle);
        int titleColor = ContextCompat.getColor(
                requireContext(), active ? R.color.color_primary : R.color.text_primary);
        card.setCardBackgroundColor(bg);
        card.setStrokeColor(stroke);
        card.setStrokeWidth(active ? 3 : 1);
        title.setTextColor(titleColor);
    }

    private void updateSubmitEnabled() {
        if (!hasBinding()) return;
        FragmentQuizCreateBinding b = getBinding();
        boolean valid = b.chipTypeMcq.isChecked() || b.chipTypeEssay.isChecked();
        UiState<QuizItem> state = viewModel.getCreateState().getValue();
        boolean loading = state != null && state.getStatus() == UiState.Status.LOADING;
        b.btnGenerateQuiz.setEnabled(valid && !loading);
    }

    private void submitCreate() {
        if (!hasBinding()) return;
        FragmentQuizCreateBinding b = getBinding();
        boolean includeMcq = b.chipTypeMcq.isChecked();
        boolean includeEssay = b.chipTypeEssay.isChecked();
        if (!includeMcq && !includeEssay) {
            return;
        }
        int count = b.toggleCount.getCheckedButtonId() == R.id.btnCount5 ? 5 : 10;
        QuizDifficulty difficulty = QuizDifficulty.MEDIUM;
        int diffId = b.toggleDifficulty.getCheckedButtonId();
        if (diffId == R.id.btnDiffBasic) {
            difficulty = QuizDifficulty.BASIC;
        } else if (diffId == R.id.btnDiffAdvanced) {
            difficulty = QuizDifficulty.ADVANCED;
        }

        QuizGenerationRequest request = new QuizGenerationRequest(
                1L,
                "CS202",
                "Cấu trúc Dữ liệu & Giải thuật",
                selectedSource,
                b.tvSelectedSourceDetail.getText().toString(),
                count,
                difficulty,
                includeMcq,
                includeEssay
        );
        viewModel.generateQuiz(request);
    }

    private void renderCreateState(@NonNull UiState<QuizItem> state) {
        if (!hasBinding()) return;
        FragmentQuizCreateBinding b = getBinding();
        boolean loading = state.getStatus() == UiState.Status.LOADING;
        b.btnGenerateQuiz.setText(loading ? R.string.quiz_create_generating : R.string.quiz_create_submit);
        b.cardCreateError.setVisibility(
                state.getStatus() == UiState.Status.ERROR ? View.VISIBLE : View.GONE);
        if (state.getErrorMessage() != null) {
            b.tvCreateError.setText(state.getErrorMessage());
        } else {
            b.tvCreateError.setText(R.string.quiz_create_error);
        }
        updateSubmitEnabled();

        if (state.getStatus() == UiState.Status.SUCCESS && state.getData() != null && !navigatedToReady) {
            navigatedToReady = true;
            String createdId = state.getData().getId();
            viewModel.resetCreateState();
            QuizNavigator.withNavigator(this, nav -> nav.openReady(createdId));
        }
    }
}
