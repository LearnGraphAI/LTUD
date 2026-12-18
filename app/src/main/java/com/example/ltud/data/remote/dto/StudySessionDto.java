package com.example.ltud.data.remote.dto;

import androidx.annotation.Nullable;

import org.json.JSONException;
import org.json.JSONObject;

import java.time.Instant;

/** Completed study session returned by a subject's history endpoint. */
public final class StudySessionDto {
    public final long id;
    public final long subjectId;
    public final int durationMinutes;
    public final Instant createdAt;
    @Nullable public final Instant completedAt;

    private StudySessionDto(JSONObject json) throws JSONException {
        id = json.getLong("id");
        subjectId = json.getLong("subject_id");
        durationMinutes = json.getInt("duration_minutes");
        createdAt = JsonHelper.requiredTimestamp(json, "created_at");
        completedAt = JsonHelper.nullableTimestamp(json, "completed_at");
    }

    public static StudySessionDto fromJson(JSONObject json) throws JSONException {
        return new StudySessionDto(json);
    }
}
