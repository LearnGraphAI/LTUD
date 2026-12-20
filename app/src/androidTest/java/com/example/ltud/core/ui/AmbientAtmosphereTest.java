package com.example.ltud.core.ui;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.HardwareRenderer;
import android.graphics.PixelFormat;
import android.graphics.RecordingCanvas;
import android.graphics.RenderNode;
import android.media.Image;
import android.media.ImageReader;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.filters.SdkSuppress;
import androidx.test.platform.app.InstrumentationRegistry;

import com.example.ltud.R;
import com.example.ltud.core.ui.AmbientAtmosphere.Style;
import com.example.ltud.core.ui.AmbientAtmosphere.Variant;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.nio.ByteBuffer;

@RunWith(AndroidJUnit4.class)
public final class AmbientAtmosphereTest {
    private static final int SIZE = 240;

    @Test
    public void softwareCanvasDrawsDistinctPalettesAndKeepsGraphEdgesClear() {
        for (boolean dark : new boolean[]{false, true}) {
            Context context = themedContext(dark);
            Bitmap bitmap = Bitmap.createBitmap(SIZE, SIZE, Bitmap.Config.ARGB_8888);
            try {
                Canvas canvas = new Canvas(bitmap);
                AmbientAtmosphere atmosphere = new AmbientAtmosphere(context, false);
                atmosphere.draw(canvas, SIZE, SIZE, new Style(Variant.HOME), 0f);
                int homeGlow = bitmap.getPixel(67, 38);
                assertEquals(255, Color.alpha(homeGlow));
                assertEquals(dark, Color.red(homeGlow) < 100);
                atmosphere.draw(canvas, SIZE, SIZE, new Style(Variant.REVIEW), 0f);
                assertNotEquals(homeGlow, bitmap.getPixel(67, 38));

                int graphBase = context.getColor(R.color.graph_canvas_bg);
                canvas.drawColor(graphBase);
                new AmbientAtmosphere(context, true).draw(
                        canvas, SIZE, SIZE, new Style(Variant.GRAPH), 0f);
                assertEquals(graphBase, bitmap.getPixel(0, 0));
                assertNotEquals(graphBase, bitmap.getPixel(79, 82));
            } finally {
                bitmap.recycle();
            }
        }
    }

    @Test
    @SdkSuppress(minSdkVersion = 33)
    public void hardwareCanvasRunsAgslInBothPalettes() {
        for (boolean dark : new boolean[]{false, true}) {
            AmbientAtmosphere atmosphere = new AmbientAtmosphere(themedContext(dark), false);
            try (ImageReader reader = ImageReader.newInstance(SIZE, SIZE, PixelFormat.RGBA_8888, 2)) {
                HardwareRenderer renderer = new HardwareRenderer();
                try {
                    renderer.setSurface(reader.getSurface());
                    RenderNode node = new RenderNode("Atmosphere");
                    node.setPosition(0, 0, SIZE, SIZE);
                    renderer.setContentRoot(node);
                    Style home = new Style(Variant.HOME);
                    int initial = drawAndReadRed(renderer, node, reader, atmosphere, home, 0f, 1f);
                    int moved = drawAndReadRed(renderer, node, reader, atmosphere, home, 6f, 1f);
                    assertEquals(dark, initial < 100);
                    assertNotEquals(initial, moved);
                    int touched = drawAndReadRed(renderer, node, reader, atmosphere, home, 6f, .45f);
                    assertNotEquals(moved, touched);
                } finally {
                    renderer.destroy();
                }
            }
        }
    }

    private static int drawAndReadRed(HardwareRenderer renderer, RenderNode node, ImageReader reader,
                                      AmbientAtmosphere atmosphere, Style style, float seconds,
                                      float pulse) {
        RecordingCanvas canvas = node.beginRecording();
        assertTrue(canvas.isHardwareAccelerated());
        atmosphere.drawLighting(canvas, SIZE, SIZE, style, seconds, .28f, .19f, pulse);
        node.endRecording();
        renderer.createRenderRequest().setWaitForPresent(true).syncAndDraw();
        try (Image image = reader.acquireLatestImage()) {
            assertTrue("Hardware renderer produced no image", image != null);
            Image.Plane plane = image.getPlanes()[0];
            ByteBuffer pixels = plane.getBuffer();
            return pixels.get(80 * plane.getRowStride() + 140 * plane.getPixelStride()) & 0xff;
        }
    }

    private static Context themedContext(boolean dark) {
        Context app = InstrumentationRegistry.getInstrumentation().getTargetContext();
        Configuration config = new Configuration(app.getResources().getConfiguration());
        config.uiMode = (config.uiMode & ~Configuration.UI_MODE_NIGHT_MASK)
                | (dark ? Configuration.UI_MODE_NIGHT_YES : Configuration.UI_MODE_NIGHT_NO);
        return app.createConfigurationContext(config);
    }
}
