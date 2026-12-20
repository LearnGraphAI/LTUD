package com.example.ltud.data.repository;

import android.content.Context;

import androidx.annotation.NonNull;

import com.example.ltud.data.remote.ApiResponse;
import com.example.ltud.data.remote.dto.StudySessionsPageDto;

import org.json.JSONException;
import org.json.JSONObject;

/** Authenticated document and graph endpoints. Callbacks are delivered on the main thread. */
public final class GraphRepository {
    // Allow 30 seconds beyond the backend's image and PDF extraction timeouts.
    private static final int IMAGE_EXTRACT_TIMEOUT_MS = 330_000;
    private static final int PDF_EXTRACT_TIMEOUT_MS = 630_000;

    private final AuthRepository auth;

    public GraphRepository(@NonNull Context context) {
        auth = AuthRepository.get(context.getApplicationContext());
    }

    public void presign(long subjectId, @NonNull JSONObject body,
                        @NonNull AuthRepository.Callback<JSONObject> callback) {
        request("POST", "/subjects/" + subjectId + "/scans/presign-upload", body,
                12000, 201, "CREATED", callback);
    }

    public void extract(long subjectId, long scanId, boolean pdf,
                        @NonNull AuthRepository.Callback<JSONObject> callback) {
        try {
            JSONObject body = new JSONObject().put("subject_id", subjectId).put("scan_id", scanId);
            request("POST", pdf ? "/ai/documents/extract-graph-pdf"
                            : "/ai/documents/extract-graph", body,
                    pdf ? PDF_EXTRACT_TIMEOUT_MS : IMAGE_EXTRACT_TIMEOUT_MS, 200, "SUCCESS", callback);
        } catch (JSONException error) {
            callback.onResult(AuthRepository.Result.fail("INVALID_INPUT", 0, 0));
        }
    }

    public void commit(long subjectId, @NonNull JSONObject body,
                       @NonNull AuthRepository.Callback<JSONObject> callback) {
        request("POST", "/subjects/" + subjectId + "/graph/commit", body,
                195000, 200, "SUCCESS", callback);
    }

    public void previews(long subjectId, @NonNull AuthRepository.Callback<JSONObject> callback) {
        request("GET", "/subjects/" + subjectId + "/scans/previews", null,
                12000, 200, "SUCCESS", callback);
    }

    public void preview(long subjectId, long scanId,
                        @NonNull AuthRepository.Callback<JSONObject> callback) {
        request("GET", "/subjects/" + subjectId + "/scans/" + scanId + "/preview", null,
                12000, 200, "SUCCESS", callback);
    }

    public void graph(long subjectId, @NonNull AuthRepository.Callback<JSONObject> callback) {
        request("GET", "/subjects/" + subjectId + "/graph", null,
                12000, 200, "SUCCESS", callback);
    }

    public void studySessions(long subjectId, int page,
                              @NonNull AuthRepository.Callback<StudySessionsPageDto> callback) {
        auth.executeAuthorized("GET", "/subjects/" + subjectId + "/study-sessions?page=" + page + "&limit=100",
                null, response -> {
                    if (!response.is(200, "SUCCESS")) return AuthRepository.unexpected(response);
                    if (!(response.meta instanceof JSONObject) || response.objectData() == null) {
                        return AuthRepository.Result.fail("UNEXPECTED_RESPONSE", response.status, 0);
                    }
                    try {
                        return AuthRepository.Result.ok(StudySessionsPageDto.fromJson(
                                response.objectData(), (JSONObject) response.meta));
                    } catch (JSONException error) {
                        return AuthRepository.Result.fail("INVALID_RESPONSE", response.status, 0);
                    }
                }, callback);
    }

    public void scan(long subjectId, long scanId,
                     @NonNull AuthRepository.Callback<JSONObject> callback) {
        request("GET", "/subjects/" + subjectId + "/scans/" + scanId, null,
                12000, 200, "SUCCESS", callback);
    }

    public void deleteScan(long subjectId, long scanId,
                           @NonNull AuthRepository.Callback<Void> callback) {
        auth.executeAuthorized("DELETE", "/subjects/" + subjectId + "/scans/" + scanId,
                null, response -> response.is(200, "SUCCESS")
                        ? AuthRepository.Result.ok(null) : AuthRepository.unexpected(response), callback);
    }

    public void renameScan(long subjectId, long scanId, @NonNull String title,
                           @NonNull AuthRepository.Callback<JSONObject> callback) {
        try {
            JSONObject body = new JSONObject().put("document_title", title);
            request("PATCH", "/subjects/" + subjectId + "/scans/" + scanId, body,
                    12000, 200, "SUCCESS", callback);
        } catch (JSONException error) {
            callback.onResult(AuthRepository.Result.fail("INVALID_INPUT", 0, 0));
        }
    }

    public void layout(@NonNull JSONObject body,
                       @NonNull AuthRepository.Callback<JSONObject> callback) {
        request("POST", "/ai/graph/layout", body, 105000, 200, "SUCCESS", callback);
    }

    private void request(String method, String path, JSONObject body, int timeout,
                         int status, String code, AuthRepository.Callback<JSONObject> callback) {
        auth.executeAuthorized(method, path, body, timeout, response -> map(response, status, code), callback);
    }

    private static AuthRepository.Result<JSONObject> map(ApiResponse<Object> response,
                                                         int status, String code) {
        if (!response.is(status, code)) return AuthRepository.unexpected(response);
        JSONObject data = response.objectData();
        return data == null ? AuthRepository.Result.fail("UNEXPECTED_RESPONSE", response.status, 0)
                : AuthRepository.Result.ok(data);
    }
}
