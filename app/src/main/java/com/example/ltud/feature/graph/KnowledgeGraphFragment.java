package com.example.ltud.feature.graph;

import android.graphics.Typeface;
import android.graphics.Rect;
import android.os.Bundle;
import android.text.SpannableStringBuilder;
import android.text.style.ForegroundColorSpan;
import android.text.style.StyleSpan;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.TextView;

import androidx.annotation.ColorRes;
import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.appcompat.widget.ListPopupWindow;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.example.ltud.R;
import com.example.ltud.core.components.AppHeaderView;
import com.example.ltud.core.components.KnowledgeGraphData;
import com.example.ltud.core.components.KnowledgeGraphHelper;
import com.example.ltud.core.components.KnowledgeGraph2DView;
import com.example.ltud.core.ui.TextSpanHelper;
import com.example.ltud.data.remote.dto.SubjectGraphDto;
import com.example.ltud.data.remote.dto.SubjectDto;
import com.example.ltud.data.repository.GraphRepository;
import com.example.ltud.data.repository.SubjectRepository;
import com.example.ltud.feature.home.BottomNavHelper;
import com.example.ltud.feature.home.MainNavigator;
import com.example.ltud.feature.profile.ProfileAvatarStorage;
import org.json.JSONException;
import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.text.Collator;

public final class KnowledgeGraphFragment extends Fragment {

    private static final String ARG_SUBJECT_NAME = "arg_subject_name";
    private static final String ARG_SUBJECT_ID = "arg_subject_id";
    private static final String ARG_FOCUSED_NODE_ID = "arg_focused_node_id";
    private static final String STATE_SUBJECT_ID = "state_subject_id";
    private static final String STATE_SUBJECT_NAME = "state_subject_name";
    private static final String STATE_SELECTED_NODE_ID = "state_selected_node_id";

    private AppHeaderView headerKnowledgeGraph;
    private KnowledgeGraphHelper graphHelper;
    private KnowledgeGraph2DView graphCanvas;
    private KnowledgeGraphData.GraphData currentGraphData;
    private ListPopupWindow subjectPopup;
    private View layoutSelectedNodeHeader;
    private TextView tvSelectedNodeTitle;
    private TextView tvSelectedNodeMeta;
    private TextView tvNodeSeverity;
    private View badgeNodeSeverity;
    private TextView tvDiagnosticSummary;
    private View btnGraphAiCards;
    private boolean graphLoaded;
    private View btnGraphZoomIn;
    private View btnGraphZoomOut;
    private View btnGraphRecenter;
    private View btnExpandKnowledgeGraph;
    private View filterAll;
    private View filterGap;
    private View filterFragile;
    private View filterMastered;
    private View btnStudyNow;
    private GraphRepository graphs;
    private SubjectRepository subjects;
    private long subjectId;
    private long selectedNodeId = -1L;
    private int graphRequestVersion;
    private int subjectListRequestVersion;

    public KnowledgeGraphFragment() {
        super(R.layout.fragment_knowledge_graph);
    }

    public static KnowledgeGraphFragment newInstance(@Nullable String subjectName) {
        return newInstance(-1, subjectName);
    }

    public static KnowledgeGraphFragment newInstance(long subjectId, @Nullable String subjectName) {
        return newInstance(subjectId, subjectName, -1);
    }

    public static KnowledgeGraphFragment newInstance(long subjectId, @Nullable String subjectName,
                                                      long focusedNodeId) {
        KnowledgeGraphFragment fragment = new KnowledgeGraphFragment();
        Bundle args = new Bundle();
        args.putLong(ARG_SUBJECT_ID, subjectId);
        if (focusedNodeId > 0) args.putLong(ARG_FOCUSED_NODE_ID, focusedNodeId);
        if (subjectName != null) {
            args.putString(ARG_SUBJECT_NAME, subjectName);
        }
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        initViews(view);
        clearSelectedNode();
        graphs = new GraphRepository(requireContext());
        subjects = new SubjectRepository(requireContext());
        subjectId = getArguments() == null ? -1 : getArguments().getLong(ARG_SUBJECT_ID, -1);
        selectedNodeId = getArguments() == null ? -1L : getArguments().getLong(ARG_FOCUSED_NODE_ID, -1L);
        if (savedInstanceState != null) {
            subjectId = savedInstanceState.getLong(STATE_SUBJECT_ID, subjectId);
            selectedNodeId = savedInstanceState.getLong(STATE_SELECTED_NODE_ID, selectedNodeId);
            String selectedName = savedInstanceState.getString(STATE_SUBJECT_NAME);
            if (selectedName != null) headerKnowledgeGraph.setPillText(selectedName);
        }

        if (savedInstanceState == null && getArguments() != null
                && getArguments().containsKey(ARG_SUBJECT_NAME)) {
            headerKnowledgeGraph.setPillText(
                    getArguments().getString(ARG_SUBJECT_NAME, getString(R.string.graph_subject_pill)));
        }

        currentGraphData = new KnowledgeGraphData.GraphData(Collections.emptyList(), Collections.emptyList());
        graphHelper.setGraphData(currentGraphData);
        updateFilterCounts();
        tvDiagnosticSummary.setText(R.string.graph_loading_live);
        setupListeners();
    }

