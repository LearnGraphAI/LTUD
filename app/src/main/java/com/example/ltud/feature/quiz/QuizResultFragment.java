package com.example.ltud.feature.quiz;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.ViewModelProvider;

import com.example.ltud.R;
import com.example.ltud.core.base.BaseFragment;
import com.example.ltud.core.ui.StudyMarkdownRenderer;
import com.example.ltud.data.remote.dto.QuizDtos;
import com.example.ltud.databinding.FragmentQuizResultBinding;
import com.example.ltud.databinding.ItemQuizHistoryRowBinding;
import com.example.ltud.databinding.ItemQuizMasteryRowBinding;
import com.example.ltud.databinding.ItemQuizReviewRowBinding;
import com.example.ltud.feature.quiz.data.QuizScoreCalculator;
import com.example.ltud.feature.quiz.model.QuizSourceType;
import com.google.android.material.snackbar.Snackbar;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * 06.Q3 — Quiz results, session history, answer review, and mastery snapshot screen.
 */
public final class QuizResultFragment extends BaseFragment<FragmentQuizResultBinding> {

    private static final String ARG_SUBJECT_ID = "arg_subject_id";
    private static final String ARG_QUIZ_ID = "arg_quiz_id";
    private static final String ARG_SESSION_ID = "arg_session_id";

    private QuizFlowViewModel viewModel;
    private long subjectId;
    private String quizId;
    private long viewedSessionId;
    @Nullable
    private QuizDtos.QuizDetailDto currentDetail;
    @NonNull
    private List<QuizDtos.SessionSummaryDto> allSessions = Collections.emptyList();
    private boolean showAllHistory;
    private boolean filterNeedsReviewOnly;

    @NonNull
    public static QuizResultFragment newInstance(long subjectId, @NonNull String quizId, long sessionId) {
        QuizResultFragment fragment = new QuizResultFragment();
        Bundle args = new Bundle();
        args.putLong(ARG_SUBJECT_ID, subjectId);
        args.putString(ARG_QUIZ_ID, quizId);
        args.putLong(ARG_SESSION_ID, sessionId);
        fragment.setArguments(args);
        return fragment;
    }

    @NonNull
    @Override
    protected FragmentQuizResultBinding createBinding(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container
    ) {
        return FragmentQuizResultBinding.inflate(inflater, container, false);
    }

    @Override
    protected void initViews() {
        viewModel = new ViewModelProvider(requireActivity()).get(QuizFlowViewModel.class);
        subjectId = requireArguments().getLong(ARG_SUBJECT_ID, 0L);
        quizId = requireArguments().getString(ARG_QUIZ_ID, "");
        viewedSessionId = requireArguments().getLong(ARG_SESSION_ID, 0L);
    }

