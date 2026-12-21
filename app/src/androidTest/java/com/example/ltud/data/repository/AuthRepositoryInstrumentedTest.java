package com.example.ltud.data.repository;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.content.ContextWrapper;
import android.content.SharedPreferences;
import android.util.Base64;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.example.ltud.core.preferences.AppPreferences;
import com.example.ltud.core.security.AuthSessionStore;
import com.example.ltud.data.remote.ApiClient;
import com.example.ltud.feature.auth.AuthFlowState;

import com.example.ltud.data.remote.dto.ReviewOverviewDto;
import com.example.ltud.data.remote.dto.FlashcardDto;

import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

@RunWith(AndroidJUnit4.class)
public class AuthRepositoryInstrumentedTest {
    private static final byte[] TEST_WRAP_KEY = new byte[32];

    private static Cipher testWrapCipher() throws Exception {
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(TEST_WRAP_KEY, "AES"));
        return cipher;
    }

    private static Cipher testUnwrapCipher(TestContext context) throws Exception {
        String encodedIv = context.getSharedPreferences("learngraph_auth_session", Context.MODE_PRIVATE)
                .getString("wrap_iv", "");
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.DECRYPT_MODE, new SecretKeySpec(TEST_WRAP_KEY, "AES"),
                new GCMParameterSpec(128, Base64.decode(encodedIv, Base64.NO_WRAP)));
        return cipher;
    }

    @Test public void passwordAccountSwitchReplacesLockedBiometricVault() throws Exception {
        TestContext context = new TestContext();
        AuthSessionStore store = new AuthSessionStore(context, false);
        AuthSessionStore.SessionInfo first = new AuthSessionStore.SessionInfo(
                "user-1", "first@example.com", "First", "EMAIL");
        AuthRepository repository = repository(context, store, connection -> {
            String second = "{" + CREATED + "\"id\":\"user-2\",\"email\":\"second@example.com\","
                    + "\"full_name\":\"Second\",\"auth_provider\":\"EMAIL\"}";
            return reply(200, "LOGIN_SUCCESS", "{\"user\":" + second
                    + ",\"access_token\":\"second-access\",\"refresh_token\":\"second-refresh\","
                    + "\"token_type\":\"Bearer\",\"expires_in\":900,\"refresh_expires_in\":604800}");
        });
        try {
            assertTrue(store.saveTokenPair(first, new AuthSessionStore.TokenPair(
                    "first-access", "first-refresh", Instant.now().plusSeconds(900),
                    Instant.now().plusSeconds(604800))));
            assertTrue(store.enableBiometric(testWrapCipher()));
            store.lockBiometricForTest();
            assertNull(store.getTokenPair());
            assertTrue(AuthRepositoryInstrumentedTest.<Void>await(callback ->
                    repository.login("second@example.com", "password8", callback)).isSuccess());
            assertFalse(store.hasBiometricCredential());
            assertEquals("user-2", store.getTokenUser().userId);
            assertEquals("second-refresh", store.getTokenPair().refreshToken);
        } finally { store.clearSession(); }
    }

    @Test public void revokedBiometricRefreshClearsVaultAndPendingSession() throws Exception {
        TestContext context = new TestContext();
        AuthSessionStore store = new AuthSessionStore(context, false);
        AuthSessionStore.SessionInfo user = new AuthSessionStore.SessionInfo(
                "user-1", "first@example.com", "First", "EMAIL");
        AuthRepository repository = repository(context, store, connection ->
                reply(401, "TOKEN_REVOKED", "null"));
        try {
            assertTrue(store.saveTokenPair(user, new AuthSessionStore.TokenPair(
                    "first-access", "first-refresh", Instant.now().plusSeconds(900),
                    Instant.now().plusSeconds(604800))));
            assertTrue(store.enableBiometric(testWrapCipher()));
            store.lockBiometricForTest();
            assertNotNull(store.unlockBiometric(testUnwrapCipher(context)));
            assertNull(store.getTokenPair());
            assertFalse(await(repository::restoreBiometric).isSuccess());
            assertFalse(store.hasBiometricCredential());
            assertNull(store.getPendingBiometricPair());
            assertNull(store.getTokenPair());
        } finally { store.clearSession(); }
    }

    @Test public void duplicateBiometricRestoreSendsOnlyOneRefresh() throws Exception {
        TestContext context = new TestContext();
        AuthSessionStore store = new AuthSessionStore(context, false);
        AuthSessionStore.SessionInfo user = new AuthSessionStore.SessionInfo(
                "user-1", "first@example.com", "First", "EMAIL");
        CountDownLatch refreshStarted = new CountDownLatch(1);
        CountDownLatch releaseRefresh = new CountDownLatch(1);
        CountDownLatch firstFinished = new CountDownLatch(1);
        AtomicInteger refreshCount = new AtomicInteger();
        AtomicReference<AuthRepository.Result<Void>> firstResult = new AtomicReference<>();
        AuthRepository repository = repository(context, store, connection -> {
            refreshCount.incrementAndGet();
            refreshStarted.countDown();
            try { releaseRefresh.await(5, TimeUnit.SECONDS); }
            catch (InterruptedException error) { Thread.currentThread().interrupt(); }
            return reply(200, "TOKEN_REFRESHED", ROTATED);
        });
        try {
            assertTrue(store.saveTokenPair(user, new AuthSessionStore.TokenPair(
                    "first-access", "first-refresh", Instant.now().plusSeconds(900),
                    Instant.now().plusSeconds(604800))));
            assertTrue(store.enableBiometric(testWrapCipher()));
            store.lockBiometricForTest();
            assertNotNull(store.unlockBiometric(testUnwrapCipher(context)));
            AuthSessionStore.TokenPair firstPending = store.getPendingBiometricPair();
            repository.restoreBiometric(result -> { firstResult.set(result); firstFinished.countDown(); });
            assertTrue(refreshStarted.await(5, TimeUnit.SECONDS));
            assertNull(store.unlockBiometric(testUnwrapCipher(context)));
            assertSame(firstPending, store.getPendingBiometricPair());
            assertEquals("RESTORE_IN_PROGRESS", await(repository::restoreBiometric).code);
            releaseRefresh.countDown();
            assertTrue(firstFinished.await(5, TimeUnit.SECONDS));
            assertTrue(firstResult.get().isSuccess());
            assertEquals(1, refreshCount.get());
            assertEquals("new-refresh", store.getTokenPair().refreshToken);
        } finally {
            releaseRefresh.countDown();
            store.clearSession();
        }
    }

    private static final String CREATED = "\"created_at\":\"2023-11-14T22:13:20.000Z\",";
    private static final String USER = "{" + CREATED + "\"id\":\"user-1\",\"full_name\":\"Student\","
            + "\"email\":\"student@example.com\",\"auth_provider\":\"EMAIL\"}";
    private static final String LOGIN = "{\"user\":" + USER + ",\"access_token\":\"old-access\","
            + "\"refresh_token\":\"old-refresh\",\"token_type\":\"Bearer\","
            + "\"expires_in\":900,\"refresh_expires_in\":604800}";
    private static final String ROTATED = "{\"access_token\":\"new-access\","
            + "\"refresh_token\":\"new-refresh\",\"expires_in\":900,"
            + "\"refresh_expires_in\":604800}";

    @Test public void registrationSerializesOptionalUnicodeFieldsAndNulls() throws Exception {
        TestContext context = new TestContext();
        AuthSessionStore store = new AuthSessionStore(context);
        AtomicReference<JSONObject> sent = new AtomicReference<>();
        AuthRepository repository = repository(context, store, connection -> {
            try {
                sent.set(new JSONObject(connection.written.toString("UTF-8")));
            } catch (Exception error) { throw new AssertionError(error); }
            return reply(202, "OTP_SENT",
                    "{\"challenge_id\":\"challenge\",\"expires_in\":300,\"resend_after\":60}");
        });
        try {
            assertTrue(AuthRepositoryInstrumentedTest.<AuthRepository.Challenge>await(callback ->
                    repository.register("Student", " STUDENT@EXAMPLE.COM ", " pass word ",
                            "  Đại học Bách Khoa  ", "  Công nghệ thông tin  ", callback)).isSuccess());
            assertEquals("student@example.com", sent.get().getString("email"));
            assertEquals(" pass word ", sent.get().getString("password"));
            assertEquals("Đại học Bách Khoa", sent.get().getString("university"));
            assertEquals("Công nghệ thông tin", sent.get().getString("major"));

            assertTrue(AuthRepositoryInstrumentedTest.<AuthRepository.Challenge>await(callback ->
                    repository.register("Student", "student@example.com", "password8",
                            "  PTIT  ", " ", callback)).isSuccess());
            assertEquals("PTIT", sent.get().getString("university"));
            assertTrue(sent.get().isNull("major"));

            assertTrue(AuthRepositoryInstrumentedTest.<AuthRepository.Challenge>await(callback ->
                    repository.register("Student", "student@example.com", "password8",
                            " ", " CNTT ", callback)).isSuccess());
            assertTrue(sent.get().isNull("university"));
            assertEquals("CNTT", sent.get().getString("major"));

            assertTrue(AuthRepositoryInstrumentedTest.<AuthRepository.Challenge>await(callback ->
                    repository.register("Student", "student@example.com", "password8",
                            null, null, callback)).isSuccess());
            assertTrue(sent.get().isNull("university"));
            assertTrue(sent.get().isNull("major"));
            assertNull(store.getTokenPair());
        } finally { store.clearSession(); }
    }

    @Test public void loginAndMeKeepProfileFieldsScopedAndRespectNullAndMissing() throws Exception {
        TestContext context = new TestContext();
        AuthSessionStore store = new AuthSessionStore(context);
        AppPreferences preferences = new AppPreferences(context);
        AtomicInteger loginCount = new AtomicInteger();
        AtomicInteger meCount = new AtomicInteger();
        AuthRepository repository = repository(context, store, connection -> {
            String path = connection.getURL().getPath();
            if (path.endsWith("/login")) {
                int index = loginCount.incrementAndGet();
                String user = index == 1
                        ? "{" + CREATED + "\"id\":\"user-1\",\"full_name\":\"Student\","
                        + "\"university\":\"Đại học Bách Khoa\",\"major\":\"CNTT\"}"
                        : "{" + CREATED + "\"id\":\"user-2\",\"full_name\":\"Other\"}";
                return reply(200, "LOGIN_SUCCESS", "{\"user\":" + user
                        + ",\"access_token\":\"access\",\"refresh_token\":\"refresh\","
                        + "\"token_type\":\"Bearer\",\"expires_in\":900,"
                        + "\"refresh_expires_in\":604800}");
            }
            if (meCount.incrementAndGet() == 1) {
                return reply(200, "SUCCESS", "{\"user\":{" + CREATED + "\"id\":\"user-1\",\"full_name\":\"Student\","
                        + "\"university\":null}}");
            }
            return reply(200, "SUCCESS", "{\"user\":{" + CREATED + "\"id\":\"user-1\",\"full_name\":\"Student\"}}");
        });
        try {
            assertTrue(AuthRepositoryInstrumentedTest.<Void>await(callback ->
                    repository.login("first@example.com", "password8", callback)).isSuccess());
            assertEquals("CNTT • Đại học Bách Khoa",
                    com.example.ltud.feature.profile.ProfileDisplayHelper.formatCompactAffiliation(
                            preferences.getProfileSchoolMajor(""), ""));
            assertTrue(AuthRepositoryInstrumentedTest.<Void>await(repository::me).isSuccess());
            assertEquals("CNTT", preferences.getProfileSchoolMajor(""));
            assertTrue(AuthRepositoryInstrumentedTest.<Void>await(repository::me).isSuccess());
            assertEquals("CNTT", preferences.getProfileSchoolMajor(""));
            assertTrue(AuthRepositoryInstrumentedTest.<Void>await(callback ->
                    repository.login("second@example.com", "password8", callback)).isSuccess());
            assertEquals("", preferences.getProfileSchoolMajor(""));
        } finally { store.clearSession(); preferences.clearAuthenticatedProfile(); }
    }

    @Test public void registrationNeedsOtpAndDoesNotCreateSession() throws Exception {
        TestContext context = new TestContext();
        AuthSessionStore store = new AuthSessionStore(context);
        AuthRepository repository = repository(context, store, connection -> {
            String path = connection.getURL().getPath();
            if (path.endsWith("/register")) return reply(202, "OTP_SENT",
                    "{\"challenge_id\":\"challenge\",\"expires_in\":60,\"resend_after\":5}");
            if (path.endsWith("/otp/resend")) return reply(202, "OTP_SENT",
                    "{\"challenge_id\":\"new-challenge\",\"expires_in\":60,\"resend_after\":5}");
            if (!connection.written.toString().contains("new-challenge"))
                return reply(400, "OTP_INVALID", "null");
            return reply(201, "REGISTER_SUCCESS", "{\"user\":" + USER + "}");
        });
        try {
            AuthRepository.Result<AuthRepository.Challenge> start = await(callback ->
                    repository.register("Student", "STUDENT@EXAMPLE.COM", "password8",
                            null, null, callback));
            assertTrue(start.isSuccess());
            assertEquals("challenge", start.value.id);
            assertNull(store.getTokenPair());
            AuthFlowState flow = AuthFlowState.get();
            flow.begin(AuthFlowState.Purpose.REGISTER, start.value);
            AuthRepository.Result<Void> invalid = await(callback ->
                    repository.verifyRegistration(flow.challengeId(), "000000", callback));
            assertFalse(invalid.isSuccess());
            assertEquals("OTP_INVALID", invalid.code);
            AuthRepository.Result<AuthRepository.Challenge> resent = await(callback ->
                    repository.resend(flow.challengeId(), callback));
            assertTrue(resent.isSuccess());
            flow.replaceChallenge(resent.value);
            assertEquals("new-challenge", flow.challengeId());
            AuthRepository.Result<Void> verified = await(callback ->
                    repository.verifyRegistration(flow.challengeId(), "001234", callback));
            assertTrue(verified.isSuccess());
            assertNull(store.getTokenPair());
        } finally { AuthFlowState.get().clear(); store.clearSession(); }
    }

    @Test public void failedLoginDoesNotBindCredential() throws Exception {
        TestContext context = new TestContext();
        AuthSessionStore store = new AuthSessionStore(context);
        AuthRepository repository = repository(context, store, connection ->
                reply(401, "INVALID_CREDENTIALS", "null"));
        try {
            AuthRepository.Result<Void> result = await(callback ->
                    repository.login("student@example.com", "wrong-password", callback));
            assertFalse(result.isSuccess());
            assertEquals(401, result.status);
            assertEquals("INVALID_CREDENTIALS", result.code);
            assertNull(store.getTokenPair());
        } finally { store.clearSession(); }
    }

    @Test public void concurrentExpiredMeCallsRotateOnceAndLogoutClearsBothTokens() throws Exception {
        TestContext context = new TestContext();
        AuthSessionStore store = new AuthSessionStore(context);
        AtomicInteger refreshCount = new AtomicInteger();
        AuthRepository repository = repository(context, store, connection -> {
            String path = connection.getURL().getPath();
            if (path.endsWith("/login")) return reply(200, "LOGIN_SUCCESS", LOGIN);
            if (path.endsWith("/refresh")) {
                refreshCount.incrementAndGet();
                try { Thread.sleep(150); } catch (InterruptedException error) {
                    Thread.currentThread().interrupt();
                }
                return reply(200, "TOKEN_REFRESHED", ROTATED);
            }
            if (path.endsWith("/me")) {
                return "Bearer old-access".equals(connection.getRequestProperty("Authorization"))
                        ? reply(401, "TOKEN_EXPIRED", "null")
                        : reply(200, "SUCCESS", "{\"user\":" + USER + "}");
            }
            return reply(200, "LOGOUT_SUCCESS", "null");
        });
        try {
            assertTrue(AuthRepositoryInstrumentedTest.<Void>await(callback ->
                    repository.login("student@example.com", "password8",
                    callback)).isSuccess());
            CountDownLatch done = new CountDownLatch(2);
            AtomicReference<AuthRepository.Result<Void>> first = new AtomicReference<>();
            AtomicReference<AuthRepository.Result<Void>> second = new AtomicReference<>();
            repository.me(result -> { first.set(result); done.countDown(); });
            repository.me(result -> { second.set(result); done.countDown(); });
            assertTrue(done.await(10, TimeUnit.SECONDS));
            assertTrue(first.get().isSuccess());
            assertTrue(second.get().isSuccess());
            assertEquals(1, refreshCount.get());
            assertEquals("new-access", store.getTokenPair().accessToken);
            assertEquals("new-refresh", store.getTokenPair().refreshToken);
            assertTrue(await(repository::logout).isSuccess());
            assertNull(store.getTokenPair());
        } finally { store.clearSession(); }
    }

    @Test public void recoveryRequiresVerifiedGrantAndClearsPriorSession() throws Exception {
        TestContext context = new TestContext();
        AuthSessionStore store = new AuthSessionStore(context);
        AuthRepository repository = repository(context, store, connection -> {
            String path = connection.getURL().getPath();
            if (path.endsWith("/login")) return reply(200, "LOGIN_SUCCESS", LOGIN);
            if (path.endsWith("/forgot")) return reply(202, "PASSWORD_RESET_REQUESTED",
                    "{\"challenge_id\":\"recovery\",\"expires_in\":60,\"resend_after\":5}");
            if (path.endsWith("/verify")) return reply(200, "OTP_VERIFIED",
                    "{\"reset_token\":\"grant\",\"expires_in\":600}");
            return reply(200, "PASSWORD_RESET_SUCCESS", "null");
        });
        try {
            assertTrue(AuthRepositoryInstrumentedTest.<Void>await(callback ->
                    repository.login("student@example.com", "password8",
                    callback)).isSuccess());
            assertNotNull(store.getTokenPair());
            AuthRepository.Result<AuthRepository.Challenge> start = await(callback ->
                    repository.forgot("student@example.com", callback));
            assertEquals("recovery", start.value.id);
            AuthRepository.Result<AuthRepository.ResetGrant> grant = await(callback ->
                    repository.verifyRecovery(start.value.id, "001234", callback));
            assertEquals("grant", grant.value.token);
            assertTrue(AuthRepositoryInstrumentedTest.<Void>await(callback ->
                    repository.reset(grant.value.token, "password8",
                    callback)).isSuccess());
            assertNull(store.getTokenPair());
        } finally { store.clearSession(); }
    }

    @Test public void logoutDuringRefreshPreventsStaleSessionRestore() throws Exception {
        TestContext context = new TestContext();
        AuthSessionStore store = new AuthSessionStore(context);
        CountDownLatch refreshStarted = new CountDownLatch(1);
        CountDownLatch releaseRefresh = new CountDownLatch(1);
        AuthRepository repository = repository(context, store, connection -> {
            String path = connection.getURL().getPath();
            if (path.endsWith("/login")) return reply(200, "LOGIN_SUCCESS", LOGIN);
            if (path.endsWith("/refresh")) {
                refreshStarted.countDown();
                try { releaseRefresh.await(5, TimeUnit.SECONDS); }
                catch (InterruptedException error) { Thread.currentThread().interrupt(); }
                return reply(200, "TOKEN_REFRESHED", ROTATED);
            }
            if (path.endsWith("/me")) return reply(401, "TOKEN_EXPIRED", "null");
            return reply(200, "LOGOUT_SUCCESS", "null");
        });
        try {
            assertTrue(AuthRepositoryInstrumentedTest.<Void>await(callback ->
                    repository.login("student@example.com", "password8", callback)).isSuccess());
            CountDownLatch meDone = new CountDownLatch(1);
            repository.me(result -> meDone.countDown());
            assertTrue(refreshStarted.await(5, TimeUnit.SECONDS));
            assertTrue(await(repository::logout).isSuccess());
            assertNull(store.getTokenPair());
            releaseRefresh.countDown();
            assertTrue(meDone.await(5, TimeUnit.SECONDS));
            assertNull(store.getTokenPair());
        } finally {
            releaseRefresh.countDown();
            store.clearSession();
        }
    }

    @Test public void refreshRateLimitKeepsSessionAndPreventsImmediateRetry() throws Exception {
        TestContext context = new TestContext();
        AuthSessionStore store = new AuthSessionStore(context);
        AtomicInteger refreshCount = new AtomicInteger();
        AuthRepository repository = repository(context, store, connection -> {
            String path = connection.getURL().getPath();
            if (path.endsWith("/login")) return reply(200, "LOGIN_SUCCESS", LOGIN);
            if (path.endsWith("/me")) return reply(401, "TOKEN_EXPIRED", "null");
            refreshCount.incrementAndGet();
            return reply(429, "RATE_LIMITED", "null", "2");
        });
        try {
            assertTrue(AuthRepositoryInstrumentedTest.<Void>await(callback ->
                    repository.login("student@example.com", "password8", callback)).isSuccess());
            assertFalse(AuthRepositoryInstrumentedTest.<Void>await(repository::me).isSuccess());
            assertFalse(AuthRepositoryInstrumentedTest.<Void>await(repository::me).isSuccess());
            assertEquals(1, refreshCount.get());
            assertNotNull(store.getTokenPair());
        } finally { store.clearSession(); }
    }

    @Test public void malformedNestedAuthTimestampDoesNotSaveSession() throws Exception {
        TestContext context = new TestContext();
        AuthSessionStore store = new AuthSessionStore(context);
        AuthRepository repository = repository(context, store, connection -> reply(200,
                "LOGIN_SUCCESS", LOGIN.replace("2023-11-14T22:13:20.000Z", "not-a-date")));
        try {
            AuthRepository.Result<Void> result = await(callback ->
                    repository.login("student@example.com", "password8", callback));
            assertEquals("MALFORMED_RESPONSE", result.code);
            assertNull(store.getTokenPair());
        } finally { store.clearSession(); }
    }

    @Test public void scheduleAndCardChangesUseAccountEndpoints() throws Exception {
        TestContext context = new TestContext();
        AuthSessionStore store = new AuthSessionStore(context);
        AuthRepository auth = repository(context, store, connection -> {
            String path = connection.getURL().getPath();
            if (path.endsWith("/login")) {
                return reply(200, "LOGIN_SUCCESS", LOGIN);
            }
            try {
                JSONObject reminder = new JSONObject().put("enabled", true)
                        .put("time", "21:00").put("timezone", "Asia/Ho_Chi_Minh");
                JSONObject card = new JSONObject().put("id", 11).put("subject_id", 7)
                        .put("user_id", "student").put("difficulty", 3).put("is_suspended", false)
                        .put("ease_factor", 2.6).put("lapses", 1)
                        .put("interval_days", 0).put("repetitions", 0)
                        .put("subject_name", "Algorithms").put("node_title", "BFS")
                        .put("source_type", "AUTO_GRAPH").put("front", "Question").put("back", "Answer")
                        .put("last_reviewed_at", JSONObject.NULL)
                        .put("next_review_at", "2026-01-01T00:00:00.000Z")
                        .put("created_at", "2025-12-01T00:00:00.000Z")
                        .put("updated_at", "2025-12-01T00:00:00.000Z");
                if (path.endsWith("/reviews/overview")) {
                    JSONObject day = new JSONObject().put("date", "2026-01-02").put("count", 4);
                    return reply(200, "SUCCESS", new JSONObject().put("due_count", 8)
                            .put("due_cards", new org.json.JSONArray().put(card)).put("later_today", 2)
                            .put("upcoming", new org.json.JSONArray().put(day))
                            .put("reminder", reminder).toString());
                }
                if (path.endsWith("/reviews/reminder")) {
                    if ("PUT".equals(connection.getRequestMethod())) {
                        JSONObject sent = new JSONObject(connection.written.toString("UTF-8"));
                        assertEquals("08:00", sent.getString("time"));
                        assertEquals("Asia/Ho_Chi_Minh", sent.getString("timezone"));
                        assertFalse(sent.getBoolean("enabled"));
                        return reply(200, "SUCCESS", sent.toString());
                    }
                    return reply(200, "SUCCESS", reminder.toString());
                }
                assertTrue(path.endsWith("/flashcards/11"));
                if ("DELETE".equals(connection.getRequestMethod())) {
                    return reply(200, "SUCCESS", new JSONObject().put("id", 11).toString());
                }
                assertEquals("PATCH", connection.getRequestMethod());
                JSONObject sent = new JSONObject(connection.written.toString("UTF-8"));
                assertEquals(2, sent.length());
                assertEquals("New", sent.getString("front"));
                assertEquals("Answer", sent.getString("back"));
                return reply(200, "SUCCESS", card.put("front", "New").toString());
            } catch (Exception error) {
                throw new AssertionError(error);
            }
        });
        try {
            assertTrue(AuthRepositoryInstrumentedTest.<Void>await(callback ->
                    auth.login("student@example.com", "password8", callback)).isSuccess());
            FlashcardRepository cards = new FlashcardRepository(auth);
            AuthRepository.Result<ReviewOverviewDto> overview = await(cards::overview);
            assertEquals(8, overview.value.dueCount);
            assertEquals("BFS", overview.value.dueCards.get(0).nodeTitle);
            assertEquals(4, overview.value.upcoming.get(0).count);
            assertEquals("2026-01-02", overview.value.upcoming.get(0).date.toString());
            AuthRepository.Result<ReviewOverviewDto.Reminder> initial = await(cards::getReminder);
            assertTrue(initial.value.enabled);
            AuthRepository.Result<ReviewOverviewDto.Reminder> saved = await(callback ->
                    cards.saveReminder(false, "08:00", initial.value.zone.getId(), callback));
            assertFalse(saved.value.enabled);
            AuthRepository.Result<FlashcardDto> updated = await(callback ->
                    cards.updateFlashcard(11, "New", "Answer", callback));
            assertEquals("New", updated.value.front);
            AuthRepository.Result<Long> deleted = await(callback -> cards.deleteFlashcard(11, callback));
            assertEquals(Long.valueOf(11), deleted.value);
        } finally {
            store.clearSession();
        }
    }

    @Test public void reviewsUseServerInstantsAndRejectMissingSummaryTime() throws Exception {
        TestContext context = new TestContext();
        AuthSessionStore store = new AuthSessionStore(context);
        AtomicInteger submissions = new AtomicInteger();
        AuthRepository repository = repository(context, store, connection -> {
            if (connection.getURL().getPath().endsWith("/login")) {
                return reply(200, "LOGIN_SUCCESS", LOGIN);
            }
            try {
                JSONObject card = new JSONObject().put("id", 11).put("subject_id", 7)
                        .put("user_id", "student").put("difficulty", 3).put("is_suspended", false)
                        .put("ease_factor", 2.6).put("lapses", 1)
                        .put("front", "Question").put("back", "Answer")
                        .put("last_reviewed_at", "2023-11-14T22:13:20.000Z")
                        .put("next_review_at", "2023-12-05T22:13:20.123Z")
                        .put("created_at", "2023-11-14T22:13:20.000Z")
                        .put("updated_at", "2023-11-14T22:13:20.000Z")
                        .put("interval_days", 21).put("repetitions", 3);
                String path = connection.getURL().getPath();
                if (path.endsWith("/due")) {
                    String data = new org.json.JSONArray().put(card).toString();
                    if (connection.getURL().getQuery().contains("subject_id")) {
                        String query = connection.getURL().getQuery();
                        assertEquals(query.startsWith("page=1")
                                ? "page=1&limit=10&subject_id=7&include_later_today=true"
                                : "page=2&limit=10&subject_id=7", query);
                        JSONObject pagination = new JSONObject()
                                .put("has_next", true).put("total_items", 23);
                        JSONObject body = new JSONObject()
                                .put("success", true).put("code", "SUCCESS").put("message", "test")
                                .put("data", new org.json.JSONArray().put(card))
                                .put("errors", JSONObject.NULL)
                                .put("meta", new JSONObject().put("pagination", pagination));
                        return new Reply(200, body.toString(), null);
                    }
                    return reply(200, "SUCCESS", data);
                }
                if (path.endsWith("/flashcards")) {
                    JSONObject body = new JSONObject(connection.written.toString("UTF-8"));
                    assertEquals(3, body.length());
                    assertEquals(7, body.getInt("subject_id"));
                    assertEquals("Question", body.getString("front"));
                    assertEquals("Answer", body.getString("back"));
                    return reply(201, "CREATED", card.toString());
                }
                JSONObject sent = new JSONObject(connection.written.toString("UTF-8"));
                int submission = submissions.incrementAndGet();
                if (submission == 2) {
                    assertEquals(2, sent.length());
                    assertTrue(sent.getBoolean("include_later_today"));
                } else {
                    assertEquals(1, sent.length());
                }
                assertEquals(5, sent.getInt("quality"));
                JSONObject review = new JSONObject().put("quality", 5)
                        .put("previous_interval_days", 6).put("new_interval_days", 21)
                        .put("ease_factor", 2.6).put("repetitions", 3);
                if (submission <= 2) {
                    review.put("next_review_at", "2023-12-05T22:13:20.123Z");
                }
                return reply(200, "SUCCESS", new JSONObject().put("flashcard", card)
                        .put("review", review).toString());
            } catch (Exception error) { throw new AssertionError(error); }
        });
        try {
            assertTrue(AuthRepositoryInstrumentedTest.<Void>await(callback ->
                    repository.login("student@example.com", "password8", callback)).isSuccess());
            FlashcardRepository cards = new FlashcardRepository(repository);
            AuthRepository.Result<com.example.ltud.data.remote.dto.FlashcardDto> created =
                    await(callback -> cards.createFlashcard(7, "Question", "Answer", callback));
            assertTrue(created.isSuccess());
            assertEquals(3, created.value.difficulty);
            AuthRepository.Result<java.util.List<com.example.ltud.data.remote.dto.FlashcardDto>> due =
                    await(callback -> cards.listDueReviews(null, 20, callback));
            assertEquals(1, due.value.size());
            AuthRepository.Result<FlashcardDto.Page> duePage =
                    await(callback -> cards.listDueReviewPage(7L, 2, 10, callback));
            assertTrue(duePage.isSuccess());
            assertTrue(duePage.value.hasNext);
            assertEquals(23, duePage.value.totalItems);
            assertEquals(7L, duePage.value.cards.get(0).subjectId);
            AuthRepository.Result<FlashcardDto.Page> todayPage =
                    await(callback -> cards.listDueReviewPage(7L, 1, 10, true, callback));
            assertTrue(todayPage.isSuccess());
            assertEquals(23, todayPage.value.totalItems);
            AuthRepository.Result<FlashcardRepository.ReviewOutcome> result =
                    await(callback -> cards.submitReview(11, 5, callback));
            assertTrue(result.isSuccess());
            assertEquals(java.time.Instant.parse("2023-12-05T22:13:20.123Z"), result.value.nextReviewAt);
            assertEquals(result.value.nextReviewAt, result.value.flashcard.nextReviewAt);
            assertEquals(21, result.value.newIntervalDays);
            AuthRepository.Result<FlashcardRepository.ReviewOutcome> todayResult =
                    await(callback -> cards.submitReview(11, 5, true, callback));
            assertTrue(todayResult.isSuccess());
            assertEquals(result.value.nextReviewAt, todayResult.value.nextReviewAt);
            assertEquals(6, result.value.previousIntervalDays);
            assertEquals("MALFORMED_RESPONSE", AuthRepositoryInstrumentedTest
                    .<FlashcardRepository.ReviewOutcome>await(callback -> cards.submitReview(11, 5, callback)).code);
        } finally { store.clearSession(); }
    }

    private interface Invocation<T> { void invoke(AuthRepository.Callback<T> callback); }
    private static <T> AuthRepository.Result<T> await(Invocation<T> invocation) throws Exception {
        CountDownLatch done = new CountDownLatch(1);
        AtomicReference<AuthRepository.Result<T>> result = new AtomicReference<>();
        invocation.invoke(value -> { result.set(value); done.countDown(); });
        assertTrue(done.await(10, TimeUnit.SECONDS));
        return result.get();
    }

    private interface Responder { Reply respond(FakeConnection connection); }
    private static AuthRepository repository(TestContext context, AuthSessionStore store,
                                             Responder responder) {
        ApiClient client = new ApiClient(url -> new FakeConnection(url, responder));
        return new AuthRepository(client, store, new AppPreferences(context));
    }

    private static Reply reply(int status, String code, String data) {
        return reply(status, code, data, null);
    }
    private static Reply reply(int status, String code, String data, String retryAfter) {
        return new Reply(status, "{\"success\":" + (status < 400) + ",\"code\":\""
                + code + "\",\"message\":\"test\",\"data\":" + data
                + ",\"errors\":null,\"meta\":null}", retryAfter);
    }
    private static final class Reply {
        final int status;
        final byte[] body;
        final String retryAfter;
        Reply(int status, String body, String retryAfter) {
            this.status = status;
            this.body = body.getBytes(StandardCharsets.UTF_8);
            this.retryAfter = retryAfter;
        }
    }
    private static final class FakeConnection extends HttpURLConnection {
        private final Responder responder;
        private Reply reply;
        private final ByteArrayOutputStream written = new ByteArrayOutputStream();
        FakeConnection(URL url, Responder responder) { super(url); this.responder = responder; }
        private Reply response() {
            if (reply == null) reply = responder.respond(this);
            return reply;
        }
        @Override public void disconnect() { }
        @Override public boolean usingProxy() { return false; }
        @Override public void connect() { }
        @Override public int getResponseCode() { return response().status; }
        @Override public InputStream getInputStream() {
            return new ByteArrayInputStream(response().body);
        }
        @Override public InputStream getErrorStream() {
            return new ByteArrayInputStream(response().body);
        }
        @Override public OutputStream getOutputStream() { return written; }
        @Override public String getHeaderField(String name) {
            return "Retry-After".equals(name) ? response().retryAfter : null;
        }
    }

    private static final class TestContext extends ContextWrapper {
        private final String suffix = "auth_api_test_" + System.nanoTime();
        TestContext() { super(InstrumentationRegistry.getInstrumentation().getTargetContext()); }
        @Override public Context getApplicationContext() { return this; }
        @Override public SharedPreferences getSharedPreferences(String name, int mode) {
            return super.getSharedPreferences(suffix + name, mode);
        }
    }
}
