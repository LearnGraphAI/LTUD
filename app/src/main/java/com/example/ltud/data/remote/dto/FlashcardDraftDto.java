package com.example.ltud.data.remote.dto;

import org.json.JSONException;
import org.json.JSONObject;

/** Editable flashcard content with the source node and assigned difficulty. */
public final class FlashcardDraftDto {
    public static final int FRONT_LIMIT = 2000;
    public static final int BACK_LIMIT = 5000;

    public final long nodeId;
    public final String front;
    public final String back;
    public final int difficulty;

    public FlashcardDraftDto(long nodeId, String front, String back, int difficulty) {
        this.nodeId = nodeId;
        this.front = front;
        this.back = back;
        this.difficulty = difficulty;
    }

    public static FlashcardDraftDto fromJson(JSONObject json) throws JSONException {
        long nodeId = json.getLong("node_id");
        String front = json.getString("front").trim();
        String back = json.getString("back").trim();
        int difficulty = json.getInt("difficulty");
        if (nodeId <= 0 || difficulty < 1 || difficulty > 3
                || front.isEmpty() || front.codePointCount(0, front.length()) > FRONT_LIMIT
                || back.isEmpty() || back.codePointCount(0, back.length()) > BACK_LIMIT) {
            throw new JSONException("Invalid flashcard draft");
        }
        return new FlashcardDraftDto(nodeId, front, back, difficulty);
    }

    public JSONObject toJson() throws JSONException {
        return new JSONObject()
                .put("node_id", nodeId)
                .put("front", front.trim())
                .put("back", back.trim())
                .put("difficulty", difficulty);
    }
}
