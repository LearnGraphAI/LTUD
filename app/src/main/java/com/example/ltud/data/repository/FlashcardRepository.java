package com.example.ltud.data.repository;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.ltud.data.remote.ApiResponse;
import com.example.ltud.data.remote.dto.FlashcardDto;
import com.example.ltud.data.remote.dto.FlashcardDraftDto;
import com.example.ltud.data.remote.dto.ReviewOverviewDto;
import com.example.ltud.data.remote.dto.ReviewOverviewDto.Reminder;
import com.example.ltud.data.remote.dto.JsonHelper;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;


/** Repository for flashcard creation, due queue listing, and SM-2 review submission. */
public final class FlashcardRepository {
    public static final int MAX_NODE_DRAFTS = 5;
    private static final int GENERATION_TIMEOUT_MS = 120_000;

    public static final class ReviewOutcome {
        @NonNull public final FlashcardDto flashcard;
        public final int quality;
        public final int previousIntervalDays;
        public final int newIntervalDays;
        public final double easeFactor;
        public final int repetitions;
        @NonNull public final Instant nextReviewAt;

        public ReviewOutcome(@NonNull FlashcardDto flashcard,
                             int quality,
                             int previousIntervalDays,
                             int newIntervalDays,
                             double easeFactor,
                             int repetitions,
                             @NonNull Instant nextReviewAt) {
            this.flashcard = flashcard;
            this.quality = quality;
            this.previousIntervalDays = previousIntervalDays;
            this.newIntervalDays = newIntervalDays;
            this.easeFactor = easeFactor;
            this.repetitions = repetitions;
            this.nextReviewAt = Objects.requireNonNull(nextReviewAt, "nextReviewAt");
        }
    }

    private final AuthRepository authRepository;

    public FlashcardRepository(@NonNull Context context) {
        this.authRepository = AuthRepository.get(context);
    }

    public FlashcardRepository(@NonNull AuthRepository authRepository) {
        this.authRepository = authRepository;
    }

    public void generateNodeDrafts(long subjectId, long nodeId, int count,
                                   @NonNull AuthRepository.Callback<List<FlashcardDraftDto>> callback) {
        if (subjectId <= 0 || nodeId <= 0 || count < 1 || count > MAX_NODE_DRAFTS) {
            callback.onResult(AuthRepository.Result.fail("INVALID_INPUT", 0, 0));
            return;
        }
        JSONObject body;
        try {
            body = new JSONObject().put("mode", "CONCEPT")
                    .put("node_ids", new JSONArray().put(nodeId)).put("card_count", count);
        } catch (JSONException error) {
            callback.onResult(AuthRepository.Result.fail("INVALID_INPUT", 0, 0));
            return;
        }
        authRepository.executeAuthorized("POST", "/subjects/" + subjectId + "/flashcards/generate",
                body, GENERATION_TIMEOUT_MS, response -> {
                    JSONObject data = response.objectData();
                    if (!response.is(200, "SUCCESS") || data == null) {
                        return AuthRepository.unexpected(response);
                    }
                    JSONArray cards = data.getJSONArray("cards");
                    if (data.getLong("subject_id") != subjectId || cards.length() != count) {
                        throw new JSONException("Unexpected flashcard preview scope or count");
                    }
                    List<FlashcardDraftDto> drafts = new ArrayList<>(count);
                    for (int i = 0; i < cards.length(); i++) {
                        FlashcardDraftDto draft = FlashcardDraftDto.fromJson(cards.getJSONObject(i));
                        if (draft.nodeId != nodeId) throw new JSONException("Unexpected flashcard node");
                        drafts.add(draft);
                    }
                    return AuthRepository.Result.ok(drafts);
                }, callback);
    }

    public void saveDrafts(long subjectId, @NonNull List<FlashcardDraftDto> drafts,
                           @NonNull AuthRepository.Callback<List<FlashcardDto>> callback) {
        JSONObject body;
        try {
            JSONArray cards = new JSONArray();
            for (FlashcardDraftDto draft : drafts) cards.put(draft.toJson());
            body = new JSONObject().put("subject_id", subjectId).put("cards", cards);
        } catch (JSONException error) {
            callback.onResult(AuthRepository.Result.fail("INVALID_INPUT", 0, 0));
            return;
        }
        authRepository.executeAuthorized("POST", "/flashcards/batch", body, response -> {
            JSONObject data = response.objectData();
            if (!response.is(201, "CREATED") || data == null) {
                return AuthRepository.unexpected(response);
            }
            JSONArray cards = data.getJSONArray("cards");
            if (cards.length() != drafts.size()) throw new JSONException("Unexpected saved card count");
            return AuthRepository.Result.ok(FlashcardDto.listFromJson(cards));
        }, callback);
    }

