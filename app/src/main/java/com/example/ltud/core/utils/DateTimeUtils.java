package com.example.ltud.core.utils;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;
import java.time.format.DateTimeParseException;
import java.util.Locale;
import java.util.regex.Pattern;

/** API instants and explicit-zone display formatting; never fabricates missing times. */
public final class DateTimeUtils {
    private static final Pattern API_TIMESTAMP = Pattern.compile(
            "\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}:\\d{2}\\.\\d{3}Z");
    private static final DateTimeFormatter API_FORMAT = new DateTimeFormatterBuilder()
            .appendInstant(3).toFormatter(Locale.ROOT);

    private DateTimeUtils() { }

    @NonNull
    public static Instant parseApiTimestamp(@NonNull String value) {
        if (value == null || !API_TIMESTAMP.matcher(value).matches()) {
            throw new DateTimeParseException("Expected UTC timestamp with milliseconds", "", 0);
        }
        Instant instant = Instant.parse(value);
        // Reject normalized invalid calendar values, including leap-second/24:00 input.
        if (!API_FORMAT.format(instant).equals(value)) {
            throw new DateTimeParseException("Noncanonical API timestamp", "", 0);
        }
        return instant;
    }

    @Nullable
    public static Instant parseNullableApiTimestamp(@Nullable String value) {
        return value == null ? null : parseApiTimestamp(value);
    }

    @NonNull
    public static String formatApiTimestamp(@NonNull Instant value) {
        return API_FORMAT.format(value);
    }

    @NonNull
    public static ZonedDateTime inZone(@NonNull Instant value, @NonNull ZoneId zone) {
        return value.atZone(zone);
    }

    @NonNull
    public static String formatDate(@NonNull Instant value, @NonNull ZoneId zone,
                                    @NonNull Locale locale) {
        return DateTimeFormatter.ofPattern("dd/MM/uuuu", locale).format(inZone(value, zone));
    }

    @NonNull
    public static String formatDateTime(@NonNull Instant value, @NonNull ZoneId zone,
                                        @NonNull Locale locale) {
        return DateTimeFormatter.ofPattern("dd/MM/uuuu HH:mm", locale).format(inZone(value, zone));
    }
}