    @Override public void onResume() {
        super.onResume();
        if (graphHelper != null) loadGraph();
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putLong(STATE_SUBJECT_ID, subjectId);
        outState.putLong(STATE_SELECTED_NODE_ID, selectedNodeId);
        if (headerKnowledgeGraph != null) {
            outState.putString(STATE_SUBJECT_NAME, headerKnowledgeGraph.getPillText().toString());
        }
    }

    private void loadGraph() {
        int requestVersion = ++graphRequestVersion;
        graphLoaded = false;
        btnGraphAiCards.setEnabled(false);
        if (subjectId <= 0) {
            clearSelectedNode();
            tvDiagnosticSummary.setText(R.string.graph_select_subject);
            return;
        }
        tvDiagnosticSummary.setText(R.string.graph_loading_live);
        long requestedSubjectId = subjectId;
        graphs.graph(requestedSubjectId, result -> {
            if (!isAdded() || graphHelper == null || requestVersion != graphRequestVersion) return;
            if (!result.isSuccess() || result.value == null) {
                tvDiagnosticSummary.setText(getString(R.string.graph_load_error, result.code));
                return;
            }
            try {
                SubjectGraphDto graph = SubjectGraphDto.fromJson(result.value);
                long focus = selectedNodeId;
                clearSelectedNode();
                currentGraphData = graph.toCanvas();
                graphHelper.setGraphData(currentGraphData);
                graphLoaded = true;
                updateFilterCounts();
                tvDiagnosticSummary.setText(graph.nodes.isEmpty()
                        ? R.string.graph_empty_live : R.string.graph_select_node_live);
                if (focus > 0) {
                    for (KnowledgeGraphData.GraphNode node : currentGraphData.nodes) {
                        if (node.id.equals(String.valueOf(focus))) {
                            graphCanvas.setFocusedNodeId(node.id);
                            bindSelectedNode(node);
                            break;
                        }
                    }
                }
                if (graph.needsLayout() && !graph.nodes.isEmpty()
                        && graph.nodes.size() <= 1000 && graph.edges.size() <= 5000) {
                    requestMissingLayout(result.value, requestVersion);
                }
            } catch (JSONException error) {
                tvDiagnosticSummary.setText(R.string.graph_invalid_response);
            }
        });
    }

    private void requestMissingLayout(JSONObject saved, int requestVersion) {
        try {
            JSONArray requestNodes = new JSONArray();
            JSONArray sourceNodes = saved.getJSONArray("nodes");
            for (int i = 0; i < sourceNodes.length(); i++) {
                JSONObject node = sourceNodes.getJSONObject(i);
                JSONObject item = new JSONObject().put("canonical_key", node.getString("canonical_key"));
                for (String key : new String[]{"pos_x", "pos_y", "pos_z"}) {
                    double value = node.optDouble(key, Double.NaN);
                    if (Double.isFinite(value) && value >= 0 && value <= 1) item.put(key, value);
                }
                requestNodes.put(item);
            }
            JSONArray requestEdges = new JSONArray();
            JSONArray savedEdges = saved.getJSONArray("edges");
            for (int i = 0; i < savedEdges.length(); i++) {
                JSONObject edge = savedEdges.getJSONObject(i);
                requestEdges.put(new JSONObject()
                        .put("source_canonical_key", edge.getString("source_canonical_key"))
                        .put("target_canonical_key", edge.getString("target_canonical_key"))
                        .put("relation_type", edge.getString("relation_type"))
                        .put("weight", edge.getDouble("weight")));
            }
            JSONObject request = new JSONObject().put("nodes", requestNodes).put("edges", requestEdges);
            graphs.layout(request, result -> {
                if (!isAdded() || graphHelper == null || requestVersion != graphRequestVersion
                        || !result.isSuccess() || result.value == null) return;
                try {
                    Map<String, JSONObject> layoutNodes = new HashMap<>();
                    JSONArray computed = result.value.getJSONArray("nodes");
                    for (int i = 0; i < computed.length(); i++) {
                        JSONObject node = computed.getJSONObject(i);
                        layoutNodes.put(node.getString("canonical_key"), node);
                    }
                    for (int i = 0; i < sourceNodes.length(); i++) {
                        JSONObject node = sourceNodes.getJSONObject(i);
                        JSONObject layout = layoutNodes.get(node.getString("canonical_key"));
                        if (layout == null) continue;
                        for (String key : new String[]{"pos_x", "pos_y", "pos_z"}) {
                            if (layout.has(key) && !layout.isNull(key)) node.put(key, layout.get(key));
                        }
                    }
                    String focusedNode = graphCanvas.getFocusedNodeId();
                    currentGraphData = SubjectGraphDto.fromJson(saved).toCanvas();
                    graphHelper.setGraphData(currentGraphData);
                    if (focusedNode != null) graphCanvas.setFocusedNodeId(focusedNode);
                } catch (JSONException ignored) {
                    // The canvas retains its local fallback positions.
                }
            });
        } catch (JSONException ignored) {
            // The canvas retains its local fallback positions.
        }
    }

