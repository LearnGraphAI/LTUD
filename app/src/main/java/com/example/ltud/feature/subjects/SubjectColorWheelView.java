package com.example.ltud.feature.subjects;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.graphics.SweepGradient;
import android.view.MotionEvent;
import android.view.View;

import androidx.annotation.NonNull;

/** Hue follows the angle and saturation grows from the white center to the edge. */
final class SubjectColorWheelView extends View {
    interface OnColorChangeListener {
        void onColorChanged(float hue, float saturation);
    }

    private final Paint huePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint whitePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint shadePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint markerPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private float hue;
    private float saturation;
    private float brightness = 1f;
    private OnColorChangeListener listener;

    SubjectColorWheelView(@NonNull Context context) {
        super(context);
    }

    void setOnColorChangeListener(OnColorChangeListener listener) {
        this.listener = listener;
    }

    void setColor(float hue, float saturation, float brightness) {
        this.hue = hue;
        this.saturation = saturation;
        this.brightness = brightness;
        invalidate();
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int desired = Math.round(280 * getResources().getDisplayMetrics().density);
        int available = MeasureSpec.getMode(widthMeasureSpec) == MeasureSpec.UNSPECIFIED
                ? desired : MeasureSpec.getSize(widthMeasureSpec);
        int size = Math.min(desired, available);
        setMeasuredDimension(size, size);
    }

    @Override
    protected void onSizeChanged(int width, int height, int oldWidth, int oldHeight) {
        super.onSizeChanged(width, height, oldWidth, oldHeight);
        float center = width / 2f;
        float radius = center - 12 * getResources().getDisplayMetrics().density;
        if (radius <= 0) return;
        huePaint.setShader(new SweepGradient(center, center,
                new int[]{Color.RED, Color.YELLOW, Color.GREEN, Color.CYAN,
                        Color.BLUE, Color.MAGENTA, Color.RED}, null));
        whitePaint.setShader(new RadialGradient(center, center, radius,
                new int[]{Color.WHITE, Color.argb(0, 255, 255, 255)}, null,
                Shader.TileMode.CLAMP));
        shadePaint.setColor(Color.BLACK);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float center = getWidth() / 2f;
        float radius = center - 12 * getResources().getDisplayMetrics().density;
        if (radius <= 0) return;
        canvas.drawCircle(center, center, radius, huePaint);
        canvas.drawCircle(center, center, radius, whitePaint);
        shadePaint.setAlpha(Math.round((1f - brightness) * 255));
        canvas.drawCircle(center, center, radius, shadePaint);

        float angle = (float) Math.toRadians(hue);
        float x = center + (float) Math.cos(angle) * saturation * radius;
        float y = center + (float) Math.sin(angle) * saturation * radius;
        float markerRadius = 8 * getResources().getDisplayMetrics().density;
        markerPaint.setStyle(Paint.Style.STROKE);
        markerPaint.setStrokeWidth(3 * getResources().getDisplayMetrics().density);
        markerPaint.setColor(Color.BLACK);
        canvas.drawCircle(x, y, markerRadius, markerPaint);
        markerPaint.setStrokeWidth(2 * getResources().getDisplayMetrics().density);
        markerPaint.setColor(Color.WHITE);
        canvas.drawCircle(x, y, markerRadius + 2 * getResources().getDisplayMetrics().density, markerPaint);
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        int action = event.getActionMasked();
        if (action == MotionEvent.ACTION_CANCEL || action == MotionEvent.ACTION_UP) {
            getParent().requestDisallowInterceptTouchEvent(false);
            return true;
        }
        if (action != MotionEvent.ACTION_DOWN && action != MotionEvent.ACTION_MOVE) return false;
        float center = getWidth() / 2f;
        float dx = event.getX() - center;
        float dy = event.getY() - center;
        float radius = center - 12 * getResources().getDisplayMetrics().density;
        if (radius <= 0) return false;
        float distance = (float) Math.hypot(dx, dy);
        if (action == MotionEvent.ACTION_DOWN && distance > radius) return false;
        hue = (float) ((Math.toDegrees(Math.atan2(dy, dx)) + 360) % 360);
        saturation = Math.min(1f, distance / radius);
        invalidate();
        if (listener != null) listener.onColorChanged(hue, saturation);
        if (action == MotionEvent.ACTION_DOWN) getParent().requestDisallowInterceptTouchEvent(true);
        return true;
    }
}
