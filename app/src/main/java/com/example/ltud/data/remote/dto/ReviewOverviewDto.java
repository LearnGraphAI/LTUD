package com.example.ltud.data.remote.dto;

import androidx.annotation.NonNull;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class ReviewOverviewDto {
    public final int dueCount;
    public final List<FlashcardDto> dueCards;
    public final int laterToday;
    public final List<Day> upcoming;
    public final Reminder reminder;

    public static final class Day {
        public final LocalDate date;
        public final int count;

        private Day(JSONObject json) throws JSONException {
            date = LocalDate.parse(json.getString("date"));
            count = json.getInt("count");
        }
    }

    public static final class Reminder {
        public final boolean enabled;
        public final String time;
        public final ZoneId zone;

        private Reminder(JSONObject json) throws JSONException {
            enabled = json.getBoolean("enabled");
            time = json.getString("time");
            if (!time.equals("08:00") && !time.equals("20:00") && !time.equals("21:00")) {
                throw new JSONException("Invalid reminder time");
            }
            zone = ZoneId.of(json.getString("timezone"));
        }

        public static Reminder fromJson(@NonNull JSONObject json) throws JSONException {
            try {
                return new Reminder(json);
            } catch (DateTimeException error) {
                throw new JSONException("Invalid reminder zone");
            }
        }
    }

    public ReviewOverviewDto(@NonNull JSONObject json) throws JSONException {
        dueCount = json.getInt("due_count");
        dueCards = Collections.unmodifiableList(FlashcardDto.listFromJson(json.getJSONArray("due_cards")));
        laterToday = json.getInt("later_today");
        reminder = Reminder.fromJson(json.getJSONObject("reminder"));
        JSONArray days = json.getJSONArray("upcoming");
        List<Day> rows = new ArrayList<>();
        try {
            for (int i = 0; i < days.length(); i++) {
                rows.add(new Day(days.getJSONObject(i)));
            }
        } catch (DateTimeException error) {
            throw new JSONException("Invalid review date");
        }
        upcoming = Collections.unmodifiableList(rows);
    }
}
