package com.example.ltud.core.components;

import android.app.Dialog;
import android.content.Context;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.ltud.core.components.KnowledgeGraphData.GraphData;
import com.example.ltud.core.components.KnowledgeGraphData.GraphNode;

/**
 * Reusable controller coordinating {@link KnowledgeGraph2DView} state, optional zoom/filter
 * controls, fullscreen dialog presentation, and view-lifecycle cleanup.
 */
public final class KnowledgeGraphHelper {

    public interface TitleProvider {
        @Nullable
        String getTitle();
    }

    @Nullable
    private KnowledgeGraph2DView graphView;
    @Nullable
    private GraphData currentGraphData;
    @Nullable
    private Dialog fullscreenGraphDialog;
    @Nullable
    private KnowledgeGraph2DView.OnNodeSelectedListener nodeSelectedListener;

    public KnowledgeGraphHelper(@NonNull KnowledgeGraph2DView graphView) {
        this.graphView = graphView;
        this.graphView.setOnNodeSelectedListener(this::dispatchNodeSelected);
    }

    public void setInteractive(boolean interactive) {
        if (graphView != null) {
            graphView.setInteractive(interactive);
        }
    }

    public void setGraphData(@NonNull GraphData data) {
        this.currentGraphData = data;
        if (graphView != null) {
            graphView.setGraphData(data);
        }
    }

    public void setOnNodeSelectedListener(@Nullable KnowledgeGraph2DView.OnNodeSelectedListener listener) {
        this.nodeSelectedListener = listener;
    }

    public void bindZoomControls(
            @NonNull View zoomInButton,
            @NonNull View zoomOutButton,
            @NonNull View recenterButton
    ) {
        zoomInButton.setOnClickListener(v -> {
            if (graphView != null) {
                graphView.zoomIn();
            }
        });
        zoomOutButton.setOnClickListener(v -> {
            if (graphView != null) {
                graphView.zoomOut();
            }
        });
        recenterButton.setOnClickListener(v -> {
            if (graphView != null) {
                graphView.recenter();
            }
        });
    }

    public void bindStatusFilters(
            @NonNull View filterAll,
            @NonNull View filterGap,
            @NonNull View filterFragile,
            @NonNull View filterMastered
    ) {
        filterAll.setOnClickListener(v -> setStatusFilter(KnowledgeGraphData.STATUS_ALL));
        filterGap.setOnClickListener(v -> setStatusFilter(KnowledgeGraphData.STATUS_GAP));
        filterFragile.setOnClickListener(v -> setStatusFilter(KnowledgeGraphData.STATUS_FRAGILE));
        filterMastered.setOnClickListener(v -> setStatusFilter(KnowledgeGraphData.STATUS_MASTERED));
    }

    public void bindExpandButton(@NonNull View expandButton, @Nullable TitleProvider titleProvider) {
        expandButton.setOnClickListener(v -> openFullscreen(
                v.getContext(),
                titleProvider != null ? titleProvider.getTitle() : null
        ));
    }

    public void openFullscreen(@NonNull Context context, @Nullable String title) {
        if (graphView == null || currentGraphData == null) {
            return;
        }
        dismissFullscreenDialog();
        String focusedId = graphView.getFocusedNodeId();
        int statusFilter = graphView.getStatusFilter();
        fullscreenGraphDialog = KnowledgeGraphFullscreenDialog.show(
                context,
                title,
                currentGraphData,
                focusedId,
                statusFilter,
                node -> {
                    if (graphView != null) {
                        graphView.setFocusedNodeId(node.id);
                    }
                    dispatchNodeSelected(node);
                }
        );
    }

    public void release() {
        dismissFullscreenDialog();
        if (graphView != null) {
            graphView.setOnNodeSelectedListener(null);
            graphView = null;
        }
        nodeSelectedListener = null;
        currentGraphData = null;
    }

    private void setStatusFilter(int statusFilter) {
        if (graphView != null) {
            graphView.setStatusFilter(statusFilter);
        }
    }

    private void dismissFullscreenDialog() {
        if (fullscreenGraphDialog != null && fullscreenGraphDialog.isShowing()) {
            fullscreenGraphDialog.dismiss();
        }
        fullscreenGraphDialog = null;
    }

    private void dispatchNodeSelected(@NonNull GraphNode node) {
        if (nodeSelectedListener != null) {
            nodeSelectedListener.onNodeSelected(node);
        }
    }
}
