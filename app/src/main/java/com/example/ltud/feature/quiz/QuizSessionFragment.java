package com.example.ltud.feature.quiz;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.ViewModelProvider;

import com.example.ltud.R;
import com.example.ltud.core.base.BaseFragment;
import com.example.ltud.core.ui.SimpleTextWatcher;
import com.example.ltud.core.ui.StudyMarkdownRenderer;
import com.example.ltud.data.remote.dto.QuizDtos;
import com.example.ltud.databinding.FragmentQuizSessionBinding;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.snackbar.Snackbar;

import java.util.List;

/**
 * 06.Q1 & 06.Q2 — Quiz taking screen backed by GET/POST .../sessions/{sessionId} & /answers.
 */
public final class QuizSessionFragment extends BaseFragment<FragmentQuizSessionBinding> {

    private static final String ARG_SUBJECT_ID = "arg_subject_id";
    private static final String ARG_QUIZ_ID = "arg_quiz_id";
    private static final String ARG_SESSION_ID = "arg_session_id";
    private static final String STATE_QUESTION_INDEX = "state_q_index";
    private static final String STATE_SELECTED_OPTION = "state_selected_opt";
    private static final String STATE_ESSAY_DRAFT = "state_essay_draft";

    private QuizFlowViewModel viewModel;
    private long subjectId;
    private String quizId;
    private long sessionId;
    @Nullable
    private QuizDtos.QuizDetailDto detail;
    private int currentQuestionIndex = -1;
    private int selectedOptionIndex = -1;
    @NonNull
    private String essayDraft = "";
    private boolean isSubmitting;
    private boolean hasSavedThisSession;
    private boolean suppressEssayWatcher;

    @NonNull
    public static QuizSessionFragment newInstance(long subjectId, @NonNull String quizId, long sessionId) {
        QuizSessionFragment fragment = new QuizSessionFragment();
        Bundle args = new Bundle();
        args.putLong(ARG_SUBJECT_ID, subjectId);
        args.putString(ARG_QUIZ_ID, quizId);
        args.putLong(ARG_SESSION_ID, sessionId);
        fragment.setArguments(args);
        return fragment;
    }

    @NonNull
    @Override
    protected FragmentQuizSessionBinding createBinding(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container
    ) {
        return FragmentQuizSessionBinding.inflate(inflater, container, false);
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (savedInstanceState != null) {
            currentQuestionIndex = savedInstanceState.getInt(STATE_QUESTION_INDEX, -1);
            selectedOptionIndex = savedInstanceState.getInt(STATE_SELECTED_OPTION, -1);
            essayDraft = savedInstanceState.getString(STATE_ESSAY_DRAFT, "");
        }
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt(STATE_QUESTION_INDEX, currentQuestionIndex);
        outState.putInt(STATE_SELECTED_OPTION, selectedOptionIndex);
        outState.putString(STATE_ESSAY_DRAFT, essayDraft);
    }

    @Override
    protected void initViews() {
        viewModel = new ViewModelProvider(requireActivity()).get(QuizFlowViewModel.class);
        subjectId = requireArguments().getLong(ARG_SUBJECT_ID, 0L);
        quizId = requireArguments().getString(ARG_QUIZ_ID, "");
        sessionId = requireArguments().getLong(ARG_SESSION_ID, 0L);

        requireActivity().getOnBackPressedDispatcher().addCallback(
                getViewLifecycleOwner(),
                new OnBackPressedCallback(true) {
                    @Override
                    public void handleOnBackPressed() {
                        confirmExit();
                    }
                }
        );
    }

