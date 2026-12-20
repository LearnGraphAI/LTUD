package com.example.ltud.core.ui;

import android.content.Context;
import android.content.res.Configuration;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RuntimeShader;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.RequiresApi;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.ColorUtils;

import com.example.ltud.R;

/** Shared ambient lighting, with a static Canvas fallback and an optional sparse motif. */
public final class AmbientAtmosphere {
    public enum Variant {
        HOME(.34f, .20f, .85f, .73f, .29f, .15f, .13f, .26f, .15f, 1f),
        ENTRY(.22f, .14f, .90f, .80f, .23f, .21f, .32f, .28f, .16f, .68f),
        SUBJECTS(.12f, .37f, .81f, .62f, .24f, .23f, .72f, 1f, 1f, .73f),
        REVIEW(.08f, .20f, .88f, .92f, .033f, .037f, 0f, 0f, 0f, 0f),
        PROFILE(.46f, .15f, .96f, .87f, .18f, .035f, .06f, 0f, 0f, 0f),
        PROFILE_HEADER(.18f, .05f, .93f, .85f, .105f, .044f, .09f, 0f, 0f, 0f),
        GRAPH_SURROUND(.15f, .23f, .91f, .69f, .138f, .097f, .26f, 0f, 0f, 0f),
        REVIEW_SUMMARY(.63f, .32f, .94f, .67f, .45f, .24f, .14f, 0f, 0f, 0f),
        GRAPH(.33f, .34f, .68f, .67f, .075f, .065f, 0f, 0f, 0f, 0f);

        final float upperX, upperY, lowerX, lowerY;
        final float upper, lower, mint, dots, lines, motion;

        Variant(float upperX, float upperY, float lowerX, float lowerY,
                float upper, float lower, float mint, float dots, float lines, float motion) {
            this.upperX = upperX;
            this.upperY = upperY;
            this.lowerX = lowerX;
            this.lowerY = lowerY;
            this.upper = upper;
            this.lower = lower;
            this.mint = mint;
            this.dots = dots;
            this.lines = lines;
            this.motion = motion;
        }
    }

    private static final float[] POINTS = {
            .055f, .23f, .17f, .32f, .047f, .48f, .87f, .13f, .95f, .29f,
            .83f, .39f, .76f, .72f, .93f, .65f, .955f, .84f, .83f, .94f,
            .12f, .78f, .23f, .90f
    };
    private static final int[] LINKS = {0, 1, 1, 2, 3, 4, 4, 5, 6, 7, 7, 8, 8, 9, 10, 11};

    private final Paint fill = new Paint();
    private final Paint motif = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final int base, secondary, indigo, violet, blue, mint, ink;
    private final boolean dark;
    private final float density;
    private final boolean graph;
    private final RadialGlow fallbackUpper;
    private final RadialGlow pulseGlow;
    private final float[] nodePositions = new float[POINTS.length];
    private final RadialGlow fallbackMint;
    private Shader fallbackBase;
    private float fallbackHeight;
    private Api33 gpu;
    private boolean gpuAttempted;

    public AmbientAtmosphere(@NonNull Context context, boolean graph) {
        this(context, graph, R.color.surface_default, R.color.atmosphere_secondary);
    }

    private AmbientAtmosphere(Context context, boolean graph, int baseResource, int secondaryResource) {
        this.graph = graph;
        dark = (context.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK)
                == Configuration.UI_MODE_NIGHT_YES;
        base = graph ? Color.TRANSPARENT : ContextCompat.getColor(context, baseResource);
        secondary = graph ? Color.TRANSPARENT : ContextCompat.getColor(context, secondaryResource);
        indigo = ContextCompat.getColor(context, R.color.atmosphere_indigo);
        violet = ContextCompat.getColor(context, R.color.atmosphere_violet);
        blue = ContextCompat.getColor(context, R.color.atmosphere_blue);
        mint = ContextCompat.getColor(context, R.color.atmosphere_mint);
        ink = ContextCompat.getColor(context, R.color.atmosphere_ink);
        density = context.getResources().getDisplayMetrics().density;
        fallbackUpper = new RadialGlow(indigo);
        pulseGlow = new RadialGlow(blue);
        fallbackMint = new RadialGlow(mint);
    }

