package com.example.ltud.feature.quiz;

import android.os.Bundle;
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
import com.example.ltud.databinding.FragmentQuizSessionBinding;
import com.example.ltud.feature.quiz.data.QuizDataSource;
import com.example.ltud.feature.quiz.model.QuizAttempt;
import com.example.ltud.feature.quiz.model.QuizItem;
import com.example.ltud.feature.quiz.model.QuizQuestion;
import com.example.ltud.feature.quiz.model.QuizQuestionAnswer;
import com.example.ltud.feature.quiz.model.QuizQuestionType;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.snackbar.Snackbar;

import java.util.List;

/**
 * 06.Q1 & 06.Q2 — Quiz taking screen supporting MCQ and AI-graded Essay questions.
 */
public final class QuizSessionFragment extends BaseFragment<FragmentQuizSessionBinding> {

    private static final String ARG_QUIZ_ID = "arg_quiz_id";
    private static final String ARG_ATTEMPT_ID = "arg_attempt_id";
    private static final String STATE_QUESTION_INDEX = "state_q_index";
    private static final String STATE_SELECTED_OPTION = "state_selected_opt";
    private static final String STATE_ESSAY_DRAFT = "state_essay_draft";

    private QuizFlowViewModel viewModel;
    private String quizId;
    private String attemptId;
    @Nullable
    private QuizItem quiz;
    @Nullable
    private QuizAttempt attempt;
    private int currentQuestionIndex = -1;
    private int selectedOptionIndex = -1;
    @NonNull
    private String essayDraft = "";
    private boolean isSubmitting;
    private boolean hasSavedThisSession;
    private boolean suppressEssayWatcher;

