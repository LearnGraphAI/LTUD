package com.example.ltud.data.repository;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.VisibleForTesting;

import com.example.ltud.core.preferences.AppPreferences;
import com.example.ltud.core.security.AuthSessionStore;
import com.example.ltud.data.remote.dto.UserProfileDto;
import com.example.ltud.data.remote.ApiClient;
import com.example.ltud.data.remote.ApiClient.MalformedResponseException;
import com.example.ltud.data.remote.ApiResponse;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;
import java.time.Instant;
import java.util.Locale;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import java.util.Iterator;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;

/** Async authentication boundary; public requests never receive credentials. */
public final class AuthRepository {
    public static final String FIELD_FULL_NAME = "full_name";
    public static final String FIELD_EMAIL = "email";
    public static final String FIELD_PASSWORD = "password";
    public static final String FIELD_UNIVERSITY = "university";
    public static final String FIELD_MAJOR = "major";
    public static final String FIELD_OTP = "otp";
    public static final String FIELD_NEW_PASSWORD = "new_password";
    public static final String ERROR_OTP_ATTEMPTS_EXCEEDED = "OTP_ATTEMPTS_EXCEEDED";
    private static final String TAG = "LearnGraphAuth";
    public interface Callback<T> { void onResult(Result<T> result); }
    public interface AuthorizedMapper<T> {
        Result<T> map(ApiResponse<Object> response) throws JSONException;
    }

    public static final class Result<T> {
        @Nullable public final T value;
        @Nullable public final String code;
        public final int status;
        public final int retryAfterSeconds;
        @NonNull private final Set<String> fields;

        private Result(@Nullable T value, @Nullable String code, int status, int retryAfterSeconds,
                       @NonNull Set<String> fields) {
            this.value = value;
            this.code = code;
            this.status = status;
            this.retryAfterSeconds = retryAfterSeconds;
            this.fields = fields;
        }
        public boolean isSuccess() { return code == null; }
        public boolean hasFieldError(String field) { return fields.contains(field); }
        public static <T> Result<T> ok(@Nullable T value) {
            return new Result<>(value, null, 0, 0, Collections.emptySet());
        }
        public static <T> Result<T> fail(String code, int status, int retryAfter) {
            return new Result<>(null, code, status, retryAfter, Collections.emptySet());
        }
    }

    public static final class Challenge {
        @NonNull public final String id;
        public final int expiresIn;
        public final int resendAfter;
        Challenge(String id, int expiresIn, int resendAfter) {
            this.id = id;
            this.expiresIn = expiresIn;
            this.resendAfter = resendAfter;
        }
    }

    public static final class ResetGrant {
        @NonNull public final String token;
        public final int expiresIn;
        ResetGrant(String token, int expiresIn) {
            this.token = token;
            this.expiresIn = expiresIn;
        }
    }

    private interface Operation<T> { Result<T> run() throws IOException, JSONException; }
    private static volatile AuthRepository instance;
    private final ApiClient client;
    private final ExecutorService executor = Executors.newFixedThreadPool(3);
    private final Handler main = new Handler(Looper.getMainLooper());
    private final AuthSessionStore session;
    private final AppPreferences preferences;
    private final Object sessionLock = new Object();
    private long generation;
    @Nullable private CompletableFuture<Boolean> refreshFlight;
    @Nullable private Object biometricRestoreFlight;
    private long refreshRetryAt;

    private AuthRepository(Context context) {
        this(new ApiClient(), new AuthSessionStore(context), new AppPreferences(context));
    }

    @VisibleForTesting
    public AuthRepository(ApiClient client, AuthSessionStore session, AppPreferences preferences) {
        this.client = client;
        this.session = session;
        this.preferences = preferences;
    }

    public static AuthRepository get(Context context) {
        if (instance == null) synchronized (AuthRepository.class) {
            if (instance == null) instance = new AuthRepository(context.getApplicationContext());
        }
        return instance;
    }

    private <T> void execute(Operation<T> operation, Callback<T> callback) {
        executor.execute(() -> {
            Result<T> result;
            try { result = operation.run(); }
            catch (MalformedResponseException | JSONException error) {
                Log.e(TAG, "API response parsing failed exception="
                        + error.getClass().getSimpleName() + " detail=" + error.getMessage(), error);
                result = Result.fail("MALFORMED_RESPONSE", 0, 0);
            } catch (IOException error) {
                Log.e(TAG, "API request failed exception=" + error.getClass().getSimpleName()
                        + " detail=" + error.getMessage(), error);
                result = Result.fail("NETWORK_ERROR", 0, 0);
            }
            Result<T> delivered = result;
            main.post(() -> callback.onResult(delivered));
        });
    }

