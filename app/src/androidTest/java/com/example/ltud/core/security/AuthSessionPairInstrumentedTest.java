package com.example.ltud.core.security;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

@RunWith(AndroidJUnit4.class)
public class AuthSessionPairInstrumentedTest {
    @Test public void rotatingPairReplacesBothSecretsAndClearRemovesThem() {
        MemoryStore memory = new MemoryStore();
        TokenProtectorFake protector = new TokenProtectorFake();
        AuthSessionStore store = new AuthSessionStore(memory, protector);
        AuthSessionStore.SessionInfo user = new AuthSessionStore.SessionInfo(
                "user-1", "user@example.com", "User", "LOCAL");

        assertTrue(store.saveTokenPair(user,
                new AuthSessionStore.TokenPair("access-1", "refresh-1", Instant.ofEpochSecond(1), Instant.ofEpochSecond(2))));
        assertEquals("access-1", store.getTokenPair().accessToken);
        assertEquals("refresh-1", store.getTokenPair().refreshToken);
        assertTrue(store.saveTokenPair(user,
                new AuthSessionStore.TokenPair("access-2", "refresh-2", Instant.ofEpochSecond(3), Instant.ofEpochSecond(4))));
        AuthSessionStore.TokenPair current = store.getTokenPair();
        assertNotNull(current);
        assertEquals("access-2", current.accessToken);
        assertEquals("refresh-2", current.refreshToken);
        assertEquals(Instant.ofEpochSecond(3), current.accessExpiresAt);
        assertEquals(Instant.ofEpochSecond(4), current.refreshExpiresAt);
        assertFalse(memory.values.toString().contains("access-2"));
        assertFalse(memory.values.toString().contains("refresh-2"));

        store.clearSession();
        assertNull(store.getTokenPair());
        assertFalse(store.hasBoundCredential());
    }

    private static final class MemoryStore implements AuthSessionStore.KeyValueStore {
        final Map<String, String> values = new HashMap<>();
        @Nullable @Override public String getString(@NonNull String key) { return values.get(key); }
        @Override public boolean getBoolean(@NonNull String key, boolean fallback) { return fallback; }
        @Override public void putString(@NonNull String key, @Nullable String value) {
            values.put(key, value);
        }
        @Override public void putBoolean(@NonNull String key, boolean value) { }
        @Override public void removeAll() { values.clear(); }
    }

    private static final class TokenProtectorFake implements AuthSessionStore.TokenProtector {
        private final Map<String, String> encrypted = new HashMap<>();
        private int next;
        @Nullable @Override public AuthSessionStore.ProtectedPayload protect(@NonNull String raw) {
            String key = "cipher-" + ++next;
            encrypted.put(key, raw);
            return new AuthSessionStore.ProtectedPayload("iv", key);
        }
        @Nullable @Override public String unprotect(@NonNull AuthSessionStore.ProtectedPayload value) {
            return encrypted.get(value.cipherBase64);
        }
    }
}
