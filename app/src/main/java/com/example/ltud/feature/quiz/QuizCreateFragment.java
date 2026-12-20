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
import com.example.ltud.data.remote.dto.QuizDtos;
import com.example.ltud.data.remote.dto.ScanDto;
import com.example.ltud.data.remote.dto.SubjectDto;
import com.example.ltud.data.remote.dto.SubjectGraphDto;
import com.example.ltud.databinding.FragmentQuizCreateBinding;
import com.example.ltud.feature.quiz.model.QuizSourceType;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.chip.Chip;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * 06.T1 — Create quiz with AI screen backed by POST /subjects/{id}/quizzes.
 */
public final class QuizCreateFragment extends BaseFragment<FragmentQuizCreateBinding> {

    private static final String ARG_SOURCE = "arg_source";
    private static final String ARG_SUBJECT_ID = "arg_subject_id";
    private static final String ARG_NODE_ID = "arg_node_id";

    private QuizFlowViewModel viewModel;
    private QuizSourceType selectedSource = QuizSourceType.KNOWLEDGE_GRAPH;
    private long requestedSubjectId;
    private long requestedNodeId;
    private boolean appliedRequestedNodeId;
    @Nullable
    private SubjectDto selectedSubject;
    @Nullable
    private SubjectGraphDto currentGraph;
    @NonNull
    private List<SubjectDto> availableSubjects = new ArrayList<>();
    @Nullable
    private Long selectedScanId;
    @NonNull
    private final Set<Long> selectedNodeIds = new LinkedHashSet<>();
    private boolean navigatedToReady;

    @NonNull
    public static QuizCreateFragment newInstance(
            @Nullable QuizSourceType preselectedSource,
            long preselectedSubjectId
    ) {
        return newInstance(preselectedSource, preselectedSubjectId, 0L);
    }

    @NonNull
    public static QuizCreateFragment newInstance(
            @Nullable QuizSourceType preselectedSource,
            long preselectedSubjectId,
            long preselectedNodeId
    ) {
        QuizCreateFragment fragment = new QuizCreateFragment();
        Bundle args = new Bundle();
        if (preselectedSource != null) {
            args.putString(ARG_SOURCE, preselectedSource.name());
        }
        args.putLong(ARG_SUBJECT_ID, preselectedSubjectId);
        if (preselectedNodeId > 0) {
            args.putLong(ARG_NODE_ID, preselectedNodeId);
        }
        fragment.setArguments(args);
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

        requestedNodeId = 0L;
        appliedRequestedNodeId = false;
        Bundle args = getArguments();
        if (args != null) {
            requestedSubjectId = args.getLong(ARG_SUBJECT_ID, 0L);
            requestedNodeId = args.getLong(ARG_NODE_ID, 0L);
            if (args.containsKey(ARG_SOURCE)) {
                try {
                    selectedSource = QuizSourceType.valueOf(args.getString(ARG_SOURCE));
                } catch (IllegalArgumentException ignored) {
                    selectedSource = QuizSourceType.KNOWLEDGE_GRAPH;
                }
            }
        }
        renderSourceSelection();
        updateSubmitEnabled();
    }

    @Override
    protected void initListeners() {
        FragmentQuizCreateBinding b = getBinding();
        b.headerTopBar.setOnBackClickListener(v -> getParentFragmentManager().popBackStack());

        b.actCreateSubject.setOnItemClickListener((parent, view, position, id) -> {
            if (position >= 0 && position < availableSubjects.size()) {
                selectSubject(availableSubjects.get(position));
            }
        });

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
        viewModel.getSubjectsState().observe(getViewLifecycleOwner(), this::renderSubjects);
        viewModel.getGraphState().observe(getViewLifecycleOwner(), this::renderGraphState);
        viewModel.getCreateState().observe(getViewLifecycleOwner(), this::renderCreateState);
    }

    @Override
    protected void loadData() {
        viewModel.loadSubjects();
    }

    private void renderSubjects(@NonNull UiState<List<SubjectDto>> state) {
        if (!hasBinding()) return;
        FragmentQuizCreateBinding b = getBinding();
        List<SubjectDto> list = state.getData();
        if (list == null || list.isEmpty()) {
            availableSubjects = new ArrayList<>();
            selectedSubject = null;
            if (state.getStatus() == UiState.Status.EMPTY) {
                b.tvSelectedSourceDetail.setText(R.string.quiz_create_no_subjects);
            }
            updateSubmitEnabled();
            return;
        }
        availableSubjects = list;
        String[] labels = new String[list.size()];
        SubjectDto match = null;
        for (int i = 0; i < list.size(); i++) {
            SubjectDto s = list.get(i);
            labels[i] = s.code != null && !s.code.trim().isEmpty()
                    ? s.code.trim() + " · " + s.name
                    : s.name;
            if (requestedSubjectId > 0 && s.id == requestedSubjectId) {
                match = s;
            }
        }
        b.actCreateSubject.setSimpleItems(labels);
        if (selectedSubject == null) {
            selectSubject(match != null ? match : list.get(0));
        }
    }