    @Override
    protected void initListeners() {
        FragmentQuizSessionBinding b = getBinding();
        b.btnExitSession.setOnClickListener(v -> confirmExit());
        b.btnPrevQuestion.setOnClickListener(v -> movePrevious());
        b.btnSessionPrimary.setOnClickListener(v -> handlePrimaryAction());
        b.btnRetryGrade.setOnClickListener(v -> submitCurrentQuestion());

        b.edtEssayAnswer.addTextChangedListener(new SimpleTextWatcher() {
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (suppressEssayWatcher) return;
                essayDraft = s == null ? "" : s.toString();
                updatePrimaryButtonState();
            }
        });
    }

    @Override
    protected void loadData() {
        QuizDtos.QuizDetailDto cached = viewModel.getCachedDetail(quizId);
        if (cached != null && cached.session != null && cached.session.sessionId == sessionId) {
            detail = cached;
            if (currentQuestionIndex < 0 || currentQuestionIndex >= cached.questions.size()) {
                currentQuestionIndex = cached.getFirstUnansweredIndex();
            }
            renderCurrentQuestion();
            return;
        }
        refreshSessionDetail();
    }

    private void refreshSessionDetail() {
        viewModel.getSessionDetail(subjectId, quizId, sessionId, result -> {
            if (!hasBinding()) return;
            if (!result.isSuccess() || result.value == null) {
                Snackbar.make(getBinding().getRoot(),
                        QuizErrorMapper.message(requireContext(), result), Snackbar.LENGTH_SHORT).show();
                return;
            }
            detail = result.value;
            if (currentQuestionIndex < 0 || currentQuestionIndex >= detail.questions.size()) {
                currentQuestionIndex = detail.getFirstUnansweredIndex();
            }
            renderCurrentQuestion();
        });
    }

    private void renderCurrentQuestion() {
        if (!hasBinding() || detail == null || detail.questions.isEmpty()) return;
        List<QuizDtos.PracticeQuestionDto> questions = detail.questions;
        QuizDtos.PracticeQuestionDto q = questions.get(currentQuestionIndex);
        boolean graded = q.attempt != null;

        FragmentQuizSessionBinding b = getBinding();
        int attemptNum = detail.session != null ? detail.session.number : 1;
        b.tvAttemptBadge.setText(getString(R.string.quiz_session_attempt_badge, attemptNum));
        b.tvQuestionCounter.setText(getString(
                R.string.quiz_session_question_counter,
                currentQuestionIndex + 1,
                questions.size()
        ));

        int answered = detail.getAnsweredCount();
        b.progressSession.setMax(questions.size());
        b.progressSession.setProgress(answered);
        b.tvSavedProgress.setVisibility(hasSavedThisSession ? View.VISIBLE : View.GONE);

        renderQuestionPills(questions);

        if (!q.sourceDocuments.isEmpty()) {
            b.tvContextChip.setText(getString(
                    R.string.quiz_session_context_doc, q.nodeTitle, q.sourceDocuments.get(0).title));
        } else {
            b.tvContextChip.setText(getString(
                    R.string.quiz_session_context_only, q.nodeTitle));
        }

        StudyMarkdownRenderer.render(b.tvQuestionStem, q.questionText);
        b.cardGradeError.setVisibility(View.GONE);

        if (q.isMcq()) {
            b.tvQuestionTypeTag.setText(R.string.quiz_session_tag_mcq);
            b.layoutMcqContainer.setVisibility(View.VISIBLE);
            b.layoutEssayContainer.setVisibility(View.GONE);
            renderMcq(q, graded);
        } else {
            b.tvQuestionTypeTag.setText(R.string.quiz_session_tag_essay);
            b.layoutMcqContainer.setVisibility(View.GONE);
            b.layoutEssayContainer.setVisibility(View.VISIBLE);
            renderEssay(q, graded);
        }

        b.btnPrevQuestion.setEnabled(currentQuestionIndex > 0 && !isSubmitting);
        updatePrimaryButtonState();
    }

    private void renderQuestionPills(@NonNull List<QuizDtos.PracticeQuestionDto> questions) {
        FragmentQuizSessionBinding b = getBinding();
        b.layoutQuestionPills.removeAllViews();
        float density = getResources().getDisplayMetrics().density;
        int padH = Math.round(10 * density);
        int padV = Math.round(5 * density);
        int marginEnd = Math.round(6 * density);

        for (int i = 0; i < questions.size(); i++) {
            QuizDtos.PracticeQuestionDto q = questions.get(i);
            boolean graded = q.attempt != null;
            boolean isCurrent = i == currentQuestionIndex;

            TextView pill = new TextView(requireContext());
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.setMarginEnd(marginEnd);
            pill.setLayoutParams(lp);
            pill.setPadding(padH, padV, padH, padV);
            pill.setTextSize(11f);
            pill.setFontFeatureSettings("tnum");

            if (isCurrent) {
                pill.setBackgroundResource(R.drawable.bg_pill_primary);
                pill.setTextColor(ContextCompat.getColor(requireContext(), R.color.color_on_primary));
                pill.setText(String.valueOf(i + 1));
            } else if (graded && q.attempt.score > 0) {
                pill.setBackgroundResource(R.drawable.bg_badge_emerald_outlined);
                pill.setTextColor(ContextCompat.getColor(requireContext(), R.color.status_emerald_text));
                pill.setText(i + 1 + "✓");
            } else if (graded) {
                pill.setBackgroundResource(R.drawable.bg_badge_rose_outlined);
                pill.setTextColor(ContextCompat.getColor(requireContext(), R.color.status_rose_text));
                pill.setText(i + 1 + "✕");
            } else {
                pill.setBackgroundResource(R.drawable.bg_rounded_6_chip);
                pill.setTextColor(ContextCompat.getColor(requireContext(), R.color.lg_text_muted));
                pill.setText(String.valueOf(i + 1));
            }
            b.layoutQuestionPills.addView(pill);
        }
    }

    private void renderMcq(@NonNull QuizDtos.PracticeQuestionDto q, boolean graded) {
        FragmentQuizSessionBinding b = getBinding();
        b.layoutMcqOptions.removeAllViews();
        float density = getResources().getDisplayMetrics().density;
        int marginBottom = Math.round(8 * density);
        int pad = Math.round(12 * density);

        List<String> options = q.options;
        for (int i = 0; i < options.size(); i++) {
            final int optionIdx = i;
            MaterialCardView card = new MaterialCardView(requireContext());
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = marginBottom;
            card.setLayoutParams(lp);
            card.setRadius(12 * density);
            card.setCardElevation(0f);

            TextView tv = new TextView(requireContext());
            tv.setLayoutParams(new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            tv.setPadding(pad, pad, pad, pad);
            tv.setTextSize(13f);
            tv.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_primary));
            tv.setClickable(false);
            tv.setFocusable(false);
            StudyMarkdownRenderer.render(tv, formatOptionLabel(i, options.get(i)));
            card.addView(tv);

            if (!graded && !isSubmitting) {
                card.setOnClickListener(v -> {
                    if (isSubmitting) return;
                    selectedOptionIndex = optionIdx;
                    applyMcqOptionCardStyles(q, false);
                    updatePrimaryButtonState();
                });
            }
            b.layoutMcqOptions.addView(card);
        }
        applyMcqOptionCardStyles(q, graded);

        if (graded) {
            b.cardMcqFeedback.setVisibility(View.VISIBLE);
            boolean correct = q.attempt.isCorrect;
            b.cardMcqFeedback.setCardBackgroundColor(ContextCompat.getColor(
                    requireContext(), correct ? R.color.status_emerald_bg : R.color.status_rose_bg));
            b.cardMcqFeedback.setStrokeColor(ContextCompat.getColor(
                    requireContext(), correct ? R.color.status_emerald_text : R.color.status_rose_text));
            b.tvMcqFeedbackHeader.setTextColor(ContextCompat.getColor(
                    requireContext(), correct ? R.color.status_emerald_text : R.color.status_rose_text));

            String chosenLetter = q.attempt.userAnswer;
            String correctLetter = q.correctAnswer != null ? q.correctAnswer : "?";
            b.tvMcqFeedbackHeader.setText(getString(
                    correct ? R.string.quiz_session_mcq_correct : R.string.quiz_session_mcq_wrong,
                    chosenLetter,
                    correctLetter
            ));
            String exp = q.explanation != null ? q.explanation : q.attempt.aiFeedback;
            StudyMarkdownRenderer.render(b.tvMcqFeedbackBody,
                    getString(R.string.quiz_session_explanation_prefix, exp));
        } else {
            StudyMarkdownRenderer.setPlainText(b.tvMcqFeedbackBody, "");
            b.cardMcqFeedback.setVisibility(View.GONE);
        }
    }

    private void applyMcqOptionCardStyles(@NonNull QuizDtos.PracticeQuestionDto q, boolean graded) {
        FragmentQuizSessionBinding b = getBinding();
        int selected = graded && q.attempt != null
                ? letterToIndex(q.attempt.userAnswer) : selectedOptionIndex;
        int correctIdx = graded && q.correctAnswer != null ? letterToIndex(q.correctAnswer) : -1;

        for (int i = 0; i < b.layoutMcqOptions.getChildCount(); i++) {
            View child = b.layoutMcqOptions.getChildAt(i);
            if (!(child instanceof MaterialCardView)) continue;
            MaterialCardView card = (MaterialCardView) child;

            boolean isSelected = selected == i;
            boolean isCorrectOption = i == correctIdx;
            int bgColor = R.color.lg_surface_card;
            int strokeColor = R.color.lg_border_subtle;
            int strokeWidth = 1;

            if (graded) {
                if (isCorrectOption) {
                    bgColor = R.color.status_emerald_bg;
                    strokeColor = R.color.status_emerald_text;
                    strokeWidth = 3;
                } else if (isSelected) {
                    bgColor = R.color.status_rose_bg;
                    strokeColor = R.color.status_rose_text;
                    strokeWidth = 3;
                }
            } else if (isSelected) {
                bgColor = R.color.surface_pill_blue;
                strokeColor = R.color.color_primary;
                strokeWidth = 3;
            }

            card.setCardBackgroundColor(ContextCompat.getColor(requireContext(), bgColor));
            card.setStrokeColor(ContextCompat.getColor(requireContext(), strokeColor));
            card.setStrokeWidth(strokeWidth);
        }
    }

    private void renderEssay(@NonNull QuizDtos.PracticeQuestionDto q, boolean graded) {
        FragmentQuizSessionBinding b = getBinding();
        suppressEssayWatcher = true;
        b.edtEssayAnswer.setText(graded ? q.attempt.userAnswer : essayDraft);
        suppressEssayWatcher = false;
        b.edtEssayAnswer.setEnabled(!graded && !isSubmitting);

        if (graded) {
            b.cardEssayFeedback.setVisibility(View.VISIBLE);
            b.tvEssayScoreBadge.setText(getString(R.string.quiz_session_ai_score_badge, q.attempt.score));

            String strengthsText = !q.attempt.strengths.isEmpty()
                    ? TextUtils.join(" ", q.attempt.strengths)
                    : q.attempt.aiFeedback;
            if (!strengthsText.isEmpty()) {
                b.tvEssayCorrectParts.setVisibility(View.VISIBLE);
                StudyMarkdownRenderer.render(b.tvEssayCorrectParts,
                        getString(R.string.quiz_session_ai_correct_parts, strengthsText));
            } else {
                StudyMarkdownRenderer.setPlainText(b.tvEssayCorrectParts, "");
                b.tvEssayCorrectParts.setVisibility(View.GONE);
            }

            if (!q.attempt.missingPoints.isEmpty()) {
                b.tvEssayMissingParts.setVisibility(View.VISIBLE);
                StudyMarkdownRenderer.render(b.tvEssayMissingParts, getString(
                        R.string.quiz_session_ai_missing_parts,
                        TextUtils.join(" ", q.attempt.missingPoints)
                ));
            } else {
                StudyMarkdownRenderer.setPlainText(b.tvEssayMissingParts, "");
                b.tvEssayMissingParts.setVisibility(View.GONE);
            }

            String ref = q.correctAnswer != null ? q.correctAnswer : "";
            if (!ref.isEmpty()) {
                b.tvEssayReference.setVisibility(View.VISIBLE);
                StudyMarkdownRenderer.render(b.tvEssayReference,
                        getString(R.string.quiz_session_ai_reference, ref));
            } else {
                StudyMarkdownRenderer.setPlainText(b.tvEssayReference, "");
                b.tvEssayReference.setVisibility(View.GONE);
            }
        } else {
            StudyMarkdownRenderer.setPlainText(b.tvEssayCorrectParts, "");
            StudyMarkdownRenderer.setPlainText(b.tvEssayMissingParts, "");
            StudyMarkdownRenderer.setPlainText(b.tvEssayReference, "");
            b.cardEssayFeedback.setVisibility(View.GONE);
        }
    }

    private void updatePrimaryButtonState() {
        if (!hasBinding() || detail == null || detail.questions.isEmpty()) return;
        FragmentQuizSessionBinding b = getBinding();
        QuizDtos.PracticeQuestionDto q = detail.questions.get(currentQuestionIndex);
        boolean graded = q.attempt != null;

        if (isSubmitting) {
            b.btnSessionPrimary.setEnabled(false);
            b.btnSessionPrimary.setText(q.isMcq()
                    ? R.string.quiz_session_checking_mcq
                    : R.string.quiz_session_grading_essay);
            return;
        }

        if (graded) {
            b.btnSessionPrimary.setEnabled(true);
            b.btnSessionPrimary.setText(detail.areAllQuestionsAnswered()
                    ? R.string.quiz_session_view_result
                    : R.string.quiz_session_next);
            return;
        }

        if (q.isMcq()) {
            b.btnSessionPrimary.setText(R.string.quiz_session_check_mcq);
            b.btnSessionPrimary.setEnabled(selectedOptionIndex >= 0);
        } else {
            b.btnSessionPrimary.setText(R.string.quiz_session_submit_essay);
            b.btnSessionPrimary.setEnabled(!essayDraft.trim().isEmpty());
        }
    }

    private void handlePrimaryAction() {
        if (detail == null || isSubmitting) return;
        QuizDtos.PracticeQuestionDto q = detail.questions.get(currentQuestionIndex);
        if (q.attempt == null) {
            submitCurrentQuestion();
            return;
        }
        if (detail.areAllQuestionsAnswered()) {
            completeAndOpenResult();
        } else {
            moveNext();
        }
    }

    private void submitCurrentQuestion() {
        if (detail == null || isSubmitting) return;
        QuizDtos.PracticeQuestionDto q = detail.questions.get(currentQuestionIndex);
        String userAnswer = q.isMcq() ? optionLetter(selectedOptionIndex) : essayDraft.trim();
        if (userAnswer.isEmpty()) return;

        isSubmitting = true;
        getBinding().cardGradeError.setVisibility(View.GONE);
        updatePrimaryButtonState();

        viewModel.submitAnswer(subjectId, quizId, sessionId, q.questionId, userAnswer, result -> {
            if (!hasBinding()) return;
            isSubmitting = false;
            if (result.isSuccess()) {
                hasSavedThisSession = true;
                selectedOptionIndex = -1;
                essayDraft = "";
                refreshSessionDetail();
            } else {
                getBinding().cardGradeError.setVisibility(View.VISIBLE);
                getBinding().tvGradeError.setText(QuizErrorMapper.message(requireContext(), result));
                updatePrimaryButtonState();
            }
        });
    }

    private void movePrevious() {
        if (currentQuestionIndex > 0) {
            currentQuestionIndex--;
            selectedOptionIndex = -1;
            essayDraft = "";
            renderCurrentQuestion();
        }
    }

    private void moveNext() {
        if (detail == null) return;
        if (currentQuestionIndex < detail.questions.size() - 1) {
            currentQuestionIndex++;
            selectedOptionIndex = -1;
            essayDraft = "";
            renderCurrentQuestion();
        }
    }

    private void completeAndOpenResult() {
        if (isSubmitting) return;
        isSubmitting = true;
        updatePrimaryButtonState();
        viewModel.completeSession(subjectId, quizId, sessionId, result -> {
            if (!hasBinding()) return;
            isSubmitting = false;
            if (result.isSuccess()) {
                QuizNavigator.withNavigator(QuizSessionFragment.this,
                        nav -> nav.openResult(subjectId, quizId, sessionId));
            } else {
                updatePrimaryButtonState();
                Snackbar.make(getBinding().getRoot(),
                        QuizErrorMapper.message(requireContext(), result), Snackbar.LENGTH_SHORT).show();
            }
        });
    }

    private void confirmExit() {
        boolean hasUnsaved = selectedOptionIndex >= 0 || !essayDraft.trim().isEmpty();
        QuizDialogs.showExitSessionDialog(
                requireContext(),
                hasUnsaved,
                () -> QuizNavigator.withNavigator(this, QuizNavigator::openLibrary)
        );
    }

    @NonNull
    private static String optionLetter(int index) {
        if (index >= 0 && index < 4) {
            return String.valueOf((char) ('A' + index));
        }
        return "";
    }

    private static int letterToIndex(@NonNull String letter) {
        String trimmed = letter.trim().toUpperCase();
        if (trimmed.length() == 1 && trimmed.charAt(0) >= 'A' && trimmed.charAt(0) <= 'D') {
            return trimmed.charAt(0) - 'A';
        }
        return -1;
    }

    @NonNull
    private static String formatOptionLabel(int index, @NonNull String raw) {
        String prefix = optionLetter(index) + ".";
        String trimmed = raw.trim();
        if (trimmed.startsWith(prefix) || trimmed.startsWith(optionLetter(index) + ")")) {
            return trimmed;
        }
        return prefix + " " + trimmed;
    }
}
