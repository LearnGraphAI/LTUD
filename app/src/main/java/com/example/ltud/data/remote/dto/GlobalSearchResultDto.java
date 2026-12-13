package com.example.ltud.data.remote.dto;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.time.Instant;
import java.util.Objects;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Transport DTO for GET /search?q= responses. */
public final class GlobalSearchResultDto {
    @NonNull public final String query;
    @NonNull public final List<SubjectHit> subjects;
    @NonNull public final List<DocumentHit> documents;
    @NonNull public final List<ConceptHit> concepts;

    public GlobalSearchResultDto(
            @NonNull String query,
            @NonNull List<SubjectHit> subjects,
            @NonNull List<DocumentHit> documents,
            @NonNull List<ConceptHit> concepts
    ) {
        this.query = query;
        this.subjects = Collections.unmodifiableList(new ArrayList<>(subjects));
        this.documents = Collections.unmodifiableList(new ArrayList<>(documents));
        this.concepts = Collections.unmodifiableList(new ArrayList<>(concepts));
    }

    public int totalCount() {
        return subjects.size() + documents.size() + concepts.size();
    }

    @NonNull
    public static GlobalSearchResultDto fromJson(@NonNull JSONObject json) throws JSONException {
        String query = JsonHelper.optNullableString(json, "query");
        JSONArray subjectArr = json.optJSONArray("subjects");
        JSONArray docArr = json.optJSONArray("documents");
        JSONArray conceptArr = json.optJSONArray("concepts");

        List<SubjectHit> subjects = new ArrayList<>();
        if (subjectArr != null) {
            for (int i = 0; i < subjectArr.length(); i++) {
                JSONObject obj = subjectArr.getJSONObject(i);
                subjects.add(new SubjectHit(
                        obj.optLong("id", 0L),
                        nonNullString(JsonHelper.optNullableString(obj, "name")),
                        JsonHelper.optNullableString(obj, "code"),
                        obj.optInt("coverage_percent", 0)
                ));
            }
        }

        List<DocumentHit> docs = new ArrayList<>();
        if (docArr != null) {
            for (int i = 0; i < docArr.length(); i++) {
                JSONObject obj = docArr.getJSONObject(i);
                docs.add(new DocumentHit(
                        obj.optLong("id", 0L),
                        obj.optLong("subject_id", 0L),
                        nonNullString(JsonHelper.optNullableString(obj, "subject_name")),
                        nonNullString(JsonHelper.optNullableString(obj, "title")),
                        nonNullString(JsonHelper.optNullableString(obj, "status")),
                        JsonHelper.requiredTimestamp(obj, "created_at")
                ));
            }
        }

        List<ConceptHit> concepts = new ArrayList<>();
        if (conceptArr != null) {
            for (int i = 0; i < conceptArr.length(); i++) {
                JSONObject obj = conceptArr.getJSONObject(i);
                concepts.add(new ConceptHit(
                        obj.optLong("id", 0L),
                        obj.optLong("subject_id", 0L),
                        nonNullString(JsonHelper.optNullableString(obj, "subject_name")),
                        nonNullString(JsonHelper.optNullableString(obj, "title")),
                        nonNullString(JsonHelper.optNullableString(obj, "summary")),
                        nonNullString(JsonHelper.optNullableString(obj, "mastery_status")),
                        obj.optInt("mastery_score", 0)
                ));
            }
        }

        return new GlobalSearchResultDto(nonNullString(query), subjects, docs, concepts);
    }

    @NonNull
    private static String nonNullString(@Nullable String value) {
        return value == null ? "" : value;
    }

    public static final class SubjectHit {
        public final long id;
        @NonNull public final String name;
        @Nullable public final String code;
        public final int coveragePercent;

        public SubjectHit(long id, @NonNull String name, @Nullable String code, int coveragePercent) {
            this.id = id;
            this.name = name;
            this.code = code;
            this.coveragePercent = coveragePercent;
        }
    }

    public static final class DocumentHit {
        public final long id;
        public final long subjectId;
        @NonNull public final String subjectName;
        @NonNull public final String title;
        @NonNull public final String status;
        @NonNull public final Instant createdAt;

        public DocumentHit(long id, long subjectId, @NonNull String subjectName,
                           @NonNull String title, @NonNull String status, @NonNull Instant createdAt) {
            this.id = id;
            this.subjectId = subjectId;
            this.subjectName = subjectName;
            this.title = title;
            this.status = status;
            this.createdAt = Objects.requireNonNull(createdAt, "createdAt");
        }
    }

    public static final class ConceptHit {
        public final long id;
        public final long subjectId;
        @NonNull public final String subjectName;
        @NonNull public final String title;
        @NonNull public final String summary;
        @NonNull public final String masteryStatus;
        public final int masteryScore;

        public ConceptHit(long id, long subjectId, @NonNull String subjectName, @NonNull String title,
                          @NonNull String summary, @NonNull String masteryStatus, int masteryScore) {
            this.id = id;
            this.subjectId = subjectId;
            this.subjectName = subjectName;
            this.title = title;
            this.summary = summary;
            this.masteryStatus = masteryStatus;
            this.masteryScore = masteryScore;
        }
    }
}
