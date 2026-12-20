package com.example.ltud.feature.home;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class HomeSubjectCardTest {

    @Test
    public void forRemote_clampsCoverageBounds() {
        HomeSubjectCard lowCard = HomeSubjectCard.forRemote(1L, "Math", "MATH101", -15);
        HomeSubjectCard zeroCard = HomeSubjectCard.forRemote(1L, "Math", "MATH101", 0);
        HomeSubjectCard midCard = HomeSubjectCard.forRemote(1L, "Math", "MATH101", 64);
        HomeSubjectCard fullCard = HomeSubjectCard.forRemote(1L, "Math", "MATH101", 100);
        HomeSubjectCard highCard = HomeSubjectCard.forRemote(1L, "Math", "MATH101", 140);

        assertTrue(lowCard.hasSubjectId());
        assertEquals(1L, lowCard.getSubjectId());
        assertEquals("Math", lowCard.getTitle());
        assertEquals("MATH101", lowCard.getSubtitle());

        assertEquals(0, lowCard.getCoveragePercent());
        assertEquals(0, zeroCard.getCoveragePercent());
        assertEquals(64, midCard.getCoveragePercent());
        assertEquals(100, fullCard.getCoveragePercent());
        assertEquals(100, highCard.getCoveragePercent());
    }

    @Test
    public void forRemote_normalizesNonPositiveIdsToNoSubjectId() {
        HomeSubjectCard valid = HomeSubjectCard.forRemote(42L, "Calculus", "MATH101", 72);
        HomeSubjectCard zeroId = HomeSubjectCard.forRemote(0L, "Calculus", "MATH101", 72);
        HomeSubjectCard negativeId = HomeSubjectCard.forRemote(-9L, "Calculus", "MATH101", 72);

        assertTrue(valid.hasSubjectId());
        assertEquals(42L, valid.getSubjectId());
        assertFalse(zeroId.hasSubjectId());
        assertEquals(HomeSubjectCard.NO_SUBJECT_ID, zeroId.getSubjectId());
        assertFalse(negativeId.hasSubjectId());
        assertEquals(HomeSubjectCard.NO_SUBJECT_ID, negativeId.getSubjectId());
    }

    @Test
    public void equalsAndHashCode_compareAllValueFields() {
        HomeSubjectCard first = HomeSubjectCard.forRemote(10L, "OS", "CS301", 55);
        HomeSubjectCard identical = HomeSubjectCard.forRemote(10L, "OS", "CS301", 55);
        HomeSubjectCard differentId = HomeSubjectCard.forRemote(11L, "OS", "CS301", 55);
        HomeSubjectCard differentTitle = HomeSubjectCard.forRemote(10L, "AI", "CS301", 55);
        HomeSubjectCard differentSubtitle = HomeSubjectCard.forRemote(10L, "OS", "CS302", 55);
        HomeSubjectCard differentCoverage = HomeSubjectCard.forRemote(10L, "OS", "CS301", 56);

        assertEquals(first, identical);
        assertEquals(first.hashCode(), identical.hashCode());
        assertNotEquals(first, differentId);
        assertNotEquals(first, differentTitle);
        assertNotEquals(first, differentSubtitle);
        assertNotEquals(first, differentCoverage);
    }

    @Test(expected = NullPointerException.class)
    public void forRemote_rejectsNullTitle() {
        HomeSubjectCard.forRemote(1L, null, "MATH101", 50);
    }

    @Test(expected = NullPointerException.class)
    public void forRemote_rejectsNullSubtitle() {
        HomeSubjectCard.forRemote(1L, "OS", null, 50);
    }
}
