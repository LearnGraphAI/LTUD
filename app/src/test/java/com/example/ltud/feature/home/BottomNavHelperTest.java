package com.example.ltud.feature.home;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.example.ltud.R;

import org.junit.Test;

public class BottomNavHelperTest {

    @Test
    public void isMainTab_returnsTrueForAllFourNavigationDestinations() {
        assertTrue(BottomNavHelper.isMainTab(R.id.nav_home));
        assertTrue(BottomNavHelper.isMainTab(R.id.nav_subjects));
        assertTrue(BottomNavHelper.isMainTab(R.id.nav_review));
        assertTrue(BottomNavHelper.isMainTab(R.id.nav_profile));
    }

    @Test
    public void isMainTab_returnsFalseForInvalidAndNonTabIds() {
        assertFalse(BottomNavHelper.isMainTab(0));
        assertFalse(BottomNavHelper.isMainTab(-1));
        assertFalse(BottomNavHelper.isMainTab(R.id.bottomNavigation));
    }

    @Test
    public void resolveParentTabOrThrow_returnsMatchingTabForValidIds() {
        assertEquals(MainTab.HOME, BottomNavHelper.resolveParentTabOrThrow(R.id.nav_home));
        assertEquals(MainTab.SUBJECTS, BottomNavHelper.resolveParentTabOrThrow(R.id.nav_subjects));
        assertEquals(MainTab.REVIEW, BottomNavHelper.resolveParentTabOrThrow(R.id.nav_review));
        assertEquals(MainTab.PROFILE, BottomNavHelper.resolveParentTabOrThrow(R.id.nav_profile));
    }

    @Test(expected = IllegalArgumentException.class)
    public void resolveParentTabOrThrow_rejectsZeroId() {
        BottomNavHelper.resolveParentTabOrThrow(0);
    }

    @Test(expected = IllegalArgumentException.class)
    public void resolveParentTabOrThrow_rejectsNegativeId() {
        BottomNavHelper.resolveParentTabOrThrow(-1);
    }

    @Test(expected = IllegalArgumentException.class)
    public void resolveParentTabOrThrow_rejectsNonTabId() {
        BottomNavHelper.resolveParentTabOrThrow(R.id.bottomNavigation);
    }

    @Test
    public void getRequestedTab_returnsZeroWhenIntentIsNull() {
        assertEquals(0, MainActivity.getRequestedTab(null));
    }
}
