package com.example.ltud.feature.home;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.example.ltud.R;

/**
 * Draws a compact, static Obsidian-style knowledge graph preview for the Home dashboard.
 */
public class HomeMiniGraphView extends View {

    private static final float DESIGN_WIDTH = 316f;
    private static final float DESIGN_HEIGHT = 175f;

    private static final int TIER_PRIMARY = 0;
    private static final int TIER_SECONDARY = 1;
    private static final int TIER_MUTED = 2;

    private static final int COLOR_EMERALD = 0;
    private static final int COLOR_AMBER = 1;
    private static final int COLOR_ROSE = 2;
    private static final int COLOR_MUTED = 3;

    private static final float[][] NODE_COORDS = {
            {72f / DESIGN_WIDTH, 44f / DESIGN_HEIGHT},   // 0: CTDL (92%)
            {34f / DESIGN_WIDTH, 62f / DESIGN_HEIGHT},   // 1: Mảng
            {112f / DESIGN_WIDTH, 26f / DESIGN_HEIGHT},  // 2: Hash
            {76f / DESIGN_WIDTH, 116f / DESIGN_HEIGHT},  // 3: Cây cân bằng
            {36f / DESIGN_WIDTH, 126f / DESIGN_HEIGHT},  // 4: AVL
            {120f / DESIGN_WIDTH, 146f / DESIGN_HEIGHT}, // 5: Heap
            {212f / DESIGN_WIDTH, 46f / DESIGN_HEIGHT},  // 6: Đồ thị (68%)
            {162f / DESIGN_WIDTH, 56f / DESIGN_HEIGHT},  // 7: BFS/DFS
            {262f / DESIGN_WIDTH, 34f / DESIGN_HEIGHT},  // 8: Dijkstra
            {274f / DESIGN_WIDTH, 76f / DESIGN_HEIGHT},  // 9: Bellman-Ford
            {214f / DESIGN_WIDTH, 118f / DESIGN_HEIGHT}, // 10: Quy hoạch động (35%)
            {152f / DESIGN_WIDTH, 98f / DESIGN_HEIGHT},  // 11: Đệ quy
            {272f / DESIGN_WIDTH, 132f / DESIGN_HEIGHT}, // 12: Balo 0/1
            {176f / DESIGN_WIDTH, 150f / DESIGN_HEIGHT}, // 13: LIS
            {242f / DESIGN_WIDTH, 152f / DESIGN_HEIGHT}, // 14: Bitmask
            {120f / DESIGN_WIDTH, 74f / DESIGN_HEIGHT}   // 15: Trie
    };

    private static final float[] NODE_RADII_DP = {
            6f, 3f, 3f, 5f, 3f, 3f, 6f, 3.5f, 3f, 3.5f, 7f, 4f, 3.5f, 3f, 3f, 3f
    };

    private static final int[] NODE_COLORS = {
            COLOR_EMERALD, COLOR_EMERALD, COLOR_EMERALD, COLOR_EMERALD,
            COLOR_EMERALD, COLOR_MUTED, COLOR_AMBER, COLOR_EMERALD,
            COLOR_MUTED, COLOR_ROSE, COLOR_ROSE, COLOR_AMBER,
            COLOR_ROSE, COLOR_MUTED, COLOR_MUTED, COLOR_MUTED
    };

    private static final int[] NODE_TIERS = {
            TIER_SECONDARY, TIER_MUTED, TIER_MUTED, TIER_SECONDARY,
            TIER_MUTED, TIER_MUTED, TIER_SECONDARY, TIER_MUTED,
            TIER_MUTED, TIER_MUTED, TIER_PRIMARY, TIER_SECONDARY,
            TIER_MUTED, TIER_MUTED, TIER_MUTED, TIER_MUTED
    };

    private static final int[][] EDGES = {
            {0, 1}, {0, 2}, {0, 3}, {0, 7}, {0, 15},
            {3, 4}, {3, 5}, {3, 11}, {3, 15},
            {6, 7}, {6, 8}, {6, 9}, {6, 10}, {6, 2},
            {10, 11}, {10, 12}, {10, 13}, {10, 14}, {10, 9}, {10, 7},
            {11, 0}, {11, 7}, {11, 13},
            {9, 8}, {9, 12}, {14, 12}
    };

