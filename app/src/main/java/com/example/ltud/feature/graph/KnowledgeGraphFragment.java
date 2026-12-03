package com.example.ltud.feature.graph;

import android.os.Bundle;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.text.style.StyleSpan;
import android.text.style.UnderlineSpan;
import android.graphics.Typeface;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.example.ltud.R;
import com.example.ltud.feature.home.MainActivity;

public final class KnowledgeGraphFragment extends Fragment {

    private static final String ARG_SUBJECT_NAME = "arg_subject_name";

    private View root;
    private KnowledgeGraphCanvasView canvasView;
    private TextView tvSelectedNodeTitle;
    private TextView tvSelectedNodeMeta;
    private TextView tvNodeSeverity;
    private View badgeNodeSeverity;
    private TextView tvDiagnosticSummary;
    private TextView tvSubjectPill;
    private View btnGraphZoomIn;
    private View btnGraphZoomOut;
    private View btnGraphRecenter;
    private View filterAll;
    private View filterGap;
    private View filterFragile;
    private View filterMastered;
    private View btnGraphSubjectPicker;
    private View btnAskAiTutor;
    private View btnStudyNow;
    private View btnGraphAvatar;

    public KnowledgeGraphFragment() {
        super(R.layout.fragment_knowledge_graph);
    }

    public static KnowledgeGraphFragment newInstance(@Nullable String subjectName) {
        KnowledgeGraphFragment fragment = new KnowledgeGraphFragment();
        Bundle args = new Bundle();
        if (subjectName != null) {
            args.putString(ARG_SUBJECT_NAME, subjectName);
        }
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        root = view;
        initViews(view);

        if (getArguments() != null && getArguments().containsKey(ARG_SUBJECT_NAME)) {
            tvSubjectPill.setText(getArguments().getString(ARG_SUBJECT_NAME, getString(R.string.graph_subject_pill)));
        }

        // Temporary mock payload; replace with mapped backend GraphData response when API is wired.
        canvasView.setGraphData(MockKnowledgeGraphData.getDefaultGraph());
        renderDefaultDiagnosticText();
        setupListeners();
    }

    private void initViews(@NonNull View view) {
        canvasView = view.findViewById(R.id.knowledgeGraphCanvas);
        tvSelectedNodeTitle = view.findViewById(R.id.tvSelectedNodeTitle);
        tvSelectedNodeMeta = view.findViewById(R.id.tvSelectedNodeMeta);
        tvNodeSeverity = view.findViewById(R.id.tvNodeSeverity);
        badgeNodeSeverity = view.findViewById(R.id.badgeNodeSeverity);
        tvDiagnosticSummary = view.findViewById(R.id.tvDiagnosticSummary);
        tvSubjectPill = view.findViewById(R.id.tvGraphSubjectPill);

        btnGraphZoomIn = view.findViewById(R.id.btnGraphZoomIn);
        btnGraphZoomOut = view.findViewById(R.id.btnGraphZoomOut);
        btnGraphRecenter = view.findViewById(R.id.btnGraphRecenter);

        filterAll = view.findViewById(R.id.filterAll);
        filterGap = view.findViewById(R.id.filterGap);
        filterFragile = view.findViewById(R.id.filterFragile);
        filterMastered = view.findViewById(R.id.filterMastered);

        btnGraphSubjectPicker = view.findViewById(R.id.btnGraphSubjectPicker);
        btnAskAiTutor = view.findViewById(R.id.btnAskAiTutor);
        btnStudyNow = view.findViewById(R.id.btnStudyNow);
        btnGraphAvatar = view.findViewById(R.id.btnGraphAvatar);
    }

