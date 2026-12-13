package com.example.ltud.data.repository;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.ltud.data.remote.ApiResponse;
import com.example.ltud.data.remote.dto.SubjectDto;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/** Repository for subject CRUD and dashboard overview summaries (/subjects). */
public final class SubjectRepository {
    private final AuthRepository authRepository;

    public SubjectRepository(@NonNull Context context) {
        this.authRepository = AuthRepository.get(context);
    }

    public SubjectRepository(@NonNull AuthRepository authRepository) {
        this.authRepository = authRepository;
    }

    public void listSubjects(int page,
                             int limit,
                             @Nullable String search,
                             @NonNull String sort,
                             @NonNull AuthRepository.Callback<SubjectDto.SubjectsPageDto> callback) {
        StringBuilder path = new StringBuilder("/subjects?page=").append(Math.max(1, page))
                .append("&limit=").append(Math.max(1, limit))
                .append("&sort=").append(urlEncode(sort));
        if (search != null && !search.trim().isEmpty()) {
            path.append("&search=").append(urlEncode(search.trim()));
        }
        authRepository.executeAuthorized("GET", path.toString(), null, response -> {
            if (!response.is(200, "SUCCESS")) {
                return AuthRepository.unexpected(response);
            }
            JSONArray array = response.data instanceof JSONArray
                    ? (JSONArray) response.data
                    : null;
            if (array == null) {
                return AuthRepository.Result.fail("UNEXPECTED_RESPONSE", response.status, 0);
            }
            JSONObject metaObj = response.meta instanceof JSONObject
                    ? (JSONObject) response.meta
                    : null;
            return AuthRepository.Result.ok(
                    SubjectDto.SubjectsPageDto.fromResponse(array, metaObj));
        }, callback);
    }

    public void getSubject(long subjectId, @NonNull AuthRepository.Callback<SubjectDto> callback) {
        authRepository.executeAuthorized("GET", "/subjects/" + subjectId, null,
                response -> mapSingleSubject(response, 200), callback);
    }

    public void createSubject(@NonNull String name,
                              @Nullable String code,
                              @Nullable String description,
                              @Nullable String colorHex,
                              int coveragePercent,
                              @NonNull AuthRepository.Callback<SubjectDto> callback) {
        JSONObject payload = new JSONObject();
        try {
            payload.put("name", name.trim());
            payload.put("code", nullableTrim(code));
            payload.put("description", nullableTrim(description));
            if (colorHex != null && !colorHex.trim().isEmpty()) {
                payload.put("color_hex", colorHex.trim());
            }
            payload.put("coverage_percent", Math.max(0, Math.min(100, coveragePercent)));
        } catch (JSONException error) {
            callback.onResult(AuthRepository.Result.fail("INVALID_INPUT", 0, 0));
            return;
        }
        authRepository.executeAuthorized("POST", "/subjects", payload,
                response -> mapSingleSubject(response, 201), callback);
    }

    public void updateSubject(long subjectId,
                              @Nullable String name,
                              @Nullable String code,
                              @Nullable String description,
                              @Nullable String colorHex,
                              @Nullable Integer coveragePercent,
                              @NonNull AuthRepository.Callback<SubjectDto> callback) {
        JSONObject payload = new JSONObject();
        try {
            if (name != null) {
                payload.put("name", name.trim());
            }
            if (code != null) {
                payload.put("code", nullableTrim(code));
            }
            if (description != null) {
                payload.put("description", nullableTrim(description));
            }
            if (colorHex != null && !colorHex.trim().isEmpty()) {
                payload.put("color_hex", colorHex.trim());
            }
            if (coveragePercent != null) {
                payload.put("coverage_percent", Math.max(0, Math.min(100, coveragePercent)));
            }
        } catch (JSONException error) {
            callback.onResult(AuthRepository.Result.fail("INVALID_INPUT", 0, 0));
            return;
        }
        authRepository.executeAuthorized("PUT", "/subjects/" + subjectId, payload,
                response -> mapSingleSubject(response, 200), callback);
    }

    public void deleteSubject(long subjectId, @NonNull AuthRepository.Callback<Void> callback) {
        authRepository.executeAuthorized("DELETE", "/subjects/" + subjectId, null, response -> {
            if (!response.is(200, "SUCCESS")) {
                return AuthRepository.unexpected(response);
            }
            return AuthRepository.Result.ok(null);
        }, callback);
    }

    private static AuthRepository.Result<SubjectDto> mapSingleSubject(
            @NonNull ApiResponse<Object> response, int expectedStatus) throws JSONException {
        if (!response.is(expectedStatus, expectedStatus == 201 ? "CREATED" : "SUCCESS")) {
            return AuthRepository.unexpected(response);
        }
        JSONObject data = response.objectData();
        if (data == null) {
            return AuthRepository.Result.fail("UNEXPECTED_RESPONSE", response.status, 0);
        }
        return AuthRepository.Result.ok(SubjectDto.fromJson(data));
    }

    @NonNull
    private static Object nullableTrim(@Nullable String value) {
        if (value == null) {
            return JSONObject.NULL;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? JSONObject.NULL : trimmed;
    }

    @NonNull
    private static String urlEncode(@NonNull String value) {
        try {
            return URLEncoder.encode(value, StandardCharsets.UTF_8.name());
        } catch (UnsupportedEncodingException error) {
            return value;
        }
    }
}
