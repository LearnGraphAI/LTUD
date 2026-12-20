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
import com.example.ltud.data.remote.dto.QuizDtos;
import com.example.ltud.databinding.ItemQuizCardBinding;
import com.example.ltud.feature.quiz.data.QuizScoreCalculator;

import java.util.Locale;
import java.util.Objects;

/**
 * Adapter rendering LibraryEntryDto cards in 06.Q with all 4 library states.
 */
public final class QuizLibraryAdapter extends BaseAdapter<QuizDtos.LibraryEntryDto, ItemQuizCardBinding> {

    public interface Listener {
        void onPrimaryAction(@NonNull QuizDtos.LibraryEntryDto item);

        void onHistoryAction(@NonNull QuizDtos.LibraryEntryDto item);

        void onMenuAction(@NonNull QuizDtos.LibraryEntryDto item);
    }

    private static final DiffUtil.ItemCallback<QuizDtos.LibraryEntryDto> DIFF =
            new DiffUtil.ItemCallback<QuizDtos.LibraryEntryDto>() {
                @Override
                public boolean areItemsTheSame(@NonNull QuizDtos.LibraryEntryDto oldItem,
                                               @NonNull QuizDtos.LibraryEntryDto newItem) {
                    return oldItem.quizId.equals(newItem.quizId);
                }

                @Override
                public boolean areContentsTheSame(@NonNull QuizDtos.LibraryEntryDto oldItem,
                                                  @NonNull QuizDtos.LibraryEntryDto newItem) {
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
    protected void bind(@NonNull ItemQuizCardBinding b, @NonNull QuizDtos.LibraryEntryDto item) {
        Context ctx = b.getRoot().getContext();
        Locale locale = ctx.getResources().getConfiguration().getLocales().get(0);

        b.tvSubjectBadge.setText(item.displaySubjectLabel());
        b.tvSourceBadge.setText(sourceLabel(ctx, item.sourceType));
        b.tvCountBadge.setText(ctx.getString(R.string.quiz_card_question_count, item.questionCount));
        b.tvQuizTitle.setText(item.title);

        if ("NOT_STARTED".equals(item.status)) {
            b.tvStatusBadge.setText(R.string.quiz_filter_not_started);
            b.tvStatusBadge.setBackgroundResource(R.drawable.bg_rounded_6_chip);
            b.tvStatusBadge.setTextColor(ContextCompat.getColor(ctx, R.color.lg_text_secondary));
            b.progressAttempt.setVisibility(View.GONE);
            b.tvQuizInfo.setText(ctx.getString(
                    R.string.quiz_card_info_not_started,
                    difficultyLabel(ctx, item.difficulty),
                    item.mcqCount,
                    item.openCount
            ));
            b.btnPrimaryAction.setText(R.string.quiz_action_start);
            b.btnSecondaryAction.setVisibility(View.GONE);
        } else if ("IN_PROGRESS".equals(item.status)) {
            b.tvStatusBadge.setText(R.string.quiz_filter_in_progress);
            b.tvStatusBadge.setBackgroundResource(R.drawable.bg_pill_fragile);
            b.tvStatusBadge.setTextColor(ContextCompat.getColor(ctx, R.color.lg_fragile_text));
            int total = Math.max(1, item.questionCount);
            int answered = item.answeredCount;
            int attemptNum = item.latestSession != null ? item.latestSession.number : Math.max(1, item.sessionCount);
            b.progressAttempt.setVisibility(View.VISIBLE);
            b.progressAttempt.setMax(total);
            b.progressAttempt.setProgress(answered);

            if (item.completedSessionCount <= 0) {
                b.tvQuizInfo.setText(ctx.getString(
                        R.string.quiz_card_info_in_progress_first,
                        attemptNum,
                        answered,
                        total
                ));
                b.btnPrimaryAction.setText(R.string.quiz_action_continue);
                b.btnSecondaryAction.setVisibility(View.GONE);
            } else {
                b.tvQuizInfo.setText(ctx.getString(
                        R.string.quiz_card_info_in_progress_retry,
                        attemptNum,
                        answered,
                        total,
                        item.completedSessionCount
                ));
                b.btnPrimaryAction.setText(ctx.getString(
                        R.string.quiz_action_continue_attempt,
                        attemptNum
                ));
                b.btnSecondaryAction.setVisibility(View.VISIBLE);
            }
        } else {
            b.tvStatusBadge.setText(R.string.quiz_filter_completed);
            b.tvStatusBadge.setBackgroundResource(R.drawable.bg_pill_mint);
            b.tvStatusBadge.setTextColor(ContextCompat.getColor(ctx, R.color.lg_mastered_text));
            b.progressAttempt.setVisibility(View.GONE);

            double scoreVal = item.latestSession != null && item.latestSession.score != null
                    ? item.latestSession.score
                    : (item.bestScore != null ? item.bestScore : 0.0);
            b.tvQuizInfo.setText(ctx.getString(
                    R.string.quiz_card_info_completed,
                    item.completedSessionCount,
                    QuizScoreCalculator.formatScore(scoreVal, locale)
            ));
            b.btnPrimaryAction.setText(R.string.quiz_action_retry_quiz);
            b.btnSecondaryAction.setVisibility(View.VISIBLE);
        }

        b.btnPrimaryAction.setOnClickListener(v -> listener.onPrimaryAction(item));
        b.btnSecondaryAction.setOnClickListener(v -> listener.onHistoryAction(item));
        b.btnCardMenu.setOnClickListener(v -> listener.onMenuAction(item));
    }

    @NonNull
    private static String sourceLabel(@NonNull Context ctx, @NonNull String sourceType) {
        switch (sourceType) {
            case "SUBJECT":
                return ctx.getString(R.string.quiz_source_all_subject);
            case "DOCUMENT":
                return ctx.getString(R.string.quiz_source_pdf);
            case "KNOWLEDGE_GAPS":
                return ctx.getString(R.string.quiz_source_weak);
            case "CONCEPT":
            default:
                return ctx.getString(R.string.quiz_source_kg);
        }
    }

    @NonNull
    private static String difficultyLabel(@NonNull Context ctx, int difficulty) {
        if (difficulty == 1) return ctx.getString(R.string.quiz_difficulty_basic);
        if (difficulty == 3) return ctx.getString(R.string.quiz_difficulty_advanced);
        return ctx.getString(R.string.quiz_difficulty_medium);
    }
}
