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
import java.util.List;

public class KnowledgeGraphCanvasView extends View {

    public static final int STATUS_ALL = 0;
    public static final int STATUS_GAP = 1;
    public static final int STATUS_FRAGILE = 2;
    public static final int STATUS_MASTERED = 3;
    public static final int STATUS_UNEXPLORED = 4;

    public static final class GraphNode {
        public final String id;
        public final String label;
        public final String meta;
        public final float normX;
        public final float normY;
        public final float radiusDp;
        public final int status;

        GraphNode(String id, String label, String meta, float normX, float normY, float radiusDp, int status) {
            this.id = id;
            this.label = label;
            this.meta = meta;
            this.normX = normX;
            this.normY = normY;
            this.radiusDp = radiusDp;
            this.status = status;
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

    private float scale = 1.0f;
    private float panX = 0f;
    private float panY = 0f;
    private float lastTouchX;
    private float lastTouchY;
    private float downTouchX;
    private float downTouchY;
    private boolean isDragging;
    private int selectedIndex = 0;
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
        edgePaint.setStrokeWidth(dp(1.2f));
        edgePaint.setStyle(Paint.Style.STROKE);

        activeEdgePaint.setColor(ContextCompat.getColor(context, R.color.lg_graph_edge_active));
        activeEdgePaint.setStrokeWidth(dp(1.8f));
        activeEdgePaint.setStyle(Paint.Style.STROKE);

        nodePaint.setStyle(Paint.Style.FILL);
        ringPaint.setStyle(Paint.Style.STROKE);
        ringPaint.setStrokeWidth(dp(2f));
        ringPaint.setColor(colorTextBright);

        labelPaint.setTextAlign(Paint.Align.CENTER);

        scaleDetector = new ScaleGestureDetector(context, new ScaleGestureDetector.SimpleOnScaleGestureListener() {
            @Override
            public boolean onScale(@NonNull ScaleGestureDetector detector) {
                scale = Math.max(0.65f, Math.min(2.4f, scale * detector.getScaleFactor()));
                invalidate();
                return true;
            }
        });

        seedGraphData();
    }

    private void seedGraphData() {
        nodes.clear();
        edges.clear();

        // Index 0: center selected node
        nodes.add(new GraphNode("n-dp", "Quy hoạch động (42%)", "Tầng 2 • Khái niệm Cốt lõi", 0.52f, 0.52f, 9.5f, STATUS_GAP));
        nodes.add(new GraphNode("n-rec", "Đệ quy & Quay lui", "Tầng 1 • Tiền đề trực tiếp", 0.48f, 0.28f, 7.5f, STATUS_FRAGILE));
        nodes.add(new GraphNode("n-arr", "Mảng & Con trỏ", "Tầng 0 • Nền tảng", 0.29f, 0.24f, 6.0f, STATUS_MASTERED));
        nodes.add(new GraphNode("n-bfs", "Đồ thị BFS/DFS", "Tầng 1 • Khái niệm Cốt lõi", 0.24f, 0.51f, 8.0f, STATUS_MASTERED));
        nodes.add(new GraphNode("n-bell", "Bellman-Ford (30%)", "Tầng 2 • Đường đi ngắn nhất", 0.28f, 0.78f, 7.0f, STATUS_GAP));
        nodes.add(new GraphNode("n-hash", "Hash Table", "Tầng 1 • Cấu trúc Băm", 0.76f, 0.26f, 5.5f, STATUS_FRAGILE));
        nodes.add(new GraphNode("n-tree", "Cây nhị phân", "Tầng 1 • Cấu trúc Cây", 0.36f, 0.39f, 5.5f, STATUS_MASTERED));
        nodes.add(new GraphNode("n-knap", "Balo 0/1", "Tầng 2 • Bài toán DP", 0.68f, 0.43f, 5.0f, STATUS_GAP));
        nodes.add(new GraphNode("n-bit", "Bitmask DP", "Tầng 3 • Nâng cao", 0.67f, 0.71f, 5.5f, STATUS_UNEXPLORED));
        nodes.add(new GraphNode("n-dijk", "Dijkstra", "Tầng 2 • Đồ thị có trọng số", 0.45f, 0.82f, 6.0f, STATUS_UNEXPLORED));
        nodes.add(new GraphNode("n-memo", "Memoization", "Tầng 2 • Tối ưu đệ quy", 0.56f, 0.68f, 4.0f, STATUS_FRAGILE));
        nodes.add(new GraphNode("n-lis", "LIS", "Tầng 2 • Dãy con tăng", 0.73f, 0.57f, 4.5f, STATUS_UNEXPLORED));
        nodes.add(new GraphNode("n-coin", "Coin Change", "Tầng 2 • Bài toán DP", 0.86f, 0.51f, 4.0f, STATUS_UNEXPLORED));
        nodes.add(new GraphNode("n-lcs", "LCS", "Tầng 2 • Xâu con chung", 0.82f, 0.65f, 4.0f, STATUS_UNEXPLORED));
        nodes.add(new GraphNode("n-two", "Two Pointers", "Tầng 1 • Kỹ thuật mảng", 0.18f, 0.32f, 4.0f, STATUS_MASTERED));
        nodes.add(new GraphNode("n-bin", "Binary Search", "Tầng 1 • Tìm kiếm", 0.34f, 0.15f, 4.0f, STATUS_MASTERED));
        nodes.add(new GraphNode("n-back", "N-Queens", "Tầng 2 • Quay lui", 0.60f, 0.18f, 4.5f, STATUS_UNEXPLORED));
        nodes.add(new GraphNode("n-trie", "Trie", "Tầng 2 • Cây tiền tố", 0.88f, 0.35f, 4.0f, STATUS_UNEXPLORED));
        nodes.add(new GraphNode("n-bst", "BST", "Tầng 1 • Cây tìm kiếm", 0.15f, 0.44f, 4.0f, STATUS_MASTERED));
        nodes.add(new GraphNode("n-topo", "Topo Sort", "Tầng 2 • DAG", 0.14f, 0.61f, 4.5f, STATUS_UNEXPLORED));
        nodes.add(new GraphNode("n-dsu", "Union-Find", "Tầng 2 • Tập hợp rời", 0.34f, 0.64f, 4.5f, STATUS_UNEXPLORED));
        nodes.add(new GraphNode("n-floyd", "Floyd-Warshall", "Tầng 3 • Mọi cặp đỉnh", 0.56f, 0.87f, 4.0f, STATUS_UNEXPLORED));
        nodes.add(new GraphNode("n-mst", "Kruskal", "Tầng 2 • Cây khung nhỏ nhất", 0.18f, 0.87f, 4.0f, STATUS_UNEXPLORED));
        nodes.add(new GraphNode("n-neg", "Chu trình âm", "Tầng 2 • Cảnh báo đồ thị", 0.38f, 0.73f, 4.0f, STATUS_GAP));

        int[][] links = {
                {0, 1}, {0, 7}, {0, 10}, {0, 11}, {0, 8}, {0, 3}, {0, 5},
                {1, 2}, {1, 6}, {1, 16}, {2, 14}, {2, 15}, {2, 6},
                {3, 6}, {3, 18}, {3, 19}, {3, 20}, {3, 4}, {3, 9},
                {4, 9}, {4, 22}, {4, 23}, {9, 21}, {9, 23},
                {7, 11}, {7, 12}, {11, 13}, {8, 10}, {8, 13}, {5, 16}, {5, 17}
        };
        for (int[] link : links) {
            edges.add(link);
        }
    }