    @Override
    protected void initListeners() {
        FragmentQuizResultBinding b = getBinding();
        b.headerTopBar.setOnBackClickListener(v ->
                QuizNavigator.withNavigator(this, QuizNavigator::openLibrary));
        b.btnResultLibrary.setOnClickListener(v ->
                QuizNavigator.withNavigator(this, QuizNavigator::openLibrary));
        b.btnToggleAllHistory.setOnClickListener(v -> {
            showAllHistory = !showAllHistory;
            renderHistoryList();
        });
        b.chipGroupReviewFilter.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) return;
            filterNeedsReviewOnly = checkedIds.get(0) == R.id.chipReviewNeedsReview;
            renderReviewAnswers();
        });
        b.btnNextGraph.setOnClickListener(v -> {
            String name = currentDetail != null ? currentDetail.subjectName : null;
            QuizNavigator.withNavigator(this, nav -> nav.openKnowledgeGraph(subjectId, name));
        });
        b.btnNextFlashcard.setOnClickListener(v ->
                QuizNavigator.withNavigator(this, QuizNavigator::openFlashcards));
        b.btnNextWeak.setOnClickListener(v ->
                QuizNavigator.withNavigator(this,
                        nav -> nav.openCreate(QuizSourceType.WEAK_CONCEPTS, subjectId)));
    }

    @Override
    protected void loadData() {
        loadSessionDetail(viewedSessionId, false);
        loadSessionsHistory();
    }

    private void loadSessionDetail(long targetSessionId, boolean resetFilter) {
        viewModel.getSessionDetail(subjectId, quizId, targetSessionId, result -> {
            if (!hasBinding()) return;
            if (result.isSuccess() && result.value != null) {
                currentDetail = result.value;
                viewedSessionId = targetSessionId;
                if (resetFilter) {
                    filterNeedsReviewOnly = false;
                    getBinding().chipReviewAll.setChecked(true);
                }
                renderAll();
            } else {
                // Keep currently viewed result on error and offer retry.
                Snackbar.make(getBinding().getRoot(),
                        R.string.quiz_result_history_error, Snackbar.LENGTH_LONG)
                        .setAction(R.string.quiz_retry_action,
                                v -> loadSessionDetail(targetSessionId, resetFilter))
                        .show();
            }
        });
    }

    private void loadSessionsHistory() {
        viewModel.listSessions(subjectId, quizId, result -> {
            if (!hasBinding()) return;
            if (result.isSuccess() && result.value != null) {
                allSessions = result.value.sessions;
                renderHistoryAndBottomAction();
            }
        });
    }

    private void renderAll() {
        if (!hasBinding() || currentDetail == null) return;
        QuizDtos.QuizDetailDto d = currentDetail;
        QuizDtos.SessionSummaryDto session = d.session;
        if (session == null) return;

        FragmentQuizResultBinding b = getBinding();
        Locale locale = getResources().getConfiguration().getLocales().get(0);

        b.headerTopBar.setPillText(getString(R.string.quiz_session_attempt_badge, session.number));
        b.tvHeroTitle.setText(getString(R.string.quiz_result_hero_title, d.title, session.number));

        String formattedDate = session.completedAt != null
                ? DateTimeFormatter.ofPattern("dd/MM · HH:mm", locale)
                        .withZone(ZoneId.systemDefault())
                        .format(session.completedAt)
                : "—";
        b.tvHeroDate.setText(getString(R.string.quiz_result_completed_at, formattedDate));

        double score = session.score != null
                ? session.score
                : QuizScoreCalculator.scoreOutOf10(d.questions);
        b.tvHeroScore.setText(getString(
                R.string.quiz_result_score_out_of_10,
                QuizScoreCalculator.formatScore(score, locale)
        ));

        int wrongAndUnanswered = d.totals.incorrect + d.totals.unanswered;
        b.tvStatFull.setText("✓ " + d.totals.correct);
        b.tvStatPartial.setText("◐ " + d.totals.partial);
        b.tvStatWrong.setText("✕ " + wrongAndUnanswered);

        int totalPts = QuizScoreCalculator.totalPoints(d.questions);
        int maxPts = QuizScoreCalculator.maxPoints(d.questions);
        b.tvPointsCaption.setText(getString(
                R.string.quiz_result_points_caption,
                QuizScoreCalculator.formatInteger(totalPts, locale),
                QuizScoreCalculator.formatInteger(maxPts, locale)
        ));

        renderHistoryAndBottomAction();
        renderReviewAnswers();
        renderMasteryRows(d);
    }

    private void renderHistoryAndBottomAction() {
        if (!hasBinding() || currentDetail == null) return;
        renderHistoryList();
        FragmentQuizResultBinding b = getBinding();

        QuizDtos.SessionSummaryDto openSession = null;
        int completedCount = 0;
        for (QuizDtos.SessionSummaryDto s : allSessions) {
            if (!s.isCompleted() && openSession == null) {
                openSession = s;
            } else if (s.isCompleted()) {
                completedCount++;
            }
        }

        if (openSession != null) {
            final long resumeSessionId = openSession.sessionId;
            b.cardActiveRetryBanner.setVisibility(View.VISIBLE);
            b.tvActiveRetryTitle.setText(getString(
                    R.string.quiz_result_active_retry_title,
                    openSession.number,
                    currentDetail.getAnsweredCount(),
                    currentDetail.questionCount
            ));
            b.btnResultPrimary.setText(getString(
                    R.string.quiz_action_continue_attempt, openSession.number));
            b.btnResultPrimary.setOnClickListener(v ->
                    QuizNavigator.withNavigator(this,
                            nav -> nav.openSession(subjectId, quizId, resumeSessionId)));
        } else {
            b.cardActiveRetryBanner.setVisibility(View.GONE);
            int nextNum = (allSessions.isEmpty() ? 1 : allSessions.get(0).number + 1);
            int prevCount = completedCount > 0 ? completedCount : 1;
            b.btnResultPrimary.setText(R.string.quiz_action_retry_quiz);
            b.btnResultPrimary.setOnClickListener(v -> QuizDialogs.showRetryDialog(
                    requireContext(),
                    nextNum,
                    currentDetail.questionCount,
                    prevCount,
                    this::startRetryAttempt
            ));
        }
    }

    private void renderHistoryList() {
        if (!hasBinding() || currentDetail == null) return;
        FragmentQuizResultBinding b = getBinding();
        Locale locale = getResources().getConfiguration().getLocales().get(0);

        List<QuizDtos.SessionSummaryDto> completed = new ArrayList<>();
        for (QuizDtos.SessionSummaryDto s : allSessions) {
            if (s.isCompleted()) completed.add(s);
        }
        b.tvHistoryCount.setText(getString(R.string.quiz_result_history_count, completed.size()));
        b.layoutHistoryRows.removeAllViews();

        int limit = showAllHistory ? completed.size() : Math.min(3, completed.size());
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("dd/MM · HH:mm", locale)
                .withZone(ZoneId.systemDefault());

        for (int i = 0; i < limit; i++) {
            QuizDtos.SessionSummaryDto s = completed.get(i);
            boolean isViewing = s.sessionId == viewedSessionId;
            ItemQuizHistoryRowBinding row = ItemQuizHistoryRowBinding.inflate(
                    getLayoutInflater(), b.layoutHistoryRows, true);

            row.cardHistoryRow.setCardBackgroundColor(ContextCompat.getColor(
                    requireContext(), isViewing ? R.color.surface_pill_blue : R.color.surface_subtle));
            row.cardHistoryRow.setStrokeColor(ContextCompat.getColor(
                    requireContext(), isViewing ? R.color.color_primary : R.color.lg_border_subtle));

            String attLabel = getString(R.string.quiz_session_attempt_badge, s.number);
            row.tvHistoryAttempt.setText(isViewing ? "✓ " + attLabel : attLabel);
            row.tvHistoryAttempt.setTextColor(ContextCompat.getColor(
                    requireContext(), isViewing ? R.color.color_primary : R.color.text_primary));
            row.tvHistoryDate.setText(s.completedAt != null ? fmt.format(s.completedAt) : "—");

            double attScore = s.score != null ? s.score : 0.0;
            row.tvHistoryScore.setText(QuizScoreCalculator.formatScore(attScore, locale) + "/10");

            if (isViewing) {
                row.tvHistoryBadge.setText(R.string.quiz_result_history_viewing);
                row.tvHistoryBadge.setBackgroundResource(R.drawable.bg_pill_primary);
                row.tvHistoryBadge.setTextColor(ContextCompat.getColor(requireContext(), R.color.color_on_primary));
            } else {
                row.tvHistoryBadge.setText(R.string.quiz_result_history_view);
                row.tvHistoryBadge.setBackgroundResource(R.drawable.bg_rounded_6_chip);
                row.tvHistoryBadge.setTextColor(ContextCompat.getColor(requireContext(), R.color.lg_text_secondary));
                row.cardHistoryRow.setOnClickListener(v -> loadSessionDetail(s.sessionId, true));
            }
        }

        if (completed.size() > 3) {
            b.btnToggleAllHistory.setVisibility(View.VISIBLE);
            b.btnToggleAllHistory.setText(showAllHistory
                    ? getString(R.string.quiz_result_history_collapse)
                    : getString(R.string.quiz_result_history_show_all, completed.size()));
        } else {
            b.btnToggleAllHistory.setVisibility(View.GONE);
        }
    }

    private void renderReviewAnswers() {
        if (!hasBinding() || currentDetail == null) return;
        FragmentQuizResultBinding b = getBinding();
        List<QuizDtos.PracticeQuestionDto> questions = currentDetail.questions;
        int needsReviewCount = 0;
        for (QuizDtos.PracticeQuestionDto q : questions) {
            if (QuizScoreCalculator.isNeedsReview(q.attempt)) {
                needsReviewCount++;
            }
        }
        b.chipReviewAll.setText(getString(R.string.quiz_result_review_all, questions.size()));
        b.chipReviewNeedsReview.setText(getString(R.string.quiz_result_review_needs_review, needsReviewCount));

        b.layoutReviewRows.removeAllViews();
        for (int i = 0; i < questions.size(); i++) {
            QuizDtos.PracticeQuestionDto q = questions.get(i);
            boolean needsReview = QuizScoreCalculator.isNeedsReview(q.attempt);
            if (filterNeedsReviewOnly && !needsReview) continue;

            ItemQuizReviewRowBinding row = ItemQuizReviewRowBinding.inflate(
                    getLayoutInflater(), b.layoutReviewRows, true);

            int score = q.attempt != null ? q.attempt.score : 0;
            int order = i + 1;
            if (score == 100) {
                row.tvReviewTitle.setText(getString(
                        R.string.quiz_result_review_item_correct, order, score, q.nodeTitle));
                row.tvReviewTitle.setTextColor(ContextCompat.getColor(requireContext(), R.color.status_emerald_text));
            } else if (score > 0) {
                row.tvReviewTitle.setText(getString(
                        R.string.quiz_result_review_item_partial, order, score, q.nodeTitle));
                row.tvReviewTitle.setTextColor(ContextCompat.getColor(requireContext(), R.color.lg_fragile_text));
            } else {
                row.tvReviewTitle.setText(getString(
                        R.string.quiz_result_review_item_wrong, order, score, q.nodeTitle));
                row.tvReviewTitle.setTextColor(ContextCompat.getColor(requireContext(), R.color.status_rose_text));
            }

            if (q.isMcq()) {
                String chosen = q.attempt != null ? q.attempt.userAnswer : "—";
                String correct = q.correctAnswer != null ? q.correctAnswer : "—";
                row.tvReviewUserLine.setText(getString(
                        R.string.quiz_result_review_mcq_line, chosen, correct));
                String exp = q.explanation != null ? q.explanation : "";
                StudyMarkdownRenderer.render(row.tvReviewRefLine, getString(
                        R.string.quiz_session_explanation_prefix, exp));
            } else {
                String essayText = q.attempt != null ? q.attempt.userAnswer : "—";
                StudyMarkdownRenderer.render(row.tvReviewUserLine, getString(
                        R.string.quiz_result_review_essay_line, essayText));
                String ref = q.correctAnswer != null ? q.correctAnswer : "";
                StudyMarkdownRenderer.render(row.tvReviewRefLine, getString(
                        R.string.quiz_result_review_ref_line, ref));
            }

            row.layoutReviewDetails.setVisibility(needsReview ? View.VISIBLE : View.GONE);
            row.tvReviewTitle.setOnClickListener(v -> row.layoutReviewDetails.setVisibility(
                    row.layoutReviewDetails.getVisibility() == View.VISIBLE ? View.GONE : View.VISIBLE));
        }
    }

    private void renderMasteryRows(@NonNull QuizDtos.QuizDetailDto d) {
        FragmentQuizResultBinding b = getBinding();
        b.layoutMasteryRows.removeAllViews();
        for (QuizDtos.MasterySnapshotDto m : d.mastery) {
            ItemQuizMasteryRowBinding row = ItemQuizMasteryRowBinding.inflate(
                    getLayoutInflater(), b.layoutMasteryRows, true);
            row.tvMasteryConcept.setText(m.title);

            if (Boolean.FALSE.equals(m.hasSufficientEvidence)) {
                row.tvMasteryProgress.setText(R.string.quiz_result_mastery_insufficient);
                row.tvMasteryBadge.setText(R.string.quiz_result_mastery_insufficient);
                row.tvMasteryBadge.setBackgroundResource(R.drawable.bg_rounded_6_chip);
                row.tvMasteryBadge.setTextColor(ContextCompat.getColor(requireContext(), R.color.lg_text_secondary));
                continue;
            }

            row.tvMasteryProgress.setText(getString(
                    R.string.quiz_result_mastery_progress, m.before, m.after));
            if ("MASTERED".equals(m.statusAfter)) {
                row.tvMasteryBadge.setText(R.string.quiz_result_mastery_strong);
                row.tvMasteryBadge.setBackgroundResource(R.drawable.bg_pill_mint);
                row.tvMasteryBadge.setTextColor(ContextCompat.getColor(requireContext(), R.color.lg_mastered_text));
            } else {
                row.tvMasteryBadge.setText(R.string.quiz_result_mastery_needs_review);
                row.tvMasteryBadge.setBackgroundResource(R.drawable.bg_pill_fragile);
                row.tvMasteryBadge.setTextColor(ContextCompat.getColor(requireContext(), R.color.lg_fragile_text));
            }
        }
    }

    private void startRetryAttempt() {
        viewModel.startOrResumeSession(subjectId, quizId, result -> {
            if (!hasBinding()) return;
            if (result.isSuccess() && result.value != null && result.value.session != null) {
                long nextSessionId = result.value.session.sessionId;
                QuizNavigator.withNavigator(QuizResultFragment.this,
                        nav -> nav.openSession(subjectId, quizId, nextSessionId));
            } else {
                Snackbar.make(getBinding().getRoot(),
                        QuizErrorMapper.message(requireContext(), result), Snackbar.LENGTH_SHORT).show();
            }
        });
    }
}
