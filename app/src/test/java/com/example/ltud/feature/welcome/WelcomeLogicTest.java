package com.example.ltud.feature.welcome;

import static org.junit.Assert.assertEquals;

import com.example.ltud.core.components.KnowledgeGraphData;
import com.example.ltud.feature.welcome.WelcomeActivity.EntryDestination;

import org.junit.Test;

/**
 * Unit tests for Welcome entry routing, step clamping, and safe label lookup.
 */
public class WelcomeLogicTest {

    @Test
    public void resolveEntryDestination_prioritizesGuestOverCompletedOnboarding() {
        assertEquals(EntryDestination.GUEST_HOME,
                WelcomeActivity.resolveEntryDestination(true, true));
        assertEquals(EntryDestination.GUEST_HOME,
                WelcomeActivity.resolveEntryDestination(true, false));
    }

    @Test
    public void resolveEntryDestination_routesToLoginOrOnboardingWhenNotGuest() {
        assertEquals(EntryDestination.LOGIN,
                WelcomeActivity.resolveEntryDestination(false, true));
        assertEquals(EntryDestination.ONBOARDING,
                WelcomeActivity.resolveEntryDestination(false, false));
    }

    @Test
    public void clampStep_clampsOutOfRangeValuesToValidBounds() {
        assertEquals(0, WelcomeActivity.clampStep(-5));
        assertEquals(0, WelcomeActivity.clampStep(0));
        assertEquals(1, WelcomeActivity.clampStep(1));
        assertEquals(WelcomeActivity.STEP_COUNT - 1,
                WelcomeActivity.clampStep(WelcomeActivity.STEP_COUNT - 1));
        assertEquals(WelcomeActivity.STEP_COUNT - 1,
                WelcomeActivity.clampStep(WelcomeActivity.STEP_COUNT));
        assertEquals(WelcomeActivity.STEP_COUNT - 1,
                WelcomeActivity.clampStep(99));
    }

    @Test
    public void labelAt_returnsEmptyStringForInvalidIndices() {
        String[] empty = {};
        String[] values = {"First", "Second"};

        assertEquals("", KnowledgeGraphData.labelAt(empty, 0));
        assertEquals("", KnowledgeGraphData.labelAt(values, -1));
        assertEquals("", KnowledgeGraphData.labelAt(values, 2));
        assertEquals("First", KnowledgeGraphData.labelAt(values, 0));
        assertEquals("Second", KnowledgeGraphData.labelAt(values, 1));
    }
}
