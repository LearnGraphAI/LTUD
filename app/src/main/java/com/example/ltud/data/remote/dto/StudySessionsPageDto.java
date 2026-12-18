package com.example.ltud.data.remote.dto;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** One page of completed subject study sessions. */
public final class StudySessionsPageDto {
    public final List<StudySessionDto> sessions;
    public final boolean hasNext;

    private StudySessionsPageDto(JSONObject data, JSONObject meta) throws JSONException {
        JSONArray items = data.getJSONArray("sessions");
        List<StudySessionDto> parsed = new ArrayList<>(items.length());
        for (int index = 0; index < items.length(); index++) {
            parsed.add(StudySessionDto.fromJson(items.getJSONObject(index)));
        }
        sessions = Collections.unmodifiableList(parsed);
        hasNext = meta.getJSONObject("pagination").getBoolean("has_next");
    }

    public static StudySessionsPageDto fromJson(JSONObject data, JSONObject meta) throws JSONException {
        return new StudySessionsPageDto(data, meta);
    }
}
