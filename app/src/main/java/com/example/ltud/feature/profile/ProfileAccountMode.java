package com.example.ltud.feature.profile;

import androidx.annotation.NonNull;

/**
 * Classifies the active profile session mode and its allowed capabilities.
 */
enum ProfileAccountMode {
    AUTHENTICATED,
    LOCAL_ONLY;

    @NonNull
    static ProfileAccountMode resolve(boolean hasSession) {
        return hasSession ? AUTHENTICATED : LOCAL_ONLY;
    }

    boolean canEditEmail() {
        return this == LOCAL_ONLY;
    }

    boolean supportsRemoteStats() {
        return this == AUTHENTICATED;
    }

    boolean supportsBiometricEnrollment() {
        return this == AUTHENTICATED;
    }
}
