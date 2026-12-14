package com.example.ltud.core.components;

import android.content.Context;
import android.content.res.ColorStateList;
import android.content.res.TypedArray;
import android.util.AttributeSet;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;

import androidx.annotation.ColorInt;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.view.ViewCompat;

import com.example.ltud.R;

/**
 * Reusable horizontal pill/dot step indicator supporting configurable count, sizes, tints,
 * and tap-to-select callbacks.
 */
public class DotIndicatorView extends LinearLayout {

    public interface OnDotSelectedListener {
        void onDotSelected(int index);
    }

    private static final int DEFAULT_DOT_COUNT = 3;
    private static final int DEFAULT_ACTIVE_WIDTH_DP = 28;
    private static final int DEFAULT_INACTIVE_SIZE_DP = 10;
    private static final int DEFAULT_TARGET_MIN_WIDTH_DP = 24;
    private static final int DEFAULT_TARGET_HEIGHT_DP = 42;
    private static final int DEFAULT_TARGET_PADDING_H_DP = 4;

    private int dotCount = DEFAULT_DOT_COUNT;
    private int selectedIndex = 0;
    private int activeWidthPx;
    private int inactiveSizePx;
    private int targetMinWidthPx;
    private int targetHeightPx;
    private int targetPaddingHPx;
    @ColorInt
    private int activeColor;
    @ColorInt
    private int inactiveColor;

    @NonNull
    private FrameLayout[] dotTargets = new FrameLayout[0];
    @NonNull
    private View[] dotViews = new View[0];
    @Nullable
    private OnDotSelectedListener dotSelectedListener;

    public DotIndicatorView(@NonNull Context context) {
        super(context);
        init(context, null);
    }

    public DotIndicatorView(@NonNull Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init(context, attrs);
    }

    public DotIndicatorView(
            @NonNull Context context,
            @Nullable AttributeSet attrs,
            int defStyleAttr
    ) {
        super(context, attrs, defStyleAttr);
        init(context, attrs);
    }

    public void setDotCount(int count) {
        int safeCount = Math.max(0, count);
        this.dotCount = safeCount;
        if (selectedIndex >= safeCount) {
            selectedIndex = Math.max(0, safeCount - 1);
        }
        rebuildDots();
        renderDots();
    }

    public int getDotCount() {
        return dotCount;
    }

    public void setSelectedIndex(int index) {
        if (dotCount <= 0) {
            selectedIndex = 0;
            return;
        }
        int clamped = Math.max(0, Math.min(dotCount - 1, index));
        if (selectedIndex == clamped) {
            return;
        }
        selectedIndex = clamped;
        renderDots();
    }

    public int getSelectedIndex() {
        return selectedIndex;
    }

    public void setOnDotSelectedListener(@Nullable OnDotSelectedListener listener) {
        this.dotSelectedListener = listener;
    }

    private void init(@NonNull Context context, @Nullable AttributeSet attrs) {
        setOrientation(HORIZONTAL);
        setGravity(Gravity.CENTER);

        float density = context.getResources().getDisplayMetrics().density;
        activeWidthPx = Math.round(DEFAULT_ACTIVE_WIDTH_DP * density);
        inactiveSizePx = Math.round(DEFAULT_INACTIVE_SIZE_DP * density);
        targetMinWidthPx = Math.round(DEFAULT_TARGET_MIN_WIDTH_DP * density);
        targetHeightPx = Math.round(DEFAULT_TARGET_HEIGHT_DP * density);
        targetPaddingHPx = Math.round(DEFAULT_TARGET_PADDING_H_DP * density);
        activeColor = ContextCompat.getColor(context, R.color.color_primary);
        inactiveColor = ContextCompat.getColor(context, R.color.welcome_pill_bg);

        if (attrs != null) {
            TypedArray styled = context.obtainStyledAttributes(attrs, R.styleable.DotIndicatorView);
            try {
                dotCount = Math.max(0, styled.getInt(R.styleable.DotIndicatorView_dotCount, dotCount));
                activeWidthPx = styled.getDimensionPixelSize(
                        R.styleable.DotIndicatorView_dotActiveWidth, activeWidthPx);
                inactiveSizePx = styled.getDimensionPixelSize(
                        R.styleable.DotIndicatorView_dotInactiveSize, inactiveSizePx);
                targetMinWidthPx = styled.getDimensionPixelSize(
                        R.styleable.DotIndicatorView_dotTargetMinWidth, targetMinWidthPx);
                targetHeightPx = styled.getDimensionPixelSize(
                        R.styleable.DotIndicatorView_dotTargetHeight, targetHeightPx);
                targetPaddingHPx = styled.getDimensionPixelSize(
                        R.styleable.DotIndicatorView_dotTargetPaddingHorizontal, targetPaddingHPx);
                activeColor = styled.getColor(
                        R.styleable.DotIndicatorView_dotActiveColor, activeColor);
                inactiveColor = styled.getColor(
                        R.styleable.DotIndicatorView_dotInactiveColor, inactiveColor);
            } finally {
                styled.recycle();
            }
        }

        rebuildDots();
        renderDots();
    }

    private void rebuildDots() {
        removeAllViews();
        dotTargets = new FrameLayout[dotCount];
        dotViews = new View[dotCount];

        Context context = getContext();
        for (int index = 0; index < dotCount; index++) {
            FrameLayout target = new FrameLayout(context);
            LayoutParams targetParams = new LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, targetHeightPx);
            target.setLayoutParams(targetParams);
            target.setMinimumWidth(targetMinWidthPx);
            target.setPaddingRelative(targetPaddingHPx, 0, targetPaddingHPx, 0);
            target.setContentDescription(
                    context.getString(R.string.welcome_step_description, index + 1, dotCount));
            final int tappedIndex = index;
            target.setOnClickListener(view -> {
                if (dotSelectedListener != null) {
                    dotSelectedListener.onDotSelected(tappedIndex);
                }
            });

            View dot = new View(context);
            FrameLayout.LayoutParams dotParams = new FrameLayout.LayoutParams(
                    inactiveSizePx, inactiveSizePx, Gravity.CENTER);
            dot.setLayoutParams(dotParams);
            dot.setBackgroundResource(R.drawable.bg_welcome_dot);

            target.addView(dot);
            addView(target);
            dotTargets[index] = target;
            dotViews[index] = dot;
        }
    }

    private void renderDots() {
        for (int index = 0; index < dotViews.length; index++) {
            boolean selected = index == selectedIndex;
            View dot = dotViews[index];
            int targetWidth = selected ? activeWidthPx : inactiveSizePx;
            ViewGroup.LayoutParams params = dot.getLayoutParams();
            if (params.width != targetWidth || params.height != inactiveSizePx) {
                params.width = targetWidth;
                params.height = inactiveSizePx;
                dot.setLayoutParams(params);
            }
            dotTargets[index].setSelected(selected);
            ViewCompat.setBackgroundTintList(
                    dot, ColorStateList.valueOf(selected ? activeColor : inactiveColor));
        }
    }
}
