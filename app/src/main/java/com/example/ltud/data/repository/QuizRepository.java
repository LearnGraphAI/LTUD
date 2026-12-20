package com.example.ltud.data.repository;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.ltud.data.remote.ApiResponse;
import com.example.ltud.data.remote.dto.QuizDtos;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.List;
import java.util.Objects;

/**
 * Repository for LTUD-BE Practice Quizzes (/api/v1/quizzes and /api/v1/subjects/{id}/quizzes).
 */
public final class QuizRepository {

    private static final int DEFAULT_TIMEOUT_MS = 12_000;
    private static final int GENERATE_TIMEOUT_MS = 120_000;
    private static final int GRADE_TIMEOUT_MS = 90_000;

    private final AuthRepository authRepository;

    public QuizRepository(@NonNull Context context) {
        this.authRepository = AuthRepository.get(context.getApplicationContext());
    }

    public QuizRepository(@NonNull AuthRepository authRepository) {
        this.authRepository = Objects.requireNonNull(authRepository, "authRepository");
    }

    public void listQuizzes(
            @Nullable Long subjectId,
            @Nullable String status,
            int page,
            int limit,
            @NonNull AuthRepository.Callback<QuizDtos.LibraryPageDto> callback
    ) {
        StringBuilder path = new StringBuilder("/quizzes?page=").append(Math.max(1, page))
                .append("&limit=").append(Math.max(1, Math.min(100, limit)));
        if (subjectId != null && subjectId > 0) {
            path.append("&subject_id=").append(subjectId);
        }
        if (status != null && !status.trim().isEmpty()) {
            path.append("&status=").append(status.trim());
        }
        authRepository.executeAuthorized("GET", path.toString(), null, DEFAULT_TIMEOUT_MS, response -> {
            if (!response.is(200, "SUCCESS")) {
                return AuthRepository.unexpected(response);
            }
            if (!(response.data instanceof JSONArray)) {
                return AuthRepository.Result.fail("UNEXPECTED_RESPONSE", response.status, 0);
            }
            JSONObject metaObj = response.meta instanceof JSONObject ? (JSONObject) response.meta : null;
            try {
                return AuthRepository.Result.ok(
                        QuizDtos.LibraryPageDto.fromResponse((JSONArray) response.data, metaObj));
            } catch (JSONException error) {
                return AuthRepository.Result.fail("MALFORMED_RESPONSE", response.status, 0);
            }
        }, callback);
    }

    public void createQuiz(
            long subjectId,
            @NonNull String sourceType,
            @Nullable Long scanId,
            @Nullable List<Long> nodeIds,
            int questionCount,
            int difficulty,
            @NonNull List<String> questionTypes,
            @NonNull AuthRepository.Callback<QuizDtos.QuizDetailDto> callback
    ) {
        JSONObject payload = new JSONObject();
        try {
            payload.put("source_type", sourceType);
            if ("DOCUMENT".equals(sourceType) && scanId != null && scanId > 0) {
                payload.put("scan_id", scanId);
            }
            if ("CONCEPT".equals(sourceType) && nodeIds != null && !nodeIds.isEmpty()) {
                JSONArray arr = new JSONArray();
                for (Long id : nodeIds) arr.put(id);
                payload.put("node_ids", arr);
            }
            payload.put("question_count", questionCount);
            payload.put("difficulty", difficulty);
            JSONArray typesArr = new JSONArray();
            for (String type : questionTypes) typesArr.put(type);
            payload.put("question_types", typesArr);
        } catch (JSONException error) {
            callback.onResult(AuthRepository.Result.fail("INVALID_INPUT", 0, 0));
            return;
        }
        authRepository.executeAuthorized(
                "POST",
                "/subjects/" + subjectId + "/quizzes",
                payload,
                GENERATE_TIMEOUT_MS,
                response -> parseDetail(response, response.is(201, "CREATED")),
                callback
        );
    }

    public void getQuizDetail(
            long subjectId,
            @NonNull String quizId,
            @NonNull AuthRepository.Callback<QuizDtos.QuizDetailDto> callback
    ) {
        authRepository.executeAuthorized(
                "GET",
                "/subjects/" + subjectId + "/quizzes/" + quizId,
                null,
                DEFAULT_TIMEOUT_MS,
                response -> parseDetail(response, response.is(200, "SUCCESS")),
                callback
        );
    }

    public void getSessionDetail(
            long subjectId,
            @NonNull String quizId,
            long sessionId,
            @NonNull AuthRepository.Callback<QuizDtos.QuizDetailDto> callback
    ) {
        authRepository.executeAuthorized(
                "GET",
                "/subjects/" + subjectId + "/quizzes/" + quizId + "/sessions/" + sessionId,
                null,
                DEFAULT_TIMEOUT_MS,
                response -> parseDetail(response, response.is(200, "SUCCESS")),
                callback
        );
    }

    public void renameQuiz(
            long subjectId,
            @NonNull String quizId,
            @NonNull String title,
            @NonNull AuthRepository.Callback<QuizDtos.QuizInfoDto> callback
    ) {
        JSONObject payload = new JSONObject();
        try {
            payload.put("title", title.trim());
        } catch (JSONException error) {
            callback.onResult(AuthRepository.Result.fail("INVALID_INPUT", 0, 0));
            return;
        }
        authRepository.executeAuthorized(
                "PATCH",
                "/subjects/" + subjectId + "/quizzes/" + quizId,
                payload,
                DEFAULT_TIMEOUT_MS,
                response -> parseInfo(response),
                callback
        );
    }

