package com.example.ltud.feature.subjects;

import android.content.Intent;
import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.transition.TransitionManager;
import android.transition.AutoTransition;
import android.view.LayoutInflater;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.ColorRes;
import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.ColorUtils;
import androidx.core.view.ViewCompat;
import androidx.core.view.accessibility.AccessibilityNodeInfoCompat;
import androidx.fragment.app.Fragment;

import com.example.ltud.R;
import com.example.ltud.core.components.AppHeaderView;
import com.example.ltud.core.components.GlobalSearchDialog;
import com.example.ltud.core.preferences.AppPreferences;
import com.example.ltud.core.ui.FormValidator;
import com.example.ltud.core.ui.SimpleTextWatcher;
import com.example.ltud.data.remote.dto.SubjectDto;
import com.example.ltud.data.remote.dto.SubjectGraphDto;
import com.example.ltud.data.remote.dto.ScanDto;
import com.example.ltud.data.remote.dto.StudySessionDto;
import com.example.ltud.data.remote.dto.StudySessionsPageDto;
import com.example.ltud.core.utils.DateTimeUtils;
import com.example.ltud.data.repository.AuthRepository;
import com.example.ltud.data.repository.GraphRepository;
import com.example.ltud.data.repository.SubjectRepository;
import com.example.ltud.feature.auth.AuthErrorText;
import com.example.ltud.feature.home.BottomNavHelper;
import com.example.ltud.feature.home.MainActivity;
import com.example.ltud.feature.profile.ProfileAvatarStorage;
import com.example.ltud.feature.scanner.SlideScannerActivity;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.google.android.material.slider.Slider;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.HashMap;
import java.util.Map;
import java.time.ZoneId;
import org.json.JSONException;
import org.json.JSONObject;

public final class SubjectsFragment extends Fragment {

    private static final String STATE_SORT_COVERAGE = "state_sort_coverage";
    private static final String STATE_DETAIL_TAB = "state_detail_tab";
    private static final String STATE_SUBJECT_ID = "state_subject_id";

    private static final int TAB_SLIDES = 0;
    private static final int TAB_GRAPH = 1;
    private static final int TAB_HISTORY = 2;

    interface TitleResolver {
        @NonNull
        String resolve(@NonNull SubjectItem item);
    }

    static final class SubjectStats {
        final int credits;
        final int gaps;
        final int lectures;
        final int coverage;

        SubjectStats(int credits, int gaps, int lectures, int coverage) {
            this.credits = credits;
            this.gaps = gaps;
            this.lectures = lectures;
            this.coverage = coverage;
        }
    }

    static final class SubjectVisualStyle {
        @DrawableRes
        final int iconRes;
        @DrawableRes
        final int iconBgRes;
        @ColorRes
        final int accentColorRes;
        final boolean masteredStyle;

        SubjectVisualStyle(
                @DrawableRes int iconRes,
                @DrawableRes int iconBgRes,
                @ColorRes int accentColorRes,
                boolean masteredStyle
        ) {
            this.iconRes = iconRes;
            this.iconBgRes = iconBgRes;
            this.accentColorRes = accentColorRes;
            this.masteredStyle = masteredStyle;
        }
    }

    static final class SubjectItem {
        final String code;
        @StringRes
        final int titleRes;
        final SubjectStats stats;
        final SubjectVisualStyle visualStyle;

        SubjectItem(
                @NonNull String code,
                @StringRes int titleRes,
                @NonNull SubjectStats stats,
                @NonNull SubjectVisualStyle visualStyle
        ) {
            this.code = code;
            this.titleRes = titleRes;
            this.stats = stats;
            this.visualStyle = visualStyle;
        }
    }

    private static final class SlideRowSpec {
        @StringRes
        final int titleRes;
        final int pages;
        final int concepts;
        final int gaps;
        final boolean completed;

        private SlideRowSpec(@StringRes int titleRes, int pages, int concepts, int gaps, boolean completed) {
            this.titleRes = titleRes;
            this.pages = pages;
            this.concepts = concepts;
            this.gaps = gaps;
            this.completed = completed;
        }

        static SlideRowSpec completed(@StringRes int titleRes, int pages, int concepts, int gaps) {
            return new SlideRowSpec(titleRes, pages, concepts, gaps, true);
        }

        static SlideRowSpec extracting(@StringRes int titleRes, int pages) {
            return new SlideRowSpec(titleRes, pages, 0, 0, false);
        }
    }

    private AppHeaderView headerTopBar;
    private LinearLayout layoutSubjectsList;
    private LinearLayout layoutSlidesContainer;
    private LinearLayout layoutScanHistory;
    private LinearLayout layoutSubjectConcepts;
    private TextView tvSubjectGraphState;
    private View layoutSubjectDetail;
    private TextView tvSubjectCountBadge;
    private TextView tvSubjectsEmpty;
    private TextView tvSelectedSubjectName;
    private TextView tvSelectedSubjectMeta;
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

    private final List<SubjectDto> remoteSubjects = new ArrayList<>();
    private long selectedRemoteSubjectId = -1L;
    private long editingSubjectId = -1L;
    private View editingSubjectCard;
    private String editingColorHex;
    private boolean editingColorChosen;
    private androidx.appcompat.app.AlertDialog paletteDialog;
    private boolean savingSubject;
    private boolean deletingSubject;
    private int subjectViewVersion;
    private int subjectListRequestVersion;
    private int subjectDetailRequestVersion;
    private int graphRequestVersion;
    private int historyRequestVersion;
    private boolean sortByCoverage = false;
    private int detailTabIndex = TAB_SLIDES;
    private AppPreferences appPreferences;
    private AuthRepository authRepository;
    private SubjectRepository subjectRepository;
    private GraphRepository graphRepository;
    private ScanPreviewLoader previewLoader;
    private SubjectGraphDto subjectGraph;
    private final List<StudySessionDto> studySessions = new ArrayList<>();
    private boolean historyLoading;
    private String historyError;

    public SubjectsFragment() {
        super(R.layout.fragment_subjects);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        if (savedInstanceState != null) {
            sortByCoverage = savedInstanceState.getBoolean(STATE_SORT_COVERAGE, false);
            detailTabIndex = savedInstanceState.getInt(STATE_DETAIL_TAB, TAB_SLIDES);
            selectedRemoteSubjectId = savedInstanceState.getLong(STATE_SUBJECT_ID, -1);
        }

        appPreferences = new AppPreferences(requireContext().getApplicationContext());
        authRepository = AuthRepository.get(requireContext().getApplicationContext());
        subjectRepository = new SubjectRepository(requireContext().getApplicationContext());
        graphRepository = new GraphRepository(requireContext().getApplicationContext());
        previewLoader = new ScanPreviewLoader(requireContext().getCacheDir());

        bindViews(view);
        setupListeners(view);
        renderSubjects();
        renderSlides();
        selectDetailTab(detailTabIndex);
        if (isRemoteSessionActive()) {
            tvSelectedSubjectName.setText("");
            tvSelectedSubjectMeta.setText(R.string.subject_detail_loading);
            tvSelectedSubjectMeta.setVisibility(View.VISIBLE);
            loadRemoteSubjects();
        }
    }

    private boolean isRemoteSessionActive() {
        return appPreferences != null
                && authRepository != null
                && !appPreferences.isGuestSelected()
                && authRepository.hasSession();
    }

