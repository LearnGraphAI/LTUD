package com.example.ltud.core.security;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/**
 * Unit tests for {@link LocalNetworkPermissionHelper} environment and permission predicates.
 */
public class LocalNetworkPermissionHelperTest {

    @Test
    public void isEnvironmentEligible_requiresLocalBackendDebuggableAndMinSdk() {
        assertTrue(LocalNetworkPermissionHelper.isEnvironmentEligible(
                true, true, LocalNetworkPermissionHelper.MIN_SDK));
        assertTrue(LocalNetworkPermissionHelper.isEnvironmentEligible(
                true, true, LocalNetworkPermissionHelper.MIN_SDK + 1));

        assertFalse(LocalNetworkPermissionHelper.isEnvironmentEligible(
                false, true, LocalNetworkPermissionHelper.MIN_SDK));
        assertFalse(LocalNetworkPermissionHelper.isEnvironmentEligible(
                true, false, LocalNetworkPermissionHelper.MIN_SDK));
        assertFalse(LocalNetworkPermissionHelper.isEnvironmentEligible(
                true, true, LocalNetworkPermissionHelper.MIN_SDK - 1));
    }

    @Test
    public void shouldRequestPermission_returnsTrueOnlyWhenEligibleAndNotGranted() {
        assertTrue(LocalNetworkPermissionHelper.shouldRequestPermission(
                true, true, LocalNetworkPermissionHelper.MIN_SDK, false));
        assertFalse(LocalNetworkPermissionHelper.shouldRequestPermission(
                true, true, LocalNetworkPermissionHelper.MIN_SDK, true));
        assertFalse(LocalNetworkPermissionHelper.shouldRequestPermission(
                false, true, LocalNetworkPermissionHelper.MIN_SDK, false));
        assertFalse(LocalNetworkPermissionHelper.shouldRequestPermission(
                true, false, LocalNetworkPermissionHelper.MIN_SDK, false));
        assertFalse(LocalNetworkPermissionHelper.shouldRequestPermission(
                true, true, LocalNetworkPermissionHelper.MIN_SDK - 1, false));
    }
}
