package com.example.ltud.data.repository;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.ltud.core.preferences.AppPreferences;
import com.example.ltud.data.remote.ApiResponse;
import com.example.ltud.data.remote.dto.UserProfileDto;

import org.json.JSONException;
import org.json.JSONObject;

/** Repository for authenticated user profile read/update (/users/me). */
public final class ProfileRepository {
    private final AuthRepository authRepository;
    private final AppPreferences appPreferences;

    public ProfileRepository(@NonNull Context context) {
        Context appContext = context.getApplicationContext();
        this.authRepository = AuthRepository.get(appContext);
        this.appPreferences = new AppPreferences(appContext);
    }

    public ProfileRepository(@NonNull AuthRepository authRepository,
                             @NonNull AppPreferences appPreferences) {
        this.authRepository = authRepository;
        this.appPreferences = appPreferences;
    }

    public void fetchProfile(@NonNull AuthRepository.Callback<UserProfileDto> callback) {
        authRepository.executeAuthorized("GET", "/users/me", null,
                response -> mapAndSyncProfile(response), callback);
    }

    public void updateProfile(@NonNull String fullName,
                              @Nullable String university,
                              @Nullable String major,
                              @Nullable String avatarUrl,
                              @NonNull AuthRepository.Callback<UserProfileDto> callback) {
        JSONObject payload = new JSONObject();
        try {
            payload.put("full_name", fullName.trim());
            payload.put("university", nullableTrim(university));
            payload.put("major", nullableTrim(major));
            if (isHttpUrl(avatarUrl)) {
                payload.put("avatar_url", avatarUrl.trim());
            }
        } catch (JSONException error) {
            callback.onResult(AuthRepository.Result.fail("INVALID_INPUT", 0, 0));
            return;
        }
        authRepository.executeAuthorized("PUT", "/users/me", payload,
                response -> mapAndSyncProfile(response), callback);
    }

    private AuthRepository.Result<UserProfileDto> mapAndSyncProfile(
            @NonNull ApiResponse<Object> response) throws JSONException {
        if (!response.is(200, "SUCCESS")) {
            return AuthRepository.unexpected(response);
        }
        JSONObject data = response.objectData();
        if (data == null) {
            return AuthRepository.Result.fail("UNEXPECTED_RESPONSE", response.status, 0);
        }
        UserProfileDto profile = UserProfileDto.fromJson(data);
        synchronized (authRepository.getSessionLock()) {
            String activeId = authRepository.getCurrentAccessUserId();
            if (profile.id.equals(activeId)) {
                appPreferences.syncAuthenticatedProfile(
                        profile.id,
                        profile.fullName,
                        profile.email,
                        profile.universityPresent,
                        profile.university,
                        profile.majorPresent,
                        profile.major
                );
                appPreferences.syncAuthenticatedAvatarUrl(
                        profile.avatarUrlPresent,
                        profile.avatarUrl
                );
            }
        }
        return AuthRepository.Result.ok(profile);
    }

    @NonNull
    private static Object nullableTrim(@Nullable String value) {
        if (value == null) {
            return JSONObject.NULL;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? JSONObject.NULL : trimmed;
    }

    private static boolean isHttpUrl(@Nullable String value) {
        if (value == null) {
            return false;
        }
        String trimmed = value.trim().toLowerCase();
        return trimmed.startsWith("http://") || trimmed.startsWith("https://");
    }
}
