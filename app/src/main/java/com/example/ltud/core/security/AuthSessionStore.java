package com.example.ltud.core.security;

import android.content.Context;
import android.content.SharedPreferences;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Objects;
import java.security.KeyStore;
import java.security.MessageDigest;
import java.security.SecureRandom;
import org.json.JSONException;
import org.json.JSONObject;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

/**
 * Stores authenticated session metadata and Keystore-encrypted session tokens.
 * <p>
 * Security invariant: never stores plaintext passwords or raw biometric data, and never
 * marks a biometric session as valid unless an authenticated backend token is bound.
 */
public final class AuthSessionStore {

    private static final String PREFS_NAME = "learngraph_auth_session";
    private static final String KEYSTORE_PROVIDER = "AndroidKeyStore";
    private static final String KEY_ALIAS = "learngraph_session_aes_key";
    private static final String TRANSFORMATION = "AES/GCM/NoPadding";
    private static final int GCM_TAG_LENGTH_BITS = 128;

    private static final String KEY_USER_ID = "auth_user_id";
    private static final String KEY_EMAIL = "auth_email";
    private static final String KEY_DISPLAY_NAME = "auth_display_name";
    private static final String KEY_PROVIDER = "auth_provider";
    private static final String KEY_ENCRYPTED_TOKEN = "auth_encrypted_token";
    private static final String KEY_TOKEN_IV = "auth_token_iv";
    private static final String KEY_BIOMETRIC_ENABLED = "auth_biometric_enabled";
    private static final String KEY_ENCRYPTED_PAIR = "auth_encrypted_pair";
    private static final String KEY_PAIR_IV = "auth_pair_iv";

    public static final class TokenPair {
        @NonNull public final String accessToken;
        @NonNull public final String refreshToken;
        @NonNull public final Instant accessExpiresAt;
        @NonNull public final Instant refreshExpiresAt;

        public TokenPair(@NonNull String accessToken, @NonNull String refreshToken,
                         @NonNull Instant accessExpiresAt, @NonNull Instant refreshExpiresAt) {
            this.accessToken = accessToken;
            this.refreshToken = refreshToken;
            this.accessExpiresAt = Objects.requireNonNull(accessExpiresAt, "accessExpiresAt");
            this.refreshExpiresAt = Objects.requireNonNull(refreshExpiresAt, "refreshExpiresAt");
        }
    }

    public static final class SessionInfo {
        @NonNull
        public final String userId;
        @NonNull
        public final String email;
        @NonNull
        public final String displayName;
        @NonNull
        public final String provider;

        public SessionInfo(
                @NonNull String userId,
                @NonNull String email,
                @NonNull String displayName,
                @NonNull String provider
        ) {
            this.userId = userId;
            this.email = email;
            this.displayName = displayName;
            this.provider = provider;
        }
    }

    public interface KeyValueStore {
        @Nullable
        String getString(@NonNull String key);
        boolean getBoolean(@NonNull String key, boolean defaultValue);
        void putString(@NonNull String key, @Nullable String value);
        void putBoolean(@NonNull String key, boolean value);
        void removeAll();
        default boolean putPair(String iv, String cipher) {
            putString(KEY_PAIR_IV, iv);
            putString(KEY_ENCRYPTED_PAIR, cipher);
            return true;
        }
    }

    public interface TokenProtector {
        @Nullable
        ProtectedPayload protect(@NonNull String rawToken);
        @Nullable
        String unprotect(@NonNull ProtectedPayload payload);
    }

    public static final class ProtectedPayload {
        @NonNull
        public final String ivBase64;
        @NonNull
        public final String cipherBase64;

        public ProtectedPayload(@NonNull String ivBase64, @NonNull String cipherBase64) {
            this.ivBase64 = ivBase64;
            this.cipherBase64 = cipherBase64;
        }
    }

    private final KeyValueStore store;
    private final TokenProtector protector;
    private final SharedPreferences guestStore;
    private final BiometricVault biometricVault;
    private static TokenPair unlockedBiometricPair;
    private static TokenPair pendingBiometricPair;
    private static final Object GUEST_LOCK = new Object();

