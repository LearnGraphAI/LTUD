package com.example.ltud.feature.review;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;

import com.example.ltud.R;
import com.example.ltud.core.base.BaseAdapter;
import com.example.ltud.core.callback.OnItemClickListener;
import com.example.ltud.data.remote.dto.SubjectDto;
import com.example.ltud.databinding.ItemSubjectIntroBinding;
import com.example.ltud.feature.review.FlashcardLibraryViewModel.State;

final class SubjectIntroAdapter extends BaseAdapter<State, ItemSubjectIntroBinding> {
    private final OnItemClickListener<SubjectDto> graph;
    private final OnItemClickListener<SubjectDto> manage;

    SubjectIntroAdapter(OnItemClickListener<SubjectDto> graph, OnItemClickListener<SubjectDto> manage) {
        super(new DiffUtil.ItemCallback<State>() {
            @Override
            public boolean areItemsTheSame(@NonNull State a, @NonNull State b) {
                return a.selectedSubject != null && b.selectedSubject != null
                        && a.selectedSubject.id == b.selectedSubject.id;
            }

            @Override
            public boolean areContentsTheSame(@NonNull State a, @NonNull State b) {
                return a.selectedSubject != null && b.selectedSubject != null
                        && a.selectedSubject.name.equals(b.selectedSubject.name)
                        && a.cards.size() == b.cards.size() && a.hasNext == b.hasNext
                        && a.phase.equals(b.phase);
            }
        });
        this.graph = graph;
        this.manage = manage;
    }

    @NonNull
    @Override
    protected ItemSubjectIntroBinding createBinding(@NonNull LayoutInflater inflater,
                                                    @NonNull ViewGroup parent) {
        return ItemSubjectIntroBinding.inflate(inflater, parent, false);
    }

    @Override
    protected void bind(@NonNull ItemSubjectIntroBinding b, @NonNull State state) {
        SubjectDto subject = state.selectedSubject;
        if (subject == null) {
            return;
        }
        b.graphSubject.setText(subject.name);
        b.graph.setOnClickListener(v -> graph.onItemClick(subject));
        b.manage.setOnClickListener(v -> manage.onItemClick(subject));
        int count = state.cards.size();
        b.cardCount.setVisibility(state.phase == FlashcardLibraryViewModel.Phase.READY
                ? View.VISIBLE : View.INVISIBLE);
        b.cardCount.setText(state.hasNext
                ? b.getRoot().getResources().getString(R.string.review_queue_count_at_least, count)
                : b.getRoot().getResources().getQuantityString(R.plurals.review_queue_count, count, count));
    }
}
