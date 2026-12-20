package com.example.ltud.feature.review;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.example.ltud.R;
import com.example.ltud.core.components.AppHeaderView;
import com.example.ltud.core.components.GlobalSearchDialog;
import com.example.ltud.data.remote.dto.AnalyticsOverviewDto;
import com.example.ltud.data.remote.dto.FlashcardDto;
import com.example.ltud.data.repository.AnalyticsRepository;
import com.example.ltud.data.repository.AuthRepository;
import com.example.ltud.data.repository.FlashcardRepository;
import com.example.ltud.feature.home.BottomNavHelper;
import com.example.ltud.core.ui.UiPreviewNotice;
import com.example.ltud.feature.home.MainNavigator;
import com.example.ltud.feature.profile.ProfileAvatarStorage;

import com.google.android.material.button.MaterialButton;

import java.util.Collections;
import java.util.List;

public final class ReviewAnalyticsFragment extends Fragment {

    private static final int DUE_QUEUE_LIMIT = 50;
    private static final int DUE_PREVIEW_LIMIT = 3;

    private AppHeaderView headerTopBar;
    private LinearLayout layoutDueCards;
    private LinearLayout layoutWeakConcepts;
    private TextView tvStreakGoal;
    private TextView tvStreakSubtitle;
    private TextView tvDueBadgeCount;
    private TextView tvRetentionValue;
    private TextView tvReviewQueueState;
    private TextView tvReviewDuePreviewTitle;
    private MaterialButton btnStartReview;
    private FlashcardRepository flashcardRepository;
    private List<FlashcardDto> dueCards = Collections.emptyList();
    private int dueQueueRequestId;
    private AuthRepository authRepository;
    private AnalyticsRepository analyticsRepository;

    public ReviewAnalyticsFragment() {
        super(R.layout.fragment_review_analytics);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        authRepository = AuthRepository.get(requireContext().getApplicationContext());
        flashcardRepository = new FlashcardRepository(requireContext().getApplicationContext());
        analyticsRepository = new AnalyticsRepository(requireContext().getApplicationContext());

        headerTopBar = view.findViewById(R.id.headerTopBar);
        layoutDueCards = view.findViewById(R.id.layoutDueCards);
        layoutWeakConcepts = view.findViewById(R.id.layoutWeakConcepts);
        tvStreakGoal = view.findViewById(R.id.tvStreakGoal);
        tvStreakSubtitle = view.findViewById(R.id.tvStreakSubtitle);
        tvDueBadgeCount = view.findViewById(R.id.tvDueBadgeCount);
        tvRetentionValue = view.findViewById(R.id.tvRetentionValue);
        tvReviewQueueState = view.findViewById(R.id.tvReviewQueueState);
        tvReviewDuePreviewTitle = view.findViewById(R.id.tvReviewDuePreviewTitle);
        btnStartReview = view.findViewById(R.id.btnStartReview);

        // The analytics API supplies totals without per-day streak history.
        tvStreakGoal.setText(R.string.remote_data_pending);
        tvStreakSubtitle.setText(R.string.remote_data_pending);
        tvRetentionValue.setText(R.string.remote_data_pending);
        setupListeners(view);
    }

    @Override
    public void onResume() {
        super.onResume();
        loadDueQueue();
        loadRemoteAnalytics();
    }

    private void setupListeners(@NonNull View view) {
        ProfileAvatarStorage.bindHeaderOnResume(getViewLifecycleOwner(), headerTopBar);
        headerTopBar.setOnActionClickListener(v -> GlobalSearchDialog.show(
                requireContext(),
                (subjectId, subjectName) -> MainNavigator.withNavigator(
                        this, navigator -> navigator.openKnowledgeGraph(subjectId, subjectName))
        ));
        BottomNavHelper.bindFragmentProfileAvatar(this, headerTopBar);

        view.findViewById(R.id.btnOpenSchedule).setOnClickListener(v -> openSpacedRepetition());
        view.findViewById(R.id.btnOpenFlashcardLibrary).setOnClickListener(v ->
                MainNavigator.withNavigator(this, MainNavigator::openFlashcardLibrary));
        btnStartReview.setOnClickListener(v -> startDueReview());
        view.findViewById(R.id.btnExportPdf).setOnClickListener(UiPreviewNotice::show);
        view.findViewById(R.id.btnExportOptions).setOnClickListener(UiPreviewNotice::show);
    }

    private void loadRemoteAnalytics() {
        if (authRepository == null || analyticsRepository == null || !authRepository.hasSession()) {
            return;
        }
        analyticsRepository.fetchOverview(null, result -> {
            if (!isAdded() || layoutWeakConcepts == null) {
                return;
            }
            if (!result.isSuccess() || result.value == null) {
                tvStreakSubtitle.setText(R.string.analytics_load_failed);
                return;
            }
            AnalyticsOverviewDto overview = result.value;
            if (tvStreakGoal != null) {
                tvStreakGoal.setText(getResources().getQuantityString(
                        R.plurals.profile_stat_streak_days,
                        overview.currentStreakDays,
                        overview.currentStreakDays));
            }
            if (tvStreakSubtitle != null) {
                tvStreakSubtitle.setText(getString(R.string.analytics_streak_summary,
                        overview.currentStreakDays, overview.longestStreakDays));
            }
            if (tvRetentionValue != null) {
                int retentionPct = (int) Math.round(overview.averageRetentionPercent);
                tvRetentionValue.setText(getString(R.string.analytics_retention_percent, retentionPct));
            }
            renderRemoteWeakConcepts(overview.weakConcepts);
        });
    }

