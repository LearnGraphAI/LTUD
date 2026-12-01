package com.example.ltud.feature.subjects;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.ColorRes;
import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.example.ltud.R;
import com.example.ltud.feature.home.MainActivity;
import com.google.android.material.progressindicator.LinearProgressIndicator;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

public final class SubjectsFragment extends Fragment {

    private static final String STATE_SELECTED_CODE = "state_selected_code";
    private static final String STATE_SORT_COVERAGE = "state_sort_coverage";
    private static final String STATE_DETAIL_TAB = "state_detail_tab";

    private static final class SubjectItem {
        final String code;
        final int titleRes;
        final int credits;
        final int gaps;
        final int lectures;
        final int coverage;
        final int iconRes;
        final int iconBgRes;
        final int accentColorRes;
        final boolean masteredStyle;

        SubjectItem(String code, @StringRes int titleRes, int credits, int gaps, int lectures,
                    int coverage, @DrawableRes int iconRes, @DrawableRes int iconBgRes,
                    @ColorRes int accentColorRes, boolean masteredStyle) {
            this.code = code;
            this.titleRes = titleRes;
            this.credits = credits;
            this.gaps = gaps;
            this.lectures = lectures;
            this.coverage = coverage;
            this.iconRes = iconRes;
            this.iconBgRes = iconBgRes;
            this.accentColorRes = accentColorRes;
            this.masteredStyle = masteredStyle;
        }
    }

    private View root;
    private LinearLayout layoutSubjectsList;
    private LinearLayout layoutSlidesContainer;
    private TextView tvSubjectCountBadge;
    private TextView tvSubjectsEmpty;
    private TextView tvSelectedSubjectName;
    private TextView btnSortSubjects;
    private EditText edtSubjectSearch;

    private View tabSlides;
    private View tabGraph;
    private View tabHistory;
    private TextView tvTabSlides;
    private TextView tvTabGraph;
    private TextView tvTabHistory;
    private View layoutTabSlides;
    private View layoutTabGraph;
    private View layoutTabHistory;

    private final List<SubjectItem> allSubjects = new ArrayList<>();
    private String selectedSubjectCode = "CS202";
    private boolean sortByCoverage = false;
    private int detailTabIndex = 0;

    public SubjectsFragment() {
        super(R.layout.fragment_subjects);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        root = view;

        if (savedInstanceState != null) {
            selectedSubjectCode = savedInstanceState.getString(STATE_SELECTED_CODE, "CS202");
            sortByCoverage = savedInstanceState.getBoolean(STATE_SORT_COVERAGE, false);
            detailTabIndex = savedInstanceState.getInt(STATE_DETAIL_TAB, 0);
        }

        initSubjectsData();
        bindViews(view);
        setupListeners(view);
        renderSubjects();
        renderSlides();
        selectDetailTab(detailTabIndex);
    }

    private void initSubjectsData() {
        allSubjects.clear();
        allSubjects.add(new SubjectItem("CS202", R.string.subject_cs202_name, 4, 3, 18, 78,
                R.drawable.ic_subject_dsa, R.drawable.bg_lg_icon_box_primary, R.color.lg_primary, false));
        allSubjects.add(new SubjectItem("MATH204", R.string.subject_math204_name, 3, 1, 14, 92,
                R.drawable.ic_subject_math, R.drawable.bg_lg_icon_box_mastered, R.color.lg_mastered, true));
        allSubjects.add(new SubjectItem("CS201", R.string.subject_cs201_name, 4, 5, 22, 64,
                R.drawable.ic_subject_cpu, R.drawable.bg_lg_icon_box_fragile, R.color.lg_fragile_text, false));
        allSubjects.add(new SubjectItem("CS301", R.string.subject_cs301_name, 3, 2, 16, 85,
                R.drawable.ic_subject_db, R.drawable.bg_lg_icon_box_blue, R.color.lg_primary, false));
    }

