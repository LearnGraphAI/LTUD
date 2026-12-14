package com.example.ltud.feature.review;

import android.os.Bundle;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.example.ltud.R;
import com.example.ltud.core.components.AppHeaderView;
import com.example.ltud.core.components.GlobalSearchDialog;
import com.example.ltud.core.preferences.AppPreferences;
import com.example.ltud.data.remote.dto.AnalyticsOverviewDto;
import com.example.ltud.data.repository.AnalyticsRepository;
import com.example.ltud.data.repository.AuthRepository;
import com.example.ltud.feature.home.BottomNavHelper;
import com.example.ltud.feature.home.MainActivity;
import com.example.ltud.feature.profile.ProfileAvatarStorage;

import java.util.Arrays;
import java.util.List;

public final class ReviewAnalyticsFragment extends Fragment {

    private static final int TODAY_DAY_INDEX = 4;
    private static final int STREAK_CIRCLE_SIZE_DP = 24;
    private static final int STREAK_ICON_SIZE_DP = 12;
    private static final int STREAK_CELL_GAP_DP = 6;
    private static final int STREAK_CELL_PADDING_V_DP = 8;
    private static final int STREAK_ICON_TOP_MARGIN_DP = 4;
    private static final float STREAK_DAY_TEXT_SP = 11f;
    private static final float UPCOMING_DAY_ALPHA = 0.6f;
    private static final float CONSOLIDATED_CARD_ALPHA = 0.92f;

    private static final int[] STREAK_DAY_LABELS = {
            R.string.review_day_mon,
            R.string.review_day_tue,
            R.string.review_day_wed,
            R.string.review_day_thu,
            R.string.review_day_today,
            R.string.review_day_sat,
            R.string.review_day_sun
    };

    private enum StreakDayState {
        COMPLETED(
                R.drawable.bg_card_subtle_12,
                R.color.lg_text_secondary,
                R.drawable.bg_dot_mastered,
                R.drawable.ic_check,
                1f
        ),
        TODAY(
                R.drawable.bg_icon_box_primary,
                R.color.lg_on_primary_container,
                R.drawable.bg_circle_primary_deep,
                R.drawable.ic_play,
                1f
        ),
        UPCOMING(
                R.drawable.bg_card_subtle_12,
                R.color.lg_text_secondary,
                R.drawable.bg_circle_pill_surface,
                R.drawable.ic_lock,
                UPCOMING_DAY_ALPHA
        );

        @DrawableRes
        final int cellBackgroundRes;
        final int labelColorRes;
        @DrawableRes
        final int circleBackgroundRes;
        @DrawableRes
        final int iconRes;
        final float cellAlpha;

        StreakDayState(
                @DrawableRes int cellBackgroundRes,
                int labelColorRes,
                @DrawableRes int circleBackgroundRes,
                @DrawableRes int iconRes,
                float cellAlpha
        ) {
            this.cellBackgroundRes = cellBackgroundRes;
            this.labelColorRes = labelColorRes;
            this.circleBackgroundRes = circleBackgroundRes;
            this.iconRes = iconRes;
            this.cellAlpha = cellAlpha;
        }

        static StreakDayState forDayIndex(int dayIndex) {
            if (dayIndex == TODAY_DAY_INDEX) {
                return TODAY;
            }
            return dayIndex > TODAY_DAY_INDEX ? UPCOMING : COMPLETED;
        }
    }

    private enum DueCardVariant {
        FRAGILE_DUE,
        GAP_REPAIR,
        CONSOLIDATED
    }

    private static final class DueCardSpec {
        @StringRes
        final int codeRes;
        @StringRes
        final int cycleRes;
        @StringRes
        final int titleRes;
        @StringRes
        final int descRes;
        @StringRes
        final int statusRes;
        @StringRes
        final int timeRes;
        @StringRes
        final int ctaRes;
        @DrawableRes
        final int ctaIconRes;
        final DueCardVariant variant;