    private void bindViews(@NonNull View view) {
        headerTopBar = view.findViewById(R.id.headerTopBar);

        layoutSubjectsList = view.findViewById(R.id.layoutSubjectsList);
        layoutSlidesContainer = view.findViewById(R.id.layoutSlidesContainer);
        layoutScanHistory = view.findViewById(R.id.layoutScanHistory);
        layoutSubjectConcepts = view.findViewById(R.id.layoutSubjectConcepts);
        tvSubjectGraphState = view.findViewById(R.id.tvSubjectGraphState);
        layoutSubjectDetail = view.findViewById(R.id.layoutSubjectDetail);
        tvSubjectCountBadge = view.findViewById(R.id.tvSubjectCountBadge);
        tvSubjectsEmpty = view.findViewById(R.id.tvSubjectsEmpty);
        tvSelectedSubjectName = view.findViewById(R.id.tvSelectedSubjectName);
        tvSelectedSubjectMeta = view.findViewById(R.id.tvSelectedSubjectMeta);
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
        ProfileAvatarStorage.bindHeaderOnResume(getViewLifecycleOwner(), headerTopBar);
        headerTopBar.setOnActionClickListener(v -> GlobalSearchDialog.show(
                requireContext(),
                (subjectId, subjectName) -> MainActivity.withHost(
                        this, host -> host.openKnowledgeGraph(subjectId, subjectName))
        ));
        BottomNavHelper.bindFragmentProfileAvatar(this, headerTopBar);

        view.findViewById(R.id.btnSyncAi).setOnClickListener(v -> loadSubjectGraph());
        view.findViewById(R.id.btnUploadSlide).setOnClickListener(v -> openScanner());
        view.findViewById(R.id.fabAddSubject).setOnClickListener(v -> {
            if (isRemoteSessionActive()) {
                openCreateSubjectDialog();
            } else {
                MainActivity.showPreviewNotice(this, v);
            }
        });

        view.findViewById(R.id.btnOpenFullGraph).setOnClickListener(v -> openGraph());

        btnSortSubjects.setOnClickListener(v -> {
            sortByCoverage = !sortByCoverage;
            btnSortSubjects.setText(sortByCoverage ? R.string.subjects_sort_default : R.string.subjects_sort_progress);
            renderSubjects();
        });

        edtSubjectSearch.addTextChangedListener(new SimpleTextWatcher() {
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                renderSubjects();
            }
        });
        tvSelectedSubjectMeta.setOnClickListener(v -> {
            if (!isRemoteSessionActive()) return;
            if (remoteSubjects.isEmpty()) loadRemoteSubjects();
            else loadSelectedSubjectDetail();
        });

