package com.example.ltud.feature.review;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;

import com.example.ltud.R;
import com.example.ltud.core.base.BaseAdapter;
import com.example.ltud.core.callback.OnItemClickListener;
import com.example.ltud.data.remote.dto.FlashcardDto;
import com.example.ltud.databinding.ItemFlashcardLibraryBinding;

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
                            && oldCard.front.equals(newCard.front)
                            && oldCard.back.equals(newCard.back);
                }
            };

    private final OnItemClickListener<FlashcardDto> listener;

    FlashcardLibraryAdapter(@NonNull OnItemClickListener<FlashcardDto> listener) {
        super(DIFF);
        this.listener = listener;
    }

    @NonNull
    @Override
    protected ItemFlashcardLibraryBinding createBinding(@NonNull LayoutInflater inflater,
                                                        @NonNull ViewGroup parent) {
        return ItemFlashcardLibraryBinding.inflate(inflater, parent, false);
    }

    @Override
    protected void bind(@NonNull ItemFlashcardLibraryBinding binding, @NonNull FlashcardDto card) {
        binding.tvCardSource.setText(card.nodeId == null
                ? R.string.flashcard_source_unlinked : R.string.flashcard_source_linked);
        binding.tvCardFront.setText(card.front);
        binding.getRoot().setOnClickListener(view -> listener.onItemClick(card));
    }
}
