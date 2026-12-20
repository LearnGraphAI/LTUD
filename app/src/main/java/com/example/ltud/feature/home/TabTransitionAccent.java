package com.example.ltud.feature.home;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.PixelFormat;
import android.graphics.drawable.Drawable;
import android.view.View;

import androidx.annotation.IdRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.example.ltud.R;
import com.example.ltud.core.ui.RadialGlow;
import com.google.android.material.bottomnavigation.BottomNavigationView;

/** Short-lived light at the top edge of the tab bar, clear of the icons and labels. */
final class TabTransitionAccent extends Drawable {

    private final BottomNavigationView bar;
    private final RadialGlow glow;
    private final ValueAnimator animator = ValueAnimator.ofFloat(0f, 1f);
    private float startX;
    private float endX;
    private float radiusX;
    private float radiusY;
    private float progress;

    TabTransitionAccent(@NonNull BottomNavigationView bar) {
        this.bar = bar;
        glow = new RadialGlow(ContextCompat.getColor(bar.getContext(), R.color.color_primary));
        animator.addUpdateListener(animation -> {
            progress = (float) animation.getAnimatedValue();
            invalidateSelf();
        });
        animator.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(@NonNull Animator animation) {
                bar.getOverlay().remove(TabTransitionAccent.this);
            }
        });
    }

    void start(@IdRes int from, @IdRes int to, long duration) {
        stop();
        View source = bar.findViewById(from);
        View target = bar.findViewById(to);
        if (!bar.isShown() || source == null || target == null || target.getWidth() == 0) {
            return;
        }
        startX = centerInBar(source);
        endX = centerInBar(target);
        radiusX = target.getWidth() * 0.45f;
        radiusY = 7f * bar.getResources().getDisplayMetrics().density;
        setBounds(0, 0, bar.getWidth(), (int) Math.ceil(radiusY));
        bar.getOverlay().add(this);
        animator.setDuration(duration);
        animator.start();
    }

    private float centerInBar(@NonNull View item) {
        View menu = (View) item.getParent();
        return menu.getLeft() + item.getLeft() + item.getWidth() * 0.5f;
    }

    void stop() {
        animator.cancel();
        bar.getOverlay().remove(this);
    }

    @Override
    public void draw(@NonNull Canvas canvas) {
        float envelope = 4f * progress * (1f - progress);
        glow.draw(canvas, startX + (endX - startX) * progress, 0f, radiusX, radiusY,
                Math.round(72f * envelope));
    }

    @Override public void setAlpha(int alpha) { }
    @Override public void setColorFilter(@Nullable ColorFilter filter) { }
    @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
}
