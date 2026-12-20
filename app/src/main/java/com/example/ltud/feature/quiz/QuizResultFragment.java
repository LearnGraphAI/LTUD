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
import com.example.ltud.databinding.FragmentQuizResultBinding;
import com.example.ltud.databinding.ItemQuizHistoryRowBinding;
import com.example.ltud.databinding.ItemQuizMasteryRowBinding;
import com.example.ltud.databinding.ItemQuizReviewRowBinding;
import com.example.ltud.feature.quiz.data.QuizDataSource;
import com.example.ltud.feature.quiz.data.QuizScoreCalculator;
import com.example.ltud.feature.quiz.model.QuizAttempt;
import com.example.ltud.feature.quiz.model.QuizConceptMastery;
import com.example.ltud.feature.quiz.model.QuizItem;
import com.example.ltud.feature.quiz.model.QuizQuestion;
import com.example.ltud.feature.quiz.model.QuizQuestionAnswer;
import com.example.ltud.feature.quiz.model.QuizQuestionType;
import com.example.ltud.feature.quiz.model.QuizSourceType;
import com.google.android.material.snackbar.Snackbar;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

/**
 * 06.Q3 — Quiz results, attempt history, answer review, and knowledge mastery screen.
 */
public final class QuizResultFragment extends BaseFragment<FragmentQuizResultBinding> {

    private static final String ARG_QUIZ_ID = "arg_quiz_id";
    private static final String ARG_ATTEMPT_ID = "arg_attempt_id";

    private QuizFlowViewModel viewModel;
    private String quizId;
    @Nullable
    private String viewedAttemptId;
    @Nullable
    private QuizItem quiz;
    private boolean showAllHistory;
    private boolean filterNeedsReviewOnly;

