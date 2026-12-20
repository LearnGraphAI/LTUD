package com.example.ltud.feature.quiz;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.DiffUtil;

import com.example.ltud.R;
import com.example.ltud.core.base.BaseAdapter;
import com.example.ltud.databinding.ItemQuizCardBinding;
import com.example.ltud.feature.quiz.data.QuizScoreCalculator;
import com.example.ltud.feature.quiz.model.QuizAttempt;
import com.example.ltud.feature.quiz.model.QuizItem;
import com.example.ltud.feature.quiz.model.QuizLibraryStatus;
import com.example.ltud.feature.quiz.model.QuizSourceType;

import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * Adapter rendering QuizItem cards in 06.Q with all 4 library states.
 */
public final class QuizLibraryAdapter extends BaseAdapter<QuizItem, ItemQuizCardBinding> {

    public interface Listener {
        void onPrimaryAction(@NonNull QuizItem item);

        void onHistoryAction(@NonNull QuizItem item);

        void onMenuAction(@NonNull QuizItem item);
    }

    private static final DiffUtil.ItemCallback<QuizItem> DIFF = new DiffUtil.ItemCallback<QuizItem>() {
        @Override
        public boolean areItemsTheSame(@NonNull QuizItem oldItem, @NonNull QuizItem newItem) {
            return oldItem.getId().equals(newItem.getId());
        }

        @Override
        public boolean areContentsTheSame(@NonNull QuizItem oldItem, @NonNull QuizItem newItem) {
            return oldItem.equals(newItem);
        }
    };

    @NonNull
    private final Listener listener;

    public QuizLibraryAdapter(@NonNull Listener listener) {
        super(DIFF);
        this.listener = Objects.requireNonNull(listener, "listener");
    }

    @NonNull
    @Override
    protected ItemQuizCardBinding createBinding(@NonNull LayoutInflater inflater, @NonNull ViewGroup parent) {
        return ItemQuizCardBinding.inflate(inflater, parent, false);
    }

    @Override
    protected void bind(@NonNull ItemQuizCardBinding b, @NonNull QuizItem item) {
        Context ctx = b.getRoot().getContext();
        Locale locale = ctx.getResources().getConfiguration().getLocales().get(0);

        b.tvSubjectBadge.setText(item.getSubjectCode());
        b.tvSourceBadge.setText(sourceLabel(ctx, item.getSourceType()));
        b.tvCountBadge.setText(ctx.getString(R.string.quiz_card_question_count, item.getQuestions().size()));
        b.tvQuizTitle.setText(item.getTitle());

        QuizLibraryStatus status = item.getLibraryStatus();
        List<QuizAttempt> completed = item.getCompletedAttemptsNewestFirst();
        QuizAttempt active = item.getActiveAttempt();

        if (status == QuizLibraryStatus.NOT_STARTED) {
            b.tvStatusBadge.setText(R.string.quiz_filter_not_started);
            b.tvStatusBadge.setBackgroundResource(R.drawable.bg_rounded_6_chip);
            b.tvStatusBadge.setTextColor(ContextCompat.getColor(ctx, R.color.lg_text_secondary));
            b.progressAttempt.setVisibility(View.GONE);
            b.tvQuizInfo.setText(ctx.getString(
                    R.string.quiz_card_info_not_started,
                    difficultyLabel(ctx, item),
                    item.getMcqCount(),
                    item.getEssayCount()
            ));
            b.btnPrimaryAction.setText(R.string.quiz_action_start);
            b.btnSecondaryAction.setVisibility(View.GONE);
        } else if (status == QuizLibraryStatus.IN_PROGRESS && active != null) {
            b.tvStatusBadge.setText(R.string.quiz_filter_in_progress);
            b.tvStatusBadge.setBackgroundResource(R.drawable.bg_pill_fragile);
            b.tvStatusBadge.setTextColor(ContextCompat.getColor(ctx, R.color.lg_fragile_text));
            int total = Math.max(1, item.getQuestions().size());
            int answered = active.getAnsweredCount();
            b.progressAttempt.setVisibility(View.VISIBLE);
            b.progressAttempt.setMax(total);
            b.progressAttempt.setProgress(answered);

            if (completed.isEmpty()) {
                b.tvQuizInfo.setText(ctx.getString(
                        R.string.quiz_card_info_in_progress_first,
                        active.getAttemptNumber(),
                        answered,
                        total
                ));
                b.btnPrimaryAction.setText(R.string.quiz_action_continue);
                b.btnSecondaryAction.setVisibility(View.GONE);
            } else {
                b.tvQuizInfo.setText(ctx.getString(
                        R.string.quiz_card_info_in_progress_retry,
                        active.getAttemptNumber(),
                        answered,
                        total,
                        completed.size()
                ));
                b.btnPrimaryAction.setText(ctx.getString(
                        R.string.quiz_action_continue_attempt,
                        active.getAttemptNumber()
                ));
                b.btnSecondaryAction.setVisibility(View.VISIBLE);
            }
        } else {
            b.tvStatusBadge.setText(R.string.quiz_filter_completed);
            b.tvStatusBadge.setBackgroundResource(R.drawable.bg_pill_mint);
            b.tvStatusBadge.setTextColor(ContextCompat.getColor(ctx, R.color.lg_mastered_text));
            b.progressAttempt.setVisibility(View.GONE);

            QuizAttempt latest = item.getLatestCompletedAttempt();
            String latestScore = latest == null
                    ? QuizScoreCalculator.formatScore(0.0, locale)
                    : QuizScoreCalculator.formatScore(
                            QuizScoreCalculator.scoreOutOf10(latest, item.getQuestions()), locale);
            b.tvQuizInfo.setText(ctx.getString(
                    R.string.quiz_card_info_completed,
                    completed.size(),
                    latestScore
            ));
            b.btnPrimaryAction.setText(R.string.quiz_action_retry_quiz);
            b.btnSecondaryAction.setVisibility(View.VISIBLE);
        }

        b.btnPrimaryAction.setOnClickListener(v -> listener.onPrimaryAction(item));
        b.btnSecondaryAction.setOnClickListener(v -> listener.onHistoryAction(item));
        b.btnCardMenu.setOnClickListener(v -> listener.onMenuAction(item));
    }

    @NonNull
    private static String sourceLabel(@NonNull Context ctx, @NonNull QuizSourceType sourceType) {
        switch (sourceType) {
            case ALL_SUBJECT:
                return ctx.getString(R.string.quiz_source_all_subject);
            case PDF_SLIDE:
                return ctx.getString(R.string.quiz_source_pdf);
            case WEAK_CONCEPTS:
                return ctx.getString(R.string.quiz_source_weak);
            case KNOWLEDGE_GRAPH:
            default:
                return ctx.getString(R.string.quiz_source_kg);
        }
    }

    @NonNull
    private static String difficultyLabel(@NonNull Context ctx, @NonNull QuizItem item) {
        switch (item.getDifficulty()) {
            case BASIC:
                return ctx.getString(R.string.quiz_difficulty_basic);
            case ADVANCED:
                return ctx.getString(R.string.quiz_difficulty_advanced);
            case MEDIUM:
            default:
                return ctx.getString(R.string.quiz_difficulty_medium);
        }
    }
}
