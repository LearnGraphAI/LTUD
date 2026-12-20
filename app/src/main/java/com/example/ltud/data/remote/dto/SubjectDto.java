package com.example.ltud.data.remote.dto;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import org.json.JSONArray;
import java.time.Instant;
import java.util.Objects;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Transport DTOs for /subjects CRUD and dashboard summary metadata. */
public final class SubjectDto {
    public final long id;
    @NonNull public final String userId;
    @NonNull public final String name;
    @Nullable public final String code;
    @Nullable public final String description;
    @NonNull public final String colorHex;
    public final int coveragePercent;
    public final int documentCount;
    public final int gapCount;
    @NonNull public final Instant createdAt;
    @NonNull public final Instant updatedAt;

    public SubjectDto(
            long id,
            @NonNull String userId,
            @NonNull String name,
            @Nullable String code,
            @Nullable String description,
            @NonNull String colorHex,
            int coveragePercent,
            int documentCount,
            int gapCount,
            @NonNull Instant createdAt,
            @NonNull Instant updatedAt
    ) {
        this.id = id;
        this.userId = userId;
        this.name = name;
        this.code = code;
        this.description = description;
        this.colorHex = colorHex;
        this.coveragePercent = coveragePercent;
        this.documentCount = documentCount;
        this.gapCount = gapCount;
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt");
        this.updatedAt = Objects.requireNonNull(updatedAt, "updatedAt");
    }

    @NonNull
    public static SubjectDto fromJson(@NonNull JSONObject json) throws JSONException {
        if (!json.has("id")) {
            throw new JSONException("Missing subject id");
        }
        String name = JsonHelper.optNullableString(json, "name");
        if (name == null || name.trim().isEmpty()) {
            throw new JSONException("Missing subject name");
        }
        String userId = JsonHelper.optNullableString(json, "user_id");
        String colorHex = JsonHelper.optNullableString(json, "color_hex");
        return new SubjectDto(
                json.getLong("id"),
                userId != null ? userId : "",
                name,
                JsonHelper.optNullableString(json, "code"),
                JsonHelper.optNullableString(json, "description"),
                colorHex != null ? colorHex : "#4F46E5",
                json.optInt("coverage_percent", 0),
                json.optInt("document_count", 0),
                json.optInt("gap_count", 0),
                JsonHelper.requiredTimestamp(json, "created_at"),
                JsonHelper.requiredTimestamp(json, "updated_at")
        );
    }

    public static final class DashboardSummaryDto {
        public final int totalSubjects;
        public final int totalDocuments;
        public final int totalGaps;
        public final double averageCoveragePercent;

        public DashboardSummaryDto(int totalSubjects, int totalDocuments, int totalGaps, double averageCoveragePercent) {
            this.totalSubjects = totalSubjects;
            this.totalDocuments = totalDocuments;
            this.totalGaps = totalGaps;
            this.averageCoveragePercent = averageCoveragePercent;
        }

        @NonNull
        public static DashboardSummaryDto fromJson(@NonNull JSONObject json) {
            return new DashboardSummaryDto(
                    json.optInt("total_subjects", 0),
                    json.optInt("total_documents", 0),
                    json.optInt("total_gaps", 0),
                    json.optDouble("average_coverage_percent", 0.0)
            );
        }
    }

    public static final class SubjectsPageDto {
        @NonNull public final List<SubjectDto> subjects;
        @Nullable public final DashboardSummaryDto summary;
        public final boolean hasNext;

        public SubjectsPageDto(@NonNull List<SubjectDto> subjects, @Nullable DashboardSummaryDto summary) {
            this(subjects, summary, false);
        }

        private SubjectsPageDto(@NonNull List<SubjectDto> subjects,
                                @Nullable DashboardSummaryDto summary, boolean hasNext) {
            this.subjects = Collections.unmodifiableList(new ArrayList<>(subjects));
            this.summary = summary;
            this.hasNext = hasNext;
        }

        @NonNull
        public static SubjectsPageDto fromResponse(
                @NonNull JSONArray array,
                @Nullable JSONObject meta
        ) throws JSONException {
            List<SubjectDto> items = new ArrayList<>(array.length());
            for (int i = 0; i < array.length(); i++) {
                items.add(SubjectDto.fromJson(array.getJSONObject(i)));
            }
            DashboardSummaryDto summary = null;
            if (meta != null && meta.optJSONObject("summary") != null) {
                summary = DashboardSummaryDto.fromJson(meta.getJSONObject("summary"));
            }
            JSONObject pagination = meta == null ? null : meta.optJSONObject("pagination");
            boolean hasNext = pagination != null && pagination.optBoolean("has_next");
            return new SubjectsPageDto(items, summary, hasNext);
        }
    }
}