        private DueCardSpec(
                @StringRes int codeRes,
                @StringRes int cycleRes,
                @StringRes int titleRes,
                @StringRes int descRes,
                @StringRes int statusRes,
                @StringRes int timeRes,
                @StringRes int ctaRes,
                @DrawableRes int ctaIconRes,
                @NonNull DueCardVariant variant
        ) {
            this.codeRes = codeRes;
            this.cycleRes = cycleRes;
            this.titleRes = titleRes;
            this.descRes = descRes;
            this.statusRes = statusRes;
            this.timeRes = timeRes;
            this.ctaRes = ctaRes;
            this.ctaIconRes = ctaIconRes;
            this.variant = variant;
        }

        static DueCardSpec fragile(
                @StringRes int codeRes,
                @StringRes int cycleRes,
                @StringRes int titleRes,
                @StringRes int descRes,
                @StringRes int statusRes,
                @StringRes int timeRes,
                @StringRes int ctaRes,
                @DrawableRes int ctaIconRes
        ) {
            return new DueCardSpec(
                    codeRes, cycleRes, titleRes, descRes, statusRes, timeRes, ctaRes,
                    ctaIconRes, DueCardVariant.FRAGILE_DUE
            );
        }

        static DueCardSpec gap(
                @StringRes int codeRes,
                @StringRes int cycleRes,
                @StringRes int titleRes,
                @StringRes int descRes,
                @StringRes int statusRes,
                @StringRes int timeRes,
                @StringRes int ctaRes,
                @DrawableRes int ctaIconRes
        ) {
            return new DueCardSpec(
                    codeRes, cycleRes, titleRes, descRes, statusRes, timeRes, ctaRes,
                    ctaIconRes, DueCardVariant.GAP_REPAIR
            );
        }

        static DueCardSpec consolidated(
                @StringRes int codeRes,
                @StringRes int cycleRes,
                @StringRes int titleRes,
                @StringRes int descRes,
                @StringRes int statusRes,
                @StringRes int nextReviewRes,
                @StringRes int ctaRes
        ) {
            return new DueCardSpec(
                    codeRes, cycleRes, titleRes, descRes, statusRes, nextReviewRes, ctaRes,
                    0, DueCardVariant.CONSOLIDATED
            );
        }
    }

    private AppHeaderView headerTopBar;
    private LinearLayout layoutStreakDays;
    private LinearLayout layoutDueCards;
    private LinearLayout layoutWeakConcepts;
    private TextView tvStreakGoal;
    private TextView tvStreakSubtitle;
    private TextView tvDueBadgeCount;
    private TextView tvRetentionValue;
    private AppPreferences appPreferences;
    private AuthRepository authRepository;
    private AnalyticsRepository analyticsRepository;

    public ReviewAnalyticsFragment() {
        super(R.layout.fragment_review_analytics);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        appPreferences = new AppPreferences(requireContext().getApplicationContext());
        authRepository = AuthRepository.get(requireContext().getApplicationContext());
        analyticsRepository = new AnalyticsRepository(requireContext().getApplicationContext());

        headerTopBar = view.findViewById(R.id.headerTopBar);
        layoutStreakDays = view.findViewById(R.id.layoutStreakDays);
        layoutDueCards = view.findViewById(R.id.layoutDueCards);
        layoutWeakConcepts = view.findViewById(R.id.layoutWeakConcepts);
        tvStreakGoal = view.findViewById(R.id.tvStreakGoal);
        tvStreakSubtitle = view.findViewById(R.id.tvStreakSubtitle);
        tvDueBadgeCount = view.findViewById(R.id.tvDueBadgeCount);
        tvRetentionValue = view.findViewById(R.id.tvRetentionValue);

        if (appPreferences.isGuestSelected()) {
            renderStreakDays();
            renderDueCards();
            renderWeakConcepts();
        } else {
            // The API supplies totals, not per-day streak history or concept due-card details.
            tvStreakGoal.setText(R.string.remote_data_pending);
            tvStreakSubtitle.setText(R.string.remote_data_pending);
            tvDueBadgeCount.setText(R.string.remote_data_pending);
            tvRetentionValue.setText(R.string.remote_data_pending);
            TextView notice = new TextView(requireContext());
            notice.setText(R.string.analytics_due_details_notice);
            notice.setTextColor(ContextCompat.getColor(requireContext(), R.color.lg_text_secondary));
            layoutDueCards.addView(notice);
        }
        setupListeners(view);
        loadRemoteAnalytics();
    }