    @NonNull
    public static QuizSessionFragment newInstance(@NonNull String quizId, @NonNull String attemptId) {
        QuizSessionFragment fragment = new QuizSessionFragment();
        Bundle args = new Bundle();
        args.putString(ARG_QUIZ_ID, quizId);
        args.putString(ARG_ATTEMPT_ID, attemptId);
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
    protected void initViews() {
        viewModel = new ViewModelProvider(requireActivity()).get(QuizFlowViewModel.class);
        quizId = requireArguments().getString(ARG_QUIZ_ID, "");
        attemptId = requireArguments().getString(ARG_ATTEMPT_ID, "");

        Bundle saved = getArguments() != null ? null : null;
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
        refreshQuizAndAttempt();
    }

    private void refreshQuizAndAttempt() {
        viewModel.loadQuiz(quizId, new QuizDataSource.Callback<QuizItem>() {
            @Override
            public void onSuccess(@NonNull QuizItem data) {
                if (!hasBinding()) return;
                quiz = data;
                attempt = data.findAttemptById(attemptId);
                if (attempt == null) {
                    attempt = data.getActiveAttempt();
                }
                if (attempt == null) {
                    QuizNavigator.withNavigator(QuizSessionFragment.this, QuizNavigator::openLibrary);
                    return;
                }
                if (currentQuestionIndex < 0 || currentQuestionIndex >= data.getQuestions().size()) {
                    currentQuestionIndex = attempt.getFirstUnansweredIndex(data.getQuestions());
                }
                renderCurrentQuestion();
            }

            @Override
            public void onError(@NonNull String errorMessage) {
                if (!hasBinding()) return;
                Snackbar.make(getBinding().getRoot(), errorMessage, Snackbar.LENGTH_SHORT).show();
            }
        });
    }

    private void renderCurrentQuestion() {
        if (!hasBinding() || quiz == null || attempt == null) return;
        List<QuizQuestion> questions = quiz.getQuestions();
        if (questions.isEmpty()) return;

        QuizQuestion q = questions.get(currentQuestionIndex);
        QuizQuestionAnswer answer = attempt.getAnswer(q.getId());
        boolean graded = answer != null && answer.isGraded();

        FragmentQuizSessionBinding b = getBinding();
        b.tvAttemptBadge.setText(getString(R.string.quiz_session_attempt_badge, attempt.getAttemptNumber()));
        b.tvQuestionCounter.setText(getString(
                R.string.quiz_session_question_counter,
                currentQuestionIndex + 1,
                questions.size()
        ));

        int answered = attempt.getAnsweredCount();
        b.progressSession.setMax(questions.size());
        b.progressSession.setProgress(answered);
        b.tvSavedProgress.setVisibility(hasSavedThisSession ? View.VISIBLE : View.GONE);

        renderQuestionPills(questions, attempt);

        if (q.getDocumentTitle() != null && !q.getDocumentTitle().isEmpty()) {
            b.tvContextChip.setText(getString(
                    R.string.quiz_session_context_doc, q.getConceptTitle(), q.getDocumentTitle()));
        } else {
            b.tvContextChip.setText(getString(
                    R.string.quiz_session_context_only, q.getConceptTitle()));
        }

        b.tvQuestionStem.setText(q.getStem());
        b.cardGradeError.setVisibility(View.GONE);

        if (q.getType() == QuizQuestionType.MULTIPLE_CHOICE) {
            b.tvQuestionTypeTag.setText(R.string.quiz_session_tag_mcq);
            b.layoutMcqContainer.setVisibility(View.VISIBLE);
            b.layoutEssayContainer.setVisibility(View.GONE);
            renderMcq(q, answer, graded);
        } else {
            b.tvQuestionTypeTag.setText(R.string.quiz_session_tag_essay);
            b.layoutMcqContainer.setVisibility(View.GONE);
            b.layoutEssayContainer.setVisibility(View.VISIBLE);
            renderEssay(q, answer, graded);
        }

        b.btnPrevQuestion.setEnabled(currentQuestionIndex > 0 && !isSubmitting);
        updatePrimaryButtonState();
    }

    private void renderQuestionPills(@NonNull List<QuizQuestion> questions, @NonNull QuizAttempt curAttempt) {
        FragmentQuizSessionBinding b = getBinding();
        b.layoutQuestionPills.removeAllViews();
        int padH = Math.round(10 * getResources().getDisplayMetrics().density);
        int padV = Math.round(5 * getResources().getDisplayMetrics().density);
        int marginEnd = Math.round(6 * getResources().getDisplayMetrics().density);

        for (int i = 0; i < questions.size(); i++) {
            QuizQuestion q = questions.get(i);
            QuizQuestionAnswer ans = curAttempt.getAnswer(q.getId());
            boolean graded = ans != null && ans.isGraded();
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
            } else if (graded && ans.getScoreOutOf100() > 0) {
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

    private void renderMcq(
            @NonNull QuizQuestion q,
            @Nullable QuizQuestionAnswer answer,
            boolean graded
    ) {
        FragmentQuizSessionBinding b = getBinding();
        b.layoutMcqOptions.removeAllViews();
        int selected = graded ? answer.getSelectedOptionIndex() : selectedOptionIndex;
        int marginBottom = Math.round(8 * getResources().getDisplayMetrics().density);
        int pad = Math.round(12 * getResources().getDisplayMetrics().density);

        List<String> options = q.getOptions();
        for (int i = 0; i < options.size(); i++) {
            final int optionIdx = i;
            MaterialCardView card = new MaterialCardView(requireContext());
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = marginBottom;
            card.setLayoutParams(lp);
            card.setRadius(12 * getResources().getDisplayMetrics().density);
            card.setCardElevation(0f);

            boolean isSelected = selected == i;
            boolean isCorrectOption = i == q.getCorrectOptionIndex();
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

            TextView tv = new TextView(requireContext());
            tv.setPadding(pad, pad, pad, pad);
            tv.setText(options.get(i));
            tv.setTextSize(13f);
            tv.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_primary));
            card.addView(tv);

            if (!graded && !isSubmitting) {
                card.setOnClickListener(v -> {
                    selectedOptionIndex = optionIdx;
                    renderMcq(q, null, false);
                    updatePrimaryButtonState();
                });
            }
            b.layoutMcqOptions.addView(card);
        }

        if (graded) {
            b.cardMcqFeedback.setVisibility(View.VISIBLE);
            boolean correct = answer.getScoreOutOf100() == 100;
            b.cardMcqFeedback.setCardBackgroundColor(ContextCompat.getColor(
                    requireContext(), correct ? R.color.status_emerald_bg : R.color.status_rose_bg));
            b.cardMcqFeedback.setStrokeColor(ContextCompat.getColor(
                    requireContext(), correct ? R.color.status_emerald_text : R.color.status_rose_text));
            b.tvMcqFeedbackHeader.setTextColor(ContextCompat.getColor(
                    requireContext(), correct ? R.color.status_emerald_text : R.color.status_rose_text));

            String chosenLetter = optionLetter(answer.getSelectedOptionIndex());
            String correctLetter = optionLetter(q.getCorrectOptionIndex());
            b.tvMcqFeedbackHeader.setText(getString(
                    correct ? R.string.quiz_session_mcq_correct : R.string.quiz_session_mcq_wrong,
                    chosenLetter,
                    correctLetter
            ));
            b.tvMcqFeedbackBody.setText(getString(
                    R.string.quiz_session_explanation_prefix, q.getExplanation()));
        } else {
            b.cardMcqFeedback.setVisibility(View.GONE);
        }
    }

    private void renderEssay(
            @NonNull QuizQuestion q,
            @Nullable QuizQuestionAnswer answer,
            boolean graded
    ) {
        FragmentQuizSessionBinding b = getBinding();
        suppressEssayWatcher = true;
        b.edtEssayAnswer.setText(graded ? (answer.getEssayAnswer() != null ? answer.getEssayAnswer() : "") : essayDraft);
        suppressEssayWatcher = false;
        b.edtEssayAnswer.setEnabled(!graded && !isSubmitting);

        if (graded) {
            b.cardEssayFeedback.setVisibility(View.VISIBLE);
            b.tvEssayScoreBadge.setText(getString(R.string.quiz_session_ai_score_badge, answer.getScoreOutOf100()));
            b.tvEssayCorrectParts.setText(getString(
                    R.string.quiz_session_ai_correct_parts,
                    answer.getCorrectParts() != null ? answer.getCorrectParts() : ""
            ));
            if (answer.getMissingParts() != null && !answer.getMissingParts().isEmpty()) {
                b.tvEssayMissingParts.setVisibility(View.VISIBLE);
                b.tvEssayMissingParts.setText(getString(
                        R.string.quiz_session_ai_missing_parts, answer.getMissingParts()));
            } else {
                b.tvEssayMissingParts.setVisibility(View.GONE);
            }
            b.tvEssayReference.setText(getString(
                    R.string.quiz_session_ai_reference, q.getReferenceAnswer()));
        } else {
            b.cardEssayFeedback.setVisibility(View.GONE);
        }
    }

    private void updatePrimaryButtonState() {
        if (!hasBinding() || quiz == null || attempt == null) return;
        FragmentQuizSessionBinding b = getBinding();
        QuizQuestion q = quiz.getQuestions().get(currentQuestionIndex);
        QuizQuestionAnswer answer = attempt.getAnswer(q.getId());
        boolean graded = answer != null && answer.isGraded();

        if (isSubmitting) {
            b.btnSessionPrimary.setEnabled(false);
            b.btnSessionPrimary.setText(q.getType() == QuizQuestionType.MULTIPLE_CHOICE
                    ? R.string.quiz_session_checking_mcq
                    : R.string.quiz_session_grading_essay);
            return;
        }

        if (graded) {
            b.btnSessionPrimary.setEnabled(true);
            if (attempt.areAllQuestionsGraded(quiz.getQuestions())) {
                b.btnSessionPrimary.setText(R.string.quiz_session_view_result);
            } else {
                b.btnSessionPrimary.setText(R.string.quiz_session_next);
            }
            return;
        }

        if (q.getType() == QuizQuestionType.MULTIPLE_CHOICE) {
            b.btnSessionPrimary.setText(R.string.quiz_session_check_mcq);
            b.btnSessionPrimary.setEnabled(selectedOptionIndex >= 0);
        } else {
            b.btnSessionPrimary.setText(R.string.quiz_session_submit_essay);
            b.btnSessionPrimary.setEnabled(!essayDraft.trim().isEmpty());
        }
    }

    private void handlePrimaryAction() {
        if (quiz == null || attempt == null || isSubmitting) return;
        QuizQuestion q = quiz.getQuestions().get(currentQuestionIndex);
        QuizQuestionAnswer answer = attempt.getAnswer(q.getId());
        boolean graded = answer != null && answer.isGraded();

        if (!graded) {
            submitCurrentQuestion();
            return;
        }

        if (attempt.areAllQuestionsGraded(quiz.getQuestions())) {
            completeAndOpenResult();
        } else {
            moveNext();
        }
    }

    private void submitCurrentQuestion() {
        if (quiz == null || attempt == null || isSubmitting) return;
        QuizQuestion q = quiz.getQuestions().get(currentQuestionIndex);
        isSubmitting = true;
        getBinding().cardGradeError.setVisibility(View.GONE);
        updatePrimaryButtonState();

        QuizDataSource.Callback<QuizQuestionAnswer> callback = new QuizDataSource.Callback<QuizQuestionAnswer>() {
            @Override
            public void onSuccess(@NonNull QuizQuestionAnswer data) {
                if (!hasBinding()) return;
                isSubmitting = false;
                hasSavedThisSession = true;
                selectedOptionIndex = -1;
                essayDraft = "";
                refreshQuizAndAttempt();
            }

            @Override
            public void onError(@NonNull String errorMessage) {
                if (!hasBinding()) return;
                isSubmitting = false;
                getBinding().cardGradeError.setVisibility(View.VISIBLE);
                getBinding().tvGradeError.setText(R.string.quiz_session_grade_error);
                updatePrimaryButtonState();
            }
        };

        if (q.getType() == QuizQuestionType.MULTIPLE_CHOICE) {
            viewModel.submitMcqAnswer(quizId, attemptId, q.getId(), selectedOptionIndex, callback);
        } else {
            viewModel.submitEssayAnswer(quizId, attemptId, q.getId(), essayDraft, callback);
        }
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
        if (quiz == null) return;
        if (currentQuestionIndex < quiz.getQuestions().size() - 1) {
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
        viewModel.completeAttempt(quizId, attemptId, new QuizDataSource.Callback<QuizAttempt>() {
            @Override
            public void onSuccess(@NonNull QuizAttempt data) {
                if (!hasBinding()) return;
                isSubmitting = false;
                QuizNavigator.withNavigator(QuizSessionFragment.this,
                        nav -> nav.openResult(quizId, data.getId()));
            }

            @Override
            public void onError(@NonNull String errorMessage) {
                if (!hasBinding()) return;
                isSubmitting = false;
                updatePrimaryButtonState();
                Snackbar.make(getBinding().getRoot(), errorMessage, Snackbar.LENGTH_SHORT).show();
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
        if (index >= 0 && index < 26) {
            return String.valueOf((char) ('A' + index));
        }
        return "?";
    }
}
