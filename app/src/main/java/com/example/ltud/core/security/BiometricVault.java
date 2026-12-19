package com.example.ltud.core.security;

import android.content.Context;
import android.content.SharedPreferences;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;

import androidx.annotation.Nullable;

import java.nio.charset.StandardCharsets;
import java.security.KeyStore;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.IdentityHashMap;
import java.util.Map;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

/** The biometric prompt unwraps a vault key; rotations use that key while this process is unlocked. */
public final class BiometricVault {
    private static final String ALIAS = "learngraph_biometric_v1";
    private static final String PREFS = "learngraph_auth_session";
    private static final Object LOCK = new Object();
    private static final Map<SharedPreferences, byte[]> UNLOCKED_KEYS = new IdentityHashMap<>();
    private final SharedPreferences prefs;
    private final boolean manageKeystoreKey;

    public BiometricVault(Context context) {
        this(context, true);
    }

    BiometricVault(Context context, boolean manageKeystoreKey) {
        prefs = context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        this.manageKeystoreKey = manageKeystoreKey;
    }

    public boolean isEnabled() {
        return prefs.contains("wrapped") && prefs.contains("token") && prefs.contains("user");
    }

    @Nullable public String userId() { return prefs.getString("user", null); }

    public Cipher encryptionCipher() throws Exception {
        KeyStore keys = KeyStore.getInstance("AndroidKeyStore");
        keys.load(null);
        // A cancelled setup may leave an alias with no persisted vault. Start setup with a fresh key.
        if (!isEnabled() && keys.containsAlias(ALIAS)) keys.deleteEntry(ALIAS);
        if (!keys.containsAlias(ALIAS)) {
            KeyGenerator generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore");
            generator.init(new KeyGenParameterSpec.Builder(ALIAS,
                    KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .setUserAuthenticationRequired(true)
                    .setInvalidatedByBiometricEnrollment(true)
                    .build());
            generator.generateKey();
        }
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.ENCRYPT_MODE, ((KeyStore.SecretKeyEntry) keys.getEntry(ALIAS, null)).getSecretKey());
        return cipher;
    }

    public Cipher decryptionCipher() throws Exception {
        KeyStore keys = KeyStore.getInstance("AndroidKeyStore");
        keys.load(null);
        byte[] iv = Base64.decode(prefs.getString("wrap_iv", ""), Base64.NO_WRAP);
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.DECRYPT_MODE, ((KeyStore.SecretKeyEntry) keys.getEntry(ALIAS, null)).getSecretKey(),
                new GCMParameterSpec(128, iv));
        return cipher;
    }

    public boolean enable(String userId, String tokenJson, Cipher authenticatedCipher) {
        byte[] key = new byte[32];
        new SecureRandom().nextBytes(key);
        try {
            byte[] wrapped = authenticatedCipher.doFinal(key);
            String[] encrypted = encrypt(key, tokenJson);
            boolean saved = prefs.edit().putString("user", userId)
                    .putString("wrap_iv", encode(authenticatedCipher.getIV()))
                    .putString("wrapped", encode(wrapped))
                    .putString("token_iv", encrypted[0]).putString("token", encrypted[1])
                    .remove("auth_pair_iv").remove("auth_encrypted_pair").commit();
            if (saved) { synchronized (LOCK) { replaceUnlockedKey(key.clone()); } }
            return saved;
        } catch (Exception ignored) { return false; }
        finally { Arrays.fill(key, (byte) 0); }
    }

    @Nullable public String unlock(Cipher authenticatedCipher) {
        byte[] key = null;
        try {
            key = authenticatedCipher.doFinal(Base64.decode(prefs.getString("wrapped", ""), Base64.NO_WRAP));
            String token = decrypt(key);
            synchronized (LOCK) { replaceUnlockedKey(key.clone()); }
            return token;
        } catch (Exception ignored) { clear(); return null; }
        finally { if (key != null) Arrays.fill(key, (byte) 0); }
    }

    public boolean update(String userId, String tokenJson) {
        synchronized (LOCK) {
            byte[] unlockedKey = UNLOCKED_KEYS.get(prefs);
            if (!userId.equals(userId()) || unlockedKey == null) return false;
            try {
                String[] encrypted = encrypt(unlockedKey, tokenJson);
                return prefs.edit().putString("token_iv", encrypted[0])
                        .putString("token", encrypted[1]).commit();
            } catch (Exception ignored) { return false; }
        }
    }

    @Nullable private String decrypt(byte[] key) throws Exception {
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.DECRYPT_MODE, new SecretKeySpec(key, "AES"),
                new GCMParameterSpec(128, Base64.decode(prefs.getString("token_iv", ""), Base64.NO_WRAP)));
        return new String(cipher.doFinal(Base64.decode(prefs.getString("token", ""), Base64.NO_WRAP)), StandardCharsets.UTF_8);
    }

    private static String[] encrypt(byte[] key, String token) throws Exception {
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(key, "AES"));
        return new String[]{encode(cipher.getIV()), encode(cipher.doFinal(token.getBytes(StandardCharsets.UTF_8)))};
    }

    private static String encode(byte[] bytes) { return Base64.encodeToString(bytes, Base64.NO_WRAP); }

    public boolean disable(String ordinaryIv, String ordinaryCipher) {
        synchronized (LOCK) {
            byte[] unlockedKey = UNLOCKED_KEYS.get(prefs);
            if (!isEnabled() || unlockedKey == null) return false;
            boolean saved = prefs.edit()
                    .putString("auth_pair_iv", ordinaryIv)
                    .putString("auth_encrypted_pair", ordinaryCipher)
                    .remove("user").remove("wrap_iv").remove("wrapped")
                    .remove("token_iv").remove("token").commit();
            if (!saved) return false;
            replaceUnlockedKey(null);
        }
        if (manageKeystoreKey) deleteKey();
        return true;
    }

    public void lock() {
        synchronized (LOCK) {
            replaceUnlockedKey(null);
        }
    }

    private void replaceUnlockedKey(byte[] replacement) {
        byte[] old = UNLOCKED_KEYS.remove(prefs);
        if (old != null) Arrays.fill(old, (byte) 0);
        if (replacement != null) UNLOCKED_KEYS.put(prefs, replacement);
    }

    public void clear() {
        boolean hadWrappedKey = prefs.contains("wrapped");
        synchronized (LOCK) {
            replaceUnlockedKey(null);
            prefs.edit().remove("user").remove("wrap_iv").remove("wrapped")
                    .remove("token_iv").remove("token").commit();
        }
        if (hadWrappedKey && manageKeystoreKey) deleteKey();
    }

    private static void deleteKey() {
        try {
            KeyStore keys = KeyStore.getInstance("AndroidKeyStore");
            keys.load(null);
            keys.deleteEntry(ALIAS);
        } catch (Exception ignored) { }
    }
}