    private void setupListeners() {
        btnGraphZoomIn.setOnClickListener(v -> canvasView.zoomIn());
        btnGraphZoomOut.setOnClickListener(v -> canvasView.zoomOut());
        btnGraphRecenter.setOnClickListener(v -> canvasView.recenter());

        filterAll.setOnClickListener(v -> canvasView.setStatusFilter(KnowledgeGraphCanvasView.STATUS_ALL));
        filterGap.setOnClickListener(v -> canvasView.setStatusFilter(KnowledgeGraphCanvasView.STATUS_GAP));
        filterFragile.setOnClickListener(v -> canvasView.setStatusFilter(KnowledgeGraphCanvasView.STATUS_FRAGILE));
        filterMastered.setOnClickListener(v -> canvasView.setStatusFilter(KnowledgeGraphCanvasView.STATUS_MASTERED));

        btnGraphSubjectPicker.setOnClickListener(v -> showPreviewNotice(v));
        btnAskAiTutor.setOnClickListener(v -> showPreviewNotice(v));
        btnStudyNow.setOnClickListener(v -> showPreviewNotice(v));
        btnGraphAvatar.setOnClickListener(v -> {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).selectTab(R.id.nav_profile);
            }
        });

        canvasView.setOnNodeSelectedListener(this::bindSelectedNode);
    }

    private void bindSelectedNode(@NonNull KnowledgeGraphCanvasView.GraphNode node) {
        if ("n-dp".equals(node.id)) {
            tvSelectedNodeTitle.setText(R.string.graph_node_default_title);
            tvSelectedNodeMeta.setText(R.string.graph_node_default_meta);
            renderDefaultDiagnosticText();
        } else {
            tvSelectedNodeTitle.setText(node.label);
            tvSelectedNodeMeta.setText(node.meta);
            tvDiagnosticSummary.setText(getString(R.string.graph_diag_node_format, node.label));
        }

        if (node.status == KnowledgeGraphCanvasView.STATUS_GAP) {
            badgeNodeSeverity.setBackgroundResource(R.drawable.bg_lg_pill_gap);
            tvNodeSeverity.setText(R.string.graph_severity_priority_gap);
            tvNodeSeverity.setTextColor(ContextCompat.getColor(requireContext(), R.color.lg_gap_text));
        } else if (node.status == KnowledgeGraphCanvasView.STATUS_FRAGILE) {
            badgeNodeSeverity.setBackgroundResource(R.drawable.bg_lg_pill_fragile);
            tvNodeSeverity.setText(R.string.graph_severity_fragile);
            tvNodeSeverity.setTextColor(ContextCompat.getColor(requireContext(), R.color.lg_fragile_text));
        } else if (node.status == KnowledgeGraphCanvasView.STATUS_MASTERED) {
            badgeNodeSeverity.setBackgroundResource(R.drawable.bg_lg_pill_mastered);
            tvNodeSeverity.setText(R.string.graph_severity_mastered);
            tvNodeSeverity.setTextColor(ContextCompat.getColor(requireContext(), R.color.lg_mastered_text));
        } else {
            badgeNodeSeverity.setBackgroundResource(R.drawable.bg_lg_pill_surface);
            tvNodeSeverity.setText(R.string.graph_severity_unexplored);
            tvNodeSeverity.setTextColor(ContextCompat.getColor(requireContext(), R.color.lg_text_secondary));
        }
    }

    private void renderDefaultDiagnosticText() {
        String prefix = getString(R.string.graph_diag_prefix);
        String body = getString(R.string.graph_diag_default_body);
        String highlight = getString(R.string.graph_diag_default_highlight);

        SpannableStringBuilder builder = new SpannableStringBuilder(prefix + body);
        builder.setSpan(new StyleSpan(Typeface.BOLD), 0, prefix.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        builder.setSpan(new ForegroundColorSpan(ContextCompat.getColor(requireContext(), R.color.lg_text_primary)),
                0, prefix.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);

        int start = builder.toString().indexOf(highlight);
        if (start >= 0) {
            int end = start + highlight.length();
            builder.setSpan(new UnderlineSpan(), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            builder.setSpan(new StyleSpan(Typeface.BOLD), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            builder.setSpan(new ForegroundColorSpan(ContextCompat.getColor(requireContext(), R.color.lg_fragile_text)),
                    start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        tvDiagnosticSummary.setText(builder);
    }

    private void showPreviewNotice(@NonNull View anchor) {
        if (getActivity() instanceof MainActivity) {
            ((MainActivity) getActivity()).showUiPreviewNotice(anchor);
        }
    }

    @Override
    public void onDestroyView() {
        if (canvasView != null) {
            canvasView.setOnNodeSelectedListener(null);
        }
        root = null;
        canvasView = null;
        tvSelectedNodeTitle = null;
        tvSelectedNodeMeta = null;
        tvNodeSeverity = null;
        badgeNodeSeverity = null;
        tvDiagnosticSummary = null;
        tvSubjectPill = null;
        btnGraphZoomIn = null;
        btnGraphZoomOut = null;
        btnGraphRecenter = null;
        filterAll = null;
        filterGap = null;
        filterFragile = null;
        filterMastered = null;
        btnGraphSubjectPicker = null;
        btnAskAiTutor = null;
        btnStudyNow = null;
        btnGraphAvatar = null;
        super.onDestroyView();
    }
}
