package com.example.ltud.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;

import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.example.ltud.core.preferences.AppPreferences;
import com.example.ltud.data.remote.dto.AnalyticsOverviewDto;
import com.example.ltud.data.remote.dto.FlashcardDto;
import com.example.ltud.data.remote.dto.GlobalSearchResultDto;
import com.example.ltud.data.remote.dto.SubjectDto;
import com.example.ltud.data.remote.dto.UserProfileDto;

import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.List;
import java.time.Instant;

/** Instrumented tests verifying JSON DTO deserialization and avatar URL preferences sync. */
@RunWith(AndroidJUnit4.class)
public class BackendDtoAndProfileCacheInstrumentedTest {

    @Test
    public void userProfileDto_andPreferencesSync_handleNullAndValidFields() throws Exception {
        JSONObject json = new JSONObject()
                .put("id", "usr_123")
                .put("full_name", "Nguyen Van A")
                .put("email", "a@example.com")
                .put("avatar_url", "https://cdn.example.com/a.png")
                .put("university", "HUST")
                .put("major", JSONObject.NULL)
                .put("auth_provider", "EMAIL")
                .put("created_at", "2023-11-14T22:13:20.000Z");

        UserProfileDto dto = UserProfileDto.fromJson(json);
        assertEquals("usr_123", dto.id);
        assertEquals(Instant.parse("2023-11-14T22:13:20Z"), dto.createdAt);
        assertEquals("Nguyen Van A", dto.fullName);
        assertEquals("https://cdn.example.com/a.png", dto.avatarUrl);
        assertEquals("HUST", dto.university);
        assertNull(dto.major);
        assertTrue(dto.majorPresent);

        Context context = ApplicationProvider.getApplicationContext();
        AppPreferences prefs = new AppPreferences(context);
        prefs.syncAuthenticatedProfile(
                dto.id, dto.fullName, dto.email,
                dto.universityPresent, dto.university,
                dto.majorPresent, dto.major);
        prefs.syncAuthenticatedAvatarUrl(dto.avatarUrlPresent, dto.avatarUrl);
        assertEquals("HUST", prefs.getProfileUniversity());
        assertNull(prefs.getProfileMajor());
        assertEquals("https://cdn.example.com/a.png", prefs.getProfileAvatarUrl());
    }

    @Test
    public void subjectFlashcardAnalyticsAndSearchDtos_parseSnakeCasePayloads() throws Exception {
        JSONArray subjectArray = new JSONArray().put(new JSONObject()
                .put("id", 7L)
                .put("user_id", "usr_123")
                .put("name", "Operating Systems")
                .put("code", "CS302")
                .put("coverage_percent", 82)
                .put("document_count", 4)
                .put("created_at", "2023-11-14T22:13:20.000Z")
                .put("updated_at", "2023-11-15T22:13:20.123Z")
                .put("gap_count", 1));
        JSONObject meta = new JSONObject().put("summary", new JSONObject()
                .put("total_subjects", 1)
                .put("total_documents", 4)
                .put("total_gaps", 1)
                .put("average_coverage_percent", 82.0));
        SubjectDto.SubjectsPageDto page = SubjectDto.SubjectsPageDto.fromResponse(subjectArray, meta);
        assertEquals(1, page.subjects.size());
        assertEquals("Operating Systems", page.subjects.get(0).name);
        assertEquals(82, page.subjects.get(0).coveragePercent);

        List<FlashcardDto> cards = FlashcardDto.listFromJson(new JSONArray().put(new JSONObject()
                .put("id", 11L)
                .put("subject_id", 7L)
                .put("front", "What is a mutex?")
                .put("back", "Mutual exclusion lock")
                .put("user_id", "student").put("lapses", 0)
                .put("difficulty", 2)
                .put("is_suspended", false)
                .put("repetitions", 3)
                .put("interval_days", 21)
                .put("last_reviewed_at", JSONObject.NULL)
                .put("next_review_at", "2023-11-16T22:13:20.000Z")
                .put("created_at", "2023-11-14T22:13:20.000Z")
                .put("updated_at", "2023-11-15T22:13:20.123Z")
                .put("ease_factor", 2.5)));
        assertEquals(1, cards.size());
        assertFalse(cards.get(0).isSuspended);
        assertEquals(21, cards.get(0).intervalDays);

        AnalyticsOverviewDto overview = AnalyticsOverviewDto.fromJson(new JSONObject()
                .put("streak", new JSONObject().put("current_days", 5).put("longest_days", 12))
                .put("study_time", new JSONObject().put("total_minutes", 90).put("completed_sessions", 4))
                .put("due_reviews_count", 3)
                .put("ebbinghaus_retention", new JSONObject()
                        .put("average_retention_percent", 86.4)
                        .put("reviewed_concepts_count", 18))
                .put("weak_concepts", new JSONArray().put(new JSONObject()
                        .put("node_id", 9L)
                        .put("subject_id", 7L)
                        .put("subject_name", "Operating Systems")
                        .put("title", "Deadlocks")
                        .put("mastery_status", "GAP")
                        .put("mastery_score", 40)
                        .put("incorrect_attempts", 3)
                        .put("total_attempts", 5)
                        .put("accuracy_percent", 40.0))));
        assertEquals(5, overview.currentStreakDays);
        assertEquals(3, overview.dueReviewsCount);
        assertEquals("Deadlocks", overview.weakConcepts.get(0).title);

        GlobalSearchResultDto search = GlobalSearchResultDto.fromJson(new JSONObject()
                .put("query", "dead")
                .put("subjects", new JSONArray())
                .put("documents", new JSONArray())
                .put("concepts", new JSONArray().put(new JSONObject()
                        .put("id", 9L)
                        .put("subject_id", 7L)
                        .put("subject_name", "Operating Systems")
                        .put("title", "Deadlocks")
                        .put("summary", "Circular wait")
                        .put("mastery_status", "GAP")
                        .put("mastery_score", 40))));
        assertEquals(1, search.totalCount());
        assertEquals("Deadlocks", search.concepts.get(0).title);
    }
}