    public void setOnNodeSelectedListener(@Nullable OnNodeSelectedListener listener) {
        this.nodeSelectedListener = listener;
    }

    public void setStatusFilter(int filter) {
        this.statusFilter = filter;
        invalidate();
    }

    public void zoomIn() {
        scale = Math.min(2.4f, scale + 0.2f);
        invalidate();
    }

    public void zoomOut() {
        scale = Math.max(0.65f, scale - 0.2f);
        invalidate();
    }

    public void recenter() {
        scale = 1.0f;
        panX = 0f;
        panY = 0f;
        invalidate();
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
            GraphNode a = nodes.get(edge[0]);
            GraphNode b = nodes.get(edge[1]);
            boolean touchesSelected = edge[0] == selectedIndex || edge[1] == selectedIndex;
            Paint p = touchesSelected ? activeEdgePaint : edgePaint;
            p.setAlpha(isVisibleUnderFilter(a) && isVisibleUnderFilter(b) ? (touchesSelected ? 180 : 90) : 25);
            canvas.drawLine(a.normX * w, a.normY * h, b.normX * w, b.normY * h, p);
        }

        for (int i = 0; i < nodes.size(); i++) {
            GraphNode node = nodes.get(i);
            boolean visible = isVisibleUnderFilter(node);
            float cx = node.normX * w;
            float cy = node.normY * h;
            float r = dp(node.radiusDp);

            nodePaint.setColor(getStatusColor(node.status));
            nodePaint.setAlpha(visible ? 255 : 55);
            canvas.drawCircle(cx, cy, r, nodePaint);

            if (i == selectedIndex) {
                ringPaint.setAlpha(255);
                canvas.drawCircle(cx, cy, r + dp(2.5f), ringPaint);
            }

            labelPaint.setTextSize(sp(i == selectedIndex ? 10.5f : (node.radiusDp >= 7f ? 9.5f : 8.2f)));
            labelPaint.setFakeBoldText(i == selectedIndex);
            labelPaint.setColor(i == selectedIndex ? colorTextBright : (node.radiusDp >= 6f ? colorTextMid : colorTextDim));
            labelPaint.setAlpha(visible ? 255 : 65);
            canvas.drawText(node.label, cx, cy + r + dp(11f), labelPaint);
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
                    if (Math.hypot(event.getX() - downTouchX, event.getY() - downTouchY) > dp(6f)) {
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

        float hitRadius = dp(24f);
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