    public void createFlashcard(long subjectId,
                                @NonNull String front,
                                @NonNull String back,
                                @NonNull AuthRepository.Callback<FlashcardDto> callback) {
        JSONObject payload = new JSONObject();
        try {
            payload.put("subject_id", subjectId);
            payload.put("front", front.trim());
            payload.put("back", back.trim());
        } catch (JSONException error) {
            callback.onResult(AuthRepository.Result.fail("INVALID_INPUT", 0, 0));
            return;
        }
        authRepository.executeAuthorized("POST", "/flashcards", payload, response -> {
            if (!response.is(201, "CREATED")) {
                return AuthRepository.unexpected(response);
            }
            JSONObject data = response.objectData();
            if (data == null) {
                return AuthRepository.Result.fail("UNEXPECTED_RESPONSE", response.status, 0);
            }
            return AuthRepository.Result.ok(FlashcardDto.fromJson(data));
        }, callback);
    }

    public void updateFlashcard(long id, @NonNull String front, @NonNull String back,
                                @NonNull AuthRepository.Callback<FlashcardDto> callback) {
        JSONObject body = new JSONObject();
        try {
            body.put("front", front);
            body.put("back", back);
        } catch (JSONException error) {
            callback.onResult(AuthRepository.Result.fail("INVALID_INPUT", 0, 0));
            return;
        }
        authRepository.executeAuthorized("PATCH", "/flashcards/" + id, body, response -> {
            if (!response.is(200, "SUCCESS") || response.objectData() == null) {
                return AuthRepository.unexpected(response);
            }
            FlashcardDto card = FlashcardDto.fromJson(response.objectData());
            return card.id == id ? AuthRepository.Result.ok(card) : AuthRepository.unexpected(response);
        }, callback);
    }

    public void deleteFlashcard(long id, @NonNull AuthRepository.Callback<Long> callback) {
        authRepository.executeAuthorized("DELETE", "/flashcards/" + id, null, response -> {
            if (!response.is(200, "SUCCESS") || response.objectData() == null
                    || response.objectData().getLong("id") != id) {
                return AuthRepository.unexpected(response);
            }
            return AuthRepository.Result.ok(id);
        }, callback);
    }

    public void listFlashcardPage(long subjectId, int page, int limit,
                                  @NonNull AuthRepository.Callback<FlashcardDto.Page> callback) {
        authRepository.executeAuthorized("GET", cardPagePath("/flashcards", subjectId, page, limit), null,
                FlashcardRepository::mapFlashcardPage, callback);
    }

    @NonNull
    private static String cardPagePath(String endpoint, @Nullable Long subjectId, int page, int limit) {
        StringBuilder path = new StringBuilder(endpoint).append("?page=").append(Math.max(1, page))
                .append("&limit=").append(Math.max(1, limit));
        if (subjectId != null && subjectId > 0) {
            path.append("&subject_id=").append(subjectId);
        }
        return path.toString();
    }

    public void overview(@NonNull AuthRepository.Callback<ReviewOverviewDto> callback) {
        overview(null, callback);
    }

    public void overview(@Nullable Long subjectId,
                         @NonNull AuthRepository.Callback<ReviewOverviewDto> callback) {
        String path = "/reviews/overview";
        if (subjectId != null) {
            path += "?subject_id=" + subjectId;
        }
        authRepository.executeAuthorized("GET", path, null, response -> {
            if (!response.is(200, "SUCCESS") || response.objectData() == null) {
                return AuthRepository.unexpected(response);
            }
            return AuthRepository.Result.ok(new ReviewOverviewDto(response.objectData()));
        }, callback);
    }

    public void getReminder(@NonNull AuthRepository.Callback<Reminder> callback) {
        requestReminder("GET", null, callback);
    }

    public void saveReminder(boolean enabled, @NonNull String time, @NonNull String zone,
                             @NonNull AuthRepository.Callback<Reminder> callback) {
        JSONObject body = new JSONObject();
        try {
            body.put("enabled", enabled);
            body.put("time", time);
            body.put("timezone", zone);
        } catch (JSONException error) {
            callback.onResult(AuthRepository.Result.fail("INVALID_INPUT", 0, 0));
            return;
        }
        requestReminder("PUT", body, callback);
    }

