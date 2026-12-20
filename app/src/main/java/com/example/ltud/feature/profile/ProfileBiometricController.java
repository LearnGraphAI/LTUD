package com.example.ltud.feature.profile;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.fragment.app.FragmentActivity;

import com.example.ltud.R;
import com.example.ltud.core.security.AuthSessionStore;
import com.example.ltud.core.security.BiometricAuthHelper;

import java.util.Objects;

/**
 * Coordinates biometric login enrollment, disabling, precondition checks, and error mapping
 * for Profile & Settings.
 */
final class ProfileBiometricController {

    /** Immutable argument object holding user-facing biometric prompt strings. */
    static final class PromptText {
        @NonNull
        private final String title;
        @NonNull
        private final String subtitle;
        @NonNull
        private final String cancelLabel;

        PromptText(
                @NonNull String title,
                @NonNull String subtitle,
                @NonNull String cancelLabel
        ) {
            this.title = Objects.requireNonNull(title, "title");
            this.subtitle = Objects.requireNonNull(subtitle, "subtitle");
            this.cancelLabel = Objects.requireNonNull(cancelLabel, "cancelLabel");
        }

        @NonNull
        String getTitle() {
            return title;
        }

        @NonNull
        String getSubtitle() {
            return subtitle;
        }

        @NonNull
        String getCancelLabel() {
            return cancelLabel;
        }
    }

    interface Listener {
        void onEnabled();

        void onCancelled();

        void onFailed(@StringRes int messageResId);
    }

    @NonNull
    private final AuthSessionStore authSessionStore;

    ProfileBiometricController(@NonNull AuthSessionStore authSessionStore) {
        this.authSessionStore = Objects.requireNonNull(authSessionStore, "authSessionStore");
    }

    @NonNull
    static ProfileBiometricController create(@NonNull Context context) {
        Objects.requireNonNull(context, "context");
        Context appContext = context.getApplicationContext();
        return new ProfileBiometricController(new AuthSessionStore(appContext));
    }

    boolean isBiometricEnabled() {
        return authSessionStore.isBiometricLoginEnabled() && authSessionStore.hasBoundCredential();
    }

    @Nullable
    @StringRes
    Integer disableBiometric() {
        return authSessionStore.setBiometricLoginEnabled(false)
                ? null
                : R.string.auth_biometric_unavailable;
    }

    void enableBiometric(
            @NonNull FragmentActivity activity,
            @NonNull PromptText promptText,
            @NonNull Listener listener
    ) {
        Objects.requireNonNull(activity, "activity");
        Objects.requireNonNull(promptText, "promptText");
        Objects.requireNonNull(listener, "listener");
        boolean hasTokenPair = authSessionStore.getTokenPair() != null;
        ProfileAccountMode accountMode = ProfileAccountMode.resolve(hasTokenPair);
        Integer preconditionError = validateEnablePrecondition(
                BiometricAuthHelper.checkCapability(activity),
                accountMode,
                hasTokenPair
        );
        if (preconditionError != null) {
            listener.onFailed(preconditionError);
            return;
        }
        BiometricAuthHelper.authenticate(
                activity,
                authSessionStore,
                true,
                promptText.getTitle(),
                promptText.getSubtitle(),
                promptText.getCancelLabel(),
                createAuthCallback(listener)
        );
    }

    @Nullable
    @StringRes
    static Integer validateEnablePrecondition(
            @NonNull BiometricAuthHelper.Capability capability,
            @NonNull ProfileAccountMode accountMode,
            boolean hasTokenPair
    ) {
        Objects.requireNonNull(capability, "capability");
        Objects.requireNonNull(accountMode, "accountMode");
        if (capability == BiometricAuthHelper.Capability.NOT_ENROLLED) {
            return R.string.profile_biometric_not_enrolled;
        }
        if (capability != BiometricAuthHelper.Capability.AVAILABLE) {
            return R.string.profile_biometric_unsupported;
        }
        if (!accountMode.supportsBiometricEnrollment() || !hasTokenPair) {
            return R.string.profile_biometric_requires_account;
        }
        return null;
    }

    @NonNull
    static BiometricAuthHelper.Callback createAuthCallback(@NonNull Listener listener) {
        Objects.requireNonNull(listener, "listener");
        return new BiometricAuthHelper.Callback() {
            @Override
            public void onSuccess() {
                listener.onEnabled();
            }

            @Override
            public void onNotEnrolled() {
                listener.onFailed(R.string.profile_biometric_not_enrolled);
            }

            @Override
            public void onUnavailable(BiometricAuthHelper.Capability capability) {
                listener.onFailed(R.string.profile_biometric_unsupported);
            }

            @Override
            public void onNoBoundCredential() {
                listener.onFailed(R.string.profile_biometric_requires_account);
            }

            @Override
            public void onSetupFailure() {
                listener.onFailed(R.string.profile_biometric_setup_failed);
            }

            @Override
            public void onCredentialInvalidated() {
                listener.onFailed(R.string.auth_biometric_invalidated);
            }

            @Override
            public void onLockout(CharSequence message) {
                listener.onFailed(R.string.auth_biometric_lockout);
            }

            @Override
            public void onCancelledOrFallback() {
                listener.onCancelled();
            }

            @Override
            public void onError(CharSequence message) {
                listener.onFailed(R.string.auth_biometric_unavailable);
            }
        };
    }
}
