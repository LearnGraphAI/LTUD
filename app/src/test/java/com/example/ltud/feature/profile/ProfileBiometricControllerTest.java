package com.example.ltud.feature.profile;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import com.example.ltud.R;
import com.example.ltud.core.security.BiometricAuthHelper;
import com.example.ltud.core.security.BiometricAuthHelper.Capability;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class ProfileBiometricControllerTest {

    @Test
    public void validateEnablePrecondition_handlesCapabilitiesModesAndTokenPresence() {
        assertEquals(
                Integer.valueOf(R.string.profile_biometric_not_enrolled),
                ProfileBiometricController.validateEnablePrecondition(
                        Capability.NOT_ENROLLED, ProfileAccountMode.AUTHENTICATED, true)
        );
        assertEquals(
                Integer.valueOf(R.string.profile_biometric_unsupported),
                ProfileBiometricController.validateEnablePrecondition(
                        Capability.HARDWARE_UNAVAILABLE, ProfileAccountMode.AUTHENTICATED, true)
        );
        assertEquals(
                Integer.valueOf(R.string.profile_biometric_unsupported),
                ProfileBiometricController.validateEnablePrecondition(
                        Capability.NO_HARDWARE, ProfileAccountMode.AUTHENTICATED, true)
        );
        assertEquals(
                Integer.valueOf(R.string.profile_biometric_requires_account),
                ProfileBiometricController.validateEnablePrecondition(
                        Capability.AVAILABLE, ProfileAccountMode.LOCAL_ONLY, false)
        );
        assertEquals(
                Integer.valueOf(R.string.profile_biometric_requires_account),
                ProfileBiometricController.validateEnablePrecondition(
                        Capability.AVAILABLE, ProfileAccountMode.AUTHENTICATED, false)
        );
        assertNull(ProfileBiometricController.validateEnablePrecondition(
                Capability.AVAILABLE, ProfileAccountMode.AUTHENTICATED, true));
    }

    @Test
    public void createAuthCallback_mapsAllNineCallbacksToExpectedListenerEvents() {
        RecordingListener listener = new RecordingListener();
        BiometricAuthHelper.Callback callback = ProfileBiometricController.createAuthCallback(listener);

        callback.onSuccess();
        callback.onCancelledOrFallback();
        callback.onNotEnrolled();
        callback.onUnavailable(Capability.NO_HARDWARE);
        callback.onNoBoundCredential();
        callback.onSetupFailure();
        callback.onCredentialInvalidated();
        callback.onLockout("locked");
        callback.onError("err");

        assertEquals(1, listener.enabledCount);
        assertEquals(1, listener.cancelledCount);
        assertEquals(
                Arrays.asList(
                        R.string.profile_biometric_not_enrolled,
                        R.string.profile_biometric_unsupported,
                        R.string.profile_biometric_requires_account,
                        R.string.profile_biometric_setup_failed,
                        R.string.auth_biometric_invalidated,
                        R.string.auth_biometric_lockout,
                        R.string.auth_biometric_unavailable
                ),
                listener.failureMessageIds
        );
    }

    private static final class RecordingListener implements ProfileBiometricController.Listener {
        int enabledCount;
        int cancelledCount;
        final List<Integer> failureMessageIds = new ArrayList<>();

        @Override
        public void onEnabled() {
            enabledCount++;
        }

        @Override
        public void onCancelled() {
            cancelledCount++;
        }

        @Override
        public void onFailed(int messageResId) {
            failureMessageIds.add(messageResId);
        }
    }
}