    public AuthSessionStore(@NonNull Context context) {
        this(context, true);
    }

    @androidx.annotation.VisibleForTesting
    public AuthSessionStore(@NonNull Context context, boolean manageBiometricKeystoreKey) {
        store = new SharedPrefsKeyValueStore(context.getApplicationContext()
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE));
        protector = new AndroidKeystoreTokenProtector();
        guestStore = context.getApplicationContext().getSharedPreferences(
                "learngraph_guest_credential", Context.MODE_PRIVATE);
        biometricVault = new BiometricVault(context, manageBiometricKeystoreKey);
    }

    AuthSessionStore(@NonNull KeyValueStore store, @NonNull TokenProtector protector) {
        this.store = store;
        this.protector = protector;
        guestStore = null;
        biometricVault = null;
    }

    public static final class GuestCredential {
        @NonNull public final String id;
        @NonNull public final String token;

        private GuestCredential(String id, String token) {
            this.id = id;
            this.token = token;
        }
    }

    @Nullable
    public GuestCredential getOrCreateGuestCredential() {
        synchronized (GUEST_LOCK) {
            return loadOrCreateGuestCredential();
        }
    }

    @Nullable
    private GuestCredential loadOrCreateGuestCredential() {
        if (guestStore == null) return null;
        String iv = guestStore.getString("iv", null);
        String cipher = guestStore.getString("cipher", null);
        String token = iv == null || cipher == null ? null
                : protector.unprotect(new ProtectedPayload(iv, cipher));
        if (token == null) {
            byte[] raw = new byte[32];
            new SecureRandom().nextBytes(raw);
            token = Base64.encodeToString(raw, Base64.URL_SAFE | Base64.NO_WRAP | Base64.NO_PADDING);
            ProtectedPayload encrypted = protector.protect(token);
            if (encrypted == null || !guestStore.edit().putString("iv", encrypted.ivBase64)
                    .putString("cipher", encrypted.cipherBase64).commit()) return null;
        }
        try {
            byte[] raw = Base64.decode(token, Base64.URL_SAFE | Base64.NO_WRAP | Base64.NO_PADDING);
            if (raw.length != 32) {
                clearGuestCredential();
                return loadOrCreateGuestCredential();
            }
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(raw);
            StringBuilder id = new StringBuilder("guest_v1_");
            for (byte value : digest) id.append(String.format(java.util.Locale.ROOT, "%02x", value & 0xff));
            return new GuestCredential(id.toString(), token);
        } catch (Exception error) {
            clearGuestCredential();
            return loadOrCreateGuestCredential();
        }
    }

    public void clearGuestCredential() {
        synchronized (GUEST_LOCK) {
            if (guestStore != null) guestStore.edit().clear().commit();
        }
    }

    public boolean saveAuthenticatedSession(
            @NonNull String userId,
            @NonNull String email,
            @NonNull String displayName,
            @NonNull String provider,
            @NonNull String sessionToken
    ) {
        if (userId.trim().isEmpty() || sessionToken.trim().isEmpty()) {
            return false;
        }
        ProtectedPayload protectedToken = protector.protect(sessionToken);
        if (protectedToken == null) {
            return false;
        }
        store.putString(KEY_USER_ID, userId);
        store.putString(KEY_EMAIL, email);
        store.putString(KEY_DISPLAY_NAME, displayName);
        store.putString(KEY_PROVIDER, provider);
        store.putString(KEY_TOKEN_IV, protectedToken.ivBase64);
        store.putString(KEY_ENCRYPTED_TOKEN, protectedToken.cipherBase64);
        return true;
    }

    public synchronized boolean saveTokenPair(@NonNull SessionInfo user,
                                              @NonNull TokenPair pair) {
        if (user.userId.isEmpty() || pair.accessToken.isEmpty() || pair.refreshToken.isEmpty()) {
            return false;
        }
        if (biometricVault != null && biometricVault.isEnabled()
                && !user.userId.equals(biometricVault.userId())) {
            biometricVault.clear();
            unlockedBiometricPair = null;
        }
        try {
            JSONObject payload = new JSONObject()
                    .put("user_id", user.userId)
                    .put("access", pair.accessToken)
                    .put("refresh", pair.refreshToken)
                    // Preserve the installed encrypted storage format at this boundary only.
                    .put("access_expires_at", pair.accessExpiresAt.toEpochMilli())
                    .put("refresh_expires_at", pair.refreshExpiresAt.toEpochMilli());
            ProtectedPayload encrypted = protector.protect(payload.toString());
            if (biometricVault != null && biometricVault.isEnabled()) {
                if (!user.userId.equals(biometricVault.userId())
                        || !biometricVault.update(user.userId, payload.toString())) return false;
                unlockedBiometricPair = pair;
                pendingBiometricPair = null;
                return true;
            }
            if (encrypted == null) return false;
            store.putString(KEY_USER_ID, user.userId);
            store.putString(KEY_EMAIL, user.email);
            store.putString(KEY_DISPLAY_NAME, user.displayName);
            store.putString(KEY_PROVIDER, user.provider);
            return store.putPair(encrypted.ivBase64, encrypted.cipherBase64);
        } catch (JSONException ignored) {
            return false;
        }
    }

    @Nullable
    public synchronized TokenPair getTokenPair() {
        if (biometricVault != null && biometricVault.isEnabled()) return unlockedBiometricPair;
        String iv = store.getString(KEY_PAIR_IV);
        String cipher = store.getString(KEY_ENCRYPTED_PAIR);
        if (iv == null || cipher == null) return null;
        String raw = protector.unprotect(new ProtectedPayload(iv, cipher));
        if (raw == null) return null;
        try {
            JSONObject payload = new JSONObject(raw);
            if (!payload.optString("user_id").equals(store.getString(KEY_USER_ID))) return null;
            String access = payload.optString("access");
            String refresh = payload.optString("refresh");
            if (access.isEmpty() || refresh.isEmpty()) return null;
            return new TokenPair(access, refresh,
                    Instant.ofEpochMilli(payload.getLong("access_expires_at")),
                    Instant.ofEpochMilli(payload.getLong("refresh_expires_at")));
        } catch (JSONException ignored) {
            return null;
        }
    }

    @Nullable
    public synchronized SessionInfo getTokenUser() {
        if (getTokenPair() == null) return null;
        return new SessionInfo(store.getString(KEY_USER_ID),
                valueOrEmpty(store.getString(KEY_EMAIL)),
                valueOrEmpty(store.getString(KEY_DISPLAY_NAME)),
                valueOrEmpty(store.getString(KEY_PROVIDER)));
    }

    private static String valueOrEmpty(@Nullable String value) {
        return value == null ? "" : value;
    }

    public boolean hasBoundCredential() {
        if (store.getString(KEY_ENCRYPTED_PAIR) != null) return getTokenPair() != null;
        if (getTokenPair() != null) return true;
        String userId = store.getString(KEY_USER_ID);
        String iv = store.getString(KEY_TOKEN_IV);
        String cipher = store.getString(KEY_ENCRYPTED_TOKEN);
        return userId != null && !userId.isEmpty()
                && iv != null && !iv.isEmpty()
                && cipher != null && !cipher.isEmpty();
    }

    @Nullable
    public SessionInfo getActiveSession() {
        if (store.getString(KEY_ENCRYPTED_PAIR) != null) return getTokenUser();
        SessionInfo tokenUser = getTokenUser();
        if (tokenUser != null) return tokenUser;
        if (!hasBoundCredential()) {
            return null;
        }
        String userId = store.getString(KEY_USER_ID);
        String iv = store.getString(KEY_TOKEN_IV);
        String cipher = store.getString(KEY_ENCRYPTED_TOKEN);
        if (userId == null || iv == null || cipher == null) {
            return null;
        }
        String token = protector.unprotect(new ProtectedPayload(iv, cipher));
        if (token == null || token.isEmpty()) {
            return null;
        }
        String email = store.getString(KEY_EMAIL);
        String name = store.getString(KEY_DISPLAY_NAME);
        String provider = store.getString(KEY_PROVIDER);
        return new SessionInfo(
                userId,
                email != null ? email : "",
                name != null ? name : "",
                provider != null ? provider : ""
        );
    }

    public boolean isBiometricLoginEnabled() {
        return biometricVault != null && biometricVault.isEnabled();
    }

    public synchronized boolean setBiometricLoginEnabled(boolean enabled) {
        if (enabled) return isBiometricLoginEnabled();
        if (biometricVault == null || !biometricVault.isEnabled()) return true;
        TokenPair pair = unlockedBiometricPair;
        SessionInfo user = getTokenUser();
        if (pair == null || user == null) return false;
        try {
            JSONObject payload = new JSONObject()
                    .put("user_id", user.userId)
                    .put("access", pair.accessToken)
                    .put("refresh", pair.refreshToken)
                    .put("access_expires_at", pair.accessExpiresAt.toEpochMilli())
                    .put("refresh_expires_at", pair.refreshExpiresAt.toEpochMilli());
            ProtectedPayload encrypted = protector.protect(payload.toString());
            if (encrypted == null || !biometricVault.disable(encrypted.ivBase64,
                    encrypted.cipherBase64)) return false;
            unlockedBiometricPair = null;
            pendingBiometricPair = null;
            return true;
        } catch (JSONException ignored) { return false; }
    }

    public synchronized boolean enableBiometric(@NonNull Cipher authenticatedCipher) {
        if (biometricVault == null || getTokenPair() == null) return false;
        String raw = protector.unprotect(new ProtectedPayload(
                store.getString(KEY_PAIR_IV), store.getString(KEY_ENCRYPTED_PAIR)));
        String userId = store.getString(KEY_USER_ID);
        if (raw == null || userId == null || !biometricVault.enable(userId, raw, authenticatedCipher)) return false;
        unlockedBiometricPair = getOrdinaryTokenPair(raw, userId);
        return true;
    }

    @Nullable public synchronized TokenPair unlockBiometric(@NonNull Cipher authenticatedCipher) {
        if (biometricVault == null || !biometricVault.isEnabled()
                || pendingBiometricPair != null) return null;
        String raw = biometricVault.unlock(authenticatedCipher);
        TokenPair pair = raw == null ? null : getOrdinaryTokenPair(raw, biometricVault.userId());
        pendingBiometricPair = pair;
        return pair;
    }

    @Nullable public synchronized TokenPair getPendingBiometricPair() { return pendingBiometricPair; }

    @Nullable public synchronized SessionInfo getPendingBiometricUser() {
        if (pendingBiometricPair == null) return null;
        return new SessionInfo(valueOrEmpty(store.getString(KEY_USER_ID)),
                valueOrEmpty(store.getString(KEY_EMAIL)),
                valueOrEmpty(store.getString(KEY_DISPLAY_NAME)),
                valueOrEmpty(store.getString(KEY_PROVIDER)));
    }

    public synchronized void discardPendingBiometricPair() {
        pendingBiometricPair = null;
        if (unlockedBiometricPair == null && biometricVault != null) biometricVault.lock();
    }

    @androidx.annotation.VisibleForTesting
    public synchronized void lockBiometricForTest() {
        unlockedBiometricPair = null;
        discardPendingBiometricPair();
    }

    @Nullable private TokenPair getOrdinaryTokenPair(String raw, String userId) {
        try {
            JSONObject payload = new JSONObject(raw);
            if (!payload.optString("user_id").equals(userId)) return null;
            return new TokenPair(payload.getString("access"), payload.getString("refresh"),
                    Instant.ofEpochMilli(payload.getLong("access_expires_at")),
                    Instant.ofEpochMilli(payload.getLong("refresh_expires_at")));
        } catch (Exception ignored) { return null; }
    }

    public boolean hasBiometricCredential() {
        return biometricVault != null && biometricVault.isEnabled();
    }

    public synchronized void clearBiometricCredential() {
        if (biometricVault != null) biometricVault.clear();
        unlockedBiometricPair = null;
        pendingBiometricPair = null;
    }

    @Nullable public Cipher biometricEncryptionCipher() throws Exception {
        return biometricVault == null ? null : biometricVault.encryptionCipher();
    }

    @Nullable public Cipher biometricDecryptionCipher() throws Exception {
        return biometricVault == null ? null : biometricVault.decryptionCipher();
    }

    public synchronized void clearSession() {
        if (biometricVault != null) biometricVault.clear();
        store.removeAll();
        unlockedBiometricPair = null;
        pendingBiometricPair = null;
    }

    private static final class SharedPrefsKeyValueStore implements KeyValueStore {
        private final SharedPreferences prefs;

        SharedPrefsKeyValueStore(@NonNull SharedPreferences prefs) {
            this.prefs = prefs;
        }

        @Nullable
        @Override
        public String getString(@NonNull String key) {
            return prefs.getString(key, null);
        }

        @Override
        public boolean getBoolean(@NonNull String key, boolean defaultValue) {
            return prefs.getBoolean(key, defaultValue);
        }

        @Override
        public void putString(@NonNull String key, @Nullable String value) {
            prefs.edit().putString(key, value).apply();
        }

        @Override
        public void putBoolean(@NonNull String key, boolean value) {
            prefs.edit().putBoolean(key, value).apply();
        }

        @Override
        public void removeAll() {
            prefs.edit().clear().apply();
        }

        @Override
        public boolean putPair(String iv, String cipher) {
            return prefs.edit().putString(KEY_PAIR_IV, iv)
                    .putString(KEY_ENCRYPTED_PAIR, cipher).commit();
        }
    }

    private static final class AndroidKeystoreTokenProtector implements TokenProtector {

        @Nullable
        @Override
        public ProtectedPayload protect(@NonNull String rawToken) {
            try {
                SecretKey key = getOrCreateSecretKey();
                Cipher cipher = Cipher.getInstance(TRANSFORMATION);
                cipher.init(Cipher.ENCRYPT_MODE, key);
                byte[] encrypted = cipher.doFinal(rawToken.getBytes(StandardCharsets.UTF_8));
                return new ProtectedPayload(
                        Base64.encodeToString(cipher.getIV(), Base64.NO_WRAP),
                        Base64.encodeToString(encrypted, Base64.NO_WRAP)
                );
            } catch (Exception ignored) {
                return null;
            }
        }

        @Nullable
        @Override
        public String unprotect(@NonNull ProtectedPayload payload) {
            try {
                SecretKey key = getOrCreateSecretKey();
                byte[] iv = Base64.decode(payload.ivBase64, Base64.NO_WRAP);
                byte[] encrypted = Base64.decode(payload.cipherBase64, Base64.NO_WRAP);
                Cipher cipher = Cipher.getInstance(TRANSFORMATION);
                cipher.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv));
                byte[] decrypted = cipher.doFinal(encrypted);
                return new String(decrypted, StandardCharsets.UTF_8);
            } catch (Exception ignored) {
                return null;
            }
        }

        @NonNull
        private SecretKey getOrCreateSecretKey() throws Exception {
            KeyStore keyStore = KeyStore.getInstance(KEYSTORE_PROVIDER);
            keyStore.load(null);
            if (keyStore.containsAlias(KEY_ALIAS)) {
                KeyStore.Entry entry = keyStore.getEntry(KEY_ALIAS, null);
                if (entry instanceof KeyStore.SecretKeyEntry) {
                    return ((KeyStore.SecretKeyEntry) entry).getSecretKey();
                }
            }
            KeyGenerator keyGenerator = KeyGenerator.getInstance(
                    KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER);
            keyGenerator.init(new KeyGenParameterSpec.Builder(
                    KEY_ALIAS,
                    KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .setRandomizedEncryptionRequired(true)
                    .build());
            return keyGenerator.generateKey();
        }
    }
}
