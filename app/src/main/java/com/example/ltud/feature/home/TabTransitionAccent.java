package com.example.ltud.feature.home;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.LayerDrawable;
import android.view.View;
import android.view.animation.LinearInterpolator;

import androidx.annotation.IdRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.ltud.R;
import com.example.ltud.core.ui.RadialGlow;
import com.google.android.material.bottomnavigation.BottomNavigationView;

/** Slides the Material indicator and sends a finite light wave from the destination icon. */
final class TabTransitionAccent extends Drawable {
    private static final long SLIDE_MS = 240L;
    private static final long WAVE_MS = 360L;
    private static final ColorStateList TRANSPARENT = ColorStateList.valueOf(Color.TRANSPARENT);

    private final BottomNavigationView bar;
    private final RadialGlow glow;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final ValueAnimator animator = ValueAnimator.ofFloat(0f, WAVE_MS);
    private final ColorStateList indicatorColors;
    private final int[] barPosition = new int[2];
    private final int[] iconPosition = new int[2];
    private float startX, centerX, endX, centerY;
    private float halfWidth, halfHeight, elapsed;
    private boolean active;

    TabTransitionAccent(@NonNull BottomNavigationView bar) {
        this.bar = bar;
        glow = new RadialGlow(bar.getContext().getColor(R.color.color_primary));
        indicatorColors = bar.getItemActiveIndicatorColor();
        bar.setBackground(new LayerDrawable(new Drawable[]{bar.getBackground(), this}));
        animator.setInterpolator(new LinearInterpolator());
        animator.setDuration(WAVE_MS);
        animator.addUpdateListener(animation -> {
            elapsed = (float) animation.getAnimatedValue();
            float remaining = 1f - Math.min(1f, elapsed / SLIDE_MS);
            centerX = endX + (startX - endX) * remaining * remaining * remaining;
            invalidateSelf();
        });
        animator.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(@NonNull Animator animation) {
                active = false;
                bar.setItemActiveIndicatorColor(indicatorColors);
                invalidateSelf();
            }
        });
    }

    void start(@IdRes int from, @IdRes int to) {
        View source = icon(from);
        View target = icon(to);
        if (!bar.isShown() || source == null || target == null || target.getWidth() == 0
                || !bar.isItemActiveIndicatorEnabled() || indicatorColors == null) {
            stop();
            return;
        }
        bar.getLocationInWindow(barPosition);
        source.getLocationInWindow(iconPosition);
        float origin = active ? centerX : iconPosition[0] - barPosition[0] + source.getWidth() * .5f;
        stop();
        target.getLocationInWindow(iconPosition);
        startX = centerX = origin;
        endX = iconPosition[0] - barPosition[0] + target.getWidth() * .5f;
        centerY = iconPosition[1] - barPosition[1] + target.getHeight() * .5f;
        halfWidth = bar.getItemActiveIndicatorWidth() * .5f;
        halfHeight = bar.getItemActiveIndicatorHeight() * .5f;
        bar.setItemActiveIndicatorColor(TRANSPARENT);
        active = true;
        animator.start();
    }

    @Nullable
    private View icon(@IdRes int itemId) {
        View item = bar.findViewById(itemId);
        return item == null ? null
                : item.findViewById(com.google.android.material.R.id.navigation_bar_item_icon_view);
    }

    void stop() {
        animator.cancel();
    }

    @Override
    public void draw(@NonNull Canvas canvas) {
        if (!active) {
            return;
        }
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(indicatorColors.getDefaultColor());
        canvas.drawRoundRect(centerX - halfWidth, centerY - halfHeight, centerX + halfWidth,
                centerY + halfHeight, halfHeight, halfHeight, paint);

        float phase = elapsed / WAVE_MS;
        float envelope = 4f * phase * (1f - phase);
        glow.draw(canvas, endX, centerY, halfWidth * (.6f + 1.5f * phase),
                halfHeight * (1f + 2f * phase), Math.round(115f * envelope));
        paint.setColor(bar.getContext().getColor(R.color.color_primary));
        paint.setAlpha(Math.round(80f * envelope));
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(bar.getResources().getDisplayMetrics().density);
        float radius = halfHeight * (.5f + 2.3f * phase);
        canvas.drawCircle(endX, centerY, radius, paint);
    }

    @Override public void setAlpha(int alpha) { }
    @Override public void setColorFilter(@Nullable ColorFilter filter) { }
    @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
}