    private void initViews(@NonNull View view) {
        headerKnowledgeGraph = view.findViewById(R.id.headerKnowledgeGraph);
        View canvasFrame = view.findViewById(R.id.frameKnowledgeGraphCanvas);
        canvasFrame.setClipToOutline(true);
        graphCanvas = view.findViewById(R.id.knowledgeGraphCanvas);
        graphHelper = new KnowledgeGraphHelper(graphCanvas);
        layoutSelectedNodeHeader = view.findViewById(R.id.layoutSelectedNodeHeader);
        tvSelectedNodeTitle = view.findViewById(R.id.tvSelectedNodeTitle);
        tvSelectedNodeMeta = view.findViewById(R.id.tvSelectedNodeMeta);
        tvNodeSeverity = view.findViewById(R.id.tvNodeSeverity);
        badgeNodeSeverity = view.findViewById(R.id.badgeNodeSeverity);
        tvDiagnosticSummary = view.findViewById(R.id.tvDiagnosticSummary);
        btnGraphAiCards = view.findViewById(R.id.btnGraphAiCards);

        btnGraphZoomIn = view.findViewById(R.id.btnGraphZoomIn);
        btnGraphZoomOut = view.findViewById(R.id.btnGraphZoomOut);
        btnGraphRecenter = view.findViewById(R.id.btnGraphRecenter);
        btnExpandKnowledgeGraph = view.findViewById(R.id.btnExpandKnowledgeGraph);

        filterAll = view.findViewById(R.id.filterAll);
        filterGap = view.findViewById(R.id.filterGap);
        filterFragile = view.findViewById(R.id.filterFragile);
        filterMastered = view.findViewById(R.id.filterMastered);
        btnStudyNow = view.findViewById(R.id.btnStudyNow);
    }

    private void setupListeners() {
        graphHelper.bindZoomControls(btnGraphZoomIn, btnGraphZoomOut, btnGraphRecenter);
        graphHelper.bindExpandButton(btnExpandKnowledgeGraph, () -> headerKnowledgeGraph != null
                ? headerKnowledgeGraph.getPillText().toString()
                : null);
        graphHelper.bindStatusFilters(filterAll, filterGap, filterFragile, filterMastered);

        ProfileAvatarStorage.bindHeaderOnResume(getViewLifecycleOwner(), headerKnowledgeGraph);
        headerKnowledgeGraph.setOnBackClickListener(v -> requireActivity()
                .getOnBackPressedDispatcher().onBackPressed());
        headerKnowledgeGraph.setOnPillClickListener(this::showSubjectPicker);
        requireView().findViewById(R.id.btnGraphCards).setOnClickListener(v ->
                MainNavigator.withNavigator(this, nav -> nav.openSubjectCards(subjectId)));
        btnStudyNow.setOnClickListener(v -> {
            long targetNodeId = graphLoaded ? selectedNodeId : -1L;
            MainNavigator.withNavigator(this, nav -> nav.openQuizForConcept(subjectId, targetNodeId));
        });
        btnGraphAiCards.setOnClickListener(v -> {
            if (graphLoaded && subjectId > 0 && selectedNodeId > 0) {
                NodeFlashcardSheet.show(getChildFragmentManager(), subjectId, selectedNodeId,
                        tvSelectedNodeTitle.getText().toString());
            }
        });
        BottomNavHelper.bindFragmentProfileAvatar(this, headerKnowledgeGraph);

        graphHelper.setOnNodeSelectedListener(this::bindSelectedNode);
    }