    @Override
    public void onResume() {
        super.onResume();
        loadRemoteAnalytics();
    }

    private void setupListeners(@NonNull View view) {
        ProfileAvatarStorage.bindHeaderOnResume(getViewLifecycleOwner(), headerTopBar);
        headerTopBar.setOnActionClickListener(v -> GlobalSearchDialog.show(
                requireContext(),
                (subjectId, subjectName) -> MainActivity.withHost(
                        this, host -> host.openKnowledgeGraph(subjectId, subjectName))
        ));
        BottomNavHelper.bindFragmentProfileAvatar(this, headerTopBar);

        view.findViewById(R.id.btnOpenSchedule).setOnClickListener(v -> openSpacedRepetition());
        view.findViewById(R.id.btnQuickCreateFlashcard).setOnClickListener(v ->
                MainActivity.withHost(this, MainActivity::openCreateFlashcard));
        view.findViewById(R.id.btnQuickAiTutor).setOnClickListener(v -> openAiTutor());
        view.findViewById(R.id.btnExportPdf).setOnClickListener(v -> MainActivity.showPreviewNotice(this, v));
        view.findViewById(R.id.btnExportOptions).setOnClickListener(v -> MainActivity.showPreviewNotice(this, v));
    }

    private void renderStreakDays() {
        layoutStreakDays.removeAllViews();
        float density = getResources().getDisplayMetrics().density;
        for (int dayIndex = 0; dayIndex < STREAK_DAY_LABELS.length; dayIndex++) {
            StreakDayState state = StreakDayState.forDayIndex(dayIndex);
            layoutStreakDays.addView(
                    createStreakDayCell(dayIndex, STREAK_DAY_LABELS[dayIndex], state, density));
        }
    }

    @NonNull
    private LinearLayout createStreakDayCell(
            int dayIndex,
            @StringRes int labelRes,
            @NonNull StreakDayState state,
            float density
    ) {
        LinearLayout cell = new LinearLayout(requireContext());
        LinearLayout.LayoutParams cellParams = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        if (dayIndex > 0) {
            cellParams.setMarginStart(Math.round(STREAK_CELL_GAP_DP * density));
        }
        cell.setLayoutParams(cellParams);
        cell.setOrientation(LinearLayout.VERTICAL);
        cell.setGravity(Gravity.CENTER_HORIZONTAL);
        int padV = Math.round(STREAK_CELL_PADDING_V_DP * density);
        cell.setPadding(0, padV, 0, padV);
        cell.setBackgroundResource(state.cellBackgroundRes);
        cell.setAlpha(state.cellAlpha);

        TextView tvDay = new TextView(requireContext());
        tvDay.setText(labelRes);
        tvDay.setTextSize(STREAK_DAY_TEXT_SP);
        tvDay.setTextColor(ContextCompat.getColor(requireContext(), state.labelColorRes));
        cell.addView(tvDay);

        cell.addView(createStreakCircleBadge(labelRes, state, density));
        return cell;
    }

