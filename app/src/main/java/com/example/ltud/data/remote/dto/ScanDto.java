package com.example.ltud.data.remote.dto;

import androidx.annotation.Nullable;

import org.json.JSONException;
import org.json.JSONObject;

import java.time.Instant;

/** Persisted scan metadata; detail additionally carries Markdown. */
public final class ScanDto {
    public final long id;
    public final long subjectId;
    public final String title;
    public final String mimeType;
    public final String status;
    @Nullable public final Long fileSizeBytes;
    @Nullable public final String originalFilename;
    public final Instant createdAt;
    @Nullable public final String fileUrl;
    @Nullable public final String extractedMarkdown;

    private ScanDto(JSONObject json) throws JSONException {
        id = json.getLong("id");
        subjectId = json.getLong("subject_id");
        title = json.getString("title");
        mimeType = json.getString("mime_type");
        status = json.getString("status");
        fileSizeBytes = JsonHelper.optNullableLong(json, "file_size_bytes");
        originalFilename = JsonHelper.optNullableString(json, "original_filename");
        createdAt = JsonHelper.requiredTimestamp(json, "created_at");
        fileUrl = JsonHelper.optNullableString(json, "file_url");
        extractedMarkdown = JsonHelper.optNullableString(json, "extracted_markdown");
    }

    public static ScanDto fromJson(JSONObject json) throws JSONException {
        return new ScanDto(json);
    }
}