    private void showSubjectPicker(@NonNull View anchor) {
        if (subjectPopup != null && subjectPopup.isShowing()) {
            subjectPopup.dismiss();
            return;
        }
        int requestVersion = ++subjectListRequestVersion;
        loadSubjectPage(1, new ArrayList<>(), requestVersion, anchor);
    }

    private void loadSubjectPage(int page, @NonNull List<SubjectDto> collected,
                                 int requestVersion, @NonNull View anchor) {
        subjects.listSubjects(page, 50, null, "updated_at_desc", result -> {
            if (!isAdded() || headerKnowledgeGraph == null
                    || requestVersion != subjectListRequestVersion) return;
            if (!result.isSuccess() || result.value == null) {
                tvDiagnosticSummary.setText(R.string.subject_load_failed);
                return;
            }
            collected.addAll(result.value.subjects);
            if (result.value.subjects.size() == 50) {
                loadSubjectPage(page + 1, collected, requestVersion, anchor);
                return;
            }
            if (collected.isEmpty()) {
                tvDiagnosticSummary.setText(R.string.graph_select_subject);
                return;
            }
            Collator collator = Collator.getInstance(getResources().getConfiguration().getLocales().get(0));
            collected.sort((first, second) -> {
                int byName = collator.compare(first.name, second.name);
                return byName != 0 ? byName : Long.compare(first.id, second.id);
            });
            List<String> names = new ArrayList<>(collected.size());
            int selected = -1;
            for (int i = 0; i < collected.size(); i++) {
                names.add(collected.get(i).name);
                if (collected.get(i).id == subjectId) selected = i;
            }
            ListPopupWindow popup = new ListPopupWindow(requireContext());
            subjectPopup = popup;
            popup.setAnchorView(anchor);
            popup.setModal(true);
            popup.setOnDismissListener(() -> {
                if (subjectPopup == popup) subjectPopup = null;
            });
            int popupWidth = Math.max(anchor.getWidth(),
                    (int) (220 * getResources().getDisplayMetrics().density));
            popup.setWidth(popupWidth);
            ArrayAdapter<String> adapter = new ArrayAdapter<>(requireContext(),
                    R.layout.item_graph_subject_dropdown, names);
            popup.setAdapter(adapter);
            View sampleRow = adapter.getView(0, null, new android.widget.ListView(requireContext()));
            int rowHeight = sampleRow.getLayoutParams().height;
            Rect backgroundPadding = new Rect();
            if (popup.getBackground() != null) popup.getBackground().getPadding(backgroundPadding);
            popup.setHeight(Math.min(names.size(), 5) * rowHeight
                    + backgroundPadding.top + backgroundPadding.bottom);
            popup.setOnItemClickListener((parent, row, position, id) -> {
                SubjectDto subject = collected.get(position);
                popup.dismiss();
                if (subject.id == subjectId) return;
                subjectId = subject.id;
                clearSelectedNode();
                headerKnowledgeGraph.setPillText(subject.name);
                currentGraphData = new KnowledgeGraphData.GraphData(
                        Collections.emptyList(), Collections.emptyList());
                graphHelper.setGraphData(currentGraphData);
                graphHelper.setStatusFilter(KnowledgeGraphData.STATUS_ALL);
                updateFilterCounts();
                loadGraph();
            });
            popup.show();
            popup.getListView().setDivider(null);
            popup.getListView().setDividerHeight(0);
            popup.getListView().setChoiceMode(android.widget.ListView.CHOICE_MODE_SINGLE);
            if (selected >= 0) {
                popup.getListView().setItemChecked(selected, true);
            }
        });
    }

    private void updateFilterCounts() {
        int all = 0, gap = 0, fragile = 0, mastered = 0;
        for (KnowledgeGraphData.GraphNode node : currentGraphData.nodes) {
            all++;
            if (node.status == KnowledgeGraphData.STATUS_GAP) gap++;
            else if (node.status == KnowledgeGraphData.STATUS_FRAGILE) fragile++;
            else if (node.status == KnowledgeGraphData.STATUS_MASTERED) mastered++;
        }
        ((TextView) requireView().findViewById(R.id.tvFilterAllCount)).setText(String.valueOf(all));
        ((TextView) requireView().findViewById(R.id.tvFilterGap)).setText(
                getString(R.string.graph_filter_gap_count, gap));
        ((TextView) requireView().findViewById(R.id.tvFilterFragile)).setText(
                getString(R.string.graph_filter_fragile_count, fragile));
        ((TextView) requireView().findViewById(R.id.tvFilterMastered)).setText(
                getString(R.string.graph_filter_mastered_count, mastered));
    }

