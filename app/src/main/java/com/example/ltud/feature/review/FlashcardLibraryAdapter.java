package com.example.ltud.feature.review;

import android.content.res.Resources;
import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;

import com.example.ltud.R;
import com.example.ltud.core.base.BaseAdapter;
import com.example.ltud.core.callback.OnItemClickListener;
import com.example.ltud.data.remote.dto.FlashcardDto;
import com.example.ltud.databinding.ItemFlashcardLibraryBinding;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;
import java.util.Objects;

final class FlashcardLibraryAdapter extends BaseAdapter<FlashcardDto, ItemFlashcardLibraryBinding> {
    private static final DiffUtil.ItemCallback<FlashcardDto> DIFF =
            new DiffUtil.ItemCallback<FlashcardDto>() {
                @Override
                public boolean areItemsTheSame(@NonNull FlashcardDto oldCard,
                                               @NonNull FlashcardDto newCard) {
                    return oldCard.id == newCard.id;
                }

                @Override
                public boolean areContentsTheSame(@NonNull FlashcardDto oldCard,
                                                  @NonNull FlashcardDto newCard) {
                    return oldCard.subjectId == newCard.subjectId
                            && Objects.equals(oldCard.nodeId, newCard.nodeId)
                            && Objects.equals(oldCard.nodeTitle, newCard.nodeTitle)
                            && oldCard.isSuspended == newCard.isSuspended
                            && oldCard.nextReviewAt.equals(newCard.nextReviewAt)
                            && oldCard.front.equals(newCard.front)
                            && oldCard.back.equals(newCard.back);
                }
            };

    private final OnItemClickListener<FlashcardDto> listener;

    private final boolean management;

    FlashcardLibraryAdapter(@NonNull OnItemClickListener<FlashcardDto> listener, boolean management) {
        super(DIFF);
        this.listener = listener;
        this.management = management;
    }

    @NonNull
    @Override
    protected ItemFlashcardLibraryBinding createBinding(@NonNull LayoutInflater inflater,
                                                        @NonNull ViewGroup parent) {
        return ItemFlashcardLibraryBinding.inflate(inflater, parent, false);
    }

    @Override
    protected void bind(@NonNull ItemFlashcardLibraryBinding binding, @NonNull FlashcardDto card) {
        Resources resources = binding.getRoot().getResources();
        binding.tvCardSource.setText(card.nodeTitle != null
                ? resources.getString(R.string.card_node, card.nodeTitle)
                : resources.getString("MANUAL".equals(card.sourceType) ? R.string.card_manual
                        : card.nodeId == null ? R.string.flashcard_source_unlinked
                        : R.string.flashcard_source_linked));
        if (!management) {
            binding.cardStatus.setVisibility(View.GONE);
            binding.dueBadge.setVisibility(View.VISIBLE);
            binding.tvCardFront.setTypeface(null, android.graphics.Typeface.BOLD);
            boolean due = !card.isSuspended && !card.nextReviewAt.isAfter(Instant.now());
            binding.dueBadge.setBackgroundTintList(ColorStateList.valueOf(
                    binding.getRoot().getContext().getColor(due
                            ? R.color.status_emerald_bg : R.color.surface_pill_blue)));
            if (card.isSuspended) {
                binding.dueBadge.setText(R.string.card_paused);
            } else if (due) {
                binding.dueBadge.setText(R.string.spaced_stat_due_label);
            } else {
                binding.dueBadge.setText(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)
                        .withLocale(resources.getConfiguration().getLocales().get(0))
                        .withZone(ZoneId.systemDefault()).format(card.nextReviewAt));
            }
        }
        binding.tvCardFront.setText(card.front);
        binding.getRoot().setOnClickListener(view -> listener.onItemClick(card));
    }
}