    @NonNull
    public static QuizResultFragment newInstance(@NonNull String quizId, @Nullable String attemptId) {
        QuizResultFragment fragment = new QuizResultFragment();
        Bundle args = new Bundle();
        args.putString(ARG_QUIZ_ID, quizId);
        if (attemptId != null) {
            args.putString(ARG_ATTEMPT_ID, attemptId);
        }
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
        quizId = requireArguments().getString(ARG_QUIZ_ID, "");
        viewedAttemptId = requireArguments().getString(ARG_ATTEMPT_ID);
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
            renderAll();
        });
        b.chipGroupReviewFilter.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) return;
            filterNeedsReviewOnly = checkedIds.get(0) == R.id.chipReviewNeedsReview;
            renderReviewAnswers();
        });
        b.btnNextGraph.setOnClickListener(v ->
                QuizNavigator.withNavigator(this, QuizNavigator::openKnowledgeGraph));
        b.btnNextFlashcard.setOnClickListener(v ->
                QuizNavigator.withNavigator(this, QuizNavigator::openFlashcards));
        b.btnNextTutor.setOnClickListener(v ->
                QuizNavigator.withNavigator(this, QuizNavigator::openAiTutor));
        b.btnNextWeak.setOnClickListener(v ->
                QuizNavigator.withNavigator(this, nav -> nav.openCreate(QuizSourceType.WEAK_CONCEPTS)));
    }

    @Override
    protected void loadData() {
        viewModel.loadQuiz(quizId, new QuizDataSource.Callback<QuizItem>() {
            @Override
            public void onSuccess(@NonNull QuizItem data) {
                if (!hasBinding()) return;
                quiz = data;
                if (viewedAttemptId == null) {
                    QuizAttempt latest = data.getLatestCompletedAttempt();
                    viewedAttemptId = latest != null ? latest.getId() : null;
                }
                renderAll();
            }

            @Override
            public void onError(@NonNull String errorMessage) {
                if (!hasBinding()) return;
                Snackbar.make(getBinding().getRoot(), errorMessage, Snackbar.LENGTH_SHORT).show();
            }
        });
    }

    @Nullable
    private QuizAttempt resolveViewedAttempt() {
        if (quiz == null) return null;
        if (viewedAttemptId != null) {
            QuizAttempt found = quiz.findAttemptById(viewedAttemptId);
            if (found != null && !found.isInProgress()) {
                return found;
            }
        }
        return quiz.getLatestCompletedAttempt();
    }

    private void renderAll() {
        if (!hasBinding() || quiz == null) return;
        QuizAttempt viewed = resolveViewedAttempt();
        if (viewed == null) {
            QuizNavigator.withNavigator(this, QuizNavigator::openLibrary);
            return;
        }
        viewedAttemptId = viewed.getId();

        FragmentQuizResultBinding b = getBinding();
        Locale locale = getResources().getConfiguration().getLocales().get(0);
        List<QuizQuestion> questions = quiz.getQuestions();

        b.headerTopBar.setPillText(getString(R.string.quiz_session_attempt_badge, viewed.getAttemptNumber()));
        b.tvHeroTitle.setText(getString(
                R.string.quiz_result_hero_title, quiz.getTitle(), viewed.getAttemptNumber()));

        String formattedDate = viewed.getCompletedAt() != null
                ? DateTimeFormatter.ofPattern("dd/MM · HH:mm", locale)
                        .withZone(ZoneId.systemDefault())
                        .format(viewed.getCompletedAt())
                : "—";
        b.tvHeroDate.setText(getString(R.string.quiz_result_completed_at, formattedDate));

        double score = QuizScoreCalculator.scoreOutOf10(viewed, questions);
        b.tvHeroScore.setText(getString(
                R.string.quiz_result_score_out_of_10,
                QuizScoreCalculator.formatScore(score, locale)
        ));

        int full = QuizScoreCalculator.fullCorrectCount(viewed, questions);
        int partial = QuizScoreCalculator.partialCorrectCount(viewed, questions);
        int wrong = QuizScoreCalculator.wrongCount(viewed, questions);
        b.tvStatFull.setText("✓ " + full);
        b.tvStatPartial.setText("◐ " + partial);
        b.tvStatWrong.setText("✕ " + wrong);

        int totalPts = QuizScoreCalculator.totalPoints(viewed, questions);
        int maxPts = QuizScoreCalculator.maxPoints(questions);
        b.tvPointsCaption.setText(getString(
                R.string.quiz_result_points_caption,
                QuizScoreCalculator.formatInteger(totalPts, locale),
                QuizScoreCalculator.formatInteger(maxPts, locale)
        ));

        QuizAttempt active = quiz.getActiveAttempt();
        if (active != null) {
            b.cardActiveRetryBanner.setVisibility(View.VISIBLE);
            b.tvActiveRetryTitle.setText(getString(
                    R.string.quiz_result_active_retry_title,
                    active.getAttemptNumber(),
                    active.getAnsweredCount(),
                    questions.size()
            ));
            b.btnResultPrimary.setText(getString(
                    R.string.quiz_action_continue_attempt, active.getAttemptNumber()));
            b.btnResultPrimary.setOnClickListener(v ->
                    QuizNavigator.withNavigator(this,
                            nav -> nav.openSession(quiz.getId(), active.getId())));
        } else {
            b.cardActiveRetryBanner.setVisibility(View.GONE);
            b.btnResultPrimary.setText(R.string.quiz_action_retry_quiz);
            b.btnResultPrimary.setOnClickListener(v -> {
                int nextNum = quiz.getNextAttemptNumber();
                int completedCount = quiz.getCompletedAttemptsNewestFirst().size();
                QuizDialogs.showRetryDialog(
                        requireContext(),
                        nextNum,
                        questions.size(),
                        completedCount,
                        this::startRetryAttempt
                );
            });
        }

        renderHistoryList(viewed, locale);
        renderReviewAnswers();
        renderMasteryRows(viewed);
    }

    private void renderHistoryList(@NonNull QuizAttempt viewed, @NonNull Locale locale) {
        if (quiz == null) return;
        FragmentQuizResultBinding b = getBinding();
        List<QuizAttempt> completed = quiz.getCompletedAttemptsNewestFirst();
        b.tvHistoryCount.setText(getString(R.string.quiz_result_history_count, completed.size()));
        b.layoutHistoryRows.removeAllViews();

        int limit = showAllHistory ? completed.size() : Math.min(3, completed.size());
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("dd/MM · HH:mm", locale)
                .withZone(ZoneId.systemDefault());

        for (int i = 0; i < limit; i++) {
            QuizAttempt att = completed.get(i);
            boolean isViewing = att.getId().equals(viewed.getId());
            ItemQuizHistoryRowBinding row = ItemQuizHistoryRowBinding.inflate(
                    getLayoutInflater(), b.layoutHistoryRows, true);

            row.cardHistoryRow.setCardBackgroundColor(ContextCompat.getColor(
                    requireContext(), isViewing ? R.color.surface_pill_blue : R.color.surface_subtle));
            row.cardHistoryRow.setStrokeColor(ContextCompat.getColor(
                    requireContext(), isViewing ? R.color.color_primary : R.color.lg_border_subtle));

            String attLabel = getString(R.string.quiz_session_attempt_badge, att.getAttemptNumber());
            row.tvHistoryAttempt.setText(isViewing ? "✓ " + attLabel : attLabel);
            row.tvHistoryAttempt.setTextColor(ContextCompat.getColor(
                    requireContext(), isViewing ? R.color.color_primary : R.color.text_primary));
            row.tvHistoryDate.setText(att.getCompletedAt() != null ? fmt.format(att.getCompletedAt()) : "—");

            double attScore = QuizScoreCalculator.scoreOutOf10(att, quiz.getQuestions());
            row.tvHistoryScore.setText(QuizScoreCalculator.formatScore(attScore, locale) + "/10");

            if (isViewing) {
                row.tvHistoryBadge.setText(R.string.quiz_result_history_viewing);
                row.tvHistoryBadge.setBackgroundResource(R.drawable.bg_pill_primary);
                row.tvHistoryBadge.setTextColor(ContextCompat.getColor(requireContext(), R.color.color_on_primary));
            } else {
                row.tvHistoryBadge.setText(R.string.quiz_result_history_view);
                row.tvHistoryBadge.setBackgroundResource(R.drawable.bg_rounded_6_chip);
                row.tvHistoryBadge.setTextColor(ContextCompat.getColor(requireContext(), R.color.lg_text_secondary));
                row.cardHistoryRow.setOnClickListener(v -> switchViewedAttempt(att.getId()));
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

    private void switchViewedAttempt(@NonNull String attemptId) {
        viewedAttemptId = attemptId;
        filterNeedsReviewOnly = false;
        getBinding().chipReviewAll.setChecked(true);
        renderAll();
    }

    private void renderReviewAnswers() {
        if (!hasBinding() || quiz == null) return;
        QuizAttempt viewed = resolveViewedAttempt();
        if (viewed == null) return;

        FragmentQuizResultBinding b = getBinding();
        List<QuizQuestion> questions = quiz.getQuestions();
        int needsReviewCount = 0;
        for (QuizQuestion q : questions) {
            if (QuizScoreCalculator.isNeedsReview(viewed.getAnswer(q.getId()))) {
                needsReviewCount++;
            }
        }
        b.chipReviewAll.setText(getString(R.string.quiz_result_review_all, questions.size()));
        b.chipReviewNeedsReview.setText(getString(R.string.quiz_result_review_needs_review, needsReviewCount));

        b.layoutReviewRows.removeAllViews();
        for (int i = 0; i < questions.size(); i++) {
            QuizQuestion q = questions.get(i);
            QuizQuestionAnswer ans = viewed.getAnswer(q.getId());
            boolean needsReview = QuizScoreCalculator.isNeedsReview(ans);
            if (filterNeedsReviewOnly && !needsReview) {
                continue;
            }

            ItemQuizReviewRowBinding row = ItemQuizReviewRowBinding.inflate(
                    getLayoutInflater(), b.layoutReviewRows, true);

            int score = ans != null ? ans.getScoreOutOf100() : 0;
            if (score == 100) {
                row.tvReviewTitle.setText(getString(
                        R.string.quiz_result_review_item_correct, q.getOrderIndex(), score, q.getConceptTitle()));
                row.tvReviewTitle.setTextColor(ContextCompat.getColor(requireContext(), R.color.status_emerald_text));
            } else if (score > 0) {
                row.tvReviewTitle.setText(getString(
                        R.string.quiz_result_review_item_partial, q.getOrderIndex(), score, q.getConceptTitle()));
                row.tvReviewTitle.setTextColor(ContextCompat.getColor(requireContext(), R.color.lg_fragile_text));
            } else {
                row.tvReviewTitle.setText(getString(
                        R.string.quiz_result_review_item_wrong, q.getOrderIndex(), score, q.getConceptTitle()));
                row.tvReviewTitle.setTextColor(ContextCompat.getColor(requireContext(), R.color.status_rose_text));
            }

            if (q.getType() == QuizQuestionType.MULTIPLE_CHOICE) {
                String chosen = ans != null ? optionLetter(ans.getSelectedOptionIndex()) : "—";
                String correct = optionLetter(q.getCorrectOptionIndex());
                row.tvReviewUserLine.setText(getString(
                        R.string.quiz_result_review_mcq_line, chosen, correct));
                row.tvReviewRefLine.setText(getString(
                        R.string.quiz_session_explanation_prefix, q.getExplanation()));
            } else {
                String essayText = ans != null && ans.getEssayAnswer() != null ? ans.getEssayAnswer() : "—";
                row.tvReviewUserLine.setText(getString(
                        R.string.quiz_result_review_essay_line, essayText));
                row.tvReviewRefLine.setText(getString(
                        R.string.quiz_result_review_ref_line, q.getReferenceAnswer()));
            }

            row.layoutReviewDetails.setVisibility(needsReview ? View.VISIBLE : View.GONE);
            row.tvReviewTitle.setOnClickListener(v -> row.layoutReviewDetails.setVisibility(
                    row.layoutReviewDetails.getVisibility() == View.VISIBLE ? View.GONE : View.VISIBLE));
            row.btnAskTutorItem.setOnClickListener(v ->
                    QuizNavigator.withNavigator(this, QuizNavigator::openAiTutor));
        }
    }

    private void renderMasteryRows(@NonNull QuizAttempt viewed) {
        FragmentQuizResultBinding b = getBinding();
        b.layoutMasteryRows.removeAllViews();
        for (QuizConceptMastery m : viewed.getConceptMasteries()) {
            ItemQuizMasteryRowBinding row = ItemQuizMasteryRowBinding.inflate(
                    getLayoutInflater(), b.layoutMasteryRows, true);
            row.tvMasteryConcept.setText(m.getConceptTitle());
            if (m.getBeforePercent() != null && m.getAfterPercent() != null) {
                row.tvMasteryProgress.setText(getString(
                        R.string.quiz_result_mastery_progress, m.getBeforePercent(), m.getAfterPercent()));
            } else {
                row.tvMasteryProgress.setText(R.string.quiz_result_mastery_insufficient);
            }

            if (m.getStatusTag() == QuizConceptMastery.StatusTag.STRONG) {
                row.tvMasteryBadge.setText(R.string.quiz_result_mastery_strong);
                row.tvMasteryBadge.setBackgroundResource(R.drawable.bg_pill_mint);
                row.tvMasteryBadge.setTextColor(ContextCompat.getColor(requireContext(), R.color.lg_mastered_text));
            } else if (m.getStatusTag() == QuizConceptMastery.StatusTag.NEEDS_REVIEW) {
                row.tvMasteryBadge.setText(R.string.quiz_result_mastery_needs_review);
                row.tvMasteryBadge.setBackgroundResource(R.drawable.bg_pill_fragile);
                row.tvMasteryBadge.setTextColor(ContextCompat.getColor(requireContext(), R.color.lg_fragile_text));
            } else {
                row.tvMasteryBadge.setText(R.string.quiz_result_mastery_insufficient);
                row.tvMasteryBadge.setBackgroundResource(R.drawable.bg_rounded_6_chip);
                row.tvMasteryBadge.setTextColor(ContextCompat.getColor(requireContext(), R.color.lg_text_secondary));
            }
        }
    }

    private void startRetryAttempt() {
        if (quiz == null) return;
        viewModel.startOrResumeAttempt(quiz.getId(), true, new QuizDataSource.Callback<QuizAttempt>() {
            @Override
            public void onSuccess(@NonNull QuizAttempt attempt) {
                if (!hasBinding()) return;
                QuizNavigator.withNavigator(QuizResultFragment.this,
                        nav -> nav.openSession(quiz.getId(), attempt.getId()));
            }

            @Override
            public void onError(@NonNull String errorMessage) {
                if (!hasBinding()) return;
                Snackbar.make(getBinding().getRoot(), errorMessage, Snackbar.LENGTH_SHORT).show();
            }
        });
    }

    @NonNull
    private static String optionLetter(int index) {
        if (index >= 0 && index < 26) {
            return String.valueOf((char) ('A' + index));
        }
        return "—";
    }
}
