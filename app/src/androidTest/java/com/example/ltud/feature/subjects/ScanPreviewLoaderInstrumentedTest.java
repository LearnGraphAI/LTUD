package com.example.ltud.feature.subjects;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.pdf.PdfDocument;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;

@RunWith(AndroidJUnit4.class)
public final class ScanPreviewLoaderInstrumentedTest {
    @Test public void decodesJpegWithinPreviewBounds() {
        Bitmap source = Bitmap.createBitmap(240, 160, Bitmap.Config.ARGB_8888);
        source.eraseColor(Color.RED);
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        source.compress(Bitmap.CompressFormat.JPEG, 90, output);

        Bitmap preview = ScanPreviewLoader.decodeImage(output.toByteArray(), 60);

        assertNotNull(preview);
        assertEquals(120, preview.getWidth());
        assertEquals(80, preview.getHeight());
        source.recycle();
        preview.recycle();
    }

    @Test public void rendersFirstPdfPageWithPageAspectRatio() throws Exception {
        File file = File.createTempFile("preview-test-", ".pdf",
                InstrumentationRegistry.getInstrumentation().getTargetContext().getCacheDir());
        try {
            PdfDocument document = new PdfDocument();
            try {
                PdfDocument.Page page = document.startPage(new PdfDocument.PageInfo.Builder(100, 150, 1).create());
                Canvas canvas = page.getCanvas();
                canvas.drawColor(Color.WHITE);
                Paint paint = new Paint();
                paint.setColor(Color.RED);
                canvas.drawRect(10, 10, 90, 140, paint);
                document.finishPage(page);
                try (FileOutputStream output = new FileOutputStream(file)) { document.writeTo(output); }
            } finally {
                document.close();
            }

            Bitmap preview = ScanPreviewLoader.renderPdf(file, 240);

            assertNotNull(preview);
            assertEquals(240, preview.getWidth());
            assertEquals(360, preview.getHeight());
            assertEquals(Color.RED, preview.getPixel(120, 180));
            preview.recycle();
        } finally {
            file.delete();
        }
    }
}
