package com.example.ltud.feature.graph;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.example.ltud.R;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class KnowledgeGraphCanvasView extends View {

    public static final int STATUS_ALL = 0;
    public static final int STATUS_GAP = 1;
    public static final int STATUS_FRAGILE = 2;
    public static final int STATUS_MASTERED = 3;
    public static final int STATUS_UNEXPLORED = 4;

    private static final float MIN_SCALE = 0.65f;
    private static final float MAX_SCALE = 2.4f;
    private static final float DEFAULT_SCALE = 1.0f;
    private static final float ZOOM_STEP = 0.2f;
    private static final float DEFAULT_PAN = 0f;

    private static final float DRAG_THRESHOLD_DP = 6f;
    private static final float TAP_HIT_RADIUS_DP = 24f;

    private static final float EDGE_STROKE_DP = 1.2f;
    private static final float ACTIVE_EDGE_STROKE_DP = 1.8f;
    private static final float SELECTED_RING_STROKE_DP = 2f;
    private static final float SELECTED_RING_PADDING_DP = 2.5f;
    private static final float LABEL_OFFSET_DP = 11f;
    private static final float LABEL_SIZE_SELECTED_SP = 10.5f;
    private static final float LABEL_SIZE_MAJOR_SP = 9.5f;
    private static final float LABEL_SIZE_MINOR_SP = 8.2f;
    private static final float MAJOR_NODE_RADIUS_DP = 7f;
    private static final float MID_NODE_RADIUS_DP = 6f;

    private static final int ALPHA_OPAQUE = 255;
    private static final int ALPHA_ACTIVE_EDGE = 180;
    private static final int ALPHA_NORMAL_EDGE = 90;
    private static final int ALPHA_DIMMED_EDGE = 25;
    private static final int ALPHA_DIMMED_NODE = 55;
    private static final int ALPHA_DIMMED_LABEL = 65;

    public static final class GraphNode {
        public final String id;
        public final String label;
        public final String meta;
        public final float normX;
        public final float normY;
        public final float radiusDp;
        public final int status;

        public GraphNode(String id, String label, String meta, float normX, float normY, float radiusDp, int status) {
            this.id = id;
            this.label = label;
            this.meta = meta;
            this.normX = normX;
            this.normY = normY;
            this.radiusDp = radiusDp;
            this.status = status;
        }
    }

    public static final class GraphEdge {
        public final String sourceId;
        public final String targetId;

        public GraphEdge(@NonNull String sourceId, @NonNull String targetId) {
            this.sourceId = sourceId;
            this.targetId = targetId;
        }
    }

    public static final class GraphData {
        public final List<GraphNode> nodes;
        public final List<GraphEdge> edges;

        public GraphData(@NonNull List<GraphNode> nodes, @NonNull List<GraphEdge> edges) {
            this.nodes = nodes;
            this.edges = edges;
        }
    }

    public interface OnNodeSelectedListener {
        void onNodeSelected(@NonNull GraphNode node);
    }

    private final List<GraphNode> nodes = new ArrayList<>();
    private final List<int[]> edges = new ArrayList<>();

    private final Paint edgePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint activeEdgePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint nodePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint ringPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint labelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private ScaleGestureDetector scaleDetector;
    private OnNodeSelectedListener nodeSelectedListener;

    private float scale = DEFAULT_SCALE;
    private float panX = DEFAULT_PAN;
    private float panY = DEFAULT_PAN;
    private float lastTouchX;
    private float lastTouchY;
    private float downTouchX;
    private float downTouchY;
    private boolean isDragging;
    private int selectedIndex = -1;
    private int statusFilter = STATUS_ALL;

    private int colorGap;
    private int colorFragile;
    private int colorMastered;
    private int colorUnexplored;
    private int colorTextBright;
    private int colorTextMid;
    private int colorTextDim;

    public KnowledgeGraphCanvasView(@NonNull Context context) {
        super(context);
        init(context);
    }

    public KnowledgeGraphCanvasView(@NonNull Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init(context);
    }

    public KnowledgeGraphCanvasView(@NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init(context);
    }

    private void init(@NonNull Context context) {
        colorGap = ContextCompat.getColor(context, R.color.lg_graph_node_gap);
        colorFragile = ContextCompat.getColor(context, R.color.lg_graph_node_fragile);
        colorMastered = ContextCompat.getColor(context, R.color.lg_graph_node_mastered);
        colorUnexplored = ContextCompat.getColor(context, R.color.lg_graph_node_unexplored);
        colorTextBright = ContextCompat.getColor(context, R.color.lg_graph_text_bright);
        colorTextMid = ContextCompat.getColor(context, R.color.lg_graph_text_mid);
        colorTextDim = ContextCompat.getColor(context, R.color.lg_graph_text_dim);

        edgePaint.setColor(ContextCompat.getColor(context, R.color.lg_graph_edge));
        edgePaint.setStrokeWidth(dp(EDGE_STROKE_DP));
        edgePaint.setStyle(Paint.Style.STROKE);

        activeEdgePaint.setColor(ContextCompat.getColor(context, R.color.lg_graph_edge_active));
        activeEdgePaint.setStrokeWidth(dp(ACTIVE_EDGE_STROKE_DP));
        activeEdgePaint.setStyle(Paint.Style.STROKE);

        nodePaint.setStyle(Paint.Style.FILL);
        ringPaint.setStyle(Paint.Style.STROKE);
        ringPaint.setStrokeWidth(dp(SELECTED_RING_STROKE_DP));
        ringPaint.setColor(colorTextBright);

        labelPaint.setTextAlign(Paint.Align.CENTER);

        scaleDetector = new ScaleGestureDetector(context, new ScaleGestureDetector.SimpleOnScaleGestureListener() {
            @Override
            public boolean onScale(@NonNull ScaleGestureDetector detector) {
                scale = clampScale(scale * detector.getScaleFactor());
                invalidate();
                return true;
            }
        });
    }

    public void setGraphData(@NonNull GraphData data) {
        setGraphData(data.nodes, data.edges);
    }

    public void setGraphData(@NonNull List<GraphNode> nodeList, @Nullable List<GraphEdge> edgeList) {
        nodes.clear();
        edges.clear();

        Map<String, Integer> idToIndex = new HashMap<>();
        for (GraphNode node : nodeList) {
            if (node == null) {
                continue;
            }
            if (node.id != null) {
                idToIndex.put(node.id, nodes.size());
            }
            nodes.add(node);
        }

        if (edgeList != null) {
            for (GraphEdge edge : edgeList) {
                if (edge == null || edge.sourceId == null || edge.targetId == null) {
                    continue;
                }
                Integer from = idToIndex.get(edge.sourceId);
                Integer to = idToIndex.get(edge.targetId);
                if (from != null && to != null) {
                    edges.add(new int[]{from, to});
                }
            }
        }

        selectedIndex = nodes.isEmpty() ? -1 : 0;
        invalidate();
    }

    public void setOnNodeSelectedListener(@Nullable OnNodeSelectedListener listener) {
        this.nodeSelectedListener = listener;
    }

    public void setStatusFilter(int filter) {
        this.statusFilter = filter;
        invalidate();
    }

    public void zoomIn() {
        scale = clampScale(scale + ZOOM_STEP);
        invalidate();
    }

    public void zoomOut() {
        scale = clampScale(scale - ZOOM_STEP);
        invalidate();
    }

    public void recenter() {
        scale = DEFAULT_SCALE;
        panX = DEFAULT_PAN;
        panY = DEFAULT_PAN;
        invalidate();
    }

    private float clampScale(float targetScale) {
        return Math.max(MIN_SCALE, Math.min(MAX_SCALE, targetScale));
    }

    @Override
    protected void onDraw(@NonNull Canvas canvas) {
        super.onDraw(canvas);
        float w = getWidth();
        float h = getHeight();
        if (w <= 0 || h <= 0) return;

        canvas.save();
        canvas.translate(w * 0.5f + panX, h * 0.5f + panY);
        canvas.scale(scale, scale);
        canvas.translate(-w * 0.5f, -h * 0.5f);

        for (int[] edge : edges) {
            if (edge == null || edge.length < 2 || edge[0] < 0 || edge[0] >= nodes.size() || edge[1] < 0 || edge[1] >= nodes.size()) {
                continue;
            }
            GraphNode a = nodes.get(edge[0]);
            GraphNode b = nodes.get(edge[1]);
            boolean touchesSelected = edge[0] == selectedIndex || edge[1] == selectedIndex;
            Paint p = touchesSelected ? activeEdgePaint : edgePaint;
            int visibleEdgeAlpha = touchesSelected ? ALPHA_ACTIVE_EDGE : ALPHA_NORMAL_EDGE;
            p.setAlpha(isVisibleUnderFilter(a) && isVisibleUnderFilter(b) ? visibleEdgeAlpha : ALPHA_DIMMED_EDGE);
            canvas.drawLine(a.normX * w, a.normY * h, b.normX * w, b.normY * h, p);
        }

        for (int i = 0; i < nodes.size(); i++) {
            GraphNode node = nodes.get(i);
            boolean visible = isVisibleUnderFilter(node);
            float cx = node.normX * w;
            float cy = node.normY * h;
            float r = dp(node.radiusDp);

            nodePaint.setColor(getStatusColor(node.status));
            nodePaint.setAlpha(visible ? ALPHA_OPAQUE : ALPHA_DIMMED_NODE);
            canvas.drawCircle(cx, cy, r, nodePaint);

            if (i == selectedIndex) {
                ringPaint.setAlpha(ALPHA_OPAQUE);
                canvas.drawCircle(cx, cy, r + dp(SELECTED_RING_PADDING_DP), ringPaint);
            }

            float labelSp = i == selectedIndex
                    ? LABEL_SIZE_SELECTED_SP
                    : (node.radiusDp >= MAJOR_NODE_RADIUS_DP ? LABEL_SIZE_MAJOR_SP : LABEL_SIZE_MINOR_SP);
            labelPaint.setTextSize(sp(labelSp));
            labelPaint.setFakeBoldText(i == selectedIndex);
            labelPaint.setColor(i == selectedIndex
                    ? colorTextBright
                    : (node.radiusDp >= MID_NODE_RADIUS_DP ? colorTextMid : colorTextDim));
            labelPaint.setAlpha(visible ? ALPHA_OPAQUE : ALPHA_DIMMED_LABEL);
            canvas.drawText(node.label, cx, cy + r + dp(LABEL_OFFSET_DP), labelPaint);
        }

        canvas.restore();
    }

    private boolean isVisibleUnderFilter(@NonNull GraphNode node) {
        return statusFilter == STATUS_ALL || node.status == statusFilter;
    }

    private int getStatusColor(int status) {
        switch (status) {
            case STATUS_GAP:
                return colorGap;
            case STATUS_FRAGILE:
                return colorFragile;
            case STATUS_MASTERED:
                return colorMastered;
            default:
                return colorUnexplored;
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        scaleDetector.onTouchEvent(event);
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                getParent().requestDisallowInterceptTouchEvent(true);
                lastTouchX = event.getX();
                lastTouchY = event.getY();
                downTouchX = lastTouchX;
                downTouchY = lastTouchY;
                isDragging = false;
                return true;
            case MotionEvent.ACTION_MOVE:
                if (!scaleDetector.isInProgress()) {
                    float dx = event.getX() - lastTouchX;
                    float dy = event.getY() - lastTouchY;
                    if (Math.hypot(event.getX() - downTouchX, event.getY() - downTouchY) > dp(DRAG_THRESHOLD_DP)) {
                        isDragging = true;
                    }
                    panX += dx;
                    panY += dy;
                    lastTouchX = event.getX();
                    lastTouchY = event.getY();
                    invalidate();
                }
                return true;
            case MotionEvent.ACTION_UP:
                getParent().requestDisallowInterceptTouchEvent(false);
                if (!isDragging && !scaleDetector.isInProgress()) {
                    handleTap(event.getX(), event.getY());
                    performClick();
                }
                return true;
            case MotionEvent.ACTION_CANCEL:
                getParent().requestDisallowInterceptTouchEvent(false);
                return true;
            default:
                return super.onTouchEvent(event);
        }
    }

    @Override
    public boolean performClick() {
        return super.performClick();
    }

    private void handleTap(float touchX, float touchY) {
        float w = getWidth();
        float h = getHeight();
        if (w <= 0 || h <= 0) return;

        float graphX = (touchX - (w * 0.5f + panX)) / scale + w * 0.5f;
        float graphY = (touchY - (h * 0.5f + panY)) / scale + h * 0.5f;

        float hitRadius = dp(TAP_HIT_RADIUS_DP);
        int bestIndex = -1;
        float bestDist = Float.MAX_VALUE;
        for (int i = 0; i < nodes.size(); i++) {
            GraphNode n = nodes.get(i);
            float dist = (float) Math.hypot(graphX - n.normX * w, graphY - n.normY * h);
            if (dist < hitRadius && dist < bestDist) {
                bestDist = dist;
                bestIndex = i;
            }
        }
        if (bestIndex >= 0) {
            selectedIndex = bestIndex;
            invalidate();
            if (nodeSelectedListener != null) {
                nodeSelectedListener.onNodeSelected(nodes.get(bestIndex));
            }
        }
    }

    private float dp(float value) {
        return value * getResources().getDisplayMetrics().density;
    }

    private float sp(float value) {
        return TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, value, getResources().getDisplayMetrics());
    }
}
