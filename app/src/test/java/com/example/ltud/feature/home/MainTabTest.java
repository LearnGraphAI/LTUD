package com.example.ltud.feature.home;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.example.ltud.R;

import org.junit.Test;

public class MainTabTest {

    @Test
    public void defaultTab_isHome() {
        assertEquals(MainTab.HOME, MainTab.defaultTab());
    }

    @Test
    public void fromMenuId_mapsKnownDestinationsAndRejectsInvalidIds() {
        assertEquals(MainTab.HOME, MainTab.fromMenuId(R.id.nav_home));
        assertEquals(MainTab.SUBJECTS, MainTab.fromMenuId(R.id.nav_subjects));
        assertEquals(MainTab.REVIEW, MainTab.fromMenuId(R.id.nav_review));
        assertEquals(MainTab.PROFILE, MainTab.fromMenuId(R.id.nav_profile));

        assertNull(MainTab.fromMenuId(MainActivity.NO_TAB_ID));
        assertNull(MainTab.fromMenuId(-1));
        assertNull(MainTab.fromMenuId(R.id.bottomNavigation));
    }

    @Test
    public void isMainTab_matchesAllFourDestinations() {
        assertTrue(MainTab.isMainTab(R.id.nav_home));
        assertTrue(MainTab.isMainTab(R.id.nav_subjects));
        assertTrue(MainTab.isMainTab(R.id.nav_review));
        assertTrue(MainTab.isMainTab(R.id.nav_profile));
        assertFalse(MainTab.isMainTab(MainActivity.NO_TAB_ID));
        assertFalse(MainTab.isMainTab(-1));
        assertFalse(MainTab.isMainTab(R.id.bottomNavigation));
    }

    @Test
    public void resolveOrDefault_returnsMatchingTabOrFallsBackToHome() {
        assertEquals(MainTab.HOME, MainTab.resolveOrDefault(R.id.nav_home));
        assertEquals(MainTab.SUBJECTS, MainTab.resolveOrDefault(R.id.nav_subjects));
        assertEquals(MainTab.REVIEW, MainTab.resolveOrDefault(R.id.nav_review));
        assertEquals(MainTab.PROFILE, MainTab.resolveOrDefault(R.id.nav_profile));

        assertEquals(MainTab.HOME, MainTab.resolveOrDefault(MainActivity.NO_TAB_ID));
        assertEquals(MainTab.HOME, MainTab.resolveOrDefault(-1));
        assertEquals(MainTab.HOME, MainTab.resolveOrDefault(R.id.bottomNavigation));
    }

    @Test
    public void fromMenuId_roundTripsAllEnumValues() {
        for (MainTab tab : MainTab.values()) {
            assertEquals(tab, MainTab.fromMenuId(tab.getMenuItemId()));
        }
    }

    @Test
    public void fromName_mapsKnownNamesAndRejectsInvalidValues() {
        for (MainTab tab : MainTab.values()) {
            assertEquals(tab, MainTab.fromName(tab.name()));
        }
        assertNull(MainTab.fromName(null));
        assertNull(MainTab.fromName(""));
        assertNull(MainTab.fromName("home"));
        assertNull(MainTab.fromName("UNKNOWN_TAB"));
    }

    @Test
    public void fromFragment_returnsNullWhenFragmentIsNull() {
        assertNull(MainTab.fromFragment(null));
    }
}
