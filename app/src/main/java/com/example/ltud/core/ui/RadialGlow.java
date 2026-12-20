package com.example.ltud.core.ui;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.RuntimeShader;
import android.graphics.Shader;
import android.os.Build;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.RequiresApi;
import androidx.core.graphics.ColorUtils;

/** A reusable color-managed glow in unit-circle coordinates, with a Canvas gradient fallback. */
public final class RadialGlow {

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Shader fallback;
    private final int color;
    private Shader gpuShader;
    private boolean gpuAttempted;

    public RadialGlow(int color) {
        this.color = color;
        fallback = new RadialGradient(0f, 0f, 1f,
                new int[]{color, ColorUtils.setAlphaComponent(color, Color.alpha(color) / 5),
                        ColorUtils.setAlphaComponent(color, 0)},
                new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP);
    }

    public void draw(@NonNull Canvas canvas, float x, float y, float radiusX, float radiusY,
                     int alpha) {
        if (alpha <= 0 || radiusX <= 0f || radiusY <= 0f) {
            return;
        }
        boolean hardware = canvas.isHardwareAccelerated();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && hardware && !gpuAttempted) {
            gpuAttempted = true;
            try {
                gpuShader = Api33.create(color);
            } catch (IllegalArgumentException exception) {
                Log.w("RadialGlow", "Unable to compile AGSL glow", exception);
            }
        }
        Shader shader = hardware && gpuShader != null ? gpuShader : fallback;
        if (paint.getShader() != shader) {
            paint.setShader(shader);
        }
        paint.setAlpha(alpha);
        int checkpoint = canvas.save();
        canvas.translate(x, y);
        canvas.scale(radiusX, radiusY);
        canvas.drawCircle(0f, 0f, 1f, paint);
        canvas.restoreToCount(checkpoint);
    }

    @RequiresApi(33)
    private static final class Api33 {
        private static final String SOURCE =
                "layout(color) uniform half4 tint;\n"
                + "half4 main(float2 p) {\n"
                + "    half falloff = half(1.0 - smoothstep(0.0, 1.0, length(p)));\n"
                + "    half alpha = tint.a * falloff * falloff;\n"
                + "    return half4(tint.rgb * alpha, alpha);\n"
                + "}";

        static Shader create(int color) {
            RuntimeShader shader = new RuntimeShader(SOURCE);
            shader.setColorUniform("tint", color);
            return shader;
        }
    }
}