    private void bindViews(@NonNull View view) {
        TextView tvTopBarTitle = view.findViewById(R.id.tvTopBarTitle);
        tvTopBarTitle.setText(R.string.subjects_title);

        layoutSubjectsList = view.findViewById(R.id.layoutSubjectsList);
        layoutSlidesContainer = view.findViewById(R.id.layoutSlidesContainer);
        tvSubjectCountBadge = view.findViewById(R.id.tvSubjectCountBadge);
        tvSubjectsEmpty = view.findViewById(R.id.tvSubjectsEmpty);
        tvSelectedSubjectName = view.findViewById(R.id.tvSelectedSubjectName);
        btnSortSubjects = view.findViewById(R.id.btnSortSubjects);
        edtSubjectSearch = view.findViewById(R.id.edtSubjectSearch);

        tabSlides = view.findViewById(R.id.tabSlides);
        tabGraph = view.findViewById(R.id.tabGraph);
        tabHistory = view.findViewById(R.id.tabHistory);
        tvTabSlides = view.findViewById(R.id.tvTabSlides);
        tvTabGraph = view.findViewById(R.id.tvTabGraph);
        tvTabHistory = view.findViewById(R.id.tvTabHistory);
        layoutTabSlides = view.findViewById(R.id.layoutTabSlides);
        layoutTabGraph = view.findViewById(R.id.layoutTabGraph);
        layoutTabHistory = view.findViewById(R.id.layoutTabHistory);
    }

    private void setupListeners(@NonNull View view) {
        view.findViewById(R.id.btnTopBarSearch).setOnClickListener(v -> edtSubjectSearch.requestFocus());
        view.findViewById(R.id.btnTopBarAvatar).setOnClickListener(v -> openProfile());
        view.findViewById(R.id.btnSemesterPicker).setOnClickListener(v -> showPreviewNotice(v));
        view.findViewById(R.id.btnSubjectFilter).setOnClickListener(v -> showPreviewNotice(v));
        view.findViewById(R.id.btnSyncAi).setOnClickListener(v -> showPreviewNotice(v));
        view.findViewById(R.id.btnUploadSlide).setOnClickListener(v -> showPreviewNotice(v));
        view.findViewById(R.id.fabAddSubject).setOnClickListener(v -> showPreviewNotice(v));

        view.findViewById(R.id.btnOpenFullGraph).setOnClickListener(v -> openGraph());
        view.findViewById(R.id.btnOpenGraphFromTab).setOnClickListener(v -> openGraph());

        btnSortSubjects.setOnClickListener(v -> {
            sortByCoverage = !sortByCoverage;
            btnSortSubjects.setText(sortByCoverage ? R.string.subjects_sort_default : R.string.subjects_sort_progress);
            renderSubjects();
        });

        edtSubjectSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                renderSubjects();
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        tabSlides.setOnClickListener(v -> selectDetailTab(0));
        tabGraph.setOnClickListener(v -> selectDetailTab(1));
        tabHistory.setOnClickListener(v -> selectDetailTab(2));
    }

    private void renderSubjects() {
        if (root == null) return;
        String query = edtSubjectSearch.getText().toString().trim().toLowerCase(Locale.ROOT);
        List<SubjectItem> filtered = new ArrayList<>();
        for (SubjectItem item : allSubjects) {
            String title = getString(item.titleRes).toLowerCase(Locale.ROOT);
            if (query.isEmpty() || title.contains(query) || item.code.toLowerCase(Locale.ROOT).contains(query)) {
                filtered.add(item);
            }
        }
        if (sortByCoverage) {
            Collections.sort(filtered, Comparator.comparingInt((SubjectItem s) -> s.coverage).reversed());
        }

        tvSubjectCountBadge.setText(String.valueOf(filtered.size()));
        layoutSubjectsList.removeAllViews();
        tvSubjectsEmpty.setVisibility(filtered.isEmpty() ? View.VISIBLE : View.GONE);

        LayoutInflater inflater = LayoutInflater.from(requireContext());
        for (SubjectItem item : filtered) {
            View card = inflater.inflate(R.layout.item_subject_card, layoutSubjectsList, false);
            boolean isSelected = item.code.equals(selectedSubjectCode);
            card.setBackgroundResource(isSelected ? R.drawable.bg_lg_card_selected : R.drawable.bg_lg_card_outlined);

            FrameLayoutHelper.bindSubjectCard(this, card, item);
            card.setOnClickListener(v -> {
                selectedSubjectCode = item.code;
                tvSelectedSubjectName.setText(item.titleRes);
                renderSubjects();
            });
            layoutSubjectsList.addView(card);
        }
    }

