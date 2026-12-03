package com.example.ltud.feature.subjects;

import com.example.ltud.R;

import java.util.Arrays;
import java.util.List;

/**
 * Temporary mock subjects payload matching the future local/backend subject list structure.
 */
final class MockSubjectsData {

    private static final SubjectsFragment.SubjectItem[] MOCK_SUBJECTS = {
            new SubjectsFragment.SubjectItem("CS202", R.string.subject_cs202_name, 4, 3, 18, 78,
                    R.drawable.ic_subject_dsa, R.drawable.bg_lg_icon_box_primary, R.color.lg_primary, false),
            new SubjectsFragment.SubjectItem("MATH204", R.string.subject_math204_name, 3, 1, 14, 92,
                    R.drawable.ic_subject_math, R.drawable.bg_lg_icon_box_mastered, R.color.lg_mastered, true),
            new SubjectsFragment.SubjectItem("CS201", R.string.subject_cs201_name, 4, 5, 22, 64,
                    R.drawable.ic_subject_cpu, R.drawable.bg_lg_icon_box_fragile, R.color.lg_fragile_text, false),
            new SubjectsFragment.SubjectItem("CS301", R.string.subject_cs301_name, 3, 2, 16, 85,
                    R.drawable.ic_subject_db, R.drawable.bg_lg_icon_box_blue, R.color.lg_primary, false)
    };

    private MockSubjectsData() {
    }

    static List<SubjectsFragment.SubjectItem> getDefaultSubjects() {
        return Arrays.asList(MOCK_SUBJECTS);
    }
}
