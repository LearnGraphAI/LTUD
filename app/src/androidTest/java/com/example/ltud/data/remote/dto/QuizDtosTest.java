package com.example.ltud.data.remote.dto;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import org.junit.Test;

public class QuizDtosTest {

    @Test
    public void libraryPageParsesNullableSubjectCodeAndLatestSession() throws JSONException {
        JSONArray data = new JSONArray("[{"
                + "\"quiz_id\":\"0123456789abcdef0123456789abcdef\","
                + "\"title\":\"Quy hoạch động\","
                + "\"source_type\":\"CONCEPT\","
                + "\"difficulty\":2,"
                + "\"question_count\":10,"
                + "\"created_at\":\"2026-12-19T13:15:00.000Z\","
                + "\"status\":\"COMPLETED\","
                + "\"subject_id\":1,"
                + "\"subject_name\":\"Cấu trúc Dữ liệu\","
                + "\"subject_code\":null,"
                + "\"mcq_count\":8,"
                + "\"open_count\":2,"
                + "\"completed_session_count\":3,"
                + "\"answered_count\":10,"
                + "\"session_count\":3,"
                + "\"latest_session\":{"
                + "  \"session_id\":42,\"number\":3,\"status\":\"COMPLETED\","
                + "  \"started_at\":\"2026-12-19T13:05:00.000Z\","
                + "  \"completed_at\":\"2026-12-19T13:15:00.000Z\","
                + "  \"score\":8.2"
                + "},"
                + "\"best_score\":8.2,"
                + "\"change_from_first\":1.4"
                + "}]");
        JSONObject meta = new JSONObject("{\"pagination\":{\"page\":1,\"limit\":50,\"total_items\":1,\"total_pages\":1,\"has_next\":false,\"has_previous\":false}}");

        QuizDtos.LibraryPageDto page = QuizDtos.LibraryPageDto.fromResponse(data, meta);
        assertEquals(1, page.items.size());
        QuizDtos.LibraryEntryDto entry = page.items.get(0);
        assertNull(entry.subjectCode);
        assertEquals("Cấu trúc Dữ liệu", entry.displaySubjectLabel());
        assertEquals(3, entry.completedSessionCount);
        assertNotNull(entry.latestSession);
        assertEquals(8.2, entry.latestSession.score, 0.001);
    }

    @Test
    public void quizDetailParsesStrengthsMissingPointsAndEvidenceFlags() throws JSONException {
        JSONObject data = new JSONObject("{"
                + "\"quiz_id\":\"0123456789abcdef0123456789abcdef\","
                + "\"title\":\"Dijkstra\","
                + "\"source_type\":\"KNOWLEDGE_GAPS\","
                + "\"difficulty\":2,"
                + "\"question_count\":1,"
                + "\"created_at\":\"2026-12-20T08:00:00.000Z\","
                + "\"subject_id\":1,"
                + "\"subject_name\":\"DSA\","
                + "\"subject_code\":\"CS202\","
                + "\"mcq_count\":0,"
                + "\"open_count\":1,"
                + "\"session\":{\"session_id\":9,\"number\":1,\"status\":\"COMPLETED\",\"started_at\":\"2026-12-20T08:01:00.000Z\",\"completed_at\":\"2026-12-20T08:05:00.000Z\",\"score\":7.5},"
                + "\"questions\":[{"
                + "  \"question_id\":11,\"node_id\":5,\"parent_question_id\":null,"
                + "  \"question_type\":\"SOCRATIC_OPEN\",\"question_text\":\"Why?\","
                + "  \"options_json\":null,\"difficulty\":2,\"is_archived\":false,"
                + "  \"node_title\":\"Dijkstra\",\"source_documents\":[{\"scan_id\":6,\"title\":\"Ch.05\"}],"
                + "  \"attempt\":{\"attempt_id\":99,\"question_id\":11,\"user_answer\":\"Greedy\",\"is_correct\":false,\"score\":75,\"ai_feedback\":\"Good\",\"strengths\":[\"FIFO\"],\"missing_points\":[\"Example\"],\"timestamp\":\"2026-12-20T08:04:00.000Z\"},"
                + "  \"correct_answer\":\"Reference\",\"explanation\":\"Because\""
                + "}],"
                + "\"totals\":{\"correct\":0,\"partial\":1,\"incorrect\":0,\"unanswered\":0},"
                + "\"mastery\":[{\"node_id\":5,\"title\":\"Dijkstra\",\"before\":40,\"after\":55,\"status_before\":\"FRAGILE\",\"status_after\":\"FRAGILE\",\"evidence_count\":1,\"has_sufficient_evidence\":false}]"
                + "}");

        QuizDtos.QuizDetailDto detail = QuizDtos.QuizDetailDto.fromJson(data);
        assertEquals("CS202", detail.displaySubjectLabel());
        assertEquals(1, detail.questions.size());
        assertEquals("Ch.05", detail.questions.get(0).sourceDocuments.get(0).title);
        assertNotNull(detail.questions.get(0).attempt);
        assertEquals("FIFO", detail.questions.get(0).attempt.strengths.get(0));
        assertEquals("Example", detail.questions.get(0).attempt.missingPoints.get(0));
        assertEquals(Boolean.FALSE, detail.mastery.get(0).hasSufficientEvidence);
    }

    @Test(expected = JSONException.class)
    public void malformedTimestampThrowsJsonException() throws JSONException {
        JSONObject bad = new JSONObject("{\"session_id\":1,\"number\":1,\"status\":\"IN_PROGRESS\",\"started_at\":\"2026-12-20\",\"completed_at\":null,\"score\":null}");
        QuizDtos.SessionSummaryDto.fromJson(bad);
    }
}
