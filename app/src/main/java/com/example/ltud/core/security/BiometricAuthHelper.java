package com.example.ltud.core.security;

import android.content.Context;
import androidx.annotation.NonNull;
import androidx.biometric.BiometricManager;
import androidx.biometric.BiometricPrompt;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.FragmentActivity;
import javax.crypto.Cipher;
import android.security.keystore.KeyPermanentlyInvalidatedException;
import java.security.UnrecoverableKeyException;
import java.security.InvalidAlgorithmParameterException;

public final class BiometricAuthHelper {
    public enum Capability { AVAILABLE, NOT_ENROLLED, HARDWARE_UNAVAILABLE, NO_HARDWARE }
    public interface Callback {
        void onSuccess();
        void onNotEnrolled();
        void onUnavailable(Capability capability);
        void onNoBoundCredential();
        void onSetupFailure();
        void onCredentialInvalidated();
        void onLockout(CharSequence message);
        void onCancelledOrFallback();
        void onError(CharSequence message);
    }
    private BiometricAuthHelper() { }

    public static Capability checkCapability(Context context) {
        int result = BiometricManager.from(context).canAuthenticate(
                BiometricManager.Authenticators.BIOMETRIC_STRONG);
        if (result == BiometricManager.BIOMETRIC_SUCCESS) return Capability.AVAILABLE;
        if (result == BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED) return Capability.NOT_ENROLLED;
        if (result == BiometricManager.BIOMETRIC_ERROR_HW_UNAVAILABLE) return Capability.HARDWARE_UNAVAILABLE;
        return Capability.NO_HARDWARE;
    }

    public static void authenticate(FragmentActivity activity, AuthSessionStore store,
                                    boolean enable, String title, String subtitle,
                                    String cancel, Callback callback) {
        Capability capability = checkCapability(activity);
        if (capability == Capability.NOT_ENROLLED) { callback.onNotEnrolled(); return; }
        if (capability != Capability.AVAILABLE) { callback.onUnavailable(capability); return; }
        if (enable ? store.getTokenPair() == null : !store.hasBiometricCredential()) {
            callback.onNoBoundCredential(); return;
        }
        try {
            Cipher cipher = enable ? store.biometricEncryptionCipher() : store.biometricDecryptionCipher();
            BiometricPrompt prompt = new BiometricPrompt(activity,
                    ContextCompat.getMainExecutor(activity), new BiometricPrompt.AuthenticationCallback() {
                @Override public void onAuthenticationSucceeded(@NonNull BiometricPrompt.AuthenticationResult result) {
                    Cipher authenticated = result.getCryptoObject() == null ? null
                            : result.getCryptoObject().getCipher();
                    if (authenticated == null) {
                        callback.onSetupFailure();
                    } else if (enable) {
                        if (store.enableBiometric(authenticated)) callback.onSuccess();
                        else callback.onSetupFailure();
                    } else if (store.unlockBiometric(authenticated) != null) {
                        callback.onSuccess();
                    } else if (!store.hasBiometricCredential()) {
                        callback.onCredentialInvalidated();
                    } else {
                        callback.onError("");
                    }
                }
                @Override public void onAuthenticationError(int code, @NonNull CharSequence message) {
                    if (code == BiometricPrompt.ERROR_LOCKOUT || code == BiometricPrompt.ERROR_LOCKOUT_PERMANENT)
                        callback.onLockout(message);
                    else if (code == BiometricPrompt.ERROR_NEGATIVE_BUTTON || code == BiometricPrompt.ERROR_USER_CANCELED
                            || code == BiometricPrompt.ERROR_CANCELED) callback.onCancelledOrFallback();
                    else callback.onError(message);
                }
            });
            BiometricPrompt.PromptInfo info = new BiometricPrompt.PromptInfo.Builder()
                    .setTitle(title).setSubtitle(subtitle).setNegativeButtonText(cancel)
                    .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG).build();
            prompt.authenticate(info, new BiometricPrompt.CryptoObject(cipher));
        } catch (Exception error) {
            if (!enable && (error instanceof KeyPermanentlyInvalidatedException
                    || error instanceof UnrecoverableKeyException
                    || error instanceof InvalidAlgorithmParameterException
                    || error instanceof IllegalArgumentException
                    || error instanceof NullPointerException)) {
                store.clearBiometricCredential();
                callback.onCredentialInvalidated();
            } else if (enable) {
                callback.onSetupFailure();
            } else {
                callback.onError("");
            }
        }
    }
}