    private void selectSubject(@NonNull SubjectDto subject) {
        selectedSubject = subject;
        selectedScanId = null;
        selectedNodeIds.clear();
        if (requestedSubjectId > 0 && subject.id != requestedSubjectId) {
            appliedRequestedNodeId = true;
        }
        currentGraph = null;
        String label = subject.code != null && !subject.code.trim().isEmpty()
                ? subject.code.trim() + " · " + subject.name
                : subject.name;
        getBinding().actCreateSubject.setText(label, false);
        viewModel.loadSubjectGraph(subject.id);
        renderSourceSelection();
        updateSubmitEnabled();
    }

    private void renderGraphState(@NonNull UiState<SubjectGraphDto> state) {
        if (!hasBinding()) return;
        if (state.getStatus() == UiState.Status.SUCCESS && state.getData() != null) {
            currentGraph = state.getData();
            renderSourceSelection();
            updateSubmitEnabled();
        } else if (state.getStatus() == UiState.Status.ERROR && state.getErrorMessage() != null) {
            getBinding().tvSelectedSourceDetail.setText(state.getErrorMessage());
        }
    }

    private void selectSource(@NonNull QuizSourceType source) {
        selectedSource = source;
        renderSourceSelection();
        updateSubmitEnabled();
    }

    private void renderSourceSelection() {
        if (!hasBinding()) return;
        FragmentQuizCreateBinding b = getBinding();
        styleSourceCard(b.cardSourceAll, b.tvSourceAllTitle, selectedSource == QuizSourceType.ALL_SUBJECT);
        styleSourceCard(b.cardSourcePdf, b.tvSourcePdfTitle, selectedSource == QuizSourceType.PDF_SLIDE);
        styleSourceCard(b.cardSourceKg, b.tvSourceKgTitle, selectedSource == QuizSourceType.KNOWLEDGE_GRAPH);
        styleSourceCard(b.cardSourceWeak, b.tvSourceWeakTitle, selectedSource == QuizSourceType.WEAK_CONCEPTS);

        b.chipGroupSourceItems.setOnCheckedStateChangeListener(null);
        b.chipGroupSourceItems.removeAllViews();

        if (selectedSubject == null) {
            b.chipGroupSourceItems.setVisibility(View.GONE);
            updateSubmitEnabled();
            return;
        }

        if (currentGraph == null) {
            b.chipGroupSourceItems.setVisibility(View.GONE);
            b.tvSelectedSourceDetail.setText(R.string.review_queue_loading);
            updateSubmitEnabled();
            return;
        }

        if (selectedSource == QuizSourceType.PDF_SLIDE) {
            List<ScanDto> completedScans = new ArrayList<>();
            for (ScanDto s : currentGraph.scans) {
                if ("COMPLETED".equals(s.status)) {
                    completedScans.add(s);
                }
            }
            if (completedScans.isEmpty()) {
                b.chipGroupSourceItems.setVisibility(View.GONE);
                b.tvSelectedSourceDetail.setText(R.string.quiz_create_no_scans);
            } else {
                b.tvSelectedSourceDetail.setText(R.string.quiz_create_pick_scan);
                b.chipGroupSourceItems.setSingleSelection(true);
                b.chipGroupSourceItems.setSelectionRequired(true);
                b.chipGroupSourceItems.setVisibility(View.VISIBLE);
                if (selectedScanId == null) {
                    selectedScanId = completedScans.get(0).id;
                }
                for (ScanDto scan : completedScans) {
                    Chip chip = (Chip) getLayoutInflater().inflate(
                            R.layout.item_quiz_filter_chip, b.chipGroupSourceItems, false);
                    chip.setId(View.generateViewId());
                    chip.setText(scan.title);
                    chip.setTag(scan.id);
                    chip.setChecked(selectedScanId != null && selectedScanId == scan.id);
                    b.chipGroupSourceItems.addView(chip);
                }
                b.chipGroupSourceItems.setOnCheckedStateChangeListener((group, checkedIds) -> {
                    if (checkedIds.isEmpty()) return;
                    View v = group.findViewById(checkedIds.get(0));
                    if (v != null && v.getTag() instanceof Long) {
                        selectedScanId = (Long) v.getTag();
                        updateSubmitEnabled();
                    }
                });
            }
        } else if (selectedSource == QuizSourceType.KNOWLEDGE_GRAPH) {
            if (currentGraph.nodes.isEmpty()) {
                b.chipGroupSourceItems.setVisibility(View.GONE);
                b.tvSelectedSourceDetail.setText(R.string.quiz_create_no_concepts);
            } else {
                b.tvSelectedSourceDetail.setText(R.string.quiz_create_pick_concepts);
                b.chipGroupSourceItems.setSingleSelection(false);
                b.chipGroupSourceItems.setSelectionRequired(false);
                b.chipGroupSourceItems.setVisibility(View.VISIBLE);
                if (!appliedRequestedNodeId && requestedNodeId > 0) {
                    appliedRequestedNodeId = true;
                    for (SubjectGraphDto.Node node : currentGraph.nodes) {
                        if (node.id == requestedNodeId) {
                            selectedNodeIds.clear();
                            selectedNodeIds.add(node.id);
                            break;
                        }
                    }
                }
                if (selectedNodeIds.isEmpty()) {
                    selectedNodeIds.add(currentGraph.nodes.get(0).id);
                }
                for (SubjectGraphDto.Node node : currentGraph.nodes) {
                    Chip chip = (Chip) getLayoutInflater().inflate(
                            R.layout.item_quiz_filter_chip, b.chipGroupSourceItems, false);
                    chip.setId(View.generateViewId());
                    chip.setText(node.title);
                    chip.setChecked(selectedNodeIds.contains(node.id));
                    chip.setOnCheckedChangeListener((buttonView, isChecked) -> {
                        if (isChecked) selectedNodeIds.add(node.id);
                        else selectedNodeIds.remove(node.id);
                        updateSubmitEnabled();
                    });
                    b.chipGroupSourceItems.addView(chip);
                }
            }
        } else if (selectedSource == QuizSourceType.WEAK_CONCEPTS) {
            b.chipGroupSourceItems.setVisibility(View.GONE);
            int weakCount = 0;
            for (SubjectGraphDto.Node node : currentGraph.nodes) {
                if ("GAP".equals(node.masteryStatus) || "FRAGILE".equals(node.masteryStatus)) {
                    weakCount++;
                }
            }
            if (weakCount > 0) {
                b.tvSelectedSourceDetail.setText(getString(R.string.quiz_create_weak_count, weakCount));
            } else {
                b.tvSelectedSourceDetail.setText(R.string.quiz_create_weak_empty);
            }
        } else {
            b.chipGroupSourceItems.setVisibility(View.GONE);
            b.tvSelectedSourceDetail.setText(
                    getString(R.string.quiz_create_all_subject_count, currentGraph.nodes.size()));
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
        boolean hasTypes = b.chipTypeMcq.isChecked() || b.chipTypeEssay.isChecked();
        boolean hasSource = false;
        if (selectedSubject != null && currentGraph != null) {
            switch (selectedSource) {
                case PDF_SLIDE:
                    hasSource = selectedScanId != null && selectedScanId > 0;
                    break;
                case KNOWLEDGE_GRAPH:
                    hasSource = !selectedNodeIds.isEmpty();
                    break;
                case WEAK_CONCEPTS:
                    for (SubjectGraphDto.Node n : currentGraph.nodes) {
                        if ("GAP".equals(n.masteryStatus) || "FRAGILE".equals(n.masteryStatus)) {
                            hasSource = true;
                            break;
                        }
                    }
                    break;
                case ALL_SUBJECT:
                    hasSource = !currentGraph.nodes.isEmpty();
                    break;
            }
        }
        UiState<QuizDtos.QuizDetailDto> state = viewModel.getCreateState().getValue();
        boolean loading = state != null && state.getStatus() == UiState.Status.LOADING;
        b.btnGenerateQuiz.setEnabled(hasTypes && hasSource && !loading);
    }

    private void submitCreate() {
        if (!hasBinding() || selectedSubject == null) return;
        FragmentQuizCreateBinding b = getBinding();
        List<String> questionTypes = new ArrayList<>();
        if (b.chipTypeMcq.isChecked()) questionTypes.add("MCQ");
        if (b.chipTypeEssay.isChecked()) questionTypes.add("SOCRATIC_OPEN");
        if (questionTypes.isEmpty()) return;

        int count = b.toggleCount.getCheckedButtonId() == R.id.btnCount5 ? 5 : 10;
        int difficulty = 2;
        int diffId = b.toggleDifficulty.getCheckedButtonId();
        if (diffId == R.id.btnDiffBasic) difficulty = 1;
        else if (diffId == R.id.btnDiffAdvanced) difficulty = 3;

        String wireSource;
        Long scanIdArg = null;
        List<Long> nodeIdsArg = null;
        switch (selectedSource) {
            case PDF_SLIDE:
                wireSource = "DOCUMENT";
                scanIdArg = selectedScanId;
                break;
            case KNOWLEDGE_GRAPH:
                wireSource = "CONCEPT";
                nodeIdsArg = new ArrayList<>(selectedNodeIds);
                break;
            case WEAK_CONCEPTS:
                wireSource = "KNOWLEDGE_GAPS";
                break;
            case ALL_SUBJECT:
            default:
                wireSource = "SUBJECT";
                break;
        }

        viewModel.createQuiz(
                selectedSubject.id,
                wireSource,
                scanIdArg,
                nodeIdsArg,
                count,
                difficulty,
                questionTypes
        );
    }

    private void renderCreateState(@NonNull UiState<QuizDtos.QuizDetailDto> state) {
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
            QuizDtos.QuizDetailDto detail = state.getData();
            viewModel.resetCreateState();
            QuizNavigator.withNavigator(this, nav -> nav.openReady(detail.subjectId, detail.quizId));
        }
    }
}