    private final Paint edgePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint edgeHighlightPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint nodePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint ringPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint labelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private int[] paletteColors;
    private int labelPrimaryColor;
    private int labelSecondaryColor;
    private int labelMutedColor;
    private String[] nodeLabels;
    private float density;
    private float scaledDensity;

    public HomeMiniGraphView(Context context) {
        super(context);
        init(context);
    }

    public HomeMiniGraphView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init(context);
    }

    public HomeMiniGraphView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init(context);
    }

    private void init(Context context) {
        density = getResources().getDisplayMetrics().density;
        scaledDensity = getResources().getDisplayMetrics().scaledDensity;

        edgePaint.setStyle(Paint.Style.STROKE);
        edgePaint.setStrokeWidth(1f * density);
        edgePaint.setColor(ContextCompat.getColor(context, R.color.graph_edge_stroke));

        edgeHighlightPaint.setStyle(Paint.Style.STROKE);
        edgeHighlightPaint.setStrokeWidth(1.25f * density);
        edgeHighlightPaint.setColor(ContextCompat.getColor(context, R.color.graph_edge_highlight));

        nodePaint.setStyle(Paint.Style.FILL);

        ringPaint.setStyle(Paint.Style.STROKE);
        ringPaint.setStrokeWidth(1.5f * density);
        ringPaint.setColor(ContextCompat.getColor(context, R.color.graph_label_primary));

        labelPaint.setTextAlign(Paint.Align.CENTER);

        paletteColors = new int[]{
                ContextCompat.getColor(context, R.color.status_emerald_dot),
                ContextCompat.getColor(context, R.color.status_amber_dot),
                ContextCompat.getColor(context, R.color.status_rose_text),
                ContextCompat.getColor(context, R.color.graph_node_muted)
        };
        labelPrimaryColor = ContextCompat.getColor(context, R.color.graph_label_primary);
        labelSecondaryColor = ContextCompat.getColor(context, R.color.graph_label_secondary);
        labelMutedColor = ContextCompat.getColor(context, R.color.graph_label_muted);
        nodeLabels = getResources().getStringArray(R.array.home_graph_node_labels);
    }

    @Override
    protected void onDraw(@NonNull Canvas canvas) {
        super.onDraw(canvas);
        float w = getWidth();
        float h = getHeight();
        if (w <= 0f || h <= 0f) {
            return;
        }

        for (int[] edge : EDGES) {
            int from = edge[0];
            int to = edge[1];
            float x1 = NODE_COORDS[from][0] * w;
            float y1 = NODE_COORDS[from][1] * h;
            float x2 = NODE_COORDS[to][0] * w;
            float y2 = NODE_COORDS[to][1] * h;
            boolean isFocusEdge = (from == 10 || to == 10);
            canvas.drawLine(x1, y1, x2, y2, isFocusEdge ? edgeHighlightPaint : edgePaint);
        }

        for (int i = 0; i < NODE_COORDS.length; i++) {
            float cx = NODE_COORDS[i][0] * w;
            float cy = NODE_COORDS[i][1] * h;
            float radius = NODE_RADII_DP[i] * density;

            nodePaint.setColor(paletteColors[NODE_COLORS[i]]);
            canvas.drawCircle(cx, cy, radius, nodePaint);

            if (i == 10) {
                canvas.drawCircle(cx, cy, radius, ringPaint);
            }

            if (i < nodeLabels.length) {
                int tier = NODE_TIERS[i];
                if (tier == TIER_PRIMARY) {
                    labelPaint.setColor(labelPrimaryColor);
                    labelPaint.setTextSize(9.5f * scaledDensity);
                    labelPaint.setTypeface(Typeface.DEFAULT_BOLD);
                } else if (tier == TIER_SECONDARY) {
                    labelPaint.setColor(labelSecondaryColor);
                    labelPaint.setTextSize(8.5f * scaledDensity);
                    labelPaint.setTypeface(Typeface.DEFAULT);
                } else {
                    labelPaint.setColor(labelMutedColor);
                    labelPaint.setTextSize(7.5f * scaledDensity);
                    labelPaint.setTypeface(Typeface.DEFAULT);
                }
                float labelY = cy + radius + (10f * density);
                canvas.drawText(nodeLabels[i], cx, labelY, labelPaint);
            }
        }
    }
}
