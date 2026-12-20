package com.example.ltud.core.components;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.util.AttributeSet;
import android.util.DisplayMetrics;
import android.util.TypedValue;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.View;
import android.view.animation.DecelerateInterpolator;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.ColorUtils;

import com.example.ltud.R;
import com.example.ltud.core.components.GraphLayoutEngine.GraphIndex;
import com.example.ltud.core.components.GraphLayoutEngine.LayoutConfig;
import com.example.ltud.core.components.GraphLayoutEngine.LayoutResult;
import com.example.ltud.core.components.KnowledgeGraphData.GraphData;
import com.example.ltud.core.components.KnowledgeGraphData.GraphNode;

import com.example.ltud.core.ui.MotionSettings;
import com.example.ltud.core.ui.AmbientAtmosphere;
import com.example.ltud.core.ui.RadialGlow;

import java.util.Collections;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Mobile-friendly 2D Obsidian-style knowledge graph view.
 * <p>
 * Supports smooth 2D pan and focal-point pinch zoom with zero idle animation loop,
 * grid-accelerated 2D layout offloaded off the main thread for large graphs,
 * viewport frustum culling, O(deg(v)) 1-hop neighbor highlighting, and label collision culling.
 */
public class KnowledgeGraph2DView extends View {

    public interface OnNodeSelectedListener {
        void onNodeSelected(@NonNull GraphNode node);
    }

    private static final int ASYNC_LAYOUT_NODE_THRESHOLD = 40;
    private static final int LARGE_GRAPH_SCALE_THRESHOLD = 100;
    private static final float BASE_GRAPH_NODE_COUNT = 24f;
    private static final float DEFAULT_WORLD_SIZE_DP = 360f;
    private static final int MAX_VISIBLE_LABELS = 42;
    private static final int FORCE_LAYOUT_ITERATIONS = 65;

    private static final float MIN_SCALE = 0.35f;
    private static final float MAX_SCALE = 3.5f;
    private static final float FIT_MAX_SCALE = 1.8f;
    private static final float ZOOM_STEP = 1.28f;
    private static final float TOUCH_SLOP_DP = 6f;
    private static final float HIT_RADIUS_DP = 26f;
    private static final float DOT_GRID_STEP_DP = 20f;
    private static final float DOT_GRID_RADIUS_DP = 1.1f;
    private static final float MIN_NODE_SPACING_DP = 26f;
    private static final float FIT_PADDING_DP = 32f;
    private static final float CULL_MARGIN_DP = 64f;

    private static final float HALO_MULTIPLIER = 1.9f;
    private static final float FOCUS_OUTER_RING_MULTIPLIER = 1.48f;
    private static final float FOCUS_INNER_RING_GAP_DP = 2.2f;
    private static final float LABEL_OFFSET_DP = 13f;
    private static final float LABEL_OFFSCREEN_PAD_X_DP = 60f;
    private static final float LABEL_OFFSCREEN_PAD_Y_DP = 40f;
    private static final float PILL_PAD_H_DP = 7f;
    private static final float PILL_PAD_V_DP = 3.5f;
    private static final float LABEL_PAD_H_DP = 3f;
    private static final float LABEL_PAD_V_DP = 2f;
    private static final float PILL_CORNER_DP = 8f;

    private static final float ARROW_TIP_GAP_DP = 3f;
    private static final float ARROW_LENGTH_DP = 7f;
    private static final float ARROW_HALF_WIDTH_DP = 3.6f;
    private static final float MIN_ARROW_EDGE_EXTRA_PX = 10f;

    private static final float PRIMARY_TEXT_SP = 10.5f;
    private static final float SECONDARY_TEXT_SP = 9.0f;
    private static final float MUTED_TEXT_SP = 8.0f;
    private static final long RECENTER_ANIM_MS = 220L;

    private static final int MAX_ALPHA = 255;
    private static final int DOT_GRID_ALPHA = 48;
    private static final int FILTERED_NODE_ALPHA = 38;
    private static final int FILTERED_EDGE_ALPHA = 20;
    private static final int EDGE_ALPHA_FOCUSED = 210;
    private static final int EDGE_ALPHA_DIMMED = 75;
    private static final int EDGE_ALPHA_DEFAULT = 115;
    private static final int HALO_ALPHA_FOCUSED = 72;
    private static final int HALO_ALPHA_NEIGHBOR = 42;
    private static final int HALO_ALPHA_DEFAULT = 24;
    private static final int HALO_ALPHA_FILTERED = 10;
    private static final int NODE_ALPHA_DEFAULT = 205;
    private static final int FOCUS_RING_OUTER_ALPHA = 95;
    private static final int LABEL_ALPHA_DEFAULT = 225;

    private static final float ZOOM_ARROW_THRESHOLD = 0.65f;
    private static final float ZOOM_SECONDARY_LABEL_THRESHOLD = 0.7f;
    private static final float ZOOM_MUTED_LABEL_THRESHOLD = 0.95f;

