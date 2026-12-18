package com.example.ltud.data.repository;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.ltud.core.preferences.AppPreferences;
import com.example.ltud.core.security.AuthSessionStore;
import com.example.ltud.data.remote.ApiClient;
import com.example.ltud.data.remote.ApiResponse;
import com.example.ltud.data.remote.dto.UserProfileDto;

import org.json.JSONException;
import org.json.JSONObject;
import java.io.IOException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Repository for authenticated user profile read/update (/users/me). */
public final class ProfileRepository {
    private final AuthRepository authRepository;
    private final AppPreferences appPreferences;
    private final ApiClient guestClient = new ApiClient();
    private static final ExecutorService GUEST_EXECUTOR = Executors.newSingleThreadExecutor();
    private final Handler main = new Handler(Looper.getMainLooper());
    @Nullable private final AuthSessionStore guestSession;

    public ProfileRepository(@NonNull Context context) {
        Context appContext = context.getApplicationContext();
        this.authRepository = AuthRepository.get(appContext);
        this.appPreferences = new AppPreferences(appContext);
        this.guestSession = new AuthSessionStore(appContext);
    }

    public ProfileRepository(@NonNull AuthRepository authRepository,
                             @NonNull AppPreferences appPreferences) {
        this.authRepository = authRepository;
        this.appPreferences = appPreferences;
        this.guestSession = null;
    }

    public void fetchGuestProfile(@NonNull AuthRepository.Callback<UserProfileDto> callback) {
        guestRequest("GET", null, callback);
    }

    public void updateGuestProfile(@NonNull String name, @Nullable String university,
                                   @Nullable String major,
                                   @NonNull AuthRepository.Callback<UserProfileDto> callback) {
        JSONObject payload = new JSONObject();
        try {
            payload.put("full_name", name.trim());
            payload.put("university", nullableTrim(university));
            payload.put("major", nullableTrim(major));
        } catch (JSONException error) {
            callback.onResult(AuthRepository.Result.fail("INVALID_INPUT", 0, 0));
            return;
        }
        guestRequest("PATCH", payload, callback);
    }

    public void deleteGuestProfile(@NonNull AuthRepository.Callback<Void> callback) {
        GUEST_EXECUTOR.execute(() -> {
            AuthRepository.Result<Void> result;
            AuthSessionStore.GuestCredential credential = guestSession == null
                    ? null : guestSession.getOrCreateGuestCredential();
            if (credential == null) result = AuthRepository.Result.fail("LOCAL_CREDENTIAL_ERROR", 0, 0);
            else try {
                ApiResponse<Object> response = guestClient.call("DELETE", "/users/" + credential.id,
                        null, null, credential.token);
                if (response.is(200, "SUCCESS") || response.status == 404) {
                    guestSession.clearGuestCredential();
                    result = AuthRepository.Result.ok(null);
                } else result = AuthRepository.unexpected(response);
            } catch (IOException error) {
                result = AuthRepository.Result.fail("NETWORK_ERROR", 0, 0);
            }
            AuthRepository.Result<Void> delivered = result;
            main.post(() -> callback.onResult(delivered));
        });
    }

    private void guestRequest(String method, @Nullable JSONObject payload,
                              @NonNull AuthRepository.Callback<UserProfileDto> callback) {
        GUEST_EXECUTOR.execute(() -> {
            AuthRepository.Result<UserProfileDto> result;
            AuthSessionStore.GuestCredential credential = guestSession == null
                    ? null : guestSession.getOrCreateGuestCredential();
            if (credential == null) result = AuthRepository.Result.fail("LOCAL_CREDENTIAL_ERROR", 0, 0);
            else try {
                String path = "/users/" + credential.id;
                ApiResponse<Object> response = guestClient.call(method, path, payload, null,
                        credential.token);
                if (response.status == 404) {
                    JSONObject create = new JSONObject().put("id", credential.id)
                            .put("full_name", appPreferences.getProfileName(AppPreferences.GUEST_DISPLAY_NAME));
                    String schoolMajor = appPreferences.getProfileSchoolMajor("");
                    if (!schoolMajor.trim().isEmpty()) create.put("university", schoolMajor.trim());
                    response = guestClient.call("POST", "/users", create, null, credential.token);
                    if ("PATCH".equals(method) && (response.is(200, "SUCCESS")
                            || response.is(201, "CREATED"))) {
                        response = guestClient.call("PATCH", path, payload, null, credential.token);
                    }
                }
                if ((response.is(200, "SUCCESS") || response.is(201, "CREATED"))
                        && response.objectData() != null) {
                    UserProfileDto profile = UserProfileDto.fromJson(response.objectData());
                    if (!credential.id.equals(profile.id)) throw new JSONException("Unexpected guest ID");
                    if (appPreferences.isGuestSelected()) {
                        appPreferences.syncGuestProfile(profile.fullName,
                                profile.university, profile.major);
                    }
                    result = AuthRepository.Result.ok(profile);
                } else result = AuthRepository.unexpected(response);
            } catch (IOException error) {
                result = AuthRepository.Result.fail("NETWORK_ERROR", 0, 0);
            } catch (JSONException error) {
                result = AuthRepository.Result.fail("MALFORMED_RESPONSE", 0, 0);
            }
            AuthRepository.Result<UserProfileDto> delivered = result;
            main.post(() -> callback.onResult(delivered));
        });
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
