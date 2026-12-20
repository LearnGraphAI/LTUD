package com.example.ltud.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;

import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.example.ltud.data.remote.dto.FlashcardDto;
import com.example.ltud.data.remote.dto.GlobalSearchResultDto;
import com.example.ltud.data.remote.dto.JsonHelper;
import com.example.ltud.data.remote.dto.SubjectDto;
import com.example.ltud.data.remote.dto.UserProfileDto;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.time.Instant;

@RunWith(AndroidJUnit4.class)
public class ApiTimestampInstrumentedTest {
    private static final String TIME = "2023-11-14T22:13:20.123Z";

    @Test public void requiredAndNullableFieldsRejectMissingMalformedAndNumericValues() throws Exception {
        JSONObject json = new JSONObject();
        assertThrows(JSONException.class, () -> JsonHelper.requiredTimestamp(json, "at"));
        assertThrows(JSONException.class, () -> JsonHelper.nullableTimestamp(json, "at"));
        json.put("at", JSONObject.NULL);
        assertNull(JsonHelper.nullableTimestamp(json, "at"));
        assertThrows(JSONException.class, () -> JsonHelper.requiredTimestamp(json, "at"));
        for (Object invalid : new Object[]{1700000000000L, "1700000000000", true, "bad",
                "2023-11-14T22:13:20.123+07:00", ""}) {
            json.put("at", invalid);
            assertThrows(JSONException.class, () -> JsonHelper.requiredTimestamp(json, "at"));
            assertThrows(JSONException.class, () -> JsonHelper.nullableTimestamp(json, "at"));
        }
        json.put("at", TIME);
        assertEquals(Instant.parse(TIME), JsonHelper.nullableTimestamp(json, "at"));
    }

    @Test public void userAndSubjectRequireEveryContractedTimestamp() throws Exception {
        JSONObject user = new JSONObject().put("id", "u").put("full_name", "User")
                .put("created_at", TIME);
        assertEquals(Instant.parse(TIME), UserProfileDto.fromJson(user).createdAt);
        user.remove("created_at");
        assertThrows(JSONException.class, () -> UserProfileDto.fromJson(user));
        JSONObject subject = new JSONObject().put("id", 1).put("name", "Subject")
                .put("created_at", TIME).put("updated_at", TIME);
        assertEquals(Instant.parse(TIME), SubjectDto.fromJson(subject).updatedAt);
        for (String field : new String[]{"created_at", "updated_at"}) {
            subject.put(field, 1700000000000L);
            assertThrows(JSONException.class, () -> SubjectDto.fromJson(subject));
            subject.put(field, TIME);
        }
    }

    @Test public void flashcardsAndSearchDocumentsPreserveInstantsAndNulls() throws Exception {
        JSONObject card = new JSONObject().put("id", 1).put("subject_id", 2)
                .put("front", "Question").put("back", "Answer")
                .put("user_id", "student").put("difficulty", 1).put("is_suspended", false)
                .put("interval_days", 0).put("repetitions", 0).put("lapses", 0).put("ease_factor", 2.5)
                .put("last_reviewed_at", JSONObject.NULL).put("next_review_at", TIME)
                .put("created_at", TIME).put("updated_at", TIME);
        FlashcardDto parsed = FlashcardDto.fromJson(card);
        assertNull(parsed.lastReviewedAt);
        assertEquals(Instant.parse(TIME), parsed.nextReviewAt);
        assertEquals(Instant.parse(TIME), parsed.createdAt);
        assertEquals(Instant.parse(TIME), parsed.updatedAt);
        card.put("last_reviewed_at", TIME);
        assertEquals(Instant.parse(TIME), FlashcardDto.fromJson(card).lastReviewedAt);
        for (String field : new String[]{"last_reviewed_at", "next_review_at", "created_at", "updated_at"}) {
            card.put(field, 1700000000000L);
            assertThrows(JSONException.class, () -> FlashcardDto.fromJson(card));
            card.put(field, TIME);
        }
        card.remove("difficulty");
        assertThrows(JSONException.class, () -> FlashcardDto.fromJson(card));
        JSONObject document = new JSONObject().put("id", 4).put("created_at", TIME);
        JSONObject search = new JSONObject().put("documents", new JSONArray().put(document));
        assertEquals(Instant.parse(TIME), GlobalSearchResultDto.fromJson(search).documents.get(0).createdAt);
        document.remove("created_at");
        assertThrows(JSONException.class, () -> GlobalSearchResultDto.fromJson(search));
    }
}