    private static final ExecutorService LAYOUT_EXECUTOR = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "lg-graph-layout");
        t.setDaemon(true);
        return t;
    });

    private static final class ViewportBounds {
        float minX;
        float minY;
        float maxX;
        float maxY;

        void set(float minX, float minY, float maxX, float maxY) {
            this.minX = minX;
            this.minY = minY;
            this.maxX = maxX;
            this.maxY = maxY;
        }

        boolean intersectsSegment(float x1, float y1, float x2, float y2) {
            return Math.max(x1, x2) >= minX
                    && Math.min(x1, x2) <= maxX
                    && Math.max(y1, y2) >= minY
                    && Math.min(y1, y2) <= maxY;
        }

        boolean intersectsCircle(float cx, float cy, float extent) {
            return cx + extent >= minX
                    && cx - extent <= maxX
                    && cy + extent >= minY
                    && cy - extent <= maxY;
        }
    }

    private final Paint dotGridPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint energyPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint edgePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint arrowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint nodePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint ringPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint labelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint labelPillBgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint labelPillStrokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path arrowPath = new Path();
    private final RectF pillRect = new RectF();
    private final RectF scratchLabelRect = new RectF();
    private final ViewportBounds viewportBounds = new ViewportBounds();
    private final Matrix dotMatrix = new Matrix();
    private final GraphMotion motion = new GraphMotion(this);
    private RadialGlow[] nodeGlows;
    private static final AmbientAtmosphere.Style GRAPH_ATMOSPHERE =
            new AmbientAtmosphere.Style(AmbientAtmosphere.Variant.GRAPH);
    private AmbientAtmosphere atmosphere;

    // Flat screen-space occupied label rectangles [left, top, right, bottom] to prevent overlap.
    private final float[] placedLabelRects = new float[MAX_VISIBLE_LABELS * 4];
    private final AtomicInteger layoutGeneration = new AtomicInteger(0);

    @NonNull
    private List<GraphNode> nodes = Collections.emptyList();
    @Nullable
    private GraphData pendingData;
    @Nullable
    private LayoutResult layoutResult;
    @NonNull
    private boolean[] adjacentToFocused = new boolean[0];
    private int focusedIndex = -1;
    @Nullable
    private String focusedNodeId;
    private int statusFilter = KnowledgeGraphData.STATUS_ALL;
    private boolean preserveInputPositions = true;
    private boolean interactive = true;

    private float panX = 0f;
    private float panY = 0f;
    private float scale = 1.0f;
    private float lastTouchX;
    private float lastTouchY;
    private float downTouchX;
    private float downTouchY;
    private boolean isDragging;
    private boolean hasFittedViewport;

    private ScaleGestureDetector scaleDetector;
    @Nullable
    private ValueAnimator cameraAnimator;
    @Nullable
    private OnNodeSelectedListener nodeSelectedListener;

    private int[] paletteColors;
    private int labelPrimaryColor;
    private int labelSecondaryColor;
    private int labelMutedColor;
    private int edgeBaseColor;
    private int pillBgColor;
    private int pillBorderColor;
    private float density;
    private float primaryTextPx;
    private float secondaryTextPx;
    private float mutedTextPx;

    public KnowledgeGraph2DView(Context context) {
        super(context);
        init(context);
    }

    public KnowledgeGraph2DView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init(context);
    }

    public KnowledgeGraph2DView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init(context);
    }

    private void init(@NonNull Context context) {
        DisplayMetrics metrics = getResources().getDisplayMetrics();
        density = metrics.density;
        primaryTextPx = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, PRIMARY_TEXT_SP, metrics);
        secondaryTextPx = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, SECONDARY_TEXT_SP, metrics);
        mutedTextPx = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, MUTED_TEXT_SP, metrics);

        initColors(context);
        initPaints();
        initDotGridShader(context);
        initGestures(context);
    }

    private void initColors(@NonNull Context context) {
        paletteColors = new int[]{
                ContextCompat.getColor(context, R.color.status_emerald_dot),
                ContextCompat.getColor(context, R.color.status_amber_dot),
                ContextCompat.getColor(context, R.color.status_rose_text),
                ContextCompat.getColor(context, R.color.graph_node_muted)
        };
        labelPrimaryColor = ContextCompat.getColor(context, R.color.graph_label_primary);
        labelSecondaryColor = ContextCompat.getColor(context, R.color.graph_label_secondary);
        labelMutedColor = ContextCompat.getColor(context, R.color.graph_label_muted);
        edgeBaseColor = ContextCompat.getColor(context, R.color.graph_edge_stroke);
        atmosphere = new AmbientAtmosphere(context, true);
        nodeGlows = new RadialGlow[paletteColors.length];
        for (int i = 0; i < paletteColors.length; i++) {
            nodeGlows[i] = new RadialGlow(paletteColors[i]);
        }
        pillBgColor = ContextCompat.getColor(context, R.color.lg_graph_badge_bg);
        pillBorderColor = ContextCompat.getColor(context, R.color.lg_graph_badge_border);
    }

    private void initPaints() {
        energyPaint.setStrokeCap(Paint.Cap.ROUND);
        edgePaint.setStyle(Paint.Style.STROKE);
        edgePaint.setColor(edgeBaseColor);
        edgePaint.setStrokeCap(Paint.Cap.ROUND);

        arrowPaint.setStyle(Paint.Style.FILL);
        nodePaint.setStyle(Paint.Style.FILL);

        ringPaint.setStyle(Paint.Style.STROKE);
        ringPaint.setStrokeWidth(1.6f * density);
        ringPaint.setColor(labelPrimaryColor);

        labelPaint.setTextAlign(Paint.Align.CENTER);

        labelPillBgPaint.setStyle(Paint.Style.FILL);
        labelPillBgPaint.setColor(pillBgColor);

        labelPillStrokePaint.setStyle(Paint.Style.STROKE);
        labelPillStrokePaint.setStrokeWidth(density);
        labelPillStrokePaint.setColor(pillBorderColor);
    }

    private void initDotGridShader(@NonNull Context context) {
        int stepPx = Math.max(8, Math.round(DOT_GRID_STEP_DP * density));
        Bitmap dotTileBitmap = Bitmap.createBitmap(stepPx, stepPx, Bitmap.Config.ARGB_8888);
        Canvas tileCanvas = new Canvas(dotTileBitmap);
        Paint tileDotPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        tileDotPaint.setColor(ContextCompat.getColor(context, R.color.graph_node_muted));
        tileDotPaint.setAlpha(DOT_GRID_ALPHA);
        tileCanvas.drawCircle(stepPx * 0.5f, stepPx * 0.5f, DOT_GRID_RADIUS_DP * density, tileDotPaint);
        dotGridPaint.setShader(
                new BitmapShader(dotTileBitmap, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT));
    }

    private void initGestures(@NonNull Context context) {
        scaleDetector = new ScaleGestureDetector(context, new ScaleGestureDetector.SimpleOnScaleGestureListener() {
            @Override
            public boolean onScale(@NonNull ScaleGestureDetector detector) {
                if (!interactive) {
                    return false;
                }
                isDragging = true;
                applyPinchScale(detector);
                return true;
            }
        });
    }

    private void applyPinchScale(@NonNull ScaleGestureDetector detector) {
        float oldScale = scale;
        float newScale = clamp(oldScale * detector.getScaleFactor(), MIN_SCALE, MAX_SCALE);
        if (newScale == oldScale) {
            return;
        }
        float focusX = detector.getFocusX();
        float focusY = detector.getFocusY();
        float worldFocusX = (focusX - panX) / oldScale;
        float worldFocusY = (focusY - panY) / oldScale;
        scale = newScale;
        panX = focusX - worldFocusX * newScale;
        panY = focusY - worldFocusY * newScale;
        invalidate();
    }

    @Override
    protected void onDetachedFromWindow() {
        stopAnimations();
        super.onDetachedFromWindow();
    }

    @Override
    public void onVisibilityAggregated(boolean isVisible) {
        super.onVisibilityAggregated(isVisible);
        if (!isVisible) {
            stopAnimations();
        }
    }

    private void stopAnimations() {
        cancelCameraAnimation();
        motion.stop();
    }

    public void setInteractive(boolean interactive) {
        this.interactive = interactive;
    }

    public void setPreserveInputPositions(boolean preserve) {
        this.preserveInputPositions = preserve;
    }

    public void setGraphData(@NonNull GraphData data) {
        this.pendingData = data;
        this.nodes = data.nodes;
        this.focusedNodeId = null;
        this.focusedIndex = -1;
        this.hasFittedViewport = false;
        this.adjacentToFocused = new boolean[nodes.size()];
        // A pending asynchronous layout must never be drawn against the new node list.
        this.layoutResult = null;
        cancelCameraAnimation();
        motion.reset(nodes.size());
        invalidate();

        int gen = layoutGeneration.incrementAndGet();
        LayoutConfig config = createLayoutConfig();

        if (nodes.size() <= ASYNC_LAYOUT_NODE_THRESHOLD) {
            applyLayoutResult(GraphLayoutEngine.computeLayout(data, config));
            return;
        }
        LAYOUT_EXECUTOR.execute(() -> {
            LayoutResult result = GraphLayoutEngine.computeLayout(data, config);
            post(() -> {
                if (layoutGeneration.get() == gen) {
                    applyLayoutResult(result);
                }
            });
        });
    }

    @NonNull
    private LayoutConfig createLayoutConfig() {
        float worldW = getWidth() > 0 ? getWidth() : DEFAULT_WORLD_SIZE_DP * density;
        float worldH = getHeight() > 0 ? getHeight() : DEFAULT_WORLD_SIZE_DP * density;
        int nodeCount = nodes.size();
        float scaleFactor = nodeCount > LARGE_GRAPH_SCALE_THRESHOLD
                ? (float) Math.sqrt(nodeCount / BASE_GRAPH_NODE_COUNT)
                : 1.0f;
        return new LayoutConfig(
                worldW * scaleFactor,
                worldH * scaleFactor,
                FORCE_LAYOUT_ITERATIONS,
                preserveInputPositions,
                MIN_NODE_SPACING_DP * density,
                density
        );
    }

    private void applyLayoutResult(@NonNull LayoutResult result) {
        this.layoutResult = result;
        if (focusedNodeId != null) {
            focusedIndex = result.index.indexOf(focusedNodeId);
        }
        if (focusedIndex < 0) {
            focusedIndex = result.index.defaultFocusedIndex;
            focusedNodeId = (focusedIndex >= 0 && focusedIndex < nodes.size())
                    ? nodes.get(focusedIndex).id
                    : null;
        }
        result.index.fillAdjacentMask(focusedIndex, adjacentToFocused);
        fitToViewport(false);
        if (hasFittedViewport) {
            motion.reveal(focusedIndex);
        }
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        if (w > 0 && h > 0 && pendingData != null && !hasFittedViewport) {
            setGraphData(pendingData);
        }
    }

    public void setStatusFilter(int status) {
        if (this.statusFilter != status) {
            this.statusFilter = status;
            invalidate();
        }
    }

    public int getStatusFilter() {
        return statusFilter;
    }

    public void setOnNodeSelectedListener(@Nullable OnNodeSelectedListener listener) {
        this.nodeSelectedListener = listener;
    }

    @Nullable
    public String getFocusedNodeId() {
        return focusedNodeId;
    }

    public void setFocusedNodeId(@Nullable String nodeId) {
        updateFocus(nodeId, false);
    }

    private void updateFocus(@Nullable String nodeId, boolean tapped) {
        this.focusedNodeId = nodeId;
        if (layoutResult != null) {
            focusedIndex = layoutResult.index.indexOf(nodeId);
            layoutResult.index.fillAdjacentMask(focusedIndex, adjacentToFocused);
            motion.focusOn(focusedIndex, tapped);
        }
        invalidate();
    }

    public void zoomIn() {
        zoomAroundCenter(ZOOM_STEP);
    }

    public void zoomOut() {
        zoomAroundCenter(1f / ZOOM_STEP);
    }

    public void recenter() {
        fitToViewport(true);
    }

    private void zoomAroundCenter(float factor) {
        float w = getWidth();
        float h = getHeight();
        if (w <= 0f || h <= 0f) {
            return;
        }
        float oldScale = scale;
        float newScale = clamp(oldScale * factor, MIN_SCALE, MAX_SCALE);
        float cx = w * 0.5f;
        float cy = h * 0.5f;
        float worldCx = (cx - panX) / oldScale;
        float worldCy = (cy - panY) / oldScale;
        animateCamera(cx - worldCx * newScale, cy - worldCy * newScale, newScale);
    }

    private void fitToViewport(boolean animate) {
        float w = getWidth();
        float h = getHeight();
        if (w <= 0f || h <= 0f || layoutResult == null || layoutResult.index.nodeCount == 0) {
            invalidate();
            return;
        }
        float graphW = Math.max(1f, layoutResult.maxX - layoutResult.minX);
        float graphH = Math.max(1f, layoutResult.maxY - layoutResult.minY);
        float pad = FIT_PADDING_DP * density;
        float availW = Math.max(1f, w - pad * 2f);
        float availH = Math.max(1f, h - pad * 2f);
        float targetScale = clamp(Math.min(availW / graphW, availH / graphH), MIN_SCALE, FIT_MAX_SCALE);

        float graphCenterX = (layoutResult.minX + layoutResult.maxX) * 0.5f;
        float graphCenterY = (layoutResult.minY + layoutResult.maxY) * 0.5f;
        float targetPanX = w * 0.5f - graphCenterX * targetScale;
        float targetPanY = h * 0.5f - graphCenterY * targetScale;

        hasFittedViewport = true;
        if (animate && isAttachedToWindow()) {
            animateCamera(targetPanX, targetPanY, targetScale);
        } else {
            panX = targetPanX;
            panY = targetPanY;
            scale = targetScale;
            invalidate();
        }
    }

    private void animateCamera(float targetPanX, float targetPanY, float targetScale) {
        cancelCameraAnimation();
        if (!isShown() || !MotionSettings.animationsEnabled(getContext())) {
            panX = targetPanX;
            panY = targetPanY;
            scale = targetScale;
            invalidate();
            return;
        }
        float startPanX = panX;
        float startPanY = panY;
        float startScale = scale;

        cameraAnimator = ValueAnimator.ofFloat(0f, 1f);
        cameraAnimator.setDuration(RECENTER_ANIM_MS);
        cameraAnimator.setInterpolator(new DecelerateInterpolator());
        cameraAnimator.addUpdateListener(anim -> {
            float t = (float) anim.getAnimatedValue();
            panX = startPanX + (targetPanX - startPanX) * t;
            panY = startPanY + (targetPanY - startPanY) * t;
            scale = startScale + (targetScale - startScale) * t;
            invalidate();
        });
        cameraAnimator.start();
    }

    private void cancelCameraAnimation() {
        if (cameraAnimator != null) {
            cameraAnimator.cancel();
            cameraAnimator = null;
        }
    }

    @Override
    protected void onDraw(@NonNull Canvas canvas) {
        super.onDraw(canvas);
        float w = getWidth();
        float h = getHeight();
        if (w <= 0f || h <= 0f) {
            return;
        }

        LayoutResult result = this.layoutResult;
        atmosphere.draw(canvas, w, h, GRAPH_ATMOSPHERE, 0f);
        drawFocusLighting(canvas, result, w, h);
        drawDotGrid(canvas, w, h);

        if (result == null || result.index.nodeCount == 0) {
            return;
        }

        updateViewportBounds(w, h);

        canvas.save();
        canvas.translate(panX, panY);
        canvas.scale(scale, scale);

        drawVisibleEdges(canvas, result);
        drawVisibleNodes(canvas, result);

        canvas.restore();

        drawVisibleLabels(canvas, result, w, h);
    }

    private void drawFocusLighting(@NonNull Canvas canvas, @Nullable LayoutResult result,
                                   float width, float height) {
        if (result == null) {
            return;
        }
        float radius = Math.min(width, height) * 0.52f;
        if (motion.isChangingFocus()) {
            for (int i = 0; i < result.index.nodeCount; i++) {
                drawFocusLight(canvas, result, i, radius);
            }
        } else if (focusedIndex >= 0) {
            drawFocusLight(canvas, result, focusedIndex, radius);
        }
    }

    private void drawFocusLight(@NonNull Canvas canvas, @NonNull LayoutResult result,
                                int index, float radius) {
        int alpha = motion.alpha(Math.round(26f * motion.weight(index)));
        if (alpha > 0) {
            float x = result.x[index] * scale + panX;
            float y = result.y[index] * scale + panY;
            glowForStatus(nodes.get(index).status).draw(canvas, x, y, radius, radius, alpha);
        }
    }

    private void updateViewportBounds(float w, float h) {
        float invScale = 1f / scale;
        float marginWorld = CULL_MARGIN_DP * density * invScale;
        viewportBounds.set(
                (-panX) * invScale - marginWorld,
                (-panY) * invScale - marginWorld,
                (w - panX) * invScale + marginWorld,
                (h - panY) * invScale + marginWorld
        );
    }

    private void drawDotGrid(@NonNull Canvas canvas, float w, float h) {
        Shader shader = dotGridPaint.getShader();
        if (shader != null) {
            dotMatrix.setTranslate(panX, panY);
            shader.setLocalMatrix(dotMatrix);
        }
        canvas.drawRect(0f, 0f, w, h, dotGridPaint);
    }

    private void drawVisibleEdges(@NonNull Canvas canvas, @NonNull LayoutResult result) {
        GraphIndex index = result.index;
        float baseStroke = Math.max(0.8f, density / Math.max(0.6f, scale * 0.85f));
        float normalAlpha = EDGE_ALPHA_DEFAULT
                + (EDGE_ALPHA_DIMMED - EDGE_ALPHA_DEFAULT) * motion.focusPresence();

        float pulse = motion.pulse();
        int pulsesRemaining = 24;
        for (int e = 0; e < index.edgeCount; e++) {
            int from = index.edgeFrom[e];
            int to = index.edgeTo[e];
            float x1 = result.x[from];
            float y1 = result.y[from];
            float x2 = result.x[to];
            float y2 = result.y[to];
            if (!viewportBounds.intersectsSegment(x1, y1, x2, y2)) {
                continue;
            }

            GraphNode source = nodes.get(from);
            GraphNode target = nodes.get(to);
            boolean filteredOut = isEdgeFilteredOut(source, target);
            float fromWeight = filteredOut ? 0f : motion.weight(from);
            float toWeight = filteredOut ? 0f : motion.weight(to);
            float highlight = Math.min(1f, fromWeight + toWeight);
            edgePaint.setColor(edgeBaseColor);
            edgePaint.setStrokeWidth(baseStroke * (filteredOut ? 0.8f : 1f + 0.65f * highlight));
            if (highlight > 0f) {
                boolean hasGap = source.status == KnowledgeGraphData.STATUS_GAP
                        || target.status == KnowledgeGraphData.STATUS_GAP;
                int highlightColor = hasGap ? colorForStatus(KnowledgeGraphData.STATUS_GAP)
                        : ColorUtils.blendARGB(colorForStatus(target.status),
                                colorForStatus(source.status), toWeight / (fromWeight + toWeight));
                edgePaint.setColor(ColorUtils.blendARGB(edgeBaseColor, highlightColor, highlight));
            }
            int alpha = filteredOut ? FILTERED_EDGE_ALPHA
                    : Math.round(normalAlpha + (EDGE_ALPHA_FOCUSED - normalAlpha) * highlight);
            edgePaint.setAlpha(motion.alpha(alpha));
            canvas.drawLine(x1, y1, x2, y2, edgePaint);

            if (!filteredOut && pulse < 1f && pulsesRemaining > 0
                    && (from == focusedIndex || to == focusedIndex)) {
                drawEdgeEnergy(canvas, x1, y1, x2, y2, baseStroke, pulse, colorForStatus(
                        from == focusedIndex ? source.status : target.status));
                pulsesRemaining--;
            }
            if (highlight > 0f && scale >= ZOOM_ARROW_THRESHOLD) {
                drawEdgeArrow(canvas, x1, y1, x2, y2, result.radiusPx[to], highlight);
            }
        }
    }

    private void drawEdgeEnergy(Canvas canvas, float x1, float y1, float x2, float y2,
                                float stroke, float pulse, int statusColor) {
        float travel = Math.max(0f, Math.min(1f, (pulse - .09f) / .82f));
        float envelope = 4f * travel * (1f - travel);
        if (envelope <= 0f) {
            return;
        }
        float tail = Math.max(0f, travel - .24f);
        float dx = x2 - x1;
        float dy = y2 - y1;
        float headX = x1 + dx * travel;
        float headY = y1 + dy * travel;
        energyPaint.setStyle(Paint.Style.FILL);
        energyPaint.setColor(statusColor);
        energyPaint.setStrokeWidth(stroke * 4.7f);
        energyPaint.setAlpha(Math.round(65f * envelope));
        canvas.drawLine(x1 + dx * tail, y1 + dy * tail, headX, headY, energyPaint);
        energyPaint.setColor(ColorUtils.blendARGB(statusColor, labelPrimaryColor, .60f));
        energyPaint.setStrokeWidth(stroke * 1.9f);
        energyPaint.setAlpha(Math.round(220f * envelope));
        canvas.drawLine(x1 + dx * Math.max(0f, travel - .13f), y1 + dy * Math.max(0f, travel - .13f),
                headX, headY, energyPaint);
        canvas.drawCircle(headX, headY, stroke * (1.1f + .65f * envelope), energyPaint);
    }

    private boolean isEdgeFilteredOut(@NonNull GraphNode source, @NonNull GraphNode target) {
        return statusFilter != KnowledgeGraphData.STATUS_ALL
                && (!matchesFilter(source) || !matchesFilter(target));
    }

    private void drawEdgeArrow(
            @NonNull Canvas canvas,
            float x1,
            float y1,
            float x2,
            float y2,
            float targetRadius,
            float highlight
    ) {
        float dx = x2 - x1;
        float dy = y2 - y1;
        float len = (float) Math.hypot(dx, dy);
        if (len < targetRadius + MIN_ARROW_EDGE_EXTRA_PX) {
            return;
        }
        float ux = dx / len;
        float uy = dy / len;
        float invClampedScale = 1f / Math.max(0.75f, scale);
        float tipX = x2 - ux * (targetRadius + ARROW_TIP_GAP_DP * density / scale);
        float tipY = y2 - uy * (targetRadius + ARROW_TIP_GAP_DP * density / scale);
        float arrowLen = ARROW_LENGTH_DP * density * invClampedScale;
        float arrowHalfW = ARROW_HALF_WIDTH_DP * density * invClampedScale;
        float baseX = tipX - ux * arrowLen;
        float baseY = tipY - uy * arrowLen;

        arrowPath.reset();
        arrowPath.moveTo(tipX, tipY);
        arrowPath.lineTo(baseX - uy * arrowHalfW, baseY + ux * arrowHalfW);
        arrowPath.lineTo(baseX + uy * arrowHalfW, baseY - ux * arrowHalfW);
        arrowPath.close();

        arrowPaint.setColor(edgePaint.getColor());
        arrowPaint.setAlpha(Math.round(edgePaint.getAlpha() * highlight));
        canvas.drawPath(arrowPath, arrowPaint);
    }

    private void drawVisibleNodes(@NonNull Canvas canvas, @NonNull LayoutResult result) {
        int n = result.index.nodeCount;
        for (int i = 0; i < n; i++) {
            float cx = result.x[i];
            float cy = result.y[i];
            float radius = result.radiusPx[i];
            if (!viewportBounds.intersectsCircle(cx, cy, radius * 2f)) {
                continue;
            }
            drawNode(canvas, i, cx, cy, radius);
        }
    }

    private void drawNode(
            @NonNull Canvas canvas,
            int index,
            float cx,
            float cy,
            float radius
    ) {
        GraphNode node = nodes.get(index);
        boolean isFocused = (index == focusedIndex);
        boolean isNeighbor = adjacentToFocused[index];
        boolean matches = matchesFilter(node) || isFocused;
        int baseColor = colorForStatus(node.status);

        float focusWeight = motion.weight(index);
        float pulse = isFocused ? motion.pulse() : 1f;
        float breath = pulse * (1f - pulse) * 4f;
        float haloRadius = radius * (HALO_MULTIPLIER + .52f * breath + .28f * focusWeight);
        int baseHalo = resolveHaloAlpha(matches, isNeighbor);
        RadialGlow glow = glowForStatus(node.status);
        glow.draw(canvas, cx, cy, haloRadius, haloRadius,
                motion.alpha(Math.round(baseHalo + (HALO_ALPHA_FOCUSED - baseHalo) * focusWeight)));
        if (pulse < 1f) {
            float invScale = 1f / Math.max(scale, .75f);
            float pulseRadius = radius + (7f + 27f * pulse) * density * invScale;
            glow.draw(canvas, cx, cy, pulseRadius, pulseRadius, Math.round(118f * breath));
            energyPaint.setStyle(Paint.Style.STROKE);
            energyPaint.setColor(baseColor);
            energyPaint.setAlpha(Math.round(138f * breath * (1f - pulse)));
            energyPaint.setStrokeWidth(1.4f * density * invScale);
            canvas.drawCircle(cx, cy, pulseRadius, energyPaint);
        }

        nodePaint.setColor(baseColor);
        int nodeAlpha = matches ? (isNeighbor ? MAX_ALPHA : NODE_ALPHA_DEFAULT) : FILTERED_NODE_ALPHA;
        nodePaint.setAlpha(motion.alpha(Math.round(nodeAlpha + (MAX_ALPHA - nodeAlpha) * focusWeight)));
        canvas.drawCircle(cx, cy, radius, nodePaint);

        if (focusWeight > 0f) {
            ringPaint.setStrokeWidth(1.8f * density / Math.max(0.75f, scale));
            ringPaint.setAlpha(motion.alpha(Math.round(MAX_ALPHA * focusWeight)));
            canvas.drawCircle(cx, cy, radius + FOCUS_INNER_RING_GAP_DP * density / scale, ringPaint);
            ringPaint.setAlpha(motion.alpha(Math.round(FOCUS_RING_OUTER_ALPHA * focusWeight)));
            canvas.drawCircle(cx, cy, radius * (FOCUS_OUTER_RING_MULTIPLIER + 0.1f * breath), ringPaint);
        }
    }

    private static int resolveHaloAlpha(boolean matches, boolean isNeighbor) {
        if (!matches) {
            return HALO_ALPHA_FILTERED;
        }
        return isNeighbor ? HALO_ALPHA_NEIGHBOR : HALO_ALPHA_DEFAULT;
    }

    private void drawVisibleLabels(@NonNull Canvas canvas, @NonNull LayoutResult result, float w, float h) {
        int n = result.index.nodeCount;
        int placedCount = 0;

        if (focusedIndex >= 0 && focusedIndex < n) {
            placedCount = tryDrawLabel(canvas, result, focusedIndex, w, h, placedCount);
        }

        for (int i = 0; i < n && placedCount < MAX_VISIBLE_LABELS; i++) {
            if (i == focusedIndex) {
                continue;
            }
            if (adjacentToFocused[i] || nodes.get(i).tier == KnowledgeGraphData.TIER_PRIMARY) {
                placedCount = tryDrawLabel(canvas, result, i, w, h, placedCount);
            }
        }

        if (scale < ZOOM_SECONDARY_LABEL_THRESHOLD) {
            return;
        }
        for (int i = 0; i < n && placedCount < MAX_VISIBLE_LABELS; i++) {
            GraphNode node = nodes.get(i);
            if (i == focusedIndex || adjacentToFocused[i]
                    || node.tier == KnowledgeGraphData.TIER_PRIMARY) {
                continue;
            }
            if (node.tier == KnowledgeGraphData.TIER_MUTED && scale < ZOOM_MUTED_LABEL_THRESHOLD) {
                continue;
            }
            placedCount = tryDrawLabel(canvas, result, i, w, h, placedCount);
        }
    }

    private int tryDrawLabel(
            @NonNull Canvas canvas,
            @NonNull LayoutResult result,
            int nodeIndex,
            float viewW,
            float viewH,
            int placedCount
    ) {
        GraphNode node = nodes.get(nodeIndex);
        if (node.label.isEmpty()) {
            return placedCount;
        }

        float sx = result.x[nodeIndex] * scale + panX;
        float sy = result.y[nodeIndex] * scale + panY;
        float padX = LABEL_OFFSCREEN_PAD_X_DP * density;
        float padY = LABEL_OFFSCREEN_PAD_Y_DP * density;
        if (sx < -padX || sx > viewW + padX || sy < -padY || sy > viewH + padY) {
            return placedCount;
        }

        boolean isFocused = (nodeIndex == focusedIndex);
        boolean matches = matchesFilter(node) || isFocused;
        configureLabelPaint(node, isFocused, matches);

        float sr = result.radiusPx[nodeIndex] * scale;
        float labelY = sy + sr + LABEL_OFFSET_DP * density;
        computeLabelBounds(node.label, sx, labelY, nodeIndex, isFocused);

        if (!isFocused && overlapsPlacedLabels(scratchLabelRect, placedCount)) {
            return placedCount;
        }

        if (isFocused) {
            pillRect.set(scratchLabelRect);
            float corner = PILL_CORNER_DP * density;
            canvas.drawRoundRect(pillRect, corner, corner, labelPillBgPaint);
            canvas.drawRoundRect(pillRect, corner, corner, labelPillStrokePaint);
        }
        canvas.drawText(node.label, sx, labelY, labelPaint);
        return recordPlacedLabel(scratchLabelRect, placedCount);
    }

    private void computeLabelBounds(
            @NonNull String label,
            float sx,
            float labelY,
            int nodeIndex,
            boolean isFocused
    ) {
        float textWidth = labelPaint.measureText(label);
        float textSize = labelPaint.getTextSize();
        boolean usePillPadding = isFocused || adjacentToFocused[nodeIndex]
                || nodes.get(nodeIndex).tier == KnowledgeGraphData.TIER_PRIMARY;
        float padH = (usePillPadding ? PILL_PAD_H_DP : LABEL_PAD_H_DP) * density;
        float padV = (usePillPadding ? PILL_PAD_V_DP : LABEL_PAD_V_DP) * density;
        scratchLabelRect.set(
                sx - textWidth * 0.5f - padH,
                labelY - textSize - padV,
                sx + textWidth * 0.5f + padH,
                labelY + padV
        );
    }

    private int recordPlacedLabel(@NonNull RectF rect, int placedCount) {
        if (placedCount >= MAX_VISIBLE_LABELS) {
            return placedCount;
        }
        int base = placedCount * 4;
        placedLabelRects[base] = rect.left;
        placedLabelRects[base + 1] = rect.top;
        placedLabelRects[base + 2] = rect.right;
        placedLabelRects[base + 3] = rect.bottom;
        return placedCount + 1;
    }

    private void configureLabelPaint(@NonNull GraphNode node, boolean isFocused, boolean matches) {
        if (isFocused || node.tier == KnowledgeGraphData.TIER_PRIMARY) {
            labelPaint.setColor(labelPrimaryColor);
            labelPaint.setTextSize(primaryTextPx);
            labelPaint.setTypeface(Typeface.DEFAULT_BOLD);
        } else if (node.tier == KnowledgeGraphData.TIER_SECONDARY) {
            labelPaint.setColor(labelSecondaryColor);
            labelPaint.setTextSize(secondaryTextPx);
            labelPaint.setTypeface(Typeface.DEFAULT);
        } else {
            labelPaint.setColor(labelMutedColor);
            labelPaint.setTextSize(mutedTextPx);
            labelPaint.setTypeface(Typeface.DEFAULT);
        }
        labelPaint.setAlpha(matches ? (isFocused ? MAX_ALPHA : LABEL_ALPHA_DEFAULT) : FILTERED_NODE_ALPHA);
    }

    private boolean overlapsPlacedLabels(@NonNull RectF candidate, int placedCount) {
        for (int i = 0; i < placedCount; i++) {
            int base = i * 4;
            if (candidate.left < placedLabelRects[base + 2]
                    && candidate.right > placedLabelRects[base]
                    && candidate.top < placedLabelRects[base + 3]
                    && candidate.bottom > placedLabelRects[base + 1]) {
                return true;
            }
        }
        return false;
    }

    private boolean matchesFilter(@NonNull GraphNode node) {
        return statusFilter == KnowledgeGraphData.STATUS_ALL || node.status == statusFilter;
    }

    private int colorForStatus(int status) {
        return paletteColors[paletteIndex(status)];
    }

    private RadialGlow glowForStatus(int status) {
        return nodeGlows[paletteIndex(status)];
    }

    private int paletteIndex(int status) {
        return status >= 0 && status < paletteColors.length
                ? status : KnowledgeGraphData.STATUS_UNEXPLORED;
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (!interactive) {
            return super.onTouchEvent(event);
        }
        scaleDetector.onTouchEvent(event);
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                cancelCameraAnimation();
                requestParentIntercept(true);
                lastTouchX = event.getX();
                lastTouchY = event.getY();
                downTouchX = lastTouchX;
                downTouchY = lastTouchY;
                isDragging = false;
                return true;
            case MotionEvent.ACTION_MOVE:
                handleDragMove(event);
                return true;
            case MotionEvent.ACTION_POINTER_DOWN:
                isDragging = true;
                return true;
            case MotionEvent.ACTION_POINTER_UP:
                int remaining = event.getActionIndex() == 0 ? 1 : 0;
                lastTouchX = event.getX(remaining);
                lastTouchY = event.getY(remaining);
                return true;
            case MotionEvent.ACTION_UP:
                requestParentIntercept(false);
                if (!isDragging && !scaleDetector.isInProgress()) {
                    handleTap(event.getX(), event.getY());
                    performClick();
                }
                isDragging = false;
                return true;
            case MotionEvent.ACTION_CANCEL:
                requestParentIntercept(false);
                isDragging = false;
                return true;
            default:
                return super.onTouchEvent(event);
        }
    }

    private void requestParentIntercept(boolean disallow) {
        if (getParent() != null) {
            getParent().requestDisallowInterceptTouchEvent(disallow);
        }
    }

    private void handleDragMove(@NonNull MotionEvent event) {
        if (scaleDetector.isInProgress()) {
            return;
        }
        float x = event.getX();
        float y = event.getY();
        if (Math.hypot(x - downTouchX, y - downTouchY) > TOUCH_SLOP_DP * density) {
            isDragging = true;
        }
        if (isDragging) {
            panX += x - lastTouchX;
            panY += y - lastTouchY;
            invalidate();
        }
        lastTouchX = x;
        lastTouchY = y;
    }

    @Override
    public boolean performClick() {
        return super.performClick();
    }

    private void handleTap(float touchX, float touchY) {
        LayoutResult result = this.layoutResult;
        if (result == null || result.index.nodeCount == 0) {
            return;
        }
        float worldTapX = (touchX - panX) / scale;
        float worldTapY = (touchY - panY) / scale;
        float hitRadiusWorld = (HIT_RADIUS_DP * density) / scale;

        int bestIdx = -1;
        float bestDistSq = hitRadiusWorld * hitRadiusWorld;
        int n = result.index.nodeCount;
        for (int i = 0; i < n; i++) {
            float dx = worldTapX - result.x[i];
            float dy = worldTapY - result.y[i];
            float dSq = dx * dx + dy * dy;
            if (dSq <= bestDistSq) {
                bestDistSq = dSq;
                bestIdx = i;
            }
        }

        if (bestIdx >= 0) {
            GraphNode selected = nodes.get(bestIdx);
            updateFocus(selected.id, true);
            if (nodeSelectedListener != null) {
                nodeSelectedListener.onNodeSelected(selected);
            }
        }
    }

    private static float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }
}
