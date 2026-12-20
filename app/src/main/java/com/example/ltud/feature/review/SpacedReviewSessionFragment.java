package com.example.ltud.feature.review;

import android.content.res.ColorStateList;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;

import com.example.ltud.R;
import com.example.ltud.core.ui.StudyMarkdownRenderer;
import com.example.ltud.core.ui.LightPulse;
import com.example.ltud.core.base.BaseFragment;
import com.example.ltud.databinding.FragmentSpacedReviewSessionBinding;
import com.example.ltud.feature.review.ReviewSessionViewModel.Stage;

public final class SpacedReviewSessionFragment extends BaseFragment<FragmentSpacedReviewSessionBinding> {
    private ReviewSessionViewModel model;
    private OnBackPressedCallback answerBack;
    private Stage lastStage;

    @NonNull
    public static SpacedReviewSessionFragment newInstance(long firstCardId, @Nullable Long subjectId) {
        SpacedReviewSessionFragment fragment = new SpacedReviewSessionFragment();
        Bundle args = new Bundle();
        args.putLong(ReviewSessionViewModel.FIRST_CARD, firstCardId);
        if (subjectId != null) {
            args.putLong(ReviewSessionViewModel.SUBJECT_ID, subjectId);
        }
        fragment.setArguments(args);
        return fragment;
    }

    @NonNull
    @Override
    protected FragmentSpacedReviewSessionBinding createBinding(@NonNull LayoutInflater inflater,
                                                               @Nullable ViewGroup container) {
        return FragmentSpacedReviewSessionBinding.inflate(inflater, container, false);
    }

    @Override
    protected void initViews() {
        model = new ViewModelProvider(this).get(ReviewSessionViewModel.class);
    }

    @Override
    protected void initListeners() {
        FragmentSpacedReviewSessionBinding binding = getBinding();
        answerBack = new OnBackPressedCallback(false) {
            @Override
            public void handleOnBackPressed() {
                model.flip();
            }
        };
        requireActivity().getOnBackPressedDispatcher().addCallback(getViewLifecycleOwner(), answerBack);
        binding.back.setOnClickListener(v -> requireActivity().getOnBackPressedDispatcher().onBackPressed());
        binding.front.setOnClickListener(v -> model.flip());
        binding.hard.setOnClickListener(v -> model.rate(3));
        binding.medium.setOnClickListener(v -> model.rate(4));
        binding.easy.setOnClickListener(v -> model.rate(5));
        binding.action.setOnClickListener(v -> {
            Stage stage = model.stage().getValue();
            if (stage == Stage.FAILED) {
                model.load();
            } else if (stage == Stage.COMPLETE || stage == Stage.EMPTY) {
                v.setEnabled(false);
                getParentFragmentManager().popBackStack();
            } else {
                model.flip();
            }
        });
    }

    @Override
    protected void observeData() {
        model.stage().observe(getViewLifecycleOwner(), this::render);
    }

    private void render(Stage stage) {
        FragmentSpacedReviewSessionBinding b = getBinding();
        Stage previousStage = lastStage;
        lastStage = stage;
        boolean front = stage == Stage.FRONT;
        boolean answer = stage == Stage.BACK || stage == Stage.SAVING;
        answerBack.setEnabled(answer);
        boolean done = stage == Stage.COMPLETE;
        boolean ready = front || answer || done;
        b.card.setVisibility(ready ? View.VISIBLE : View.GONE);
        b.prompt.setVisibility(answer ? View.VISIBLE : View.GONE);
        b.ratings.setVisibility(answer ? View.VISIBLE : View.GONE);
        b.front.setVisibility(answer ? View.VISIBLE : View.GONE);
        b.action.setVisibility(answer || stage == Stage.LOADING ? View.GONE : View.VISIBLE);
        b.action.setText(front ? R.string.spaced_show_answer
                : stage == Stage.FAILED ? R.string.review_queue_retry : R.string.session_schedule);
        b.front.setEnabled(stage == Stage.BACK);
        b.hard.setEnabled(stage == Stage.BACK);
        b.medium.setEnabled(stage == Stage.BACK);
        b.easy.setEnabled(stage == Stage.BACK);
        b.subtitle.setText(R.string.session_type);
        if (!ready) {
            b.hint.setText(stage == Stage.LOADING ? R.string.review_queue_loading
                    : stage == Stage.EMPTY ? R.string.spaced_due_empty : R.string.spaced_load_failed);
            return;
        }

        int total = model.total();
        int green = requireContext().getColor(R.color.status_emerald_text);
        b.card.setCardBackgroundColor(requireContext().getColor(
                front ? R.color.lg_surface_card : R.color.status_emerald_bg));
        b.badge.setBackgroundTintList(ColorStateList.valueOf(requireContext().getColor(
                front ? R.color.surface_pill_blue : R.color.lg_surface_card)));
        b.badge.setTextColor(front ? requireContext().getColor(R.color.color_primary) : green);
        b.badge.setText(front ? R.string.session_front
                : done ? R.string.session_reviewed : R.string.session_back);
        b.summary.setVisibility(done ? View.VISIBLE : View.GONE);
        b.contentText.setTextSize(done ? 44 : front ? 28 : 20);
        if (done) {
            b.title.setText(R.string.session_done);
            StudyMarkdownRenderer.setPlainText(b.contentText,
                    getResources().getQuantityString(R.plurals.session_count, total, total));
            b.summary.setTextColor(green);
            b.summary.setText(summary());
            b.hint.setVisibility(View.GONE);
            b.completionHint.setVisibility(View.VISIBLE);
        } else {
            b.subtitle.setText(getResources().getQuantityString(
                    R.plurals.session_progress, total, model.position(), total));
            StudyMarkdownRenderer.render(b.contentText, model.text());
            if (front && model.currentCard().subjectName != null) {
                b.summary.setVisibility(View.VISIBLE);
                b.summary.setTextColor(requireContext().getColor(R.color.lg_text_secondary));
                b.summary.setText(model.currentCard().nodeTitle == null ? model.currentCard().subjectName
                        : getString(R.string.flashcard_context_format, model.currentCard().subjectName,
                                model.currentCard().nodeTitle));
            }
            b.hint.setText(model.errorText() != 0 ? model.errorText()
                    : front ? R.string.spaced_tap_to_reveal : R.string.session_hint);
        }
        if (done && previousStage != null && previousStage != Stage.COMPLETE) {
            LightPulse.play(b.card, R.color.atmosphere_mint, .7f, .28f);
        } else if (front && (previousStage == null || previousStage == Stage.LOADING)) {
            LightPulse.play(b.card, R.color.atmosphere_blue, .65f, .22f);
        }
        if (stage != Stage.SAVING && model.errorText() == 0) {
            b.getRoot().scrollTo(0, 0);
        }
    }

    private String summary() {
        if (model.total() == 1) {
            int rating = model.count(3) == 1 ? R.string.spaced_rate_hard
                    : model.count(4) == 1 ? R.string.spaced_rate_good : R.string.spaced_rate_easy;
            return getString(R.string.session_score, getString(rating));
        }
        return getString(R.string.session_scores, model.count(3), model.count(4), model.count(5));
    }
}
