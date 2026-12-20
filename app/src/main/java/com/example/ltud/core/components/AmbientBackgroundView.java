package com.example.ltud.core.components;

import android.animation.ValueAnimator;
import android.content.Context;
import android.content.res.TypedArray;
import android.graphics.Canvas;
import android.os.Build;
import android.os.SystemClock;
import android.util.AttributeSet;
import android.view.View;
import android.view.ViewTreeObserver;
import android.view.animation.AccelerateDecelerateInterpolator;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.ltud.R;
import com.example.ltud.core.ui.AmbientAtmosphere;
import com.example.ltud.core.ui.AmbientAtmosphere.Style;
import com.example.ltud.core.ui.AmbientAtmosphere.Variant;
import com.example.ltud.core.ui.MotionSettings;

/** Decorative backdrop for the main host and entry screens. */
public final class AmbientBackgroundView extends View {
    private static final long TRANSITION_MS = 540L;
    private static final long FRAME_INTERVAL_MS = 33L;
    private static final long SCROLL_QUIET_MS = 180L;

    private final AmbientAtmosphere atmosphere;
    private final Runnable frame = this::advanceFrame;
    private final boolean entryMode;
    private final ViewTreeObserver.OnScrollChangedListener entryScrollListener =
            this::deferDriftForScroll;
    private Variant variant;
    private Style target;
    private final Style blend = new Style(Variant.HOME);
    private final Style transitionStart = new Style(Variant.HOME);
    private Style displayed;
    private final ValueAnimator ripple = ValueAnimator.ofFloat(0f, 1f);
    private final int[] sourcePosition = new int[2];
    private final int[] backgroundPosition = new int[2];
    private float pulseX, pulseY, pulseProgress = 1f;
    private ValueAnimator transition;
    private boolean started;
    private boolean visible;
    private long lastFrameMs;
    private float elapsedSeconds;

    public AmbientBackgroundView(@NonNull Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        TypedArray attributes = context.obtainStyledAttributes(attrs, R.styleable.AmbientBackgroundView);
        try {
            entryMode = attributes.getBoolean(R.styleable.AmbientBackgroundView_ambientEntryMode, false);
        } finally {
            attributes.recycle();
        }
        variant = entryMode ? Variant.ENTRY : Variant.HOME;
        target = new Style(variant);
        displayed = target;
        started = entryMode;
        atmosphere = new AmbientAtmosphere(context, false);
        ripple.setDuration(480L);
        ripple.addUpdateListener(animation -> {
            pulseProgress = animation.getAnimatedFraction();
            invalidate();
        });
    }

    public void setVariant(@NonNull Variant next, boolean animate) {
        if (variant == next) {
            if (!animate) {
                settleTransition();
                updateFrameLoop();
            }
            return;
        }
        if (transition != null) {
            transition.cancel();
            transition = null;
        }
        variant = next;
        transitionStart.interpolate(displayed, displayed, 0f);
        Style to = new Style(next);
        target = to;
        if (animate && motionAllowed()) {
            transition = ValueAnimator.ofFloat(0f, 1f);
            transition.setDuration(TRANSITION_MS);
            transition.setInterpolator(new AccelerateDecelerateInterpolator());
            transition.addUpdateListener(animator -> {
                float fraction = animator.getAnimatedFraction();
                blend.interpolate(transitionStart, to, fraction);
                displayed = fraction < 1f ? blend : to;
                invalidate();
                if (fraction >= 1f) {
                    transition = null;
                    updateFrameLoop();
                }
            });
            transition.start();
        } else {
            displayed = target;
        }
        invalidate();
        updateFrameLoop();
    }

    public void pulseFrom(@NonNull View source) {
        if (!source.isShown() || getWidth() == 0 || getHeight() == 0) {
            return;
        }
        source.getLocationInWindow(sourcePosition);
        getLocationInWindow(backgroundPosition);
        pulseAt((sourcePosition[0] - backgroundPosition[0] + source.getWidth() * .5f) / getWidth(),
                (sourcePosition[1] - backgroundPosition[1] + source.getHeight() * .5f) / getHeight());
    }

    public void pulseAt(float x, float y) {
        if (!motionAllowed()) {
            return;
        }
        pulseX = Math.max(0f, Math.min(1f, x));
        pulseY = Math.max(0f, Math.min(1f, y));
        ripple.start();
    }

    /** Keep the existing background frame while scroll updates take priority. */
    public void deferDriftForScroll() {
        if (!shouldDrift()) {
            return;
        }
        removeCallbacks(frame);
        lastFrameMs = 0L;
        postOnAnimationDelayed(frame, SCROLL_QUIET_MS);
    }

    public void setStarted(boolean started) {
        this.started = started;
        updateMotion();
    }

    @Override
    public void onVisibilityAggregated(boolean isVisible) {
        super.onVisibilityAggregated(isVisible);
        visible = isVisible;
        updateMotion();
    }

    @Override
    public void onWindowFocusChanged(boolean hasWindowFocus) {
        super.onWindowFocusChanged(hasWindowFocus);
        updateMotion();
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        if (entryMode) {
            getViewTreeObserver().addOnScrollChangedListener(entryScrollListener);
        }
    }

    @Override
    protected void onDetachedFromWindow() {
        if (entryMode) {
            getViewTreeObserver().removeOnScrollChangedListener(entryScrollListener);
        }
        visible = false;
        updateMotion();
        super.onDetachedFromWindow();
    }

    @Override
    protected void onDraw(@NonNull Canvas canvas) {
        atmosphere.draw(canvas, getWidth(), getHeight(), displayed, elapsedSeconds,
                pulseX, pulseY, pulseProgress);
    }

    private boolean motionAllowed() {
        return started && visible && hasWindowFocus() && MotionSettings.animationsEnabled(getContext());
    }

    private void updateMotion() {
        if (!motionAllowed()) {
            ripple.cancel();
            pulseProgress = 1f;
            settleTransition();
        }
        updateFrameLoop();
    }

    private void settleTransition() {
        if (transition != null) {
            transition.cancel();
            transition = null;
        }
        displayed = target;
        invalidate();
    }

    private void updateFrameLoop() {
        removeCallbacks(frame);
        if (shouldDrift()) {
            if (lastFrameMs == 0) {
                lastFrameMs = SystemClock.uptimeMillis();
            }
            postOnAnimationDelayed(frame, FRAME_INTERVAL_MS);
        } else {
            lastFrameMs = 0;
        }
    }

    private boolean shouldDrift() {
        return Build.VERSION.SDK_INT >= 33 && isHardwareAccelerated() && atmosphere.canDrift()
                && (displayed.hasMotion() || target.hasMotion()) && motionAllowed();
    }

    private void advanceFrame() {
        if (!shouldDrift()) {
            lastFrameMs = 0;
            return;
        }
        long now = SystemClock.uptimeMillis();
        if (lastFrameMs != 0L) {
            elapsedSeconds += Math.min(now - lastFrameMs, 100L) / 1000f;
        }
        lastFrameMs = now;
        invalidate();
        postOnAnimationDelayed(frame, FRAME_INTERVAL_MS);
    }
}
