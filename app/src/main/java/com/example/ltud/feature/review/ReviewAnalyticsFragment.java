package com.example.ltud.feature.review;

import android.os.Bundle;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.example.ltud.R;
import com.example.ltud.feature.home.MainActivity;

public final class ReviewAnalyticsFragment extends Fragment {

    private View root;
    private LinearLayout layoutStreakDays;
    private LinearLayout layoutDueCards;
    private LinearLayout layoutWeakConcepts;

    public ReviewAnalyticsFragment() {
        super(R.layout.fragment_review_analytics);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        root = view;

        TextView tvTopBarTitle = view.findViewById(R.id.tvTopBarTitle);
        tvTopBarTitle.setText(R.string.review_title);

        layoutStreakDays = view.findViewById(R.id.layoutStreakDays);
        layoutDueCards = view.findViewById(R.id.layoutDueCards);
        layoutWeakConcepts = view.findViewById(R.id.layoutWeakConcepts);

        renderStreakDays();
        renderDueCards();
        renderWeakConcepts();
        setupListeners(view);
    }

    private void setupListeners(@NonNull View view) {
        view.findViewById(R.id.btnTopBarSearch).setOnClickListener(v -> showPreviewNotice(v));
        view.findViewById(R.id.btnTopBarAvatar).setOnClickListener(v -> {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).selectTab(R.id.nav_profile);
            }
        });
        view.findViewById(R.id.btnOpenSchedule).setOnClickListener(v -> {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).openSpacedRepetition();
            }
        });
        view.findViewById(R.id.btnQuickCreateFlashcard).setOnClickListener(v -> {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).openCreateFlashcard();
            }
        });
        view.findViewById(R.id.btnExportPdf).setOnClickListener(v -> showPreviewNotice(v));
        view.findViewById(R.id.btnExportOptions).setOnClickListener(v -> showPreviewNotice(v));
    }

    private void renderStreakDays() {
        layoutStreakDays.removeAllViews();
        int[] dayLabels = {
                R.string.review_day_mon, R.string.review_day_tue, R.string.review_day_wed,
                R.string.review_day_thu, R.string.review_day_today, R.string.review_day_sat,
                R.string.review_day_sun
        };
        float density = getResources().getDisplayMetrics().density;
        int circleSize = Math.round(24 * density);
        int iconSize = Math.round(12 * density);

        for (int i = 0; i < dayLabels.length; i++) {
            LinearLayout cell = new LinearLayout(requireContext());
            LinearLayout.LayoutParams cellParams = new LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            if (i > 0) {
                cellParams.setMarginStart(Math.round(6 * density));
            }
            cell.setLayoutParams(cellParams);
            cell.setOrientation(LinearLayout.VERTICAL);
            cell.setGravity(Gravity.CENTER_HORIZONTAL);
            int padV = Math.round(8 * density);
            cell.setPadding(0, padV, 0, padV);

            boolean isToday = i == 4;
            boolean isFuture = i >= 5;
            cell.setBackgroundResource(isToday ? R.drawable.bg_lg_icon_box_primary : R.drawable.bg_lg_card_subtle);
            if (isFuture) {
                cell.setAlpha(0.6f);
            }

            TextView tvDay = new TextView(requireContext());
            tvDay.setText(dayLabels[i]);
            tvDay.setTextSize(11f);
            tvDay.setTextColor(ContextCompat.getColor(requireContext(),
                    isToday ? R.color.lg_on_primary_container : R.color.lg_text_secondary));
            cell.addView(tvDay);

            FrameLayout circle = new FrameLayout(requireContext());
            LinearLayout.LayoutParams circleParams = new LinearLayout.LayoutParams(circleSize, circleSize);
            circleParams.topMargin = Math.round(4 * density);
            circle.setLayoutParams(circleParams);
            circle.setBackgroundResource(isToday
                    ? R.drawable.bg_lg_circle_primary
                    : (isFuture ? R.drawable.bg_lg_circle_pill : R.drawable.bg_lg_circle_mastered));

            ImageView icon = new ImageView(requireContext());
            FrameLayout.LayoutParams iconParams = new FrameLayout.LayoutParams(iconSize, iconSize);
            iconParams.gravity = Gravity.CENTER;
            icon.setLayoutParams(iconParams);
            icon.setImageResource(isToday ? R.drawable.ic_play : (isFuture ? R.drawable.ic_lock : R.drawable.ic_check));
            icon.setContentDescription(getString(dayLabels[i]));
            circle.addView(icon);

            cell.addView(circle);
            layoutStreakDays.addView(cell);
        }
    }

    private void renderDueCards() {
        layoutDueCards.removeAllViews();
        LayoutInflater inflater = LayoutInflater.from(requireContext());

        addDueCard(inflater, R.string.review_due1_code, R.string.review_due1_cycle,
                R.string.review_due1_title, R.string.review_due1_desc, R.string.review_due1_status,
                R.string.review_due1_time, R.string.review_due1_cta, R.drawable.ic_bolt, 0);

        addDueCard(inflater, R.string.review_due2_code, R.string.review_due2_cycle,
                R.string.review_due2_title, R.string.review_due2_desc, R.string.review_due2_status,
                R.string.review_due2_time, R.string.review_due2_cta, R.drawable.ic_wand_fix, 1);

        addDueCard(inflater, R.string.review_due3_code, R.string.review_due3_cycle,
                R.string.review_due3_title, R.string.review_due3_desc, R.string.review_due3_status,
                R.string.review_due3_next, R.string.review_due3_cta, 0, 2);
    }

    private void addDueCard(LayoutInflater inflater, @StringRes int codeRes, @StringRes int cycleRes,
                            @StringRes int titleRes, @StringRes int descRes, @StringRes int statusRes,
                            @StringRes int timeRes, @StringRes int ctaRes, int ctaIconRes, int mode) {
        View card = inflater.inflate(R.layout.item_review_due_card, layoutDueCards, false);
        ((TextView) card.findViewById(R.id.tvDueSubjectCode)).setText(codeRes);
        ((TextView) card.findViewById(R.id.tvDueCycle)).setText(cycleRes);
        ((TextView) card.findViewById(R.id.tvDueTitle)).setText(titleRes);
        ((TextView) card.findViewById(R.id.tvDueDesc)).setText(descRes);
        ((TextView) card.findViewById(R.id.tvDueTime)).setText(timeRes);

        View badge = card.findViewById(R.id.badgeDueStatus);
        View dot = card.findViewById(R.id.dotDueStatus);
        ImageView ivStatus = card.findViewById(R.id.ivDueStatus);
        TextView tvStatus = card.findViewById(R.id.tvDueStatus);
        tvStatus.setText(statusRes);

        View primaryCta = card.findViewById(R.id.btnDuePrimaryCta);
        View linkCta = card.findViewById(R.id.btnDueLinkCta);

        if (mode == 0) {
            badge.setBackgroundResource(R.drawable.bg_lg_pill_fragile);
            dot.setBackgroundResource(R.drawable.bg_lg_dot_fragile_dark);
            tvStatus.setTextColor(ContextCompat.getColor(requireContext(), R.color.lg_fragile_text));
            ((TextView) card.findViewById(R.id.tvDueCtaText)).setText(ctaRes);
            ((ImageView) card.findViewById(R.id.ivDueCtaIcon)).setImageResource(ctaIconRes);
            primaryCta.setOnClickListener(v -> openSpacedRepetition());
        } else if (mode == 1) {
            badge.setBackgroundResource(R.drawable.bg_lg_pill_gap);
            dot.setBackgroundResource(R.drawable.bg_lg_dot_gap);
            tvStatus.setTextColor(ContextCompat.getColor(requireContext(), R.color.lg_gap_text));
            ((TextView) card.findViewById(R.id.tvDueCtaText)).setText(ctaRes);
            ((ImageView) card.findViewById(R.id.ivDueCtaIcon)).setImageResource(ctaIconRes);
            primaryCta.setOnClickListener(v -> showPreviewNotice(v));
        } else {
            card.setAlpha(0.92f);
            badge.setBackgroundResource(R.drawable.bg_lg_pill_mastered);
            dot.setVisibility(View.GONE);
            ivStatus.setVisibility(View.VISIBLE);
            tvStatus.setTextColor(ContextCompat.getColor(requireContext(), R.color.lg_mastered));
            card.findViewById(R.id.ivDueTime).setVisibility(View.GONE);
            primaryCta.setVisibility(View.GONE);
            linkCta.setVisibility(View.VISIBLE);
            linkCta.setOnClickListener(v -> showPreviewNotice(v));
        }
        layoutDueCards.addView(card);
    }

    private void renderWeakConcepts() {
        layoutWeakConcepts.removeAllViews();
        LayoutInflater inflater = LayoutInflater.from(requireContext());
        addWeakRow(inflater, R.string.review_weak1_pct, R.string.review_weak1_title, R.string.review_weak1_root, true);
        addWeakRow(inflater, R.string.review_weak2_pct, R.string.review_weak2_title, R.string.review_weak2_root, false);
        addWeakRow(inflater, R.string.review_weak3_pct, R.string.review_weak3_title, R.string.review_weak3_root, false);
    }

    private void addWeakRow(LayoutInflater inflater, @StringRes int pctRes, @StringRes int titleRes,
                            @StringRes int rootRes, boolean isCritical) {
        View row = inflater.inflate(R.layout.item_weak_concept, layoutWeakConcepts, false);
        TextView tvPct = row.findViewById(R.id.tvWeakPct);
        tvPct.setText(pctRes);
        tvPct.setBackgroundResource(isCritical ? R.drawable.bg_lg_circle_gap : R.drawable.bg_lg_circle_fragile);
        tvPct.setTextColor(ContextCompat.getColor(requireContext(),
                isCritical ? R.color.lg_gap_text : R.color.lg_fragile_text));
        ((TextView) row.findViewById(R.id.tvWeakTitle)).setText(titleRes);
        ((TextView) row.findViewById(R.id.tvWeakRoot)).setText(rootRes);
        row.findViewById(R.id.btnWeakPractice).setOnClickListener(v -> showPreviewNotice(v));
        layoutWeakConcepts.addView(row);
    }

    private void openSpacedRepetition() {
        if (getActivity() instanceof MainActivity) {
            ((MainActivity) getActivity()).openSpacedRepetition();
        }
    }

    private void showPreviewNotice(@NonNull View anchor) {
        if (getActivity() instanceof MainActivity) {
            ((MainActivity) getActivity()).showUiPreviewNotice(anchor);
        }
    }

    @Override
    public void onDestroyView() {
        root = null;
        layoutStreakDays = null;
        layoutDueCards = null;
        layoutWeakConcepts = null;
        super.onDestroyView();
    }
}