    private void renderSlides() {
        layoutSlidesContainer.removeAllViews();
        LayoutInflater inflater = LayoutInflater.from(requireContext());

        addSlideRow(inflater, R.string.subjects_slide_1_title, 38, 32, 2, true);
        addSlideRow(inflater, R.string.subjects_slide_2_title, 45, 28, 1, true);
        addSlideRow(inflater, R.string.subjects_slide_3_title, 52, 0, 0, false);
    }

    private void addSlideRow(LayoutInflater inflater, @StringRes int titleRes, int pages,
                             int concepts, int gaps, boolean completed) {
        View row = inflater.inflate(R.layout.item_subject_slide, layoutSlidesContainer, false);
        TextView tvTitle = row.findViewById(R.id.tvSlideTitle);
        TextView tvMeta = row.findViewById(R.id.tvSlideMeta);
        View badge = row.findViewById(R.id.badgeSlideStatus);
        ImageView ivStatus = row.findViewById(R.id.ivSlideStatus);
        TextView tvStatus = row.findViewById(R.id.tvSlideStatus);
        TextView tvGapCount = row.findViewById(R.id.tvSlideGapCount);
        View iconBox = row.findViewById(R.id.boxSlideIcon);
        ImageView ivIcon = row.findViewById(R.id.ivSlideIcon);

        tvTitle.setText(titleRes);
        if (completed) {
            String meta = getString(R.string.subjects_slide_pages_format, pages) + " • "
                    + getString(R.string.subjects_slide_concepts_format, concepts);
            tvMeta.setText(meta);
            tvMeta.setTextColor(ContextCompat.getColor(requireContext(), R.color.lg_mastered));
            badge.setBackgroundResource(R.drawable.bg_lg_pill_mastered_soft);
            ivStatus.setImageResource(R.drawable.ic_check_circle);
            tvStatus.setText(R.string.subjects_slide_status_done);
            tvStatus.setTextColor(ContextCompat.getColor(requireContext(), R.color.lg_mastered));
            tvGapCount.setText(getString(R.string.subjects_gaps_format, gaps));
            tvGapCount.setTextColor(ContextCompat.getColor(requireContext(), R.color.lg_gap));
            iconBox.setBackgroundResource(R.drawable.bg_lg_icon_box_primary);
            ivIcon.setImageResource(R.drawable.ic_pdf_doc);
        } else {
            String meta = getString(R.string.subjects_slide_pages_format, pages) + " • "
                    + getString(R.string.subjects_slide_extracting);
            tvMeta.setText(meta);
            tvMeta.setTextColor(ContextCompat.getColor(requireContext(), R.color.lg_primary));
            badge.setBackgroundResource(R.drawable.bg_lg_pill_primary_soft);
            ivStatus.setImageResource(R.drawable.ic_ai_sync);
            tvStatus.setText(R.string.subjects_slide_status_reading);
            tvStatus.setTextColor(ContextCompat.getColor(requireContext(), R.color.lg_primary));
            tvGapCount.setText(R.string.subjects_slide_unchecked);
            tvGapCount.setTextColor(ContextCompat.getColor(requireContext(), R.color.lg_text_secondary));
            iconBox.setBackgroundResource(R.drawable.bg_lg_pill_info);
            ivIcon.setImageResource(R.drawable.ic_media_play_doc);
        }
        layoutSlidesContainer.addView(row);
    }

    private void selectDetailTab(int index) {
        detailTabIndex = index;
        tabSlides.setBackgroundResource(index == 0 ? R.drawable.bg_lg_segmented_selected : 0);
        tabGraph.setBackgroundResource(index == 1 ? R.drawable.bg_lg_segmented_selected : 0);
        tabHistory.setBackgroundResource(index == 2 ? R.drawable.bg_lg_segmented_selected : 0);

        int activeColor = ContextCompat.getColor(requireContext(), R.color.lg_primary);
        int inactiveColor = ContextCompat.getColor(requireContext(), R.color.lg_text_secondary);
        tvTabSlides.setTextColor(index == 0 ? activeColor : inactiveColor);
        tvTabGraph.setTextColor(index == 1 ? activeColor : inactiveColor);
        tvTabHistory.setTextColor(index == 2 ? activeColor : inactiveColor);

        layoutTabSlides.setVisibility(index == 0 ? View.VISIBLE : View.GONE);
        layoutTabGraph.setVisibility(index == 1 ? View.VISIBLE : View.GONE);
        layoutTabHistory.setVisibility(index == 2 ? View.VISIBLE : View.GONE);
    }

