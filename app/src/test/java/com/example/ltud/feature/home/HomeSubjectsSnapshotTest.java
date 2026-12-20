package com.example.ltud.feature.home;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

import com.example.ltud.data.remote.dto.SubjectDto;

import org.junit.Test;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class HomeSubjectsSnapshotTest {

    private static final Instant NOW = Instant.parse("2026-12-20T00:00:00.000Z");

    @Test
    public void empty_returnsZeroCountAndNoCards() {
        HomeSubjectsSnapshot empty = HomeSubjectsSnapshot.empty();

        assertEquals(0, empty.getTotalSubjectCount());
        assertTrue(empty.isEmpty());
        assertTrue(empty.getCards().isEmpty());
    }

    @Test
    public void of_clampsNegativeTotalAndCopiesListDefensively() {
        List<HomeSubjectCard> mutable = new ArrayList<>();
        mutable.add(HomeSubjectCard.forRemote(1L, "Math", "MATH101", 80));

        HomeSubjectsSnapshot snapshot = HomeSubjectsSnapshot.of(-4, mutable);
        mutable.clear();

        assertEquals(0, snapshot.getTotalSubjectCount());
        assertEquals(1, snapshot.getCards().size());
        assertFalse(snapshot.isEmpty());
    }

    @Test(expected = UnsupportedOperationException.class)
    public void getCards_returnsUnmodifiableList() {
        HomeSubjectsSnapshot snapshot = HomeSubjectsSnapshot.of(
                1,
                Arrays.asList(HomeSubjectCard.forRemote(1L, "Math", "MATH101", 80))
        );

        snapshot.getCards().clear();
    }

    @Test
    public void fromRemotePage_prefersTrimmedCodeFallsBackAndClampsNegativeCounts() {
        SubjectDto withCode = subject(10L, "Calculus", "  MATH101  ", 125, 4, 2);
        SubjectDto blankCode = subject(20L, "Algorithms", "   ", -15, -3, 1);
        SubjectDto nullCode = subject(30L, "Databases", null, 64, 5, -2);
        SubjectDto.SubjectsPageDto page = new SubjectDto.SubjectsPageDto(
                Arrays.asList(withCode, blankCode, nullCode),
                null
        );

        HomeSubjectsSnapshot snapshot = HomeSubjectsSnapshot.fromRemotePage(
                page,
                (docs, gaps) -> docs + " docs / " + gaps + " gaps"
        );

        assertEquals(3, snapshot.getTotalSubjectCount());
        assertEquals(3, snapshot.getCards().size());

        HomeSubjectCard first = snapshot.getCards().get(0);
        assertEquals(10L, first.getSubjectId());
        assertTrue(first.hasSubjectId());
        assertEquals("Calculus", first.getTitle());
        assertEquals("MATH101", first.getSubtitle());
        assertEquals(100, first.getCoveragePercent());

        HomeSubjectCard second = snapshot.getCards().get(1);
        assertEquals(20L, second.getSubjectId());
        assertEquals("0 docs / 1 gaps", second.getSubtitle());
        assertEquals(0, second.getCoveragePercent());

        HomeSubjectCard third = snapshot.getCards().get(2);
        assertEquals(30L, third.getSubjectId());
        assertEquals("5 docs / 0 gaps", third.getSubtitle());
        assertEquals(64, third.getCoveragePercent());
    }

    @Test
    public void fromRemotePage_usesSummaryTotalAndClampsNegativeSummaryTotal() {
        SubjectDto.SubjectsPageDto withSummary = new SubjectDto.SubjectsPageDto(
                Arrays.asList(subject(1L, "OS", "CS301", 50, 2, 1)),
                new SubjectDto.DashboardSummaryDto(7, 10, 3, 55.0)
        );
        SubjectDto.SubjectsPageDto withNegativeSummary = new SubjectDto.SubjectsPageDto(
                Arrays.asList(subject(1L, "OS", "CS301", 50, 2, 1)),
                new SubjectDto.DashboardSummaryDto(-2, 0, 0, 0.0)
        );

        assertEquals(7, HomeSubjectsSnapshot.fromRemotePage(withSummary, (d, g) -> "").getTotalSubjectCount());
        assertEquals(0, HomeSubjectsSnapshot.fromRemotePage(withNegativeSummary, (d, g) -> "").getTotalSubjectCount());
    }

    @Test
    public void equalsAndHashCode_compareCountAndCards() {
        HomeSubjectCard card = HomeSubjectCard.forRemote(1L, "Math", "MATH101", 80);
        HomeSubjectsSnapshot first = HomeSubjectsSnapshot.of(3, Arrays.asList(card));
        HomeSubjectsSnapshot identical = HomeSubjectsSnapshot.of(3, Arrays.asList(card));
        HomeSubjectsSnapshot differentCount = HomeSubjectsSnapshot.of(4, Arrays.asList(card));

        assertEquals(first, identical);
        assertEquals(first.hashCode(), identical.hashCode());
        assertNotEquals(first, differentCount);
    }

    private static SubjectDto subject(
            long id,
            String name,
            String code,
            int coverage,
            int documents,
            int gaps
    ) {
        return new SubjectDto(id, "user-1", name, code, null, "#4F46E5", coverage, documents, gaps, NOW, NOW);
    }
}
