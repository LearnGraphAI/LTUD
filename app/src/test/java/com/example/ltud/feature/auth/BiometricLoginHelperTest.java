package com.example.ltud.feature.auth;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.example.ltud.R;
import com.example.ltud.core.security.BiometricAuthHelper;
import com.example.ltud.data.repository.AuthRepository;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

public class BiometricLoginHelperTest {

    @Test
    public void createPromptCallback_mapsAllPromptOutcomes() {
        List<String> events = new ArrayList<>();
        BiometricAuthHelper.Callback callback = BiometricLoginHelper.createPromptCallback(
                new BiometricLoginHelper.PromptListener() {
                    @Override
                    public void onBiometricUnlocked() {
                        events.add("unlocked");
                    }

                    @Override
                    public void onBiometricMessage(int messageResId) {
                        events.add("msg:" + messageResId);
                    }

                    @Override
                    public void onBiometricAvailabilityChanged(int messageResId) {
                        events.add("avail:" + messageResId);
                    }

                    @Override
                    public void onBiometricDetailError(CharSequence detail) {
                        events.add("detail:" + detail);
                    }
                }
        );

        callback.onSuccess();
        callback.onNotEnrolled();
        callback.onUnavailable(BiometricAuthHelper.Capability.NO_HARDWARE);
        callback.onNoBoundCredential();
        callback.onSetupFailure();
        callback.onCredentialInvalidated();
        callback.onLockout("locked");
        callback.onCancelledOrFallback();
        callback.onError(null);
        callback.onError("");
        callback.onError("Sensor failure");

        assertEquals(Arrays.asList(
                "unlocked",
                "msg:" + R.string.auth_biometric_not_enrolled,
                "msg:" + R.string.auth_biometric_unavailable,
                "avail:" + R.string.auth_biometric_no_credential,
                "msg:" + R.string.profile_biometric_setup_failed,
                "avail:" + R.string.auth_biometric_invalidated,
                "msg:" + R.string.auth_biometric_lockout,
                "msg:" + R.string.auth_biometric_cancelled,
                "msg:" + R.string.auth_biometric_unavailable,
                "msg:" + R.string.auth_biometric_unavailable,
                "detail:Sensor failure"
        ), events);
    }

    @Test
    public void restoreSession_verifiesSessionAfterSuccessfulRestore() {
        BiometricLoginHelper helper = new BiometricLoginHelper(null, new BiometricLoginHelper.SessionGateway() {
            @Override
            public void restoreBiometric(AuthRepository.Callback<Void> callback) {
                callback.onResult(AuthRepository.Result.ok(null));
            }

            @Override
            public void verifySession(AuthRepository.Callback<Void> callback) {
                callback.onResult(AuthRepository.Result.ok(null));
            }
        });
        List<String> events = new ArrayList<>();

        helper.restoreSession(() -> true, recordingRestoreListener(events));

        assertEquals(List.of("restored"), events);
    }

    @Test
    public void restoreSession_reportsRestoreFailureWithoutCallingVerify() {
        AtomicBoolean verifyCalled = new AtomicBoolean(false);
        BiometricLoginHelper helper = new BiometricLoginHelper(null, new BiometricLoginHelper.SessionGateway() {
            @Override
            public void restoreBiometric(AuthRepository.Callback<Void> callback) {
                callback.onResult(AuthRepository.Result.fail("TOKEN_REVOKED", 401, 0));
            }

            @Override
            public void verifySession(AuthRepository.Callback<Void> callback) {
                verifyCalled.set(true);
            }
        });
        List<String> events = new ArrayList<>();

        helper.restoreSession(() -> true, recordingRestoreListener(events));

        assertFalse(verifyCalled.get());
        assertEquals(List.of("restoreFailed:" + R.string.auth_error_session_expired), events);
    }

    @Test
    public void restoreSession_reportsVerificationFailureAfterRestore() {
        BiometricLoginHelper helper = new BiometricLoginHelper(null, new BiometricLoginHelper.SessionGateway() {
            @Override
            public void restoreBiometric(AuthRepository.Callback<Void> callback) {
                callback.onResult(AuthRepository.Result.ok(null));
            }

            @Override
            public void verifySession(AuthRepository.Callback<Void> callback) {
                callback.onResult(AuthRepository.Result.fail("NETWORK_ERROR", 0, 0));
            }
        });
        List<String> events = new ArrayList<>();

        helper.restoreSession(() -> true, recordingRestoreListener(events));

        assertEquals(List.of("verifyFailed:" + R.string.auth_error_network), events);
    }

    @Test
    public void restoreSession_suppressesCallbacksWhenHostIsInactive() {
        BiometricLoginHelper inactiveRestore = new BiometricLoginHelper(null, new BiometricLoginHelper.SessionGateway() {
            @Override
            public void restoreBiometric(AuthRepository.Callback<Void> callback) {
                callback.onResult(AuthRepository.Result.ok(null));
            }

            @Override
            public void verifySession(AuthRepository.Callback<Void> callback) {
                callback.onResult(AuthRepository.Result.ok(null));
            }
        });
        List<String> restoreEvents = new ArrayList<>();
        inactiveRestore.restoreSession(() -> false, recordingRestoreListener(restoreEvents));
        assertTrue(restoreEvents.isEmpty());

        AtomicBoolean active = new AtomicBoolean(true);
        BiometricLoginHelper inactiveOnVerify = new BiometricLoginHelper(null, new BiometricLoginHelper.SessionGateway() {
            @Override
            public void restoreBiometric(AuthRepository.Callback<Void> callback) {
                callback.onResult(AuthRepository.Result.ok(null));
            }

            @Override
            public void verifySession(AuthRepository.Callback<Void> callback) {
                active.set(false);
                callback.onResult(AuthRepository.Result.ok(null));
            }
        });
        List<String> verifyEvents = new ArrayList<>();
        inactiveOnVerify.restoreSession(active::get, recordingRestoreListener(verifyEvents));
        assertTrue(verifyEvents.isEmpty());
    }

    private static BiometricLoginHelper.RestoreListener recordingRestoreListener(List<String> events) {
        return new BiometricLoginHelper.RestoreListener() {
            @Override
            public void onSessionRestored() {
                events.add("restored");
            }

            @Override
            public void onRestoreFailed(int messageResId) {
                events.add("restoreFailed:" + messageResId);
            }

            @Override
            public void onSessionVerificationFailed(int messageResId) {
                events.add("verifyFailed:" + messageResId);
            }
        };
    }
}