        tabSlides.setOnClickListener(v -> selectDetailTab(TAB_SLIDES));
        tabGraph.setOnClickListener(v -> selectDetailTab(TAB_GRAPH));
        tabHistory.setOnClickListener(v -> selectDetailTab(TAB_HISTORY));
    }

    @NonNull
    static List<SubjectItem> filterAndSortSubjects(
            @NonNull List<SubjectItem> source,
            @Nullable String rawQuery,
            boolean sortByCoverage,
            @NonNull TitleResolver titleResolver
    ) {
        String query = rawQuery == null ? "" : rawQuery.trim().toLowerCase(Locale.ROOT);
        List<SubjectItem> filtered = new ArrayList<>();
        for (SubjectItem item : source) {
            String title = titleResolver.resolve(item).toLowerCase(Locale.ROOT);
            String code = item.code.toLowerCase(Locale.ROOT);
            if (query.isEmpty() || title.contains(query) || code.contains(query)) {
                filtered.add(item);
            }
        }
        if (sortByCoverage) {
            Collections.sort(
                    filtered,
                    Comparator.comparingInt((SubjectItem s) -> s.stats.coverage).reversed()
            );
        }
        return filtered;
    }

    private void renderSubjects() {
        if (layoutSubjectsList == null) {
            return;
        }
        if (isRemoteSessionActive()) {
            renderRemoteSubjects();
            return;
        }
        tvSubjectCountBadge.setText("0");
        layoutSubjectsList.removeAllViews();
        tvSubjectsEmpty.setText(R.string.subject_sign_in_empty);
        tvSubjectsEmpty.setVisibility(View.VISIBLE);
        layoutSubjectDetail.setVisibility(View.GONE);
    }

    static List<SubjectDto> filterAndSortRemoteSubjects(
            @NonNull List<SubjectDto> source,
            @NonNull String query,
            boolean sortByCoverage
    ) {
        String normalized = query.trim().toLowerCase(Locale.ROOT);
        List<SubjectDto> filtered = new ArrayList<>();
        for (SubjectDto item : source) {
            String code = item.code == null ? "" : item.code.toLowerCase(Locale.ROOT);
            String desc = item.description == null ? "" : item.description.toLowerCase(Locale.ROOT);
            if (normalized.isEmpty()
                    || item.name.toLowerCase(Locale.ROOT).contains(normalized)
                    || code.contains(normalized)
                    || desc.contains(normalized)) {
                filtered.add(item);
            }
        }
        if (sortByCoverage) {
            Collections.sort(filtered,
                    (a, b) -> Integer.compare(b.coveragePercent, a.coveragePercent));
        }
        return filtered;
    }

    private void loadRemoteSubjects() {
        if (subjectRepository == null) {
            return;
        }
        int requestVersion = ++subjectListRequestVersion;
        subjectRepository.listSubjects(1, 50, null, "updated_at_desc", result -> {
            if (!isAdded() || layoutSubjectsList == null
                    || requestVersion != subjectListRequestVersion || !isRemoteSessionActive()) {
                return;
            }
            if (!result.isSuccess() || result.value == null) {
                tvSelectedSubjectMeta.setText(R.string.subject_detail_error);
                tvSelectedSubjectMeta.setClickable(true);
                Toast.makeText(requireContext(), R.string.subject_load_failed, Toast.LENGTH_SHORT)
                        .show();
                return;
            }
            remoteSubjects.clear();
            remoteSubjects.addAll(result.value.subjects);
            boolean selectedStillPresent = false;
            for (SubjectDto item : remoteSubjects) {
                if (item.id == selectedRemoteSubjectId) selectedStillPresent = true;
            }
            if (!selectedStillPresent) selectedRemoteSubjectId = remoteSubjects.isEmpty()
                    ? -1L : remoteSubjects.get(0).id;
            tvSelectedSubjectName.setText("");
            for (SubjectDto item : remoteSubjects) {
                if (item.id == selectedRemoteSubjectId) {
                    tvSelectedSubjectName.setText(item.name);
                    break;
                }
            }
            renderSubjects();
            loadSelectedSubjectDetail();
            loadSubjectGraph();
        });
    }

    private void loadSelectedSubjectDetail() {
        int requestVersion = ++subjectDetailRequestVersion;
        long subjectId = selectedRemoteSubjectId;
        if (subjectId <= 0) {
            tvSelectedSubjectName.setText("");
            tvSelectedSubjectMeta.setText(R.string.subject_detail_empty);
            tvSelectedSubjectMeta.setVisibility(View.VISIBLE);
            tvSelectedSubjectMeta.setClickable(false);
            return;
        }
        tvSelectedSubjectMeta.setText(R.string.subject_detail_loading);
        tvSelectedSubjectMeta.setVisibility(View.VISIBLE);
        tvSelectedSubjectMeta.setClickable(false);
        subjectRepository.getSubject(subjectId, result -> {
            if (!isAdded() || tvSelectedSubjectMeta == null || !isRemoteSessionActive()
                    || subjectId != selectedRemoteSubjectId
                    || requestVersion != subjectDetailRequestVersion) return;
            if (!result.isSuccess() || result.value == null || result.value.id != subjectId) {
                tvSelectedSubjectMeta.setText(R.string.subject_detail_error);
                tvSelectedSubjectMeta.setClickable(true);
                return;
            }
            SubjectDto detail = result.value;
            tvSelectedSubjectName.setText(detail.name);
            String summary = getString(R.string.subject_detail_summary,
                    detail.documentCount, detail.gapCount, detail.coveragePercent);
            tvSelectedSubjectMeta.setText(detail.description == null
                    || detail.description.trim().isEmpty() ? summary
                    : summary + "\n" + detail.description.trim());
            tvSelectedSubjectMeta.setClickable(false);
            for (int i = 0; i < remoteSubjects.size(); i++) {
                if (remoteSubjects.get(i).id == subjectId) {
                    remoteSubjects.set(i, detail);
                    break;
                }
            }
            renderSubjects();
        });
    }

    private void renderRemoteSubjects() {
        List<SubjectDto> filtered = filterAndSortRemoteSubjects(
                remoteSubjects,
                FormValidator.getTrimmedText(edtSubjectSearch),
                sortByCoverage
        );
        tvSubjectCountBadge.setText(String.valueOf(filtered.size()));
        Map<Long, View> existingCards = new HashMap<>();
        for (int i = 0; i < layoutSubjectsList.getChildCount(); i++) {
            View existing = layoutSubjectsList.getChildAt(i);
            if (existing.getTag() instanceof Long) existingCards.put((Long) existing.getTag(), existing);
        }
        tvSubjectsEmpty.setText(R.string.subject_empty_state);
        tvSubjectsEmpty.setVisibility(filtered.isEmpty() ? View.VISIBLE : View.GONE);
        layoutSubjectDetail.setVisibility(selectedRemoteSubjectId > 0 ? View.VISIBLE : View.GONE);

        LayoutInflater inflater = LayoutInflater.from(requireContext());
        for (int index = 0; index < filtered.size(); index++) {
            SubjectDto item = filtered.get(index);
            View existingCard = existingCards.get(item.id);
            if (existingCard == null && item.id == editingSubjectId) existingCard = editingSubjectCard;
            View card = existingCard != null ? existingCard
                    : inflater.inflate(R.layout.item_subject_card, layoutSubjectsList, false);
            card.setTag(item.id);
            boolean isSelected = item.id == selectedRemoteSubjectId;
            card.setBackgroundResource(isSelected ? R.drawable.bg_card_selected : R.drawable.bg_card_outlined);
            bindRemoteSubjectCard(card, item);
            card.setOnClickListener(v -> {
                if (selectedRemoteSubjectId == item.id) return;
                closeInlineSubjectEditor();
                selectedRemoteSubjectId = item.id;
                tvSelectedSubjectName.setText(item.name);
                renderSubjects();
                loadSelectedSubjectDetail();
                loadSubjectGraph();
            });
            card.setOnLongClickListener(v -> { openInlineSubjectEditor(item, card); return true; });
            ViewCompat.replaceAccessibilityAction(card,
                    AccessibilityNodeInfoCompat.AccessibilityActionCompat.ACTION_LONG_CLICK,
                    getString(R.string.subject_action_edit),
                    (view, arguments) -> {
                        openInlineSubjectEditor(item, card);
                        return true;
                    });
            boolean editingThisCard = editingSubjectId == item.id;
            card.findViewById(R.id.badgeSubjectGaps).setVisibility(editingThisCard ? View.GONE : View.VISIBLE);
            card.findViewById(R.id.btnDeleteSubject).setVisibility(editingThisCard ? View.VISIBLE : View.GONE);
            card.findViewById(R.id.btnDeleteSubject).setOnClickListener(v -> {
                if (!savingSubject && !deletingSubject) confirmDeleteSubject(item);
            });
            if (card.getParent() != layoutSubjectsList) {
                layoutSubjectsList.addView(card, index);
            } else if (layoutSubjectsList.indexOfChild(card) != index) {
                layoutSubjectsList.removeView(card);
                layoutSubjectsList.addView(card, index);
            }
        }
        while (layoutSubjectsList.getChildCount() > filtered.size()) {
            layoutSubjectsList.removeViewAt(layoutSubjectsList.getChildCount() - 1);
        }
    }

    private void bindRemoteSubjectCard(@NonNull View card, @NonNull SubjectDto item) {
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

        boolean mastered = item.coveragePercent >= 80;
        iconBox.setBackgroundResource(
                mastered ? R.drawable.bg_icon_box_mastered : R.drawable.bg_icon_box_blue);
        ivIcon.setImageResource(mastered ? R.drawable.ic_check_circle : R.drawable.ic_subject_dsa);
        String codeText = item.code != null && !item.code.trim().isEmpty()
                ? item.code.trim()
                : "#" + item.id;
        tvCode.setText(codeText);
        tvCode.setTextColor(ContextCompat.getColor(requireContext(),
                mastered ? R.color.lg_mastered : R.color.lg_primary_accent));
        tvCredits.setText(getString(R.string.subject_meta_summary, item.documentCount, item.gapCount));
        tvTitle.setText(item.name);
        View accent = card.findViewById(R.id.subjectColorAccent);
        GradientDrawable accentBackground = new GradientDrawable();
        int subjectColor = Color.parseColor(validSubjectColor(item.colorHex));
        accentBackground.setColor(subjectColor);
        if (ColorUtils.calculateLuminance(subjectColor) > 0.85) {
            accentBackground.setStroke(Math.max(1, Math.round(getResources().getDisplayMetrics().density)),
                    ContextCompat.getColor(requireContext(), R.color.lg_text_secondary));
        }
        accentBackground.setCornerRadius(3 * getResources().getDisplayMetrics().density);
        accent.setBackground(accentBackground);
        accent.setVisibility(View.VISIBLE);
        tvGaps.setText(getString(R.string.subjects_gaps_format, item.gapCount));
        tvLectures.setText(getString(R.string.subjects_lectures_format, item.documentCount));
        tvCoverage.setText(getString(R.string.subjects_coverage_format, item.coveragePercent));

        int progressColor = ContextCompat.getColor(requireContext(),
                mastered ? R.color.lg_mastered : R.color.lg_primary_accent);
        tvCoverage.setTextColor(progressColor);
        ivCoverage.setImageResource(mastered ? R.drawable.ic_check_circle : R.drawable.ic_chart_bar);
        progress.setIndicatorColor(progressColor);
        progress.setTrackColor(ContextCompat.getColor(requireContext(), R.color.lg_surface_pill_info));
        progress.setProgress(Math.max(0, Math.min(100, item.coveragePercent)));
    }

    private void openCreateSubjectDialog() {
        SubjectFormDialog.show(requireContext(), null, (name, code, description, dialog) ->
                subjectRepository.createSubject(name, code, description, "#4F46E5", 0, result -> {
                    if (!isAdded()) {
                        return;
                    }
                    if (!result.isSuccess()) {
                        dialog.getButton(android.content.DialogInterface.BUTTON_POSITIVE).setEnabled(true);
                        Toast.makeText(requireContext(), AuthErrorText.forResult(result),
                                Toast.LENGTH_SHORT).show();
                        return;
                    }
                    dialog.dismiss();
                    Toast.makeText(requireContext(), R.string.subject_created_toast, Toast.LENGTH_SHORT)
                            .show();
                    if (result.value != null) {
                        selectedRemoteSubjectId = result.value.id;
                        tvSelectedSubjectName.setText(result.value.name);
                    }
                    loadRemoteSubjects();
                }));
    }

    private void openInlineSubjectEditor(@NonNull SubjectDto item, @NonNull View card) {
        if (savingSubject || deletingSubject) return;
        if (editingSubjectId == item.id) {
            closeInlineSubjectEditor();
            return;
        }
        closeInlineSubjectEditor();
        editingSubjectId = item.id;
        editingSubjectCard = card;
        setInlineEditorEnabled(card, true);
        ((TextInputLayout) card.findViewById(R.id.layoutEditSubjectName)).setError(null);
        ((TextInputLayout) card.findViewById(R.id.layoutEditSubjectCode)).setError(null);
        ((TextInputLayout) card.findViewById(R.id.layoutEditSubjectDescription)).setError(null);
        ((TextInputEditText) card.findViewById(R.id.editSubjectName)).setText(item.name);
        ((TextInputEditText) card.findViewById(R.id.editSubjectCode)).setText(item.code);
        ((TextInputEditText) card.findViewById(R.id.editSubjectDescription)).setText(item.description);
        editingColorHex = validSubjectColor(item.colorHex);
        editingColorChosen = false;
        updateColorSwatch(card);
        card.findViewById(R.id.btnSubjectColor).setOnClickListener(v -> showColorPalette(card));
        card.findViewById(R.id.btnCancelSubjectEdit).setOnClickListener(v -> closeInlineSubjectEditor());
        card.findViewById(R.id.btnSaveSubjectEdit).setOnClickListener(v -> saveInlineSubjectEditor(item, card));
        AutoTransition transition = new AutoTransition();
        transition.setDuration(120);
        TransitionManager.beginDelayedTransition(layoutSubjectsList, transition);
        card.findViewById(R.id.layoutSubjectEditor).setVisibility(View.VISIBLE);
        card.findViewById(R.id.badgeSubjectGaps).setVisibility(View.GONE);
        card.findViewById(R.id.btnDeleteSubject).setVisibility(View.VISIBLE);
    }

    private void closeInlineSubjectEditor() {
        if (editingSubjectCard == null || savingSubject || deletingSubject) return;
        if (paletteDialog != null) paletteDialog.dismiss();
        View card = editingSubjectCard;
        card.clearFocus();
        InputMethodManager keyboard = (InputMethodManager) requireContext()
                .getSystemService(Context.INPUT_METHOD_SERVICE);
        if (keyboard != null) keyboard.hideSoftInputFromWindow(card.getWindowToken(), 0);
        if (card.getParent() == layoutSubjectsList) {
            AutoTransition transition = new AutoTransition();
            transition.setDuration(120);
            TransitionManager.beginDelayedTransition(layoutSubjectsList, transition);
        }
        card.findViewById(R.id.layoutSubjectEditor).setVisibility(View.GONE);
        card.findViewById(R.id.badgeSubjectGaps).setVisibility(View.VISIBLE);
        card.findViewById(R.id.btnDeleteSubject).setVisibility(View.GONE);
        editingSubjectId = -1L;
        editingSubjectCard = null;
        editingColorHex = null;
        editingColorChosen = false;
    }

    private void updateColorSwatch(@NonNull View card) {
        setColorSwatch(card.findViewById(R.id.draftSubjectColorSwatch),
                Color.parseColor(editingColorHex));
    }

    private void setColorSwatch(@NonNull View swatch, int color) {
        if (swatch.getBackground() == null) swatch.setBackgroundResource(R.drawable.bg_subject_color_swatch);
        GradientDrawable background = (GradientDrawable) swatch.getBackground().mutate();
        background.setColor(color);
        swatch.invalidate();
    }

    @NonNull
    private String validSubjectColor(@Nullable String colorHex) {
        return colorHex != null && colorHex.matches("#[0-9a-fA-F]{6}")
                ? colorHex : "#4F46E5";
    }

    private void showColorPalette(@NonNull View card) {
        if (savingSubject || deletingSubject || editingSubjectCard != card) return;
        float[] hsv = new float[3];
        Color.colorToHSV(Color.parseColor(editingColorHex), hsv);
        boolean[] adjusted = {false};
        float density = getResources().getDisplayMetrics().density;
        int spacing = Math.round(12 * density);
        LinearLayout content = new LinearLayout(requireContext());
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(spacing, spacing, spacing, spacing);
        content.setGravity(android.view.Gravity.CENTER_HORIZONTAL);
        SubjectColorWheelView wheel = new SubjectColorWheelView(requireContext());
        content.addView(wheel, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        wheel.setColor(hsv[0], hsv[1], hsv[2]);
        View preview = new View(requireContext());
        LinearLayout.LayoutParams previewParams = new LinearLayout.LayoutParams(
                Math.round(48 * density), Math.round(48 * density));
        previewParams.topMargin = spacing;
        content.addView(preview, previewParams);
        setColorSwatch(preview, Color.HSVToColor(hsv));
        TextView previewLabel = new TextView(requireContext());
        previewLabel.setText(R.string.subject_color_preview);
        content.addView(previewLabel);
        Slider hueSlider = addColorSlider(content, R.string.subject_color_hue, 360, hsv[0]);
        Slider saturationSlider = addColorSlider(content, R.string.subject_color_saturation,
                100, hsv[1] * 100);
        Slider brightnessSlider = addColorSlider(content, R.string.subject_color_brightness,
                100, hsv[2] * 100);
        wheel.setOnColorChangeListener((hue, saturation) -> {
            adjusted[0] = true;
            hsv[0] = hue;
            hsv[1] = saturation;
            hueSlider.setValue(hue);
            saturationSlider.setValue(saturation * 100);
            setColorSwatch(preview, Color.HSVToColor(hsv));
        });
        hueSlider.addOnChangeListener((slider, value, fromUser) -> {
            if (!fromUser) return;
            adjusted[0] = true;
            hsv[0] = value;
            wheel.setColor(hsv[0], hsv[1], hsv[2]);
            setColorSwatch(preview, Color.HSVToColor(hsv));
        });
        saturationSlider.addOnChangeListener((slider, value, fromUser) -> {
            if (!fromUser) return;
            adjusted[0] = true;
            hsv[1] = value / 100f;
            wheel.setColor(hsv[0], hsv[1], hsv[2]);
            setColorSwatch(preview, Color.HSVToColor(hsv));
        });
        brightnessSlider.addOnChangeListener((slider, value, fromUser) -> {
            if (!fromUser) return;
            adjusted[0] = true;
            hsv[2] = value / 100f;
            wheel.setColor(hsv[0], hsv[1], hsv[2]);
            setColorSwatch(preview, Color.HSVToColor(hsv));
        });
        ScrollView scroller = new ScrollView(requireContext());
        scroller.addView(content, new ScrollView.LayoutParams(
                ScrollView.LayoutParams.MATCH_PARENT, ScrollView.LayoutParams.WRAP_CONTENT));
        com.google.android.material.dialog.MaterialAlertDialogBuilder builder =
                new MaterialAlertDialogBuilder(requireContext())
                        .setTitle(R.string.subject_palette_title)
                        .setNegativeButton(android.R.string.cancel, null)
                        .setPositiveButton(R.string.subject_choose_color, (dialogInterface, which) -> {
                            if (editingSubjectCard != card || !isRemoteSessionActive()
                                    || savingSubject || deletingSubject) return;
                            if (adjusted[0]) {
                                editingColorHex = String.format(Locale.ROOT, "#%06X",
                                        Color.HSVToColor(hsv) & 0xFFFFFF);
                            }
                            if (adjusted[0]) editingColorChosen = true;
                            updateColorSwatch(card);
                        });
        androidx.appcompat.app.AlertDialog dialog = builder.setView(scroller).create();
        paletteDialog = dialog;
        dialog.setOnDismissListener(d -> {
            if (paletteDialog == dialog) paletteDialog = null;
        });
        dialog.show();
    }

    @NonNull
    private Slider addColorSlider(@NonNull LinearLayout content, int labelRes, float maximum, float value) {
        TextView label = new TextView(requireContext());
        label.setText(labelRes);
        content.addView(label);
        Slider slider = new Slider(requireContext());
        slider.setValueFrom(0);
        slider.setValueTo(maximum);
        slider.setStepSize(0);
        slider.setValue(value);
        slider.setContentDescription(getString(labelRes));
        content.addView(slider, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        return slider;
    }

    private void saveInlineSubjectEditor(@NonNull SubjectDto item, @NonNull View card) {
        if (savingSubject || deletingSubject || editingSubjectCard != card) return;
        TextInputEditText nameField = card.findViewById(R.id.editSubjectName);
        TextInputEditText codeField = card.findViewById(R.id.editSubjectCode);
        TextInputEditText descriptionField = card.findViewById(R.id.editSubjectDescription);
        TextInputLayout nameLayout = card.findViewById(R.id.layoutEditSubjectName);
        TextInputLayout codeLayout = card.findViewById(R.id.layoutEditSubjectCode);
        TextInputLayout descriptionLayout = card.findViewById(R.id.layoutEditSubjectDescription);
        String name = nameField.getText() == null ? "" : nameField.getText().toString().trim();
        String code = codeField.getText() == null ? "" : codeField.getText().toString().trim();
        String description = descriptionField.getText() == null ? "" : descriptionField.getText().toString().trim();
        String color = editingColorChosen ? editingColorHex : null;
        nameLayout.setError(name.isEmpty() ? getString(R.string.subject_name_required)
                : name.codePointCount(0, name.length()) > 255
                ? getString(R.string.subject_field_too_long, 255) : null);
        codeLayout.setError(code.codePointCount(0, code.length()) > 64
                ? getString(R.string.subject_field_too_long, 64) : null);
        descriptionLayout.setError(description.codePointCount(0, description.length()) > 2000
                ? getString(R.string.subject_field_too_long, 2000) : null);
        if (nameLayout.getError() != null || codeLayout.getError() != null
                || descriptionLayout.getError() != null) return;
        savingSubject = true;
        setInlineEditorEnabled(card, false);
        int viewVersion = subjectViewVersion;
        subjectRepository.updateSubject(item.id, name, code, description, color, null, result -> {
            if (viewVersion != subjectViewVersion || !isAdded() || !isRemoteSessionActive()
                    || editingSubjectCard != card) return;
            savingSubject = false;
            if (!result.isSuccess()) {
                setInlineEditorEnabled(card, true);
                Toast.makeText(requireContext(), AuthErrorText.forResult(result), Toast.LENGTH_SHORT).show();
                return;
            }
            closeInlineSubjectEditor();
            ++subjectListRequestVersion;
            ++subjectDetailRequestVersion;
            if (result.value != null) {
                for (int i = 0; i < remoteSubjects.size(); i++) {
                    if (remoteSubjects.get(i).id == item.id) {
                        remoteSubjects.set(i, result.value);
                        break;
                    }
                }
                if (selectedRemoteSubjectId == item.id) tvSelectedSubjectName.setText(result.value.name);
                renderSubjects();
            }
            Toast.makeText(requireContext(), R.string.subject_updated_toast, Toast.LENGTH_SHORT).show();
            loadRemoteSubjects();
        });
    }

    private void confirmDeleteSubject(@NonNull SubjectDto item) {
        if (savingSubject || deletingSubject) return;
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.subject_delete_confirm_title)
                .setMessage(getString(R.string.subject_delete_confirm_message, item.name))
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(R.string.subject_delete_action, (d, w) -> {
                    if (savingSubject || deletingSubject) return;
                    deletingSubject = true;
                    View card = editingSubjectCard;
                    if (card != null) setInlineEditorEnabled(card, false);
                    int viewVersion = subjectViewVersion;
                    subjectRepository.deleteSubject(item.id, result -> {
                            if (viewVersion != subjectViewVersion || !isAdded()
                                    || !isRemoteSessionActive()) return;
                            deletingSubject = false;
                            if (!result.isSuccess()) {
                                if (card != null && editingSubjectCard == card) setInlineEditorEnabled(card, true);
                                Toast.makeText(requireContext(), AuthErrorText.forResult(result),
                                        Toast.LENGTH_SHORT).show();
                                return;
                            }
                            if (editingSubjectId == item.id) closeInlineSubjectEditor();
                            ++subjectListRequestVersion;
                            ++subjectDetailRequestVersion;
                            if (selectedRemoteSubjectId == item.id) {
                                selectedRemoteSubjectId = -1L;
                            }
                            remoteSubjects.removeIf(subject -> subject.id == item.id);
                            if (selectedRemoteSubjectId < 0 && !remoteSubjects.isEmpty()) {
                                selectedRemoteSubjectId = remoteSubjects.get(0).id;
                            }
                            renderSubjects();
                            loadSelectedSubjectDetail();
                            loadSubjectGraph();
                            Toast.makeText(requireContext(), R.string.subject_deleted_toast,
                                    Toast.LENGTH_SHORT).show();
                            loadRemoteSubjects();
                        });
                })
                .show();
    }

    private void setInlineEditorEnabled(@NonNull View card, boolean enabled) {
        card.findViewById(R.id.editSubjectName).setEnabled(enabled);
        card.findViewById(R.id.editSubjectCode).setEnabled(enabled);
        card.findViewById(R.id.editSubjectDescription).setEnabled(enabled);
        card.findViewById(R.id.btnSubjectColor).setEnabled(enabled);
        card.findViewById(R.id.btnSaveSubjectEdit).setEnabled(enabled);
        card.findViewById(R.id.btnCancelSubjectEdit).setEnabled(enabled);
        card.findViewById(R.id.btnDeleteSubject).setEnabled(enabled);
    }

    private void renderSlides() {
        layoutSlidesContainer.removeAllViews();
        boolean hasCompletedScans = false;
        if (subjectGraph != null) {
            for (ScanDto scan : subjectGraph.scans) {
                if (!"COMPLETED".equals(scan.status)) continue;
                hasCompletedScans = true;
                View row = LayoutInflater.from(requireContext()).inflate(
                        R.layout.item_subject_document, layoutSlidesContainer, false);
                ImageView thumbnail = row.findViewById(R.id.documentThumbnail);
                thumbnail.setImageResource("application/pdf".equals(scan.mimeType)
                        ? R.drawable.ic_pdf_doc : R.drawable.ic_image_frame);
                ((TextView) row.findViewById(R.id.documentTitle)).setText(scan.title);
                layoutSlidesContainer.addView(row);
                ScanPreviewLoader loader = previewLoader;
                long subjectId = selectedRemoteSubjectId;
                loader.load(scan.id, scan.fileUrl, "application/pdf".equals(scan.mimeType), 240,
                        bitmap -> {
                            if (bitmap != null && previewLoader == loader && isAdded()
                                    && selectedRemoteSubjectId == subjectId && row.getParent() == layoutSlidesContainer) {
                                thumbnail.setImageBitmap(bitmap);
                            }
                        });
                row.setOnClickListener(v -> showScan(scan));
            }
        }
        if (!hasCompletedScans) {
            addScanText(layoutSlidesContainer, getString(R.string.subject_scans_empty));
        }
    }

    private void loadScanPreviews(long subjectId, int requestVersion) {
        if (subjectId <= 0 || !isAdded() || !isRemoteSessionActive()) return;
        graphRepository.previews(subjectId, result -> {
            if (!isAdded() || layoutSlidesContainer == null || selectedRemoteSubjectId != subjectId
                    || requestVersion != graphRequestVersion
                    || !isRemoteSessionActive() || !result.isSuccess() || result.value == null) return;
            org.json.JSONArray previews = result.value.optJSONArray("previews");
            if (previews == null) return;
            for (int i = 0; i < previews.length(); i++) {
                JSONObject preview = previews.optJSONObject(i);
                if (preview == null) continue;
                long scanId = preview.optLong("id", -1);
                if (scanId <= 0) continue;
                View row = LayoutInflater.from(requireContext()).inflate(
                        R.layout.item_subject_document, layoutSlidesContainer, false);
                ((ImageView) row.findViewById(R.id.documentThumbnail)).setImageResource(
                        "application/pdf".equals(preview.optString("mime_type"))
                                ? R.drawable.ic_pdf_doc : R.drawable.ic_image_frame);
                ((TextView) row.findViewById(R.id.documentTitle)).setText(getString(
                        R.string.subject_scan_preview_title, preview.optString("title")));
                row.setOnClickListener(v -> {
                    Intent intent = new Intent(requireContext(), com.example.ltud.feature.scanner.ExtractionReviewActivity.class);
                    intent.putExtra(SlideScannerActivity.EXTRA_SUBJECT_ID, subjectId);
                    intent.putExtra(com.example.ltud.feature.scanner.ExtractionReviewActivity.EXTRA_SCAN_ID, scanId);
                    startActivity(intent);
                });
                layoutSlidesContainer.addView(row, 0);
            }
        });
    }

    private TextView addScanText(LinearLayout container, String text) {
        TextView row = new TextView(requireContext());
        row.setText(text);
        int pad = (int) (12 * getResources().getDisplayMetrics().density);
        row.setPadding(pad, pad, pad, pad);
        row.setBackgroundResource(R.drawable.bg_card_subtle_12);
        container.addView(row);
        return row;
    }

    private void loadSubjectGraph() {
        int requestVersion = ++graphRequestVersion;
        subjectGraph = null;
        renderSlides();
        loadStudyHistory();
        layoutSubjectConcepts.removeAllViews();
        tvSubjectGraphState.setText(R.string.subject_detail_loading);
        if (!isAdded() || !isRemoteSessionActive() || selectedRemoteSubjectId <= 0) {
            return;
        }
        long requestedId = selectedRemoteSubjectId;
        graphRepository.graph(requestedId, result -> {
            if (!isAdded() || layoutSlidesContainer == null || !isRemoteSessionActive()
                    || selectedRemoteSubjectId != requestedId
                    || requestVersion != graphRequestVersion) return;
            if (!result.isSuccess() || result.value == null) {
                layoutSlidesContainer.removeAllViews();
                addScanText(layoutSlidesContainer, getString(R.string.subject_graph_load_failed, result.code));
                tvSubjectGraphState.setText(getString(R.string.subject_concepts_load_failed, result.code));
                return;
            }
            try {
                subjectGraph = SubjectGraphDto.fromJson(result.value);
                renderSlides();
                loadScanPreviews(requestedId, requestVersion);
                renderSubjectConcepts();
            } catch (JSONException error) {
                layoutSlidesContainer.removeAllViews();
                addScanText(layoutSlidesContainer, getString(R.string.graph_invalid_response));
                tvSubjectGraphState.setText(R.string.graph_invalid_response);
            }
        });
    }

    private void renderSubjectConcepts() {
        layoutSubjectConcepts.removeAllViews();
        tvSubjectGraphState.setText(R.string.subject_graph_concepts_heading);
        if (subjectGraph.nodes.isEmpty()) {
            tvSubjectGraphState.setText(R.string.subject_graph_concepts_empty);
            return;
        }
        int spacing = (int) (8 * getResources().getDisplayMetrics().density);
        for (SubjectGraphDto.Node node : subjectGraph.nodes) {
            LinearLayout row = new LinearLayout(requireContext());
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(android.view.Gravity.CENTER_VERTICAL);
            row.setPadding(spacing, spacing, spacing, spacing);
            LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            rowParams.topMargin = spacing;
            row.setBackgroundResource(R.drawable.bg_card_subtle_12);

            TextView title = new TextView(requireContext());
            title.setText(node.title);
            title.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_primary));
            title.setTextSize(14);
            row.addView(title, new LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 1));

            TextView status = new TextView(requireContext());
            int labelRes;
            int colorRes;
            switch (node.masteryStatus) {
                case "GAP":
                    labelRes = R.string.graph_legend_gap;
                    colorRes = R.color.lg_gap_text;
                    break;
                case "FRAGILE":
                    labelRes = R.string.subject_concept_needs_review;
                    colorRes = R.color.lg_fragile_text;
                    break;
                case "MASTERED":
                    labelRes = R.string.subject_concept_mastered;
                    colorRes = R.color.lg_mastered_text;
                    break;
                default:
                    labelRes = R.string.graph_legend_unexplored;
                    colorRes = R.color.lg_text_secondary;
            }
            status.setText(labelRes);
            status.setTextColor(ContextCompat.getColor(requireContext(), colorRes));
            status.setTextSize(12);
            status.setTypeface(null, android.graphics.Typeface.BOLD);
            LinearLayout.LayoutParams statusParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            statusParams.leftMargin = spacing;
            row.addView(status, statusParams);
            layoutSubjectConcepts.addView(row, rowParams);
        }
    }

    private void renderHistory() {
        if (layoutScanHistory == null) return;
        layoutScanHistory.removeAllViews();
        if (layoutTabHistory instanceof LinearLayout) {
            TextView empty = (TextView) ((LinearLayout) layoutTabHistory).getChildAt(1);
            empty.setVisibility(studySessions.isEmpty() ? View.VISIBLE : View.GONE);
            if (historyError != null) empty.setText(getString(R.string.subject_history_load_failed, historyError));
            else empty.setText(historyLoading ? R.string.subject_detail_loading : R.string.subjects_history_tab_empty);
        }
        for (StudySessionDto session : studySessions) {
            addScanText(layoutScanHistory, getString(R.string.subject_study_history_row,
                    DateTimeUtils.formatDateTime(session.completedAt == null ? session.createdAt : session.completedAt,
                            ZoneId.systemDefault(), getResources().getConfiguration().getLocales().get(0)),
                    session.durationMinutes));
        }
    }

    private void loadStudyHistory() {
        int requestVersion = ++historyRequestVersion;
        studySessions.clear();
        historyError = null;
        historyLoading = isAdded() && isRemoteSessionActive() && selectedRemoteSubjectId > 0;
        renderHistory();
        if (historyLoading) loadStudyHistoryPage(selectedRemoteSubjectId, 1, requestVersion);
    }

    private void loadStudyHistoryPage(long subjectId, int page, int requestVersion) {
        graphRepository.studySessions(subjectId, page, result -> {
            if (!isAdded() || layoutScanHistory == null || !isRemoteSessionActive()
                    || selectedRemoteSubjectId != subjectId || historyRequestVersion != requestVersion) return;
            if (!result.isSuccess() || result.value == null) {
                historyLoading = false;
                historyError = result.code;
                studySessions.clear();
                renderHistory();
                return;
            }
            try {
                StudySessionsPageDto items = result.value;
                for (StudySessionDto session : items.sessions) {
                    if (session.subjectId != subjectId) throw new JSONException("Wrong subject in history");
                    studySessions.add(session);
                }
                historyLoading = items.hasNext;
                renderHistory();
                if (historyLoading) loadStudyHistoryPage(subjectId, page + 1, requestVersion);
            } catch (JSONException error) {
                historyLoading = false;
                historyError = "INVALID_RESPONSE";
                studySessions.clear();
                renderHistory();
            }
        });
    }

    private void showScan(ScanDto scan) {
        long scanId = scan.id;
        if (scanId <= 0) return;
        long subjectId = selectedRemoteSubjectId;
        graphRepository.scan(subjectId, scanId, result -> {
            if (!isAdded() || selectedRemoteSubjectId != subjectId || !isRemoteSessionActive()) return;
            if (!result.isSuccess() || result.value == null) {
                Toast.makeText(requireContext(), getString(R.string.subject_scan_load_failed, result.code),
                        Toast.LENGTH_SHORT).show();
                return;
            }
            ScanDto detail;
            try { detail = ScanDto.fromJson(result.value); }
            catch (JSONException error) {
                Toast.makeText(requireContext(), R.string.graph_invalid_response, Toast.LENGTH_SHORT).show();
                return;
            }
            String markdown = detail.extractedMarkdown == null ? "" : detail.extractedMarkdown;
            String fileUrl = detail.fileUrl == null ? "" : detail.fileUrl;
            int padding = Math.round(16 * getResources().getDisplayMetrics().density);
            LinearLayout content = new LinearLayout(requireContext());
            content.setOrientation(LinearLayout.VERTICAL);
            content.setPadding(padding, padding, padding, padding);
            ImageView preview = new ImageView(requireContext());
            preview.setContentDescription(getString(R.string.subject_document_preview));
            preview.setScaleType(ImageView.ScaleType.FIT_CENTER);
            preview.setImageResource("application/pdf".equals(detail.mimeType)
                    ? R.drawable.ic_pdf_doc : R.drawable.ic_image_frame);
            content.addView(preview, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, Math.round(320 * getResources().getDisplayMetrics().density)));
            TextView description = new TextView(requireContext());
            description.setText(getString(R.string.subject_scan_detail, detail.status,
                    detail.mimeType, detail.fileSizeBytes == null ? 0 : detail.fileSizeBytes, markdown));
            content.addView(description);
            ScrollView scroll = new ScrollView(requireContext());
            scroll.addView(content);
            androidx.appcompat.app.AlertDialog dialog = new MaterialAlertDialogBuilder(requireContext())
                    .setTitle(detail.title)
                    .setView(scroll)
                    .setPositiveButton(fileUrl.isEmpty() ? R.string.subject_scan_close : R.string.subject_scan_open,
                            (d, w) -> { if (!fileUrl.isEmpty()) startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(fileUrl))); })
                    .setNeutralButton(R.string.subject_scan_delete, (d, w) -> confirmDeleteScan(subjectId, scanId))
                    .setNegativeButton(R.string.subject_scan_close, null).show();
            ScanPreviewLoader loader = previewLoader;
            loader.loadDetail(scanId, fileUrl, "application/pdf".equals(detail.mimeType), 1000,
                    bitmap -> {
                        if (bitmap != null && previewLoader == loader && dialog.isShowing()) {
                            preview.setImageBitmap(bitmap);
                        }
                    });
        });
    }

    private void confirmDeleteScan(long subjectId, long scanId) {
        new MaterialAlertDialogBuilder(requireContext()).setTitle(R.string.subject_scan_delete_confirm)
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(R.string.subject_scan_delete, (d, w) ->
                        graphRepository.deleteScan(subjectId, scanId, result -> {
                            if (!isAdded()) return;
                            if (result.isSuccess()) {
                                if (selectedRemoteSubjectId == subjectId) loadSubjectGraph();
                            } else if (selectedRemoteSubjectId == subjectId) Toast.makeText(requireContext(), getString(
                                    R.string.subject_scan_load_failed, result.code), Toast.LENGTH_SHORT).show();
                        })).show();
    }

    private void openScanner() {
        if (selectedRemoteSubjectId <= 0) {
            Toast.makeText(requireContext(), R.string.scanner_subject_required, Toast.LENGTH_SHORT).show();
            return;
        }
        Intent intent = new Intent(requireContext(), SlideScannerActivity.class);
        intent.putExtra(SlideScannerActivity.EXTRA_SUBJECT_ID, selectedRemoteSubjectId);
        intent.putExtra(SlideScannerActivity.EXTRA_SUBJECT_NAME,
                tvSelectedSubjectName.getText().toString());
        startActivity(intent);
    }

    @Override public void onResume() {
        super.onResume();
        if (layoutSlidesContainer != null && !remoteSubjects.isEmpty()
                && selectedRemoteSubjectId > 0) loadSubjectGraph();
    }

    @NonNull
    private View createSlideRow(@NonNull LayoutInflater inflater, @NonNull SlideRowSpec spec) {
        View row = inflater.inflate(R.layout.item_subject_slide, layoutSlidesContainer, false);
        TextView tvTitle = row.findViewById(R.id.tvSlideTitle);
        tvTitle.setText(spec.titleRes);
        if (spec.completed) {
            bindCompletedSlideRow(row, spec);
        } else {
            bindExtractingSlideRow(row, spec);
        }
        return row;
    }

    private void bindCompletedSlideRow(@NonNull View row, @NonNull SlideRowSpec spec) {
        TextView tvMeta = row.findViewById(R.id.tvSlideMeta);
        View badge = row.findViewById(R.id.badgeSlideStatus);
        ImageView ivStatus = row.findViewById(R.id.ivSlideStatus);
        TextView tvStatus = row.findViewById(R.id.tvSlideStatus);
        TextView tvGapCount = row.findViewById(R.id.tvSlideGapCount);
        View iconBox = row.findViewById(R.id.boxSlideIcon);
        ImageView ivIcon = row.findViewById(R.id.ivSlideIcon);

        int masteredColor = ContextCompat.getColor(requireContext(), R.color.lg_mastered);
        String meta = getString(R.string.subjects_slide_pages_format, spec.pages) + " • "
                + getString(R.string.subjects_slide_concepts_format, spec.concepts);
        tvMeta.setText(meta);
        tvMeta.setTextColor(masteredColor);
        badge.setBackgroundResource(R.drawable.bg_pill_mastered_soft);
        ivStatus.setImageResource(R.drawable.ic_check_circle);
        tvStatus.setText(R.string.subjects_slide_status_done);
        tvStatus.setTextColor(masteredColor);
        tvGapCount.setText(getString(R.string.subjects_gaps_format, spec.gaps));
        tvGapCount.setTextColor(ContextCompat.getColor(requireContext(), R.color.lg_gap));
        iconBox.setBackgroundResource(R.drawable.bg_icon_box_primary);
        ivIcon.setImageResource(R.drawable.ic_pdf_doc);
    }

    private void bindExtractingSlideRow(@NonNull View row, @NonNull SlideRowSpec spec) {
        TextView tvMeta = row.findViewById(R.id.tvSlideMeta);
        View badge = row.findViewById(R.id.badgeSlideStatus);
        ImageView ivStatus = row.findViewById(R.id.ivSlideStatus);
        TextView tvStatus = row.findViewById(R.id.tvSlideStatus);
        TextView tvGapCount = row.findViewById(R.id.tvSlideGapCount);
        View iconBox = row.findViewById(R.id.boxSlideIcon);
        ImageView ivIcon = row.findViewById(R.id.ivSlideIcon);

        int primaryColor = ContextCompat.getColor(requireContext(), R.color.color_primary_deep);
        String meta = getString(R.string.subjects_slide_pages_format, spec.pages) + " • "
                + getString(R.string.subjects_slide_extracting);
        tvMeta.setText(meta);
        tvMeta.setTextColor(primaryColor);
        badge.setBackgroundResource(R.drawable.bg_pill_primary_soft);
        ivStatus.setImageResource(R.drawable.ic_ai_sync);
        tvStatus.setText(R.string.subjects_slide_status_reading);
        tvStatus.setTextColor(primaryColor);
        tvGapCount.setText(R.string.subjects_slide_unchecked);
        tvGapCount.setTextColor(ContextCompat.getColor(requireContext(), R.color.lg_text_secondary));
        iconBox.setBackgroundResource(R.drawable.bg_pill_info);
        ivIcon.setImageResource(R.drawable.ic_media_play_doc);
    }

    private void selectDetailTab(int index) {
        detailTabIndex = index;
        tabSlides.setBackgroundResource(index == TAB_SLIDES ? R.drawable.bg_segmented_selected : 0);
        tabGraph.setBackgroundResource(index == TAB_GRAPH ? R.drawable.bg_segmented_selected : 0);
        tabHistory.setBackgroundResource(index == TAB_HISTORY ? R.drawable.bg_segmented_selected : 0);

        int activeColor = ContextCompat.getColor(requireContext(), R.color.color_primary_deep);
        int inactiveColor = ContextCompat.getColor(requireContext(), R.color.lg_text_secondary);
        tvTabSlides.setTextColor(index == TAB_SLIDES ? activeColor : inactiveColor);
        tvTabGraph.setTextColor(index == TAB_GRAPH ? activeColor : inactiveColor);
        tvTabHistory.setTextColor(index == TAB_HISTORY ? activeColor : inactiveColor);

        layoutTabSlides.setVisibility(index == TAB_SLIDES ? View.VISIBLE : View.GONE);
        layoutTabGraph.setVisibility(index == TAB_GRAPH ? View.VISIBLE : View.GONE);
        layoutTabHistory.setVisibility(index == TAB_HISTORY ? View.VISIBLE : View.GONE);
    }

    private void openGraph() {
        String subjectName = tvSelectedSubjectName.getText().toString();
        if (selectedRemoteSubjectId > 0)
            MainActivity.withHost(this, host -> host.openKnowledgeGraph(selectedRemoteSubjectId, subjectName));
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putBoolean(STATE_SORT_COVERAGE, sortByCoverage);
        outState.putInt(STATE_DETAIL_TAB, detailTabIndex);
        outState.putLong(STATE_SUBJECT_ID, selectedRemoteSubjectId);
    }

    @Override
    public void onDestroyView() {
        if (paletteDialog != null) paletteDialog.dismiss();
        ++subjectViewVersion;
        editingSubjectId = -1L;
        editingSubjectCard = null;
        editingColorHex = null;
        editingColorChosen = false;
        savingSubject = false;
        deletingSubject = false;
        ++subjectListRequestVersion;
        ++subjectDetailRequestVersion;
        ++graphRequestVersion;
        ++historyRequestVersion;
        if (previewLoader != null) previewLoader.close();
        previewLoader = null;
        headerTopBar = null;
        layoutSubjectsList = null;
        layoutSlidesContainer = null;
        layoutScanHistory = null;
        layoutSubjectConcepts = null;
        tvSubjectGraphState = null;
        layoutSubjectDetail = null;
        tvSubjectCountBadge = null;
        tvSubjectsEmpty = null;
        tvSelectedSubjectName = null;
        tvSelectedSubjectMeta = null;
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

    private static final class SubjectCardBinder {
        static void bind(@NonNull Fragment fragment, @NonNull View card, @NonNull SubjectItem item) {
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

            SubjectStats stats = item.stats;
            SubjectVisualStyle style = item.visualStyle;

            iconBox.setBackgroundResource(style.iconBgRes);
            ivIcon.setImageResource(style.iconRes);
            tvCode.setText(item.code);
            tvCode.setTextColor(ContextCompat.getColor(fragment.requireContext(), style.accentColorRes));
            tvCredits.setText(fragment.getString(R.string.subjects_credits_format, stats.credits));
            tvTitle.setText(item.titleRes);
            tvGaps.setText(fragment.getString(R.string.subjects_gaps_format, stats.gaps));
            tvLectures.setText(fragment.getString(R.string.subjects_lectures_format, stats.lectures));
            tvCoverage.setText(fragment.getString(R.string.subjects_coverage_format, stats.coverage));

            int progressColor = ContextCompat.getColor(fragment.requireContext(),
                    style.masteredStyle ? R.color.lg_mastered : R.color.lg_primary_accent);
            int trackColor = ContextCompat.getColor(fragment.requireContext(), R.color.lg_surface_pill_info);
            tvCoverage.setTextColor(progressColor);
            ivCoverage.setImageResource(style.masteredStyle ? R.drawable.ic_check_circle : R.drawable.ic_chart_bar);
            progress.setIndicatorColor(progressColor);
            progress.setTrackColor(trackColor);
            progress.setProgress(stats.coverage);
        }
    }
}
