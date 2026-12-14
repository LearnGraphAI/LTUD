package com.example.ltud.feature.scanner;

import android.content.ContentResolver;
import android.database.Cursor;
import android.net.Uri;
import android.provider.OpenableColumns;

import androidx.annotation.NonNull;

import org.json.JSONObject;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;

/** Validates a content URI and streams raw bytes to a presigned R2 URL. */
public final class ScanUpload {
    public static final long IMAGE_MAX = 5L * 1024 * 1024;
    public static final long PDF_MAX = 20L * 1024 * 1024;

    public static final class FileInfo {
        public final String name;
        public final String mime;
        public final long size;
        public final boolean pdf;

        FileInfo(String name, String mime, long size) {
            this.name = name;
            this.mime = mime;
            this.size = size;
            this.pdf = "application/pdf".equals(mime);
        }
    }

    private ScanUpload() { }

    @NonNull
    public static FileInfo inspect(@NonNull ContentResolver resolver, @NonNull Uri uri) throws IOException {
        String mime = resolver.getType(uri);
        if ("image/jpg".equals(mime)) mime = "image/jpeg";
        if (!"image/jpeg".equals(mime) && !"image/png".equals(mime)
                && !"image/webp".equals(mime) && !"application/pdf".equals(mime)) {
            throw new IOException("UNSUPPORTED_FILE_TYPE");
        }
        String name = null;
        long size = -1;
        try (Cursor cursor = resolver.query(uri,
                new String[]{OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE}, null, null, null)) {
            if (cursor != null && cursor.moveToFirst()) {
                int nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                int sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE);
                if (nameIndex >= 0) name = cursor.getString(nameIndex);
                if (sizeIndex >= 0 && !cursor.isNull(sizeIndex)) size = cursor.getLong(sizeIndex);
            }
        }
        long limit = "application/pdf".equals(mime) ? PDF_MAX : IMAGE_MAX;
        if (size < 0) {
            size = 0;
            try (InputStream input = resolver.openInputStream(uri)) {
                if (input == null) throw new IOException("FILE_UNREADABLE");
                byte[] buffer = new byte[8192];
                int count;
                while ((count = input.read(buffer)) != -1) {
                    size += count;
                    if (size > limit) break;
                }
            }
        }
        if (size <= 0) throw new IOException("EMPTY_FILE");
        if (size > limit) throw new IOException("FILE_TOO_LARGE");
        if (name == null || name.trim().isEmpty()) name = "document";
        if (name.length() > 255) name = name.substring(0, 255);
        return new FileInfo(name, mime, size);
    }

    public static void put(@NonNull ContentResolver resolver, @NonNull Uri uri,
                           @NonNull JSONObject presign, long size) throws IOException {
        String url = presign.optString("upload_url", "");
        JSONObject headers = presign.optJSONObject("upload_headers");
        String contentType = headers == null ? "" : headers.optString("Content-Type", "");
        if (!"PUT".equals(presign.optString("upload_method")) || url.isEmpty()
                || contentType.isEmpty()) throw new IOException("INVALID_UPLOAD_RESPONSE");
        HttpURLConnection connection = (HttpURLConnection) new URL(url).openConnection();
        try {
            connection.setRequestMethod("PUT");
            connection.setConnectTimeout(15000);
            connection.setReadTimeout(45000);
            connection.setDoOutput(true);
            connection.setRequestProperty("Content-Type", contentType);
            connection.setFixedLengthStreamingMode(size);
            try (InputStream input = resolver.openInputStream(uri);
                 OutputStream output = connection.getOutputStream()) {
                if (input == null) throw new IOException("FILE_UNREADABLE");
                byte[] buffer = new byte[8192];
                int count;
                long sent = 0;
                while ((count = input.read(buffer)) != -1) {
                    output.write(buffer, 0, count);
                    sent += count;
                }
                if (sent != size) throw new IOException("FILE_SIZE_CHANGED");
            }
            int status = connection.getResponseCode();
            if (status < 200 || status >= 300) {
                throw new IOException(status == 403 ? "UPLOAD_URL_EXPIRED" : "UPLOAD_FAILED");
            }
        } finally {
            connection.disconnect();
        }
    }
}