    private void requestReminder(String method, @Nullable JSONObject body,
                                 AuthRepository.Callback<Reminder> callback) {
        authRepository.executeAuthorized(method, "/reviews/reminder", body, response -> {
            if (!response.is(200, "SUCCESS") || response.objectData() == null) {
                return AuthRepository.unexpected(response);
            }
            return AuthRepository.Result.ok(Reminder.fromJson(response.objectData()));
        }, callback);
    }

    public void listDueReviews(@Nullable Long subjectId,
                               int limit,
                               @NonNull AuthRepository.Callback<List<FlashcardDto>> callback) {
        StringBuilder path = new StringBuilder("/reviews/due?limit=").append(Math.max(1, limit));
        if (subjectId != null && subjectId > 0) {
            path.append("&subject_id=").append(subjectId);
        }
        authRepository.executeAuthorized("GET", path.toString(), null,
                FlashcardRepository::mapFlashcardList, callback);
    }

    public void listDueReviewPage(@Nullable Long subjectId, int page, int limit,
                                  @NonNull AuthRepository.Callback<FlashcardDto.Page> callback) {
        listDueReviewPage(subjectId, page, limit, false, callback);
    }

    public void listDueReviewPage(@Nullable Long subjectId, int page, int limit, boolean includeLaterToday,
                                  @NonNull AuthRepository.Callback<FlashcardDto.Page> callback) {
        String path = cardPagePath("/reviews/due", subjectId, page, limit);
        if (includeLaterToday) {
            path += "&include_later_today=true";
        }
        authRepository.executeAuthorized("GET", path, null, FlashcardRepository::mapFlashcardPage, callback);
    }

    private static AuthRepository.Result<FlashcardDto.Page> mapFlashcardPage(
            @NonNull ApiResponse<Object> response) throws JSONException {
        if (!response.is(200, "SUCCESS")) {
            return AuthRepository.unexpected(response);
        }
        if (!(response.data instanceof JSONArray) || !(response.meta instanceof JSONObject)) {
            return AuthRepository.Result.fail("UNEXPECTED_RESPONSE", response.status, 0);
        }
        return AuthRepository.Result.ok(FlashcardDto.Page.fromResponse(
                (JSONArray) response.data, (JSONObject) response.meta));
    }

    public void submitReview(long flashcardId,
                             int quality,
                             @NonNull AuthRepository.Callback<ReviewOutcome> callback) {
        submitReview(flashcardId, quality, false, callback);
    }

    public void submitReview(long flashcardId, int quality, boolean includeLaterToday,
                             @NonNull AuthRepository.Callback<ReviewOutcome> callback) {
        JSONObject payload = new JSONObject();
        try {
            payload.put("quality", Math.max(0, Math.min(5, quality)));
            if (includeLaterToday) {
                payload.put("include_later_today", true);
            }
        } catch (JSONException error) {
            callback.onResult(AuthRepository.Result.fail("INVALID_INPUT", 0, 0));
            return;
        }
        authRepository.executeAuthorized("POST", "/reviews/" + flashcardId + "/submit", payload,
                response -> {
                    if (!response.is(200, "SUCCESS")) {
                        return AuthRepository.unexpected(response);
                    }
                    JSONObject data = response.objectData();
                    if (data == null || data.optJSONObject("flashcard") == null
                            || data.optJSONObject("review") == null) {
                        return AuthRepository.Result.fail(
                                "UNEXPECTED_RESPONSE", response.status, 0);
                    }
                    FlashcardDto flashcard = FlashcardDto.fromJson(data.getJSONObject("flashcard"));
                    JSONObject review = data.getJSONObject("review");
                    int savedQuality = review.getInt("quality");
                    if (savedQuality != payload.getInt("quality")) {
                        return AuthRepository.Result.fail("UNEXPECTED_RESPONSE", response.status, 0);
                    }
                    return AuthRepository.Result.ok(new ReviewOutcome(
                            flashcard,
                            savedQuality,
                            review.getInt("previous_interval_days"),
                            review.getInt("new_interval_days"),
                            review.getDouble("ease_factor"),
                            review.getInt("repetitions"),
                            JsonHelper.requiredTimestamp(review, "next_review_at")
                    ));
                }, callback);
    }

    private static AuthRepository.Result<List<FlashcardDto>> mapFlashcardList(
            @NonNull ApiResponse<Object> response) throws JSONException {
        if (!response.is(200, "SUCCESS")) {
            return AuthRepository.unexpected(response);
        }
        JSONArray array = response.data instanceof JSONArray
                ? (JSONArray) response.data
                : null;
        if (array == null) {
            return AuthRepository.Result.fail("UNEXPECTED_RESPONSE", response.status, 0);
        }
        return AuthRepository.Result.ok(FlashcardDto.listFromJson(array));
    }
}