    public void deleteQuiz(
            long subjectId,
            @NonNull String quizId,
            @NonNull AuthRepository.Callback<QuizDtos.QuizInfoDto> callback
    ) {
        authRepository.executeAuthorized(
                "DELETE",
                "/subjects/" + subjectId + "/quizzes/" + quizId,
                null,
                DEFAULT_TIMEOUT_MS,
                this::parseInfo,
                callback
        );
    }

    public void startOrResumeSession(
            long subjectId,
            @NonNull String quizId,
            @NonNull AuthRepository.Callback<QuizDtos.QuizDetailDto> callback
    ) {
        authRepository.executeAuthorized(
                "POST",
                "/subjects/" + subjectId + "/quizzes/" + quizId + "/sessions",
                new JSONObject(),
                DEFAULT_TIMEOUT_MS,
                response -> parseDetail(response,
                        response.is(200, "SUCCESS") || response.is(201, "CREATED")),
                callback
        );
    }

    public void listSessions(
            long subjectId,
            @NonNull String quizId,
            int page,
            int limit,
            @NonNull AuthRepository.Callback<QuizDtos.SessionHistoryPageDto> callback
    ) {
        String path = "/subjects/" + subjectId + "/quizzes/" + quizId + "/sessions?page="
                + Math.max(1, page) + "&limit=" + Math.max(1, Math.min(100, limit));
        authRepository.executeAuthorized("GET", path, null, DEFAULT_TIMEOUT_MS, response -> {
            if (!response.is(200, "SUCCESS")) {
                return AuthRepository.unexpected(response);
            }
            if (!(response.data instanceof JSONArray)) {
                return AuthRepository.Result.fail("UNEXPECTED_RESPONSE", response.status, 0);
            }
            JSONObject metaObj = response.meta instanceof JSONObject ? (JSONObject) response.meta : null;
            try {
                return AuthRepository.Result.ok(
                        QuizDtos.SessionHistoryPageDto.fromResponse((JSONArray) response.data, metaObj));
            } catch (JSONException error) {
                return AuthRepository.Result.fail("MALFORMED_RESPONSE", response.status, 0);
            }
        }, callback);
    }

    public void submitAnswer(
            long subjectId,
            @NonNull String quizId,
            long sessionId,
            long questionId,
            @NonNull String userAnswer,
            @NonNull AuthRepository.Callback<QuizDtos.SubmitAnswerResultDto> callback
    ) {
        JSONObject payload = new JSONObject();
        try {
            payload.put("question_id", questionId);
            payload.put("user_answer", userAnswer);
        } catch (JSONException error) {
            callback.onResult(AuthRepository.Result.fail("INVALID_INPUT", 0, 0));
            return;
        }
        authRepository.executeAuthorized(
                "POST",
                "/subjects/" + subjectId + "/quizzes/" + quizId + "/sessions/" + sessionId + "/answers",
                payload,
                GRADE_TIMEOUT_MS,
                response -> {
                    if (!response.is(201, "CREATED") && !response.is(200, "SUCCESS")) {
                        return AuthRepository.unexpected(response);
                    }
                    JSONObject data = response.objectData();
                    if (data == null) {
                        return AuthRepository.Result.fail("UNEXPECTED_RESPONSE", response.status, 0);
                    }
                    try {
                        return AuthRepository.Result.ok(QuizDtos.SubmitAnswerResultDto.fromJson(data));
                    } catch (JSONException error) {
                        return AuthRepository.Result.fail("MALFORMED_RESPONSE", response.status, 0);
                    }
                },
                callback
        );
    }

    public void completeSession(
            long subjectId,
            @NonNull String quizId,
            long sessionId,
            @NonNull AuthRepository.Callback<QuizDtos.QuizDetailDto> callback
    ) {
        authRepository.executeAuthorized(
                "POST",
                "/subjects/" + subjectId + "/quizzes/" + quizId + "/sessions/" + sessionId + "/complete",
                new JSONObject(),
                DEFAULT_TIMEOUT_MS,
                response -> parseDetail(response, response.is(200, "SUCCESS")),
                callback
        );
    }

    @NonNull
    private AuthRepository.Result<QuizDtos.QuizDetailDto> parseDetail(
            @NonNull ApiResponse<Object> response,
            boolean okStatus
    ) {
        if (!okStatus) {
            return AuthRepository.unexpected(response);
        }
        JSONObject data = response.objectData();
        if (data == null) {
            return AuthRepository.Result.fail("UNEXPECTED_RESPONSE", response.status, 0);
        }
        try {
            return AuthRepository.Result.ok(QuizDtos.QuizDetailDto.fromJson(data));
        } catch (JSONException error) {
            return AuthRepository.Result.fail("MALFORMED_RESPONSE", response.status, 0);
        }
    }

    @NonNull
    private AuthRepository.Result<QuizDtos.QuizInfoDto> parseInfo(@NonNull ApiResponse<Object> response) {
        if (!response.is(200, "SUCCESS")) {
            return AuthRepository.unexpected(response);
        }
        JSONObject data = response.objectData();
        if (data == null) {
            return AuthRepository.Result.fail("UNEXPECTED_RESPONSE", response.status, 0);
        }
        try {
            return AuthRepository.Result.ok(QuizDtos.QuizInfoDto.fromJson(data));
        } catch (JSONException error) {
            return AuthRepository.Result.fail("MALFORMED_RESPONSE", response.status, 0);
        }
    }
}
