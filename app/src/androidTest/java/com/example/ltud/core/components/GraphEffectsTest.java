package com.example.ltud.core.components;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNull;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.os.SystemClock;
import android.view.InputDevice;
import android.view.MotionEvent;

import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.example.ltud.R;
import com.example.ltud.core.components.KnowledgeGraphData.GraphData;
import com.example.ltud.core.components.KnowledgeGraphData.GraphNode;
import com.example.ltud.feature.home.MainActivity;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.Collections;
import java.util.concurrent.atomic.AtomicReference;

@RunWith(AndroidJUnit4.class)
public class GraphEffectsTest {

    @Test
    public void canvasFallbackDrawsAndTapPanZoomPreserveSelection() {
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class)) {
            scenario.onActivity(activity -> {
                KnowledgeGraph2DView graph = new KnowledgeGraph2DView(activity);
                graph.setBackgroundResource(R.color.graph_canvas_bg);
                graph.layout(0, 0, 480, 480);
                graph.setGraphData(new GraphData(Collections.singletonList(new GraphNode(
                        "root", "", 0.5f, 0.5f, 10f, KnowledgeGraphData.STATUS_MASTERED,
                        KnowledgeGraphData.TIER_PRIMARY, true)), Collections.emptyList()));
                graph.setFocusedNodeId(null);
                Bitmap image = Bitmap.createBitmap(480, 480, Bitmap.Config.ARGB_8888);
                Canvas canvas = new Canvas(image);
                graph.draw(canvas);
                assertNotEquals(image.getPixel(240, 240), image.getPixel(475, 475));

                AtomicReference<String> selected = new AtomicReference<>();
                graph.setOnNodeSelectedListener(node -> selected.set(node.id));
                long time = SystemClock.uptimeMillis();
                touch(graph, time, MotionEvent.ACTION_DOWN, 240f, 240f);
                touch(graph, time, MotionEvent.ACTION_UP, 240f, 240f);
                assertEquals("root", selected.get());

                selected.set(null);
                touch(graph, time, MotionEvent.ACTION_DOWN, 240f, 240f);
                touch(graph, time, MotionEvent.ACTION_MOVE, 360f, 240f);
                touch(graph, time, MotionEvent.ACTION_UP, 360f, 240f);
                assertNull(selected.get());
                touch(graph, time, MotionEvent.ACTION_DOWN, 360f, 240f);
                touch(graph, time, MotionEvent.ACTION_UP, 360f, 240f);
                assertEquals("root", selected.get());
                selected.set(null);
                graph.draw(canvas);
                float density = graph.getResources().getDisplayMetrics().density;
                int sampleX = 360 + Math.round(22f * density);
                int beforePinch = image.getPixel(sampleX, 240);
                pinch(graph, time);
                graph.draw(canvas);
                assertNull(selected.get());
                assertNotEquals(beforePinch, image.getPixel(sampleX, 240));
                graph.zoomIn();
                graph.zoomOut();
                graph.recenter();
                graph.draw(canvas);
                assertEquals("root", graph.getFocusedNodeId());
                image.recycle();
            });
        }
    }

    private static void pinch(KnowledgeGraph2DView view, long time) {
        touch(view, time, MotionEvent.ACTION_DOWN, 320f, 240f);
        twoPointers(view, time, MotionEvent.ACTION_POINTER_DOWN, 40f);
        twoPointers(view, time, MotionEvent.ACTION_MOVE, 90f);
        twoPointers(view, time, MotionEvent.ACTION_MOVE, 135f);
        twoPointers(view, time, MotionEvent.ACTION_POINTER_UP, 135f);
        touch(view, time, MotionEvent.ACTION_UP, 225f, 240f);
    }

    private static void twoPointers(KnowledgeGraph2DView view, long time, int action, float span) {
        MotionEvent.PointerProperties[] properties = new MotionEvent.PointerProperties[2];
        MotionEvent.PointerCoords[] coordinates = new MotionEvent.PointerCoords[2];
        for (int i = 0; i < 2; i++) {
            properties[i] = new MotionEvent.PointerProperties();
            properties[i].id = i;
            properties[i].toolType = MotionEvent.TOOL_TYPE_FINGER;
            coordinates[i] = new MotionEvent.PointerCoords();
            coordinates[i].x = 360f + (i == 0 ? -span : span);
            coordinates[i].y = 240f;
            coordinates[i].pressure = 1f;
        }
        int indexedAction = action == MotionEvent.ACTION_MOVE ? action
                : action | (1 << MotionEvent.ACTION_POINTER_INDEX_SHIFT);
        MotionEvent event = MotionEvent.obtain(time, SystemClock.uptimeMillis(), indexedAction,
                2, properties, coordinates, 0, 0, 1f, 1f, 0, 0,
                InputDevice.SOURCE_TOUCHSCREEN, 0);
        try {
            view.onTouchEvent(event);
        } finally {
            event.recycle();
        }
    }

    private static void touch(KnowledgeGraph2DView view, long time, int action, float x, float y) {
        MotionEvent event = MotionEvent.obtain(time, SystemClock.uptimeMillis(), action, x, y, 0);
        try {
            view.onTouchEvent(event);
        } finally {
            event.recycle();
        }
    }
}
