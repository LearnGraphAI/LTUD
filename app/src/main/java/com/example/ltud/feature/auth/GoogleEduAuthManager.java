package com.example.ltud.feature.auth;

import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.StringRes;

import com.example.ltud.R;
import com.example.ltud.feature.auth.InstitutionDomainPolicy.EligibilityResult;
import com.example.ltud.feature.auth.InstitutionDomainPolicy.GoogleIdentityClaims;
import com.google.android.material.snackbar.Snackbar;

/**
 * Coordinates Google Educational Workspace authentication and domain eligibility checks.
 * <p>
 * Per {@code API_CONTRACT.md} and {@code SECURITY.md}, live OAuth/ID-token exchange requires
 * an approved backend {@code /auth/google} verification endpoint; until configured, requests
 * report {@link R.string#auth_google_edu_unavailable} rather than simulating a cloud session.
 */
public final class GoogleEduAuthManager {

    public interface AuthCallback {
        void onEligible(@NonNull GoogleIdentityClaims claims);
        void onRejected(@StringRes int errorMessageRes);
        void onBackendUnavailable();
    }

    public interface EligibleSessionHandler {
        void onEligible(@NonNull GoogleIdentityClaims claims);
    }

    private final InstitutionDomainPolicy domainPolicy;

    public GoogleEduAuthManager() {
        this(new InstitutionDomainPolicy());
    }

    public GoogleEduAuthManager(@NonNull InstitutionDomainPolicy domainPolicy) {
        this.domainPolicy = domainPolicy;
    }

    public void startSignIn(@NonNull AuthCallback callback) {
        // No live Google OAuth client ID or backend verification endpoint is configured yet.
        callback.onBackendUnavailable();
    }

    /**
     * Shared UI entry point for auth screens that need no completion cleanup callback.
     */
    public void startSignInWithFeedback(
            @NonNull View feedbackAnchor,
            @NonNull EligibleSessionHandler onEligible
    ) {
        startSignInWithFeedback(feedbackAnchor, onEligible, () -> { });
    }

    /**
     * Shared UI entry point for auth screens to avoid duplicating Snackbar error/unavailable wiring.
     */
    public void startSignInWithFeedback(
            @NonNull View feedbackAnchor,
            @NonNull EligibleSessionHandler onEligible,
            @NonNull Runnable onComplete
    ) {
        startSignIn(new AuthCallback() {
            @Override
            public void onEligible(@NonNull GoogleIdentityClaims claims) {
                onComplete.run();
                onEligible.onEligible(claims);
            }

            @Override
            public void onRejected(@StringRes int errorMessageRes) {
                onComplete.run();
                Snackbar.make(feedbackAnchor, errorMessageRes, Snackbar.LENGTH_LONG).show();
            }

            @Override
            public void onBackendUnavailable() {
                onComplete.run();
                Snackbar.make(feedbackAnchor, R.string.auth_google_edu_unavailable,
                        Snackbar.LENGTH_LONG).show();
            }
        });
    }

    public void verifyClaims(@NonNull GoogleIdentityClaims claims, @NonNull AuthCallback callback) {
        EligibilityResult result = domainPolicy.validateEligibility(claims);
        if (result == EligibilityResult.ELIGIBLE) {
            callback.onEligible(claims);
        } else if (result == EligibilityResult.UNVERIFIED_EMAIL
                || result == EligibilityResult.MISSING_TRUSTED_HOSTED_DOMAIN) {
            callback.onRejected(R.string.auth_google_edu_unverified);
        } else {
            callback.onRejected(R.string.auth_google_edu_invalid_domain);
        }
    }
}