    @NonNull
    private FrameLayout createStreakCircleBadge(
            @StringRes int labelRes,
            @NonNull StreakDayState state,
            float density
    ) {
        int circleSize = Math.round(STREAK_CIRCLE_SIZE_DP * density);
        int iconSize = Math.round(STREAK_ICON_SIZE_DP * density);

        FrameLayout circle = new FrameLayout(requireContext());
        LinearLayout.LayoutParams circleParams = new LinearLayout.LayoutParams(circleSize, circleSize);
        circleParams.topMargin = Math.round(STREAK_ICON_TOP_MARGIN_DP * density);
        circle.setLayoutParams(circleParams);
        circle.setBackgroundResource(state.circleBackgroundRes);

        ImageView icon = new ImageView(requireContext());
        FrameLayout.LayoutParams iconParams = new FrameLayout.LayoutParams(iconSize, iconSize);
        iconParams.gravity = Gravity.CENTER;
        icon.setLayoutParams(iconParams);
        icon.setImageResource(state.iconRes);
        icon.setContentDescription(getString(labelRes));
        circle.addView(icon);
        return circle;
    }

    private void renderDueCards() {
        layoutDueCards.removeAllViews();
        LayoutInflater inflater = LayoutInflater.from(requireContext());
        List<DueCardSpec> specs = Arrays.asList(
                DueCardSpec.fragile(
                        R.string.review_due1_code,
                        R.string.review_due1_cycle,
                        R.string.review_due1_title,
                        R.string.review_due1_desc,
                        R.string.review_due1_status,
                        R.string.review_due1_time,
                        R.string.review_due1_cta,
                        R.drawable.ic_bolt
                ),
                DueCardSpec.gap(
                        R.string.review_due2_code,
                        R.string.review_due2_cycle,
                        R.string.review_due2_title,
                        R.string.review_due2_desc,
                        R.string.review_due2_status,
                        R.string.review_due2_time,
                        R.string.review_due2_cta,
                        R.drawable.ic_wand_fix
                ),
                DueCardSpec.consolidated(
                        R.string.review_due3_code,
                        R.string.review_due3_cycle,
                        R.string.review_due3_title,
                        R.string.review_due3_desc,
                        R.string.review_due3_status,
                        R.string.review_due3_next,
                        R.string.review_due3_cta
                )
        );
        for (DueCardSpec spec : specs) {
            layoutDueCards.addView(createDueCard(inflater, spec));
        }
    }

    @NonNull
    private View createDueCard(@NonNull LayoutInflater inflater, @NonNull DueCardSpec spec) {
        View card = inflater.inflate(R.layout.item_review_due_card, layoutDueCards, false);
        ((TextView) card.findViewById(R.id.tvDueSubjectCode)).setText(spec.codeRes);
        ((TextView) card.findViewById(R.id.tvDueCycle)).setText(spec.cycleRes);
        ((TextView) card.findViewById(R.id.tvDueTitle)).setText(spec.titleRes);
        ((TextView) card.findViewById(R.id.tvDueDesc)).setText(spec.descRes);
        ((TextView) card.findViewById(R.id.tvDueTime)).setText(spec.timeRes);
        ((TextView) card.findViewById(R.id.tvDueStatus)).setText(spec.statusRes);

        switch (spec.variant) {
            case FRAGILE_DUE:
                bindActionableDueCard(
                        card,
                        spec,
                        R.drawable.bg_pill_fragile,
                        R.drawable.bg_dot_fragile_dark,
                        R.color.lg_fragile_text,
                        v -> openSpacedRepetition()
                );
                break;
            case GAP_REPAIR:
                bindActionableDueCard(
                        card,
                        spec,
                        R.drawable.bg_pill_gap,
                        R.drawable.bg_dot_gap,
                        R.color.lg_gap_text,
                        v -> openAiTutor()
                );
                break;
            case CONSOLIDATED:
                bindConsolidatedDueCard(card);
                break;
        }
        return card;
    }

    private void bindActionableDueCard(
            @NonNull View card,
            @NonNull DueCardSpec spec,
            @DrawableRes int badgeBgRes,
            @DrawableRes int dotBgRes,
            int statusTextColorRes,
            @NonNull View.OnClickListener ctaClickListener
    ) {
        card.findViewById(R.id.badgeDueStatus).setBackgroundResource(badgeBgRes);
        card.findViewById(R.id.dotDueStatus).setBackgroundResource(dotBgRes);
        ((TextView) card.findViewById(R.id.tvDueStatus))
                .setTextColor(ContextCompat.getColor(requireContext(), statusTextColorRes));
        ((TextView) card.findViewById(R.id.tvDueCtaText)).setText(spec.ctaRes);
        ((ImageView) card.findViewById(R.id.ivDueCtaIcon)).setImageResource(spec.ctaIconRes);
        card.findViewById(R.id.btnDuePrimaryCta).setOnClickListener(ctaClickListener);
    }

