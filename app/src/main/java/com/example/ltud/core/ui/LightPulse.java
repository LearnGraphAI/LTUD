package com.example.ltud.core.ui;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.PixelFormat;
import android.graphics.drawable.Drawable;
import android.view.View;

import androidx.annotation.ColorRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.view.OneShotPreDrawListener;

/** Finite, bounded light feedback over a card or action without changing its surface or input. */
public final class LightPulse extends Drawable implements View.OnAttachStateChangeListener {
    private final View target;
    private final RadialGlow glow;
    private final ValueAnimator animator = ValueAnimator.ofFloat(0f, 1f);
    private final float originX;
    private final float originY;
    private float progress;

    public static void play(@NonNull View target, @ColorRes int tint, float x, float y) {
        if (!target.isShown() || !MotionSettings.animationsEnabled(target.getContext())) {
            return;
        }
        if (!target.isLaidOut()) {
            OneShotPreDrawListener.add(target, () -> play(target, tint, x, y));
            return;
        }
        new LightPulse(target, tint, x, y).start();
    }

    private LightPulse(View target, int tint, float x, float y) {
        this.target = target;
        originX = x;
        originY = y;
        glow = new RadialGlow(target.getContext().getColor(tint));
        animator.setDuration(460L);
        animator.addUpdateListener(animation -> {
            if (target.isShown() && target.getWindowVisibility() == View.VISIBLE) {
                progress = animation.getAnimatedFraction();
                invalidateSelf();
            } else {
                animation.cancel();
            }
        });
        animator.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(@NonNull Animator animation) {
                target.getOverlay().remove(LightPulse.this);
                target.removeOnAttachStateChangeListener(LightPulse.this);
            }
        });
    }

    private void start() {
        setBounds(0, 0, target.getWidth(), target.getHeight());
        target.addOnAttachStateChangeListener(this);
        target.getOverlay().add(this);
        animator.start();
    }

    @Override
    public void draw(@NonNull Canvas canvas) {
        float width = getBounds().width();
        float height = getBounds().height();
        float energy = 4f * progress * (1f - progress);
        int checkpoint = canvas.save();
        canvas.clipRect(getBounds());
        glow.draw(canvas, width * originX, height * originY,
                width * (.17f + .70f * progress), height * (.22f + 1.02f * progress),
                Math.round(103f * energy));
        canvas.restoreToCount(checkpoint);
    }

    @Override public void onViewAttachedToWindow(@NonNull View view) { }
    @Override public void onViewDetachedFromWindow(@NonNull View view) { animator.cancel(); }
    @Override public void setAlpha(int alpha) { }
    @Override public void setColorFilter(@Nullable ColorFilter filter) { }
    @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
}