    /** A quiet, non-scrolling backdrop for standalone screens. */
    @NonNull
    public static Drawable staticBackground(@NonNull Context context, @NonNull Variant variant) {
        int base = R.color.surface_default;
        int end = R.color.atmosphere_secondary;
        if (variant == Variant.REVIEW_SUMMARY) {
            base = R.color.atmosphere_review_base;
            end = R.color.atmosphere_review_end;
        } else if (variant == Variant.PROFILE_HEADER) {
            base = end = R.color.lg_surface_card;
        }
        AmbientAtmosphere atmosphere = new AmbientAtmosphere(context, false, base, end);
        Style style = new Style(variant);
        return new Drawable() {
            private final Paint compositing = new Paint();

            @Override
            public void draw(@NonNull Canvas canvas) {
                Rect bounds = getBounds();
                int checkpoint = canvas.save();
                canvas.translate(bounds.left, bounds.top);
                if (compositing.getAlpha() < 255 || compositing.getColorFilter() != null) {
                    canvas.saveLayer(0, 0, bounds.width(), bounds.height(), compositing);
                }
                atmosphere.draw(canvas, bounds.width(), bounds.height(), style, 0f);
                canvas.restoreToCount(checkpoint);
            }

            @Override
            public void setAlpha(int alpha) {
                compositing.setAlpha(alpha);
                invalidateSelf();
            }

            @Override
            public void setColorFilter(@Nullable ColorFilter colorFilter) {
                compositing.setColorFilter(colorFilter);
                invalidateSelf();
            }

            @Override
            public int getOpacity() {
                return PixelFormat.TRANSLUCENT;
            }
        };
    }

    /** Style parameters and a reusable interpolation buffer for the host. */
    public static final class Style {
        private float upperX, upperY, lowerX, lowerY;
        private float upper, lower, mint, dots, lines, motion;
        private int revision;

        public Style(@NonNull Variant variant) {
            upperX = variant.upperX;
            upperY = variant.upperY;
            lowerX = variant.lowerX;
            lowerY = variant.lowerY;
            upper = variant.upper;
            lower = variant.lower;
            mint = variant.mint;
            dots = variant.dots;
            lines = variant.lines;
            motion = variant.motion;
        }

        public void interpolate(@NonNull Style from, @NonNull Style to, float fraction) {
            revision++;
            upperX = mix(from.upperX, to.upperX, fraction);
            upperY = mix(from.upperY, to.upperY, fraction);
            lowerX = mix(from.lowerX, to.lowerX, fraction);
            lowerY = mix(from.lowerY, to.lowerY, fraction);
            upper = mix(from.upper, to.upper, fraction);
            lower = mix(from.lower, to.lower, fraction);
            mint = mix(from.mint, to.mint, fraction);
            dots = mix(from.dots, to.dots, fraction);
            lines = mix(from.lines, to.lines, fraction);
            motion = mix(from.motion, to.motion, fraction);
        }

        public boolean hasMotion() {
            return motion > 0f;
        }

        private static float mix(float from, float to, float fraction) {
            return from + (to - from) * fraction;
        }
    }

    public boolean canDrift() {
        return !gpuAttempted || gpu != null;
    }

    public void draw(@NonNull Canvas canvas, float width, float height,
                     @NonNull Style style, float seconds) {
        draw(canvas, width, height, style, seconds, 0f, 0f, 1f);
    }

    public void draw(@NonNull Canvas canvas, float width, float height, @NonNull Style style,
                     float seconds, float rippleX, float rippleY, float progress) {
        drawLighting(canvas, width, height, style, seconds, rippleX, rippleY, progress);
        drawNetwork(canvas, width, height, style, seconds);
    }

    void drawLighting(@NonNull Canvas canvas, float width, float height, @NonNull Style style,
                             float seconds, float rippleX, float rippleY, float progress) {
        if (width <= 0f || height <= 0f) {
            return;
        }
        float radiusX = graph ? .30f : .85f;
        float radiusY = graph ? .30f : .73f;
        int lowerColor = ColorUtils.blendARGB(blue, mint, style.mint);
        float strength = dark ? 1.12f : .86f;

        if (canvas.isHardwareAccelerated() && Build.VERSION.SDK_INT >= 33
                && drawShader(canvas, width, height, style, seconds, radiusX, radiusY,
                        lowerColor, strength, rippleX, rippleY, progress)) {
            return;
        }

        if (!graph) {
            if (fallbackBase == null || fallbackHeight != height) {
                fallbackBase = new LinearGradient(0f, 0f, 0f, height, base, secondary,
                        Shader.TileMode.CLAMP);
                fallbackHeight = height;
            }
            fill.setShader(fallbackBase);
            canvas.drawRect(0f, 0f, width, height, fill);
        }
        fallbackUpper.draw(canvas, width * style.upperX, height * style.upperY,
                width * radiusX, height * radiusY, Math.round(255f * style.upper * strength));
        float lowerX = width * style.lowerX;
        float lowerY = height * style.lowerY;
        float lowerAlpha = 255f * style.lower * strength;
        pulseGlow.draw(canvas, lowerX, lowerY, width * radiusX, height * radiusY,
                Math.round(lowerAlpha * (1f - style.mint)));
        fallbackMint.draw(canvas, lowerX, lowerY, width * radiusX, height * radiusY,
                Math.round(lowerAlpha * style.mint));
        if (progress < 1f) {
            float radius = width * (.12f + .52f * progress);
            pulseGlow.draw(canvas, rippleX * width, rippleY * height, radius, radius,
                    Math.round(100f * progress * (1f - progress)));
        }
    }