    private void bindConsolidatedDueCard(@NonNull View card) {
        card.setAlpha(CONSOLIDATED_CARD_ALPHA);
        card.findViewById(R.id.badgeDueStatus).setBackgroundResource(R.drawable.bg_pill_mastered);
        card.findViewById(R.id.dotDueStatus).setVisibility(View.GONE);
        card.findViewById(R.id.ivDueStatus).setVisibility(View.VISIBLE);
        ((TextView) card.findViewById(R.id.tvDueStatus))
                .setTextColor(ContextCompat.getColor(requireContext(), R.color.lg_mastered));
        card.findViewById(R.id.ivDueTime).setVisibility(View.GONE);
        card.findViewById(R.id.btnDuePrimaryCta).setVisibility(View.GONE);
        View linkCta = card.findViewById(R.id.btnDueLinkCta);
        linkCta.setVisibility(View.VISIBLE);
        linkCta.setOnClickListener(v -> MainActivity.showPreviewNotice(this, v));
    }

    private void renderWeakConcepts() {
        layoutWeakConcepts.removeAllViews();
        LayoutInflater inflater = LayoutInflater.from(requireContext());
        addWeakRow(inflater, R.string.review_weak1_pct, R.string.review_weak1_title, R.string.review_weak1_root, true);
        addWeakRow(inflater, R.string.review_weak2_pct, R.string.review_weak2_title, R.string.review_weak2_root, false);
        addWeakRow(inflater, R.string.review_weak3_pct, R.string.review_weak3_title, R.string.review_weak3_root, false);
    }

    private void loadRemoteAnalytics() {
        if (appPreferences == null || authRepository == null || analyticsRepository == null
                || appPreferences.isGuestSelected() || !authRepository.hasSession()) {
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
            if (tvDueBadgeCount != null) {
                tvDueBadgeCount.setText(String.valueOf(overview.dueReviewsCount));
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

    private void addWeakRow(
            @NonNull LayoutInflater inflater,
            @StringRes int pctRes,
            @StringRes int titleRes,
            @StringRes int rootRes,
            boolean isCritical
    ) {
        View row = inflater.inflate(R.layout.item_review_weak_concept, layoutWeakConcepts, false);
        TextView tvPct = row.findViewById(R.id.tvWeakPct);
        tvPct.setText(pctRes);
        tvPct.setBackgroundResource(isCritical ? R.drawable.bg_circle_gap : R.drawable.bg_circle_fragile);
        tvPct.setTextColor(ContextCompat.getColor(requireContext(),
                isCritical ? R.color.lg_gap_text : R.color.lg_fragile_text));
        ((TextView) row.findViewById(R.id.tvWeakTitle)).setText(titleRes);
        ((TextView) row.findViewById(R.id.tvWeakRoot)).setText(rootRes);
        row.findViewById(R.id.btnWeakPractice).setOnClickListener(v -> MainActivity.showPreviewNotice(this, v));
        layoutWeakConcepts.addView(row);
    }

    private void openSpacedRepetition() {
        MainActivity.withHost(this, MainActivity::openSpacedRepetition);
    }

    private void openAiTutor() {
        MainActivity.withHost(this, MainActivity::openAiTutor);
    }

    @Override
    public void onDestroyView() {
        headerTopBar = null;
        layoutStreakDays = null;
        layoutDueCards = null;
        layoutWeakConcepts = null;
        tvStreakGoal = null;
        tvStreakSubtitle = null;
        tvDueBadgeCount = null;
        tvRetentionValue = null;
        super.onDestroyView();
    }
}