    private void renderRemoteWeakConcepts(
            @NonNull List<AnalyticsOverviewDto.WeakConceptDto> weakConcepts) {
        layoutWeakConcepts.removeAllViews();
        if (weakConcepts.isEmpty()) {
            TextView empty = new TextView(requireContext());
            empty.setText(R.string.analytics_weak_empty);
            empty.setTextColor(ContextCompat.getColor(requireContext(), R.color.lg_text_secondary));
            layoutWeakConcepts.addView(empty);
            return;
        }
        LayoutInflater inflater = LayoutInflater.from(requireContext());
        for (AnalyticsOverviewDto.WeakConceptDto concept : weakConcepts) {
            View row = inflater.inflate(R.layout.item_review_weak_concept, layoutWeakConcepts, false);
            int accuracyPct = concept.accuracyPercent != null
                    ? (int) Math.round(concept.accuracyPercent)
                    : concept.masteryScore;
            boolean critical = "GAP".equalsIgnoreCase(concept.masteryStatus) || accuracyPct < 60;
            TextView tvPct = row.findViewById(R.id.tvWeakPct);
            tvPct.setText(getString(R.string.analytics_retention_percent, accuracyPct));
            tvPct.setBackgroundResource(critical ? R.drawable.bg_circle_gap : R.drawable.bg_circle_fragile);
            tvPct.setTextColor(ContextCompat.getColor(requireContext(),
                    critical ? R.color.lg_gap_text : R.color.lg_fragile_text));
            ((TextView) row.findViewById(R.id.tvWeakTitle)).setText(concept.title);
            ((TextView) row.findViewById(R.id.tvWeakRoot)).setText(getString(
                    R.string.analytics_weak_accuracy,
                    concept.subjectName,
                    accuracyPct,
                    concept.incorrectAttempts,
                    concept.totalAttempts));
            row.findViewById(R.id.btnWeakPractice).setOnClickListener(v -> openSpacedRepetition());
            layoutWeakConcepts.addView(row);
        }
    }

    private void openSpacedRepetition() {
        MainNavigator.withNavigator(this, MainNavigator::openSpacedRepetition);
    }

    private void loadDueQueue() {
        if (btnStartReview == null || !authRepository.hasSession()) {
            return;
        }
        int requestId = ++dueQueueRequestId;
        btnStartReview.setEnabled(false);
        btnStartReview.setText(R.string.review_queue_start);
        tvReviewQueueState.setText(R.string.review_queue_loading);
        flashcardRepository.listDueReviews(null, DUE_QUEUE_LIMIT, result -> {
            if (requestId != dueQueueRequestId || btnStartReview == null) {
                return;
            }
            if (!result.isSuccess() || result.value == null) {
                renderDueQueue(Collections.emptyList());
                tvDueBadgeCount.setVisibility(View.GONE);
                tvReviewQueueState.setText(R.string.spaced_load_failed);
                btnStartReview.setText(R.string.review_queue_retry);
                btnStartReview.setEnabled(true);
                return;
            }
            renderDueQueue(result.value);
        });
    }

    private void renderDueQueue(@NonNull List<FlashcardDto> cards) {
        dueCards = cards;
        int count = cards.size();
        tvDueBadgeCount.setVisibility(View.VISIBLE);
        tvDueBadgeCount.setText(count == DUE_QUEUE_LIMIT
                ? getString(R.string.review_queue_count_at_least, count)
                : getResources().getQuantityString(R.plurals.review_queue_count, count, count));
        tvReviewQueueState.setText(cards.isEmpty()
                ? R.string.spaced_due_empty : R.string.review_queue_ready);
        btnStartReview.setEnabled(!cards.isEmpty());
        tvReviewDuePreviewTitle.setVisibility(cards.isEmpty() ? View.GONE : View.VISIBLE);
        layoutDueCards.removeAllViews();

        LayoutInflater inflater = LayoutInflater.from(requireContext());
        int previewCount = Math.min(count, DUE_PREVIEW_LIMIT);
        for (int i = 0; i < previewCount; i++) {
            TextView row = (TextView) inflater.inflate(
                    R.layout.item_review_due_preview, layoutDueCards, false);
            row.setText(cards.get(i).front);
            layoutDueCards.addView(row);
        }
    }

    private void startDueReview() {
        if (dueCards.isEmpty()) {
            loadDueQueue();
            return;
        }
        SpacedReviewSessionDialog.show(requireContext(), dueCards, flashcardRepository,
                this::loadDueQueue);
    }

    @Override
    public void onDestroyView() {
        headerTopBar = null;
        layoutDueCards = null;
        layoutWeakConcepts = null;
        tvStreakGoal = null;
        tvStreakSubtitle = null;
        tvDueBadgeCount = null;
        tvReviewQueueState = null;
        tvReviewDuePreviewTitle = null;
        btnStartReview = null;
        dueCards = Collections.emptyList();
        dueQueueRequestId++;
        tvRetentionValue = null;
        super.onDestroyView();
    }
}
