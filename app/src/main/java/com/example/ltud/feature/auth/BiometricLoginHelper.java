package com.example.ltud.feature.auth;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.fragment.app.FragmentActivity;

import com.example.ltud.R;
import com.example.ltud.core.security.AuthSessionStore;
import com.example.ltud.core.security.BiometricAuthHelper;
import com.example.ltud.data.repository.AuthRepository;

/** Coordinates biometric unlock prompts and two-step session restoration for LoginActivity. */
final class BiometricLoginHelper {
    private static final boolean MODE_UNLOCK = false;

    interface SessionGateway {
        void restoreBiometric(@NonNull AuthRepository.Callback<Void> callback);

        void verifySession(@NonNull AuthRepository.Callback<Void> callback);
    }

    interface ActiveCheck {
        boolean isActive();
    }

    interface PromptListener {
        void onBiometricUnlocked();

        void onBiometricMessage(@StringRes int messageResId);

        void onBiometricAvailabilityChanged(@StringRes int messageResId);

        void onBiometricDetailError(@NonNull CharSequence detail);
    }

    interface RestoreListener {
        void onSessionRestored();

        void onRestoreFailed(@StringRes int messageResId);

        void onSessionVerificationFailed(@StringRes int messageResId);
    }

    @Nullable
    private final AuthSessionStore sessionStore;
    private final SessionGateway sessionGateway;

    BiometricLoginHelper(
            @NonNull AuthSessionStore sessionStore,
            @NonNull AuthRepository authRepository
    ) {
        this(sessionStore, new SessionGateway() {
            @Override
            public void restoreBiometric(@NonNull AuthRepository.Callback<Void> callback) {
                authRepository.restoreBiometric(callback);
            }

            @Override
            public void verifySession(@NonNull AuthRepository.Callback<Void> callback) {
                authRepository.me(callback);
            }
        });
    }

    BiometricLoginHelper(
            @Nullable AuthSessionStore sessionStore,
            @NonNull SessionGateway sessionGateway
    ) {
        this.sessionStore = sessionStore;
        this.sessionGateway = sessionGateway;
    }

    boolean isAvailable(@NonNull Context context) {
        return sessionStore != null
                && sessionStore.hasBiometricCredential()
                && BiometricAuthHelper.checkCapability(context)
                        == BiometricAuthHelper.Capability.AVAILABLE;
    }

    void discardPendingCredential() {
        if (sessionStore != null) {
            sessionStore.discardPendingBiometricPair();
        }
    }

    void authenticate(@NonNull FragmentActivity activity, @NonNull PromptListener listener) {
        if (sessionStore == null) {
            listener.onBiometricAvailabilityChanged(R.string.auth_biometric_no_credential);
            return;
        }
        BiometricAuthHelper.authenticate(
                activity,
                sessionStore,
                MODE_UNLOCK,
                activity.getString(R.string.auth_biometric_prompt_title),
                activity.getString(R.string.auth_biometric_prompt_subtitle),
                activity.getString(R.string.auth_biometric_fallback),
                createPromptCallback(listener)
        );
    }

    void restoreSession(@NonNull ActiveCheck activeCheck, @NonNull RestoreListener listener) {
        sessionGateway.restoreBiometric(result -> {
            if (!activeCheck.isActive()) {
                return;
            }
            if (!result.isSuccess()) {
                listener.onRestoreFailed(AuthErrorText.forResult(result));
                return;
            }
            verifyRestoredSession(activeCheck, listener);
        });
    }

    private void verifyRestoredSession(
            @NonNull ActiveCheck activeCheck,
            @NonNull RestoreListener listener
    ) {
        sessionGateway.verifySession(meResult -> {
            if (!activeCheck.isActive()) {
                return;
            }
            if (meResult.isSuccess()) {
                listener.onSessionRestored();
                return;
            }
            listener.onSessionVerificationFailed(AuthErrorText.forResult(meResult));
        });
    }

    @NonNull
    static BiometricAuthHelper.Callback createPromptCallback(@NonNull PromptListener listener) {
        return new BiometricAuthHelper.Callback() {
            @Override
            public void onSuccess() {
                listener.onBiometricUnlocked();
            }

            @Override
            public void onNotEnrolled() {
                listener.onBiometricMessage(R.string.auth_biometric_not_enrolled);
            }

            @Override
            public void onUnavailable(BiometricAuthHelper.Capability capability) {
                listener.onBiometricMessage(R.string.auth_biometric_unavailable);
            }

            @Override
            public void onNoBoundCredential() {
                listener.onBiometricAvailabilityChanged(R.string.auth_biometric_no_credential);
            }

            @Override
            public void onSetupFailure() {
                listener.onBiometricMessage(R.string.profile_biometric_setup_failed);
            }

            @Override
            public void onCredentialInvalidated() {
                listener.onBiometricAvailabilityChanged(R.string.auth_biometric_invalidated);
            }

            @Override
            public void onLockout(CharSequence message) {
                listener.onBiometricMessage(R.string.auth_biometric_lockout);
            }

            @Override
            public void onCancelledOrFallback() {
                listener.onBiometricMessage(R.string.auth_biometric_cancelled);
            }

            @Override
            public void onError(@Nullable CharSequence message) {
                if (message == null || message.length() == 0) {
                    listener.onBiometricMessage(R.string.auth_biometric_unavailable);
                    return;
                }
                listener.onBiometricDetailError(message);
            }
        };
    }
}
