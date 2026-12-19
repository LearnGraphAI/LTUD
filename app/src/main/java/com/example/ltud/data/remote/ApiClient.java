package com.example.ltud.data.remote;

import android.util.Log;
import android.os.SystemClock;

import androidx.annotation.Nullable;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

/** Shared transport. Call on a background executor only; no request or token logging. */
public final class ApiClient {
    private static final String TAG = "LearnGraphApi";
    private static final int TIMEOUT_MS = 12000;
    private static final int MAX_BODY_BYTES = 12 * 1024 * 1024;

    public static final class MalformedResponseException extends IOException {
        public MalformedResponseException(String message) { super(message); }
        public MalformedResponseException(String message, Throwable cause) {
            super(message, cause);
        }
    }

    public interface ConnectionFactory { HttpURLConnection open(URL url) throws IOException; }
    private final ConnectionFactory connections;

    public ApiClient() { this(url -> (HttpURLConnection) url.openConnection()); }
    public ApiClient(ConnectionFactory connections) { this.connections = connections; }

    public ApiResponse<Object> call(String method, String path, @Nullable JSONObject body,
                            @Nullable String bearerToken) throws IOException {
        return call(method, path, body, bearerToken, null, TIMEOUT_MS);
    }

    public ApiResponse<Object> call(String method, String path, @Nullable JSONObject body,
                            @Nullable String bearerToken, @Nullable String guestToken) throws IOException {
        return call(method, path, body, bearerToken, guestToken, TIMEOUT_MS);
    }

    public ApiResponse<Object> call(String method, String path, @Nullable JSONObject body,
                            @Nullable String bearerToken, int readTimeoutMs) throws IOException {
        return call(method, path, body, bearerToken, null, readTimeoutMs);
    }

    private ApiResponse<Object> call(String method, String path, @Nullable JSONObject body,
                             @Nullable String bearerToken, @Nullable String guestToken,
                             int readTimeoutMs) throws IOException {
        URL url = new URL(ApiConfig.BASE_URL + path);
        long startedAt = SystemClock.elapsedRealtime();
        String phase = "open";
        Log.i(TAG, "Request start method=" + method + " path=" + path
                + " baseUrl=" + ApiConfig.BASE_URL);
        HttpURLConnection connection;
        try {
            connection = connections.open(url);
        } catch (IOException error) {
            logTransportFailure(method, path, phase, startedAt, error);
            throw error;
        }
        try {
            phase = "configure";
            connection.setRequestMethod(method);
            if (guestToken != null) connection.setInstanceFollowRedirects(false);
            connection.setConnectTimeout(TIMEOUT_MS);
            connection.setReadTimeout(readTimeoutMs);
            connection.setRequestProperty("Accept", "application/json");
            if (bearerToken != null) {
                connection.setRequestProperty("Authorization", "Bearer " + bearerToken);
            }
            if (guestToken != null) {
                connection.setRequestProperty("X-Guest-Token", guestToken);
            }
            byte[] requestBytes = null;
            if (body != null) {
                requestBytes = body.toString().getBytes(StandardCharsets.UTF_8);
                connection.setDoOutput(true);
                connection.setRequestProperty("Content-Type", "application/json; charset=utf-8");
            }
            phase = "connect";
            Log.d(TAG, "Connecting method=" + method + " path=" + path
                    + " usingProxy=" + connection.usingProxy());
            connection.connect();
            Log.d(TAG, "Connected method=" + method + " path=" + path
                    + " elapsedMs=" + (SystemClock.elapsedRealtime() - startedAt));
            if (requestBytes != null) {
                phase = "write_body";
                try (OutputStream stream = connection.getOutputStream()) {
                    stream.write(requestBytes);
                }
            }
            phase = "read_status";
            int status = connection.getResponseCode();
            Log.d(TAG, "Response status method=" + method + " path=" + path
                    + " status=" + status + " elapsedMs="
                    + (SystemClock.elapsedRealtime() - startedAt));
            phase = "read_body";
            InputStream stream = status >= 400 ? connection.getErrorStream() : connection.getInputStream();
            if (stream == null) throw new MalformedResponseException("Empty API response");
            byte[] bytes;
            try (InputStream source = stream; ByteArrayOutputStream sink = new ByteArrayOutputStream()) {
                byte[] buffer = new byte[4096];
                int count;
                while ((count = source.read(buffer)) != -1) {
                    if (sink.size() + count > MAX_BODY_BYTES)
                        throw new MalformedResponseException("API response too large");
                    sink.write(buffer, 0, count);
                }
                bytes = sink.toByteArray();
            }
            phase = "parse_body";
            try {
                JSONObject envelope = new JSONObject(new String(bytes, StandardCharsets.UTF_8));
                for (String key : new String[]{"success", "code", "message", "data", "errors", "meta"}) {
                    if (!envelope.has(key))
                        throw new MalformedResponseException("Malformed API envelope");
                }
                int retryAfter = parseRetryAfter(connection.getHeaderField("Retry-After"));
                Object data = envelope.isNull("data") ? null : envelope.opt("data");
                ApiResponse<Object> response = new ApiResponse<>(status, envelope, data, retryAfter);
                if (status < 200 || status >= 300 || !response.success) {
                    Log.w(TAG, "HTTP failure method=" + method + " path=" + path
                            + " status=" + status + " code=" + response.code
                            + " retryAfterSeconds=" + retryAfter);
                }
                return response;
            } catch (org.json.JSONException error) {
                throw new MalformedResponseException("Malformed API response", error);
            }
        } catch (IOException error) {
            logTransportFailure(method, path, phase, startedAt, error);
            throw error;
        } finally {
            connection.disconnect();
        }
    }

    private static void logTransportFailure(String method, String path, String phase,
                                            long startedAt, IOException error) {
        Log.e(TAG, "Transport failure method=" + method + " path=" + path
                + " phase=" + phase + " elapsedMs="
                + (SystemClock.elapsedRealtime() - startedAt) + " exception="
                + error.getClass().getSimpleName() + " detail=" + error.getMessage(), error);
    }

    private static int parseRetryAfter(@Nullable String header) {
        if (header == null) return 0;
        try { return Math.max(0, Integer.parseInt(header)); }
        catch (NumberFormatException ignored) {
            SimpleDateFormat format = new SimpleDateFormat(
                    "EEE, dd MMM yyyy HH:mm:ss zzz", Locale.US);
            format.setTimeZone(TimeZone.getTimeZone("GMT"));
            try {
                Date date = format.parse(header);
                if (date == null) return 0;
                return (int) Math.min(Integer.MAX_VALUE,
                        Math.max(0, (date.getTime() - System.currentTimeMillis() + 999) / 1000));
            } catch (ParseException error) { return 0; }
        }
    }
}