    private void drawNetwork(@NonNull Canvas canvas, float width, float height, @NonNull Style style,
                            float seconds) {
        if (width <= 0f || height <= 0f || style.dots <= 0f) {
            return;
        }
        if (!canvas.isHardwareAccelerated() || Build.VERSION.SDK_INT < 33) {
            seconds = 0f;
        }
        for (int i = 0; i < POINTS.length; i += 2) {
            double phase = seconds * (.72 + .045 * i) + i * .67;
            float drift = .013f * style.motion;
            nodePositions[i] = (POINTS[i] + drift * (float) Math.sin(phase)) * width;
            nodePositions[i + 1] = (POINTS[i + 1] + drift * (float) Math.cos(phase * .71)) * height;
        }
        motif.setColor(ink);
        motif.setStrokeWidth(density);
        for (int i = 0; i < LINKS.length && style.lines > 0f; i += 2) {
            int a = LINKS[i] * 2;
            int b = LINKS[i + 1] * 2;
            float x = nodePositions[a];
            float y = nodePositions[a + 1];
            float dx = nodePositions[b] - x;
            float dy = nodePositions[b + 1] - y;
            motif.setAlpha(Math.round((dark ? 41f : 34f) * style.lines));
            canvas.drawLine(x, y, x + dx, y + dy, motif);

            float travel = ((seconds + i * .32f) % (3.3f + (i % 3) * .17f)) / 1.15f;
            if (seconds > 0f && travel < 1f && style.motion > 0f) {
                float energy = 4f * travel * (1f - travel) * style.lines;
                float headX = x + dx * travel;
                float headY = y + dy * travel;
                float tail = Math.max(0f, travel - .22f);
                motif.setStrokeWidth(1.5f * density);
                motif.setAlpha(Math.round((dark ? 136f : 90f) * energy));
                canvas.drawLine(x + dx * tail, y + dy * tail, headX, headY, motif);
                canvas.drawCircle(headX, headY, 2.2f * density, motif);
                float halo = 15f * density;
                pulseGlow.draw(canvas, headX, headY, halo, halo, Math.round(110f * energy));
                motif.setStrokeWidth(density);
            }
        }
        for (int i = 0; i < POINTS.length; i += 2) {
            float size = 1.35f + (i % 3) * .44f;
            motif.setAlpha(Math.round((dark ? 86f : 72f) * style.dots * (.62f + .09f * (i % 5))));
            canvas.drawCircle(nodePositions[i], nodePositions[i + 1], size * density, motif);
        }
    }

    @RequiresApi(33)
    private boolean drawShader(Canvas canvas, float width, float height, Style style, float seconds,
                               float radiusX, float radiusY, int lowerColor,
                               float strength, float rippleX, float rippleY, float progress) {
        if (!gpuAttempted) {
            gpuAttempted = true;
            try {
                gpu = new Api33(base, secondary, indigo, violet, blue);
            } catch (IllegalArgumentException exception) {
                Log.w("AmbientAtmosphere", "Unable to compile ambient AGSL", exception);
            }
        }
        if (gpu == null) {
            return false;
        }
        gpu.draw(canvas, width, height, style, seconds, radiusX, radiusY,
                lowerColor, strength, rippleX, rippleY, progress, fill);
        return true;
    }