    private void clearSelectedNode() {
        selectedNodeId = -1L;
        layoutSelectedNodeHeader.setVisibility(View.GONE);
        tvSelectedNodeTitle.setText("");
        tvSelectedNodeMeta.setText("");
        tvNodeSeverity.setText("");
        btnGraphAiCards.setEnabled(false);
    }

    private void bindSelectedNode(@NonNull KnowledgeGraphData.GraphNode node) {
        selectedNodeId = parsePositiveId(node.id);
        layoutSelectedNodeHeader.setVisibility(View.VISIBLE);
        tvSelectedNodeTitle.setText(node.label);
        tvSelectedNodeMeta.setText(node.meta);
        tvDiagnosticSummary.setText(getString(R.string.graph_diag_node_format, node.label));
        applyNodeSeverityBadge(node.status);
        btnGraphAiCards.setEnabled(graphLoaded && subjectId > 0 && selectedNodeId > 0);
    }

    private static long parsePositiveId(@Nullable String rawId) {
        if (rawId == null || rawId.trim().isEmpty()) {
            return -1L;
        }
        try {
            long parsed = Long.parseLong(rawId.trim());
            return parsed > 0 ? parsed : -1L;
        } catch (NumberFormatException ignored) {
            return -1L;
        }
    }

    private void applyNodeSeverityBadge(int status) {
        if (status == KnowledgeGraphData.STATUS_GAP) {
            styleSeverityBadge(
                    R.drawable.bg_pill_gap,
                    R.string.graph_severity_priority_gap,
                    R.color.lg_gap_text
            );
        } else if (status == KnowledgeGraphData.STATUS_FRAGILE) {
            styleSeverityBadge(
                    R.drawable.bg_pill_fragile,
                    R.string.graph_severity_fragile,
                    R.color.lg_fragile_text
            );
        } else if (status == KnowledgeGraphData.STATUS_MASTERED) {
            styleSeverityBadge(
                    R.drawable.bg_pill_mastered,
                    R.string.graph_severity_mastered,
                    R.color.lg_mastered_text
            );
        } else {
            styleSeverityBadge(
                    R.drawable.bg_pill_surface,
                    R.string.graph_severity_unexplored,
                    R.color.lg_text_secondary
            );
        }
    }

    private void styleSeverityBadge(
            @DrawableRes int backgroundRes,
            @StringRes int labelRes,
            @ColorRes int textColorRes
    ) {
        badgeNodeSeverity.setBackgroundResource(backgroundRes);
        tvNodeSeverity.setText(labelRes);
        tvNodeSeverity.setTextColor(ContextCompat.getColor(requireContext(), textColorRes));
    }

    private void renderDefaultDiagnosticText() {
        String prefix = getString(R.string.graph_diag_prefix);
        String body = getString(R.string.graph_diag_default_body);
        String fullText = prefix + body;

        SpannableStringBuilder builder = new SpannableStringBuilder(fullText);
        TextSpanHelper.setRangeSpans(
                builder,
                0,
                prefix.length(),
                new StyleSpan(Typeface.BOLD),
                new ForegroundColorSpan(ContextCompat.getColor(requireContext(), R.color.text_primary))
        );
        TextSpanHelper.applyBoldUnderlineColor(
                builder,
                fullText,
                getString(R.string.graph_diag_default_highlight),
                ContextCompat.getColor(requireContext(), R.color.lg_fragile_text)
        );
        tvDiagnosticSummary.setText(builder);
    }

    @Override
    public void onDestroyView() {
        graphRequestVersion++;
        subjectListRequestVersion++;
        if (subjectPopup != null) subjectPopup.dismiss();
        subjectPopup = null;
        if (graphHelper != null) {
            graphHelper.release();
            graphHelper = null;
            graphCanvas = null;
        }
        headerKnowledgeGraph = null;
        layoutSelectedNodeHeader = null;
        tvSelectedNodeTitle = null;
        tvSelectedNodeMeta = null;
        tvNodeSeverity = null;
        badgeNodeSeverity = null;
        tvDiagnosticSummary = null;
        btnGraphAiCards = null;
        graphLoaded = false;
        btnGraphZoomIn = null;
        btnGraphZoomOut = null;
        btnGraphRecenter = null;
        btnExpandKnowledgeGraph = null;
        filterAll = null;
        filterGap = null;
        filterFragile = null;
        filterMastered = null;
        btnStudyNow = null;
        super.onDestroyView();
    }
}