    private void openGraph() {
        if (getActivity() instanceof MainActivity) {
            ((MainActivity) getActivity()).openKnowledgeGraph(tvSelectedSubjectName.getText().toString());
        }
    }

    private void openProfile() {
        if (getActivity() instanceof MainActivity) {
            ((MainActivity) getActivity()).selectTab(R.id.nav_profile);
        }
    }

    private void showPreviewNotice(@NonNull View anchor) {
        if (getActivity() instanceof MainActivity) {
            ((MainActivity) getActivity()).showUiPreviewNotice(anchor);
        }
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(STATE_SELECTED_CODE, selectedSubjectCode);
        outState.putBoolean(STATE_SORT_COVERAGE, sortByCoverage);
        outState.putInt(STATE_DETAIL_TAB, detailTabIndex);
    }

    @Override
    public void onDestroyView() {
        root = null;
        layoutSubjectsList = null;
        layoutSlidesContainer = null;
        tvSubjectCountBadge = null;
        tvSubjectsEmpty = null;
        tvSelectedSubjectName = null;
        btnSortSubjects = null;
        edtSubjectSearch = null;
        tabSlides = null;
        tabGraph = null;
        tabHistory = null;
        tvTabSlides = null;
        tvTabGraph = null;
        tvTabHistory = null;
        layoutTabSlides = null;
        layoutTabGraph = null;
        layoutTabHistory = null;
        super.onDestroyView();
    }

    private static final class FrameLayoutHelper {
        static void bindSubjectCard(Fragment fragment, View card, SubjectItem item) {
            View iconBox = card.findViewById(R.id.boxSubjectIcon);
            ImageView ivIcon = card.findViewById(R.id.ivSubjectIcon);
            TextView tvCode = card.findViewById(R.id.tvSubjectCode);
            TextView tvCredits = card.findViewById(R.id.tvSubjectCredits);
            TextView tvTitle = card.findViewById(R.id.tvSubjectTitle);
            TextView tvGaps = card.findViewById(R.id.tvSubjectGaps);
            TextView tvLectures = card.findViewById(R.id.tvSubjectLectures);
            ImageView ivCoverage = card.findViewById(R.id.ivCoverageIcon);
            TextView tvCoverage = card.findViewById(R.id.tvSubjectCoverage);
            LinearProgressIndicator progress = card.findViewById(R.id.progressSubjectCoverage);

            iconBox.setBackgroundResource(item.iconBgRes);
            ivIcon.setImageResource(item.iconRes);
            tvCode.setText(item.code);
            tvCode.setTextColor(ContextCompat.getColor(fragment.requireContext(), item.accentColorRes));
            tvCredits.setText(fragment.getString(R.string.subjects_credits_format, item.credits));
            tvTitle.setText(item.titleRes);
            tvGaps.setText(fragment.getString(R.string.subjects_gaps_format, item.gaps));
            tvLectures.setText(fragment.getString(R.string.subjects_lectures_format, item.lectures));
            tvCoverage.setText(fragment.getString(R.string.subjects_coverage_format, item.coverage));

            int progressColor = ContextCompat.getColor(fragment.requireContext(),
                    item.masteredStyle ? R.color.lg_mastered : R.color.lg_primary_accent);
            int trackColor = ContextCompat.getColor(fragment.requireContext(), R.color.lg_surface_pill_info);
            tvCoverage.setTextColor(progressColor);
            ivCoverage.setImageResource(item.masteredStyle ? R.drawable.ic_check_circle : R.drawable.ic_chart_bar);
            progress.setIndicatorColor(progressColor);
            progress.setTrackColor(trackColor);
            progress.setProgress(item.coverage);
        }
    }
}
