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

/** Transport DTOs for /flashcards and /reviews endpoints. */
public final class FlashcardDto {
    public final long id;
    @NonNull public final String userId;
    public final long subjectId;
    @Nullable public final Long nodeId;
    @Nullable public final String subjectName;
    @Nullable public final String nodeTitle;
    @Nullable public final String sourceType;
    @NonNull public final String front;
    @NonNull public final String back;
    public final int difficulty;
    public final boolean isSuspended;
    public final int repetitions;
    public final int intervalDays;
    public final double easeFactor;
    public final int lapses;
    @Nullable public final Instant lastReviewedAt;
    @NonNull public final Instant nextReviewAt;
    @NonNull public final Instant createdAt;
    @NonNull public final Instant updatedAt;

    public FlashcardDto(
            long id,
            @NonNull String userId,
            long subjectId,
            @Nullable Long nodeId,
            @NonNull String front,
            @NonNull String back,
            int difficulty,
            boolean isSuspended,
            int repetitions,
            int intervalDays,
            double easeFactor,
            int lapses,
            @Nullable Instant lastReviewedAt,
            @NonNull Instant nextReviewAt,
            @NonNull Instant createdAt,
            @NonNull Instant updatedAt,
            @Nullable String subjectName,
            @Nullable String nodeTitle,
            @Nullable String sourceType
    ) {
        this.subjectName = subjectName;
        this.nodeTitle = nodeTitle;
        this.sourceType = sourceType;
        this.id = id;
        this.userId = userId;
        this.subjectId = subjectId;
        this.nodeId = nodeId;
        this.front = front;
        this.back = back;
        this.difficulty = difficulty;
        this.isSuspended = isSuspended;
        this.repetitions = repetitions;
        this.intervalDays = intervalDays;
        this.easeFactor = easeFactor;
        this.lapses = lapses;
        this.lastReviewedAt = lastReviewedAt;
        this.nextReviewAt = Objects.requireNonNull(nextReviewAt, "nextReviewAt");
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt");
        this.updatedAt = Objects.requireNonNull(updatedAt, "updatedAt");
    }

    @NonNull
    public static FlashcardDto fromJson(@NonNull JSONObject json) throws JSONException {
        if (!json.has("id") || !json.has("subject_id")) {
            throw new JSONException("Missing required flashcard identifiers");
        }
        String front = JsonHelper.optNullableString(json, "front");
        String back = JsonHelper.optNullableString(json, "back");
        if (front == null || back == null) {
            throw new JSONException("Missing flashcard content");
        }
        String userId = JsonHelper.optNullableString(json, "user_id");
        if (userId == null) {
            throw new JSONException("Missing flashcard owner");
        }
        return new FlashcardDto(
                json.getLong("id"),
                userId,
                json.getLong("subject_id"),
                JsonHelper.optNullableLong(json, "node_id"),
                front,
                back,
                json.getInt("difficulty"),
                json.getBoolean("is_suspended"),
                json.getInt("repetitions"),
                json.getInt("interval_days"),
                json.getDouble("ease_factor"),
                json.getInt("lapses"),
                JsonHelper.nullableTimestamp(json, "last_reviewed_at"),
                JsonHelper.requiredTimestamp(json, "next_review_at"),
                JsonHelper.requiredTimestamp(json, "created_at"),
                JsonHelper.requiredTimestamp(json, "updated_at"),
                JsonHelper.optNullableString(json, "subject_name"),
                JsonHelper.optNullableString(json, "node_title"),
                JsonHelper.optNullableString(json, "source_type")
        );
    }

    @NonNull
    public static List<FlashcardDto> listFromJson(@NonNull JSONArray array) throws JSONException {
        List<FlashcardDto> result = new ArrayList<>(array.length());
        for (int i = 0; i < array.length(); i++) {
            result.add(fromJson(array.getJSONObject(i)));
        }
        return Collections.unmodifiableList(result);
    }

    public static final class Page {
        @NonNull public final List<FlashcardDto> cards;
        public final boolean hasNext;
        public final int totalItems;

        private Page(@NonNull List<FlashcardDto> cards, boolean hasNext, int totalItems) {
            this.cards = cards;
            this.hasNext = hasNext;
            this.totalItems = totalItems;
        }

        @NonNull
        public static Page fromResponse(@NonNull JSONArray data, @NonNull JSONObject meta)
                throws JSONException {
            JSONObject pagination = meta.getJSONObject("pagination");
            return new Page(listFromJson(data), pagination.getBoolean("has_next"),
                    pagination.getInt("total_items"));
        }
    }
}