    @RequiresApi(33)
    private static final class Api33 {
        private static final String SOURCE =
                "layout(color) uniform half4 base, secondary, indigo, violet, blue, lower;\n"
                + "uniform float2 resolution, upperCenter, lowerCenter, radius, intensity;\n"
                + "uniform float3 ripple;\n"
                + "uniform float time, motion, lattice;\n"
                + "float soft(float d) { return 1.0 - smoothstep(0.0, 1.0, d); }\n"
                + "half4 ink(half4 c) { return half4(c.rgb, 1); }\n"
                + "half4 main(float2 xy) {\n"
                + "    float2 uv = xy / resolution;\n"
                + "    half4 color = mix(base, secondary, half(uv.y));\n"
                + "    color = half4(color.rgb * color.a, color.a);\n"
                + "    if (base.a == 0.0) {\n"
                + "        float a = soft(length((uv - upperCenter) / radius));\n"
                + "        float b = soft(length((uv - lowerCenter) / radius));\n"
                + "        return mix(mix(color, ink(indigo), half(a * a * intensity.x)),\n"
                + "                   ink(lower), half(b * b * intensity.y));\n"
                + "    }\n"
                + "    float t = time;\n"
                + "    float2 p = uv - upperCenter;\n"
                + "    float fold = sin(p.x * 5.8 + p.y * 2.6 + t * .94);\n"
                + "    p.x += .12 * sin(uv.y * 6.4 - t * .71 + fold * .9);\n"
                + "    p.y += (.128 + .025 * motion - .026 * lattice) * fold + .096 * sin(p.x * 10.9 - t * .61);\n"
                + "    p.y -= p.x * (.27 - .97 * lattice);\n"
                + "    float veil = soft(length(p / float2(.88, .37)));\n"
                + "    float seam = p.y + .113 + .088 * sin(p.x * 7.7 + t * .83);\n"
                + "    float ribbon = soft(abs(seam) / .145) * soft(abs(p.x) / .92);\n"
                + "    float2 q = uv - lowerCenter;\n"
                + "    q.x += .17 * sin(q.y * 5.2 + t * .77 + fold * .56);\n"
                + "    q.y += .14 * sin(q.x * 5.4 - t * .52) + q.x * .4;\n"
                + "    float tide = soft(length(q / float2(.81 - lattice * .26, .61)));\n"
                + "    float isoline = soft(abs(q.y + .12 * sin(q.x * 7.1 - t * .91)) / .26);\n"
                + "    color = mix(color, mix(ink(indigo), ink(violet), half(soft(abs(p.x + .2) / .65))),\n"
                + "                half((.24 * veil + .76 * veil * veil) * intensity.x));\n"
                + "    color = mix(color, ink(blue), half(ribbon * intensity.x * (.40 - .16 * lattice)));\n"
                + "    color = mix(color, mix(ink(blue), ink(lower), half(isoline)),\n"
                + "                half(tide * (.42 + .58 * isoline) * intensity.y));\n"
                + "    if (ripple.z < 1.0) {\n"
                + "        float d = length((uv - ripple.xy) * float2(1, resolution.y / resolution.x));\n"
                + "        float r = .04 + .69 * ripple.z;\n"
                + "        float envelope = 4.0 * ripple.z * (1.0 - ripple.z);\n"
                + "        float crest = soft(abs(d - r) / (.092 + .12 * ripple.z));\n"
                + "        color = mix(color, ink(violet), half(crest * envelope * .28));\n"
                + "        color = mix(color, ink(lower), half(soft(d / (.16 + r)) * envelope * .12));\n"
                + "    }\n"
                + "    return color;\n"
                + "}";

        private final RuntimeShader shader = new RuntimeShader(SOURCE);
        private Style lastStyle;
        private int lastRevision = -1;
        private float lastRippleX, lastRippleY, lastProgress = -1f;
        private float lastWidth, lastHeight, lastSeconds;

        Api33(int base, int secondary, int indigo, int violet, int blue) {
            shader.setColorUniform("base", base);
            shader.setColorUniform("secondary", secondary);
            shader.setColorUniform("indigo", indigo);
            shader.setColorUniform("violet", violet);
            shader.setColorUniform("blue", blue);
        }

        void draw(Canvas canvas, float width, float height, Style style, float seconds,
                  float radiusX, float radiusY, int lowerColor, float strength,
                  float rippleX, float rippleY, float progress, Paint paint) {
            if (lastStyle != style || lastRevision != style.revision) {
                shader.setColorUniform("lower", lowerColor);
                shader.setFloatUniform("upperCenter", style.upperX, style.upperY);
                shader.setFloatUniform("lowerCenter", style.lowerX, style.lowerY);
                shader.setFloatUniform("radius", radiusX, radiusY);
                shader.setFloatUniform("intensity", style.upper * strength, style.lower * strength);
                shader.setFloatUniform("motion", style.motion);
                shader.setFloatUniform("lattice", style.lines);
                lastStyle = style;
                lastRevision = style.revision;
            }
            if (lastWidth != width || lastHeight != height) {
                shader.setFloatUniform("resolution", width, height);
                lastWidth = width;
                lastHeight = height;
            }
            if (lastProgress != progress || lastRippleX != rippleX || lastRippleY != rippleY) {
                shader.setFloatUniform("ripple", rippleX, rippleY, progress);
                lastRippleX = rippleX;
                lastRippleY = rippleY;
                lastProgress = progress;
            }
            if (paint.getShader() != shader || lastSeconds != seconds) {
                shader.setFloatUniform("time", seconds);
                paint.setShader(shader);
                lastSeconds = seconds;
            }
            canvas.drawRect(0f, 0f, width, height, paint);
        }
    }
}
