package com.example.ltud.feature.subjects;

import static org.junit.Assert.assertEquals;

import com.example.ltud.data.remote.dto.SubjectDto;

import org.junit.Test;

import java.time.Instant;
import java.util.Arrays;
import java.util.List;

/** Unit tests for remote subject search filtering and coverage sorting. */
public class RemoteSubjectsFilterTest {

    @Test
    public void filterAndSortRemoteSubjects_filtersByNameCodeDescriptionAndSortsByCoverage() {
        List<SubjectDto> source = Arrays.asList(
                new SubjectDto(1L, "u1", "Linear Algebra", "MATH204", "Matrix theory",
                        "#4F46E5", 45, 3, 2, Instant.parse("2026-12-01T00:00:00Z"), Instant.parse("2026-12-02T00:00:00Z")),
                new SubjectDto(2L, "u1", "Algorithms", "CS301", "Graph and matrix algorithms",
                        "#10B981", 90, 6, 0, Instant.parse("2026-12-01T00:00:00Z"), Instant.parse("2026-12-04T00:00:00Z")),
                new SubjectDto(3L, "u1", "Databases", "DB101", "Relational algebra",
                        "#F59E0B", 70, 4, 1, Instant.parse("2026-12-01T00:00:00Z"), Instant.parse("2026-12-03T00:00:00Z"))
        );

        List<SubjectDto> byQuery = SubjectsFragment.filterAndSortRemoteSubjects(
                source, "matrix", true);
        assertEquals(2, byQuery.size());
        assertEquals(2L, byQuery.get(0).id);
        assertEquals(1L, byQuery.get(1).id);

        List<SubjectDto> sortedAll = SubjectsFragment.filterAndSortRemoteSubjects(
                source, "", true);
        assertEquals(Arrays.asList(2L, 3L, 1L),
                Arrays.asList(sortedAll.get(0).id, sortedAll.get(1).id, sortedAll.get(2).id));
    }
}
