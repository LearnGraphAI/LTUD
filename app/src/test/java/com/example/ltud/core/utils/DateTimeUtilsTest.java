package com.example.ltud.core.utils;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

public class DateTimeUtilsTest {
    @Test public void parsesMillisecondsAndPreservesNull() {
        Instant value = DateTimeUtils.parseApiTimestamp("2023-11-14T22:13:20.123Z");
        assertEquals(123000000, value.getNano());
        assertNull(DateTimeUtils.parseNullableApiTimestamp(null));
        assertEquals(value, DateTimeUtils.parseNullableApiTimestamp("2023-11-14T22:13:20.123Z"));
    }

    @Test public void rejectsNoncanonicalAndInvalidValues() {
        for (String value : new String[]{"", "1700000000000", "2023-11-14T22:13:20Z",
                "2023-11-14T22:13:20.1234Z", "2023-11-14T22:13:20.000+00:00",
                "2023-02-29T00:00:00.000Z", "2023-11-14T24:00:00.000Z",
                "2016-12-31T23:59:60.000Z", "not-a-date"}) {
            assertThrows(value, DateTimeParseException.class,
                    () -> DateTimeUtils.parseApiTimestamp(value));
        }
        assertThrows(DateTimeParseException.class, () -> DateTimeUtils.parseApiTimestamp(null));
    }

    @Test public void serializesExactlyThreeFractionalDigits() {
        assertEquals("2023-11-14T22:13:20.000Z",
                DateTimeUtils.formatApiTimestamp(Instant.parse("2023-11-14T22:13:20Z")));
        assertEquals("2023-11-14T22:13:20.123Z",
                DateTimeUtils.formatApiTimestamp(Instant.parse("2023-11-14T22:13:20.123Z")));
    }

    @Test public void formatsInExplicitDisplayZoneIncludingDayAndDstBoundaries() {
        Instant value = Instant.parse("2026-12-12T09:13:00Z");
        assertEquals("12/12/2026 16:13", DateTimeUtils.formatDateTime(value,
                ZoneId.of("Asia/Ho_Chi_Minh"), Locale.forLanguageTag("vi")));
        assertEquals("11/12/2026", DateTimeUtils.formatDate(Instant.parse("2026-12-12T01:00:00Z"),
                ZoneId.of("America/Los_Angeles"), Locale.US));
        assertEquals("08/03/2026 03:30", DateTimeUtils.formatDateTime(
                Instant.parse("2026-03-08T07:30:00Z"), ZoneId.of("America/New_York"), Locale.US));
    }

    @Test public void instantsCompareAndSortWithoutNumericConversion() {
        Instant first = DateTimeUtils.parseApiTimestamp("2026-12-12T00:00:00.001Z");
        Instant second = DateTimeUtils.parseApiTimestamp("2026-12-12T00:00:00.002Z");
        List<Instant> values = Arrays.asList(second, first);
        Collections.sort(values);
        assertEquals(Arrays.asList(first, second), values);
        assertTrue(first.isBefore(second));
        assertTrue(second.isAfter(first));
    }
}
