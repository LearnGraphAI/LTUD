package com.example.ltud.feature.subjects;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.pdf.PdfRenderer;
import android.os.Handler;
import android.os.Looper;
import android.os.ParcelFileDescriptor;
import android.util.LruCache;

import androidx.annotation.Nullable;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

/** Loads bounded previews from temporary signed URLs without retaining source documents. */
final class ScanPreviewLoader {
    private static final int MAX_IMAGE_BYTES = 12 * 1024 * 1024;
    private static final int MAX_PDF_BYTES = 25 * 1024 * 1024;
    private final ExecutorService executor = Executors.newFixedThreadPool(2);
    private final ExecutorService detailExecutor = Executors.newSingleThreadExecutor();
    private final Handler main = new Handler(Looper.getMainLooper());
    private final LruCache<String, Bitmap> cache = new LruCache<String, Bitmap>(16 * 1024 * 1024) {
        @Override protected int sizeOf(String key, Bitmap bitmap) { return bitmap.getByteCount(); }
    };
    private final File cacheDir;

    ScanPreviewLoader(File cacheDir) { this.cacheDir = cacheDir; }

    void load(long scanId, String url, boolean pdf, int maxWidth, Consumer<Bitmap> callback) {
        load(scanId, url, pdf, maxWidth, callback, executor);
    }

    void loadDetail(long scanId, String url, boolean pdf, int maxWidth, Consumer<Bitmap> callback) {
        load(scanId, url, pdf, maxWidth, callback, detailExecutor);
    }

    private void load(long scanId, String url, boolean pdf, int maxWidth,
                      Consumer<Bitmap> callback, ExecutorService worker) {
        if (url == null || !url.startsWith("https://")) return;
        String key = scanId + ":" + maxWidth;
        Bitmap cached = cache.get(key);
        if (cached != null) { callback.accept(cached); return; }
        worker.execute(() -> {
            Bitmap preview = null;
            try {
                if (pdf) {
                    File file = File.createTempFile("scan-preview-", ".pdf", cacheDir);
                    try {
                        try (FileOutputStream output = new FileOutputStream(file)) {
                            download(url, output, MAX_PDF_BYTES);
                        }
                        preview = renderPdf(file, maxWidth);
                    } finally {
                        file.delete();
                    }
                } else {
                    ByteArrayOutputStream output = new ByteArrayOutputStream();
                    download(url, output, MAX_IMAGE_BYTES);
                    byte[] bytes = output.toByteArray();
                    preview = decodeImage(bytes, maxWidth);
                }
                if (preview != null) cache.put(key, preview);
            } catch (IOException | RuntimeException ignored) {
                // The title and document actions remain available when a preview cannot load.
            }
            Bitmap result = preview;
            main.post(() -> callback.accept(result));
        });
    }

    void close() {
        executor.shutdownNow();
        detailExecutor.shutdownNow();
        cache.evictAll();
    }

    private static void download(String url, OutputStream output, int maxBytes) throws IOException {
        HttpURLConnection connection = (HttpURLConnection) new URL(url).openConnection();
        connection.setConnectTimeout(10000);
        connection.setReadTimeout(15000);
        connection.setInstanceFollowRedirects(false);
        try {
            if (connection.getResponseCode() != 200 || connection.getContentLengthLong() > maxBytes) {
                throw new IOException("Preview unavailable");
            }
            try (InputStream input = connection.getInputStream()) {
                byte[] buffer = new byte[8192];
                int count;
                int total = 0;
                while ((count = input.read(buffer)) != -1) {
                    total += count;
                    if (total > maxBytes) throw new IOException("Preview too large");
                    output.write(buffer, 0, count);
                }
            }
        } finally {
            connection.disconnect();
        }
    }

    @Nullable static Bitmap decodeImage(byte[] bytes, int maxWidth) {
        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        BitmapFactory.decodeByteArray(bytes, 0, bytes.length, bounds);
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null;
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inSampleSize = 1;
        while (bounds.outWidth / options.inSampleSize > maxWidth * 2
                || bounds.outHeight / options.inSampleSize > maxWidth * 3) {
            options.inSampleSize *= 2;
        }
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.length, options);
    }

    @Nullable static Bitmap renderPdf(File file, int maxWidth) throws IOException {
        try (ParcelFileDescriptor descriptor = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY);
             PdfRenderer renderer = new PdfRenderer(descriptor)) {
            if (renderer.getPageCount() == 0) return null;
            try (PdfRenderer.Page page = renderer.openPage(0)) {
                float scale = Math.min((float) maxWidth / page.getWidth(),
                        (float) (maxWidth * 3) / page.getHeight());
                int width = Math.max(1, Math.round(page.getWidth() * scale));
                int height = Math.max(1, Math.round(page.getHeight() * scale));
                Bitmap bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
                bitmap.eraseColor(android.graphics.Color.WHITE);
                page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY);
                return bitmap;
            }
        }
    }
}
