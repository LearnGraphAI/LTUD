package com.example.ltud.core.components;

import android.animation.ValueAnimator;
import android.view.View;
import android.view.animation.LinearInterpolator;

import androidx.annotation.NonNull;

import com.example.ltud.core.ui.MotionSettings;

/** Finite graph animation tracks. Interrupted focus changes start from the displayed weights. */
final class GraphMotion {

    private static final long FOCUS_MS = 220L;
    private static final long PULSE_MS = 720L;
    private static final long REVEAL_MS = 200L;
    private static final float INITIAL_REVEAL = 0.72f;

    private final View view;
    private final ValueAnimator focus = new ValueAnimator();
    private final ValueAnimator reveal = ValueAnimator.ofFloat(INITIAL_REVEAL, 1f);
    private float[] previousWeights = new float[0];
    private int target = -1;
    private float focusProgress = 1f;
    private float previousPresence;
    private float pulseProgress = 1f;
    private float revealAlpha = 1f;

    GraphMotion(@NonNull View view) {
        this.view = view;
        focus.setInterpolator(new LinearInterpolator());
        focus.addUpdateListener(animator -> {
            float elapsed = (float) animator.getAnimatedValue();
            float remaining = 1f - Math.min(1f, elapsed / FOCUS_MS);
            focusProgress = 1f - remaining * remaining;
            pulseProgress = animator.getDuration() == PULSE_MS ? elapsed / PULSE_MS : 1f;
            view.invalidate();
        });
        reveal.setDuration(REVEAL_MS);
        reveal.addUpdateListener(animator -> {
            revealAlpha = (float) animator.getAnimatedValue();
            view.invalidate();
        });
    }

    void reset(int count) {
        stop();
        target = -1;
        previousWeights = new float[count];
    }

    void reveal(int initialFocus) {
        target = initialFocus;
        if (previousWeights.length > 0 && canAnimate()) {
            reveal.start();
        }
    }

    void focusOn(int index, boolean tapped) {
        if (index == target && !tapped) {
            return;
        }
        for (int i = 0; i < previousWeights.length; i++) {
            previousWeights[i] = weight(i);
        }
        previousPresence = focusPresence();
        focus.cancel();
        target = index;
        if (!canAnimate()) {
            focusProgress = 1f;
            pulseProgress = 1f;
            return;
        }
        long duration = index >= 0 ? PULSE_MS : FOCUS_MS;
        focus.setDuration(duration);
        focus.setFloatValues(0f, duration);
        focus.start();
    }

    float weight(int index) {
        float end = index == target ? 1f : 0f;
        if (focusProgress >= 1f) {
            return end;
        }
        return previousWeights[index] * (1f - focusProgress) + end * focusProgress;
    }

    float pulse() {
        return pulseProgress;
    }

    float focusPresence() {
        return previousPresence * (1f - focusProgress) + (target >= 0 ? focusProgress : 0f);
    }

    boolean isChangingFocus() {
        return focusProgress < 1f;
    }

    int alpha(int base) {
        return Math.round(base * revealAlpha);
    }

    void stop() {
        focus.cancel();
        reveal.cancel();
        focusProgress = 1f;
        pulseProgress = 1f;
        revealAlpha = 1f;
    }

    private boolean canAnimate() {
        return view.isAttachedToWindow() && view.isShown()
                && view.getWindowVisibility() == View.VISIBLE
                && MotionSettings.animationsEnabled(view.getContext());
    }
}