    private static String email(String input) { return input.trim().toLowerCase(Locale.ROOT); }
    @Nullable private static String optionalProfileField(@Nullable String input) {
        if (input == null) return null;
        String trimmed = input.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
    private static JSONObject body(String key, String value) throws JSONException {
        return new JSONObject().put(key, value);
    }
    public static <T> Result<T> unexpected(ApiResponse<Object> response) {
        Set<String> fields = new HashSet<>();
        if (response.status == 422 && "VALIDATION_ERROR".equals(response.code)
                && response.errors instanceof JSONObject) {
            Iterator<String> keys = ((JSONObject) response.errors).keys();
            while (keys.hasNext()) fields.add(keys.next());
        }
        int retryAfter = response.status == 429 && response.retryAfterSeconds == 0
                ? 30 : response.retryAfterSeconds;
        return new Result<>(null,
                response.code == null ? "UNEXPECTED_RESPONSE" : response.code,
                response.status, retryAfter, Collections.unmodifiableSet(fields));
    }
    private static Challenge challenge(ApiResponse<Object> response) throws JSONException {
        JSONObject data = response.objectData();
        if (data == null) throw new JSONException("Missing challenge");
        String id = data.optString("challenge_id", "");
        int expires = data.optInt("expires_in", -1);
        int resend = data.optInt("resend_after", -1);
        if (id.isEmpty() || expires <= 0 || resend < 0) throw new JSONException("Invalid challenge");
        return new Challenge(id, expires, resend);
    }

    public void register(String name, String email, String password,
                         @Nullable String university, @Nullable String major,
                         Callback<Challenge> callback) {
        execute(() -> {
            String normalizedUniversity = optionalProfileField(university);
            String normalizedMajor = optionalProfileField(major);
            ApiResponse<Object> response = client.call("POST", "/auth/register", new JSONObject()
                    .put(FIELD_FULL_NAME, name).put(FIELD_EMAIL, email(email))
                    .put(FIELD_PASSWORD, password)
                    .put(FIELD_UNIVERSITY, normalizedUniversity == null
                            ? JSONObject.NULL : normalizedUniversity)
                    .put(FIELD_MAJOR, normalizedMajor == null
                            ? JSONObject.NULL : normalizedMajor), null);
            return response.is(202, "OTP_SENT") ? Result.ok(challenge(response)) : unexpected(response);
        }, callback);
    }

    public void verifyRegistration(String challengeId, String otp, Callback<Void> callback) {
        execute(() -> {
            ApiResponse<Object> response = client.call("POST", "/auth/register/verify",
                    new JSONObject().put("challenge_id", challengeId).put(FIELD_OTP, otp), null);
            if (!response.is(201, "REGISTER_SUCCESS")) return unexpected(response);
            JSONObject data = response.objectData();
            if (data == null || data.optJSONObject("user") == null)
                return Result.fail("UNEXPECTED_RESPONSE", response.status, 0);
            userInfo(data.getJSONObject("user"));
            return Result.ok(null);
        }, callback);
    }

    public void resend(String challengeId, Callback<Challenge> callback) {
        execute(() -> {
            ApiResponse<Object> response = client.call("POST", "/auth/otp/resend",
                    body("challenge_id", challengeId), null);
            return response.is(202, "OTP_SENT") ? Result.ok(challenge(response)) : unexpected(response);
        }, callback);
    }

    public void forgot(String email, Callback<Challenge> callback) {
        execute(() -> {
            ApiResponse<Object> response = client.call("POST", "/auth/password/forgot",
                    body(FIELD_EMAIL, email(email)), null);
            return response.is(202, "PASSWORD_RESET_REQUESTED")
                    ? Result.ok(challenge(response)) : unexpected(response);
        }, callback);
    }

    public void verifyRecovery(String challengeId, String otp, Callback<ResetGrant> callback) {
        execute(() -> {
            ApiResponse<Object> response = client.call("POST", "/auth/password/verify",
                    new JSONObject().put("challenge_id", challengeId).put(FIELD_OTP, otp), null);
            if (!response.is(200, "OTP_VERIFIED")) return unexpected(response);
            JSONObject data = response.objectData();
            if (data == null || data.optString("reset_token", "").isEmpty()
                    || data.optInt("expires_in", 0) <= 0)
                return Result.fail("UNEXPECTED_RESPONSE", response.status, 0);
            return Result.ok(new ResetGrant(data.getString("reset_token"), data.getInt("expires_in")));
        }, callback);
    }

    public void reset(String resetToken, String newPassword, Callback<Void> callback) {
        execute(() -> {
            ApiResponse<Object> response = client.call("POST", "/auth/password/reset",
                    new JSONObject().put("reset_token", resetToken)
                            .put(FIELD_NEW_PASSWORD, newPassword), null);
            if (!response.is(200, "PASSWORD_RESET_SUCCESS")) return unexpected(response);
            signOutLocal();
            return Result.ok(null);
        }, callback);
    }

    public void login(String email, String password, Callback<Void> callback) {
        execute(() -> {
            long started;
            synchronized (sessionLock) { started = generation; }
            ApiResponse<Object> response = client.call("POST", "/auth/login",
                    new JSONObject().put(FIELD_EMAIL, email(email)).put(FIELD_PASSWORD, password), null);
            if (!response.is(200, "LOGIN_SUCCESS")) return unexpected(response);
            JSONObject data = response.objectData();
            if (data == null) return Result.fail("UNEXPECTED_RESPONSE", response.status, 0);
            JSONObject user = data.optJSONObject("user");
            if (user == null || user.optString("id", "").isEmpty()
                    || data.optString("access_token", "").isEmpty()
                    || data.optString("refresh_token", "").isEmpty()
                    || !"Bearer".equals(data.optString("token_type", "")))
                return Result.fail("UNEXPECTED_RESPONSE", response.status, 0);
            int accessTtl = data.optInt("expires_in", 900);
            int refreshTtl = data.optInt("refresh_expires_in", 604800);
            if (accessTtl <= 0 || refreshTtl <= 0)
                return Result.fail("UNEXPECTED_RESPONSE", response.status, 0);
            AuthSessionStore.SessionInfo info = userInfo(user);
            Instant now = Instant.now();
            AuthSessionStore.TokenPair pair = new AuthSessionStore.TokenPair(
                    data.getString("access_token"), data.getString("refresh_token"),
                    now.plusSeconds(accessTtl), now.plusSeconds(refreshTtl));
            synchronized (sessionLock) {
                if (started != generation) return Result.fail("SESSION_CHANGED", 0, 0);
                session.clearSession();
                biometricRestoreFlight = null;
                if (!session.saveTokenPair(info, pair)) return Result.fail("STORAGE_ERROR", 0, 0);
                generation++;
                refreshRetryAt = 0;
                preferences.clearSession();
                preferences.syncAuthenticatedProfile(info.userId,
                        optionalString(user, "full_name"), optionalString(user, "email"),
                        user.has("university"), optionalString(user, "university"),
                        user.has("major"), optionalString(user, "major"));
            }
            return Result.ok(null);
        }, callback);
    }

    private static AuthSessionStore.SessionInfo userInfo(JSONObject user) throws JSONException {
        UserProfileDto profile = UserProfileDto.fromJson(user);
        return new AuthSessionStore.SessionInfo(profile.id,
                valueOrEmpty(optionalString(user, "email")),
                valueOrEmpty(optionalString(user, "full_name")),
                valueOrEmpty(optionalString(user, "auth_provider")));
    }

    @Nullable private static String optionalString(JSONObject object, String key) {
        return !object.has(key) || object.isNull(key) ? null : object.optString(key, null);
    }

    private static String valueOrEmpty(@Nullable String value) {
        return value == null ? "" : value;
    }

    private boolean refreshIfCurrent(String failedAccess) throws IOException, JSONException {
        AuthSessionStore.TokenPair snapshot;
        AuthSessionStore.SessionInfo user;
        long started;
        CompletableFuture<Boolean> flight;
        boolean owner;
        synchronized (sessionLock) {
            snapshot = session.getTokenPair();
            user = session.getTokenUser();
            if (snapshot == null || user == null) return false;
            if (!snapshot.accessToken.equals(failedAccess)) return true;
            if (refreshFlight == null && SystemClock.elapsedRealtime() < refreshRetryAt)
                return false;
            started = generation;
            owner = refreshFlight == null;
            if (owner) refreshFlight = new CompletableFuture<>();
            flight = refreshFlight;
        }
        if (!owner) {
            try { return flight.get(); }
            catch (InterruptedException error) {
                Thread.currentThread().interrupt();
                throw new IOException("Interrupted while awaiting refresh", error);
            } catch (ExecutionException error) {
                throw new IOException("Shared refresh failed", error.getCause());
            }
        }
        try {
            ApiResponse<Object> response = client.call("POST", "/auth/refresh", null,
                    snapshot.refreshToken);
            boolean success = false;
            synchronized (sessionLock) {
                if (started == generation) {
                    if (response.is(200, "TOKEN_REFRESHED")) {
                        refreshRetryAt = 0;
                        JSONObject data = response.objectData();
                        if (data != null && !data.optString("access_token", "").isEmpty()
                                && !data.optString("refresh_token", "").isEmpty()
                                && data.optInt("expires_in", 900) > 0
                                && data.optInt("refresh_expires_in", 604800) > 0) {
                            Instant now = Instant.now();
                            success = session.saveTokenPair(user, new AuthSessionStore.TokenPair(
                                    data.getString("access_token"), data.getString("refresh_token"),
                                    now.plusSeconds(data.optInt("expires_in", 900)),
                                    now.plusSeconds(data.optInt("refresh_expires_in", 604800))));
                        }
                        // A successful rotation with unusable data cannot safely reuse the old token.
                        if (!success) signOutLocalLocked();
                    } else if (response.status == 401 && ("TOKEN_EXPIRED".equals(response.code)
                            || "TOKEN_REVOKED".equals(response.code)
                            || "UNAUTHORIZED".equals(response.code))) {
                        signOutLocalLocked();
                    } else if (response.status == 429) {
                        refreshRetryAt = SystemClock.elapsedRealtime()
                                + (response.retryAfterSeconds > 0
                                ? response.retryAfterSeconds : 30) * 1000L;
                    }
                }
            }
            flight.complete(success);
            return success;
        } catch (IOException | JSONException error) {
            flight.completeExceptionally(error);
            throw error;
        } finally {
            synchronized (sessionLock) {
                if (refreshFlight == flight) refreshFlight = null;
            }
        }
    }

    public void refresh(Callback<Void> callback) {
        execute(() -> {
            AuthSessionStore.TokenPair pair = session.getTokenPair();
            if (pair == null) return Result.fail("UNAUTHORIZED", 401, 0);
            return refreshIfCurrent(pair.accessToken) ? Result.ok(null)
                    : Result.fail("REFRESH_FAILED", 0, 0);
        }, callback);
    }

    public void restoreBiometric(Callback<Void> callback) {
        execute(() -> {
            AuthSessionStore.TokenPair pending;
            AuthSessionStore.SessionInfo user;
            long started;
            Object flight = new Object();
            synchronized (sessionLock) {
                pending = session.getPendingBiometricPair();
                user = session.getPendingBiometricUser();
                started = generation;
                if (pending == null || user == null) return Result.fail("UNAUTHORIZED", 401, 0);
                if (biometricRestoreFlight != null) return Result.fail("RESTORE_IN_PROGRESS", 0, 0);
                biometricRestoreFlight = flight;
            }
            try {
                ApiResponse<Object> response = client.call("POST", "/auth/refresh", null,
                        pending.refreshToken);
                synchronized (sessionLock) {
                    if (started != generation || pending != session.getPendingBiometricPair())
                        return Result.fail("SESSION_CHANGED", 0, 0);
                    if (!response.is(200, "TOKEN_REFRESHED")) {
                        if (response.status == 401) signOutLocalLocked();
                        return unexpected(response);
                    }
                    JSONObject data = response.objectData();
                    if (data == null || data.optString("access_token", "").isEmpty()
                            || data.optString("refresh_token", "").isEmpty()
                            || data.optInt("expires_in", 0) <= 0
                            || data.optInt("refresh_expires_in", 0) <= 0) {
                        signOutLocalLocked();
                        return Result.fail("UNEXPECTED_RESPONSE", response.status, 0);
                    }
                    Instant now = Instant.now();
                    boolean saved = session.saveTokenPair(user, new AuthSessionStore.TokenPair(
                            data.getString("access_token"), data.getString("refresh_token"),
                            now.plusSeconds(data.getInt("expires_in")),
                            now.plusSeconds(data.getInt("refresh_expires_in"))));
                    if (!saved) {
                        signOutLocalLocked();
                        return Result.fail("STORAGE_ERROR", 0, 0);
                    }
                    generation++;
                    return Result.ok(null);
                }
            } finally {
                synchronized (sessionLock) {
                    if (biometricRestoreFlight == flight) biometricRestoreFlight = null;
                    if (pending == session.getPendingBiometricPair())
                        session.discardPendingBiometricPair();
                }
            }
        }, callback);
    }

    public <T> void executeAuthorized(@NonNull String method, @NonNull String path,
                                      @Nullable JSONObject body, @NonNull AuthorizedMapper<T> mapper,
                                      @NonNull Callback<T> callback) {
        executeAuthorized(method, path, body, 12000, mapper, callback);
    }

    public <T> void executeAuthorized(@NonNull String method, @NonNull String path,
                                      @Nullable JSONObject body, int readTimeoutMs,
                                      @NonNull AuthorizedMapper<T> mapper,
                                      @NonNull Callback<T> callback) {
        execute(() -> callAuthorized(method, path, body, readTimeoutMs, mapper), callback);
    }

    private <T> Result<T> callAuthorized(@NonNull String method, @NonNull String path,
                                         @Nullable JSONObject body, int readTimeoutMs,
                                         @NonNull AuthorizedMapper<T> mapper)
            throws IOException, JSONException {
        AuthSessionStore.TokenPair pair = session.getTokenPair();
        if (pair == null) return Result.fail("UNAUTHORIZED", 401, 0);
        boolean refreshed = false;
        if (!Instant.now().isBefore(pair.accessExpiresAt)) {
            if (!refreshIfCurrent(pair.accessToken))
                return Result.fail("REFRESH_FAILED", 0, 0);
            refreshed = true;
            pair = session.getTokenPair();
            if (pair == null) return Result.fail("UNAUTHORIZED", 401, 0);
        }
        ApiResponse<Object> response = client.call(method, path, body, pair.accessToken, readTimeoutMs);
        if (!refreshed && response.status == 401 && "TOKEN_EXPIRED".equals(response.code)
                && refreshIfCurrent(pair.accessToken)) {
            pair = session.getTokenPair();
            if (pair == null) return Result.fail("UNAUTHORIZED", 401, 0);
            response = client.call(method, path, body, pair.accessToken, readTimeoutMs);
        }
        if (response.status == 401 && ("TOKEN_REVOKED".equals(response.code)
                || "UNAUTHORIZED".equals(response.code))) {
            synchronized (sessionLock) {
                AuthSessionStore.TokenPair current = session.getTokenPair();
                if (current != null && current.accessToken.equals(pair.accessToken))
                    signOutLocalLocked();
            }
        }
        return mapper.map(response);
    }

    public Object getSessionLock() { return sessionLock; }

    @Nullable
    public String getCurrentAccessUserId() {
        AuthSessionStore.SessionInfo info = session.getTokenUser();
        return info == null ? null : info.userId;
    }

    public void me(Callback<Void> callback) {
        executeAuthorized("GET", "/auth/me", null, response -> {
            if (!response.is(200, "SUCCESS")) return unexpected(response);
            JSONObject data = response.objectData();
            JSONObject user = data == null ? null : data.optJSONObject("user");
            if (user == null) return Result.fail("UNEXPECTED_RESPONSE", response.status, 0);
            AuthSessionStore.SessionInfo info = userInfo(user);
            synchronized (sessionLock) {
                AuthSessionStore.SessionInfo current = session.getTokenUser();
                if (current == null || !current.userId.equals(info.userId))
                    return Result.fail("SESSION_CHANGED", 0, 0);
                preferences.syncAuthenticatedProfile(info.userId,
                        optionalString(user, "full_name"), optionalString(user, "email"),
                        user.has("university"), optionalString(user, "university"),
                        user.has("major"), optionalString(user, "major"));
            }
            return Result.ok(null);
        }, callback);
    }

    public void logout(Callback<Void> callback) {
        AuthSessionStore.TokenPair pair;
        synchronized (sessionLock) {
            pair = session.getTokenPair();
            signOutLocalLocked();
        }
        if (pair == null) { main.post(() -> callback.onResult(Result.ok(null))); return; }
        execute(() -> {
            ApiResponse<Object> response = client.call("POST", "/auth/logout", null, pair.accessToken);
            return response.is(200, "LOGOUT_SUCCESS") ? Result.ok(null) : unexpected(response);
        }, callback);
    }

    public void signOutLocal() {
        synchronized (sessionLock) { signOutLocalLocked(); }
    }

    private void signOutLocalLocked() {
        generation++;
        refreshRetryAt = 0;
        biometricRestoreFlight = null;
        session.clearSession();
        preferences.clearSession();
        preferences.clearAuthenticatedProfile();
    }

    public boolean hasSession() { return session.getTokenPair() != null; }
}
