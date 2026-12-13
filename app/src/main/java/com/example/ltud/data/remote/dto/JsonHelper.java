package com.example.ltud.data.remote.dto;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import org.json.JSONObject;
import org.json.JSONException;

import com.example.ltud.core.utils.DateTimeUtils;

import java.time.Instant;
import java.time.format.DateTimeParseException;

/** Shared null-safe JSON extraction helpers for snake_case backend payloads. */
public final class JsonHelper {
    private JsonHelper() {
    }

    @NonNull
    public static Instant requiredTimestamp(@NonNull JSONObject object, @NonNull String key)
            throws JSONException {
        Object value = object.get(key);
        if (!(value instanceof String)) {
            throw new JSONException("Expected timestamp string: " + key);
        }
        try {
            return DateTimeUtils.parseApiTimestamp((String) value);
        } catch (DateTimeParseException error) {
            // Keep payload values out of the repository's error logs.
            throw new JSONException("Invalid timestamp: " + key);
        }
    }

    @Nullable
    public static Instant nullableTimestamp(@NonNull JSONObject object, @NonNull String key)
            throws JSONException {
        // A nullable field is still required in the response; only explicit JSON null is absent.
        return object.get(key) == JSONObject.NULL ? null : requiredTimestamp(object, key);
    }

    @Nullable
    public static String optNullableString(@NonNull JSONObject object, @NonNull String key) {
        if (!object.has(key) || object.isNull(key)) {
            return null;
        }
        String value = object.optString(key, null);
        return value == null ? null : value;
    }

    @Nullable
    public static Long optNullableLong(@NonNull JSONObject object, @NonNull String key) {
        if (!object.has(key) || object.isNull(key)) {
            return null;
        }
        return object.optLong(key);
    }

    @Nullable
    public static Double optNullableDouble(@NonNull JSONObject object, @NonNull String key) {
        if (!object.has(key) || object.isNull(key)) {
            return null;
        }
        double value = object.optDouble(key, Double.NaN);
        return Double.isNaN(value) ? null : value;
    }
}
