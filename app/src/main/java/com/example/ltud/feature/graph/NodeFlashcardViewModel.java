package com.example.ltud.feature.graph;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.MutableLiveData;

import com.example.ltud.R;
import com.example.ltud.data.remote.dto.FlashcardDraftDto;
import com.example.ltud.data.repository.AuthRepository;
import com.example.ltud.data.repository.FlashcardRepository;
import com.example.ltud.feature.auth.AuthErrorText;

import java.util.ArrayList;
import java.util.List;

public final class NodeFlashcardViewModel extends AndroidViewModel {
    enum Phase { SETUP, GENERATING, PREVIEW, SAVING, SAVED }

    static final class Draft {
        final FlashcardDraftDto source;
        String front;
        String back;
        boolean selected = true;
        boolean editing;

        Draft(FlashcardDraftDto source) {
            this.source = source;
            front = source.front;
            back = source.back;
        }

        FlashcardDraftDto content() {
            return new FlashcardDraftDto(source.nodeId, front, back, source.difficulty);
        }
    }

    final MutableLiveData<Phase> phase = new MutableLiveData<>(Phase.SETUP);
    final List<Draft> drafts = new ArrayList<>();
    int count = 3;
    int errorText;
    private final FlashcardRepository repository;

    public NodeFlashcardViewModel(@NonNull Application application) {
        super(application);
        repository = new FlashcardRepository(application);
    }

    void generate(long subjectId, long nodeId) {
        if (phase.getValue() != Phase.SETUP) return;
        errorText = 0;
        phase.setValue(Phase.GENERATING);
        repository.generateNodeDrafts(subjectId, nodeId, count, result -> {
            if (!result.isSuccess() || result.value == null) {
                errorText = errorFor(result);
                phase.setValue(Phase.SETUP);
                return;
            }
            for (FlashcardDraftDto card : result.value) drafts.add(new Draft(card));
            phase.setValue(Phase.PREVIEW);
        });
    }

    void save(long subjectId) {
        if (phase.getValue() != Phase.PREVIEW) return;
        List<FlashcardDraftDto> selected = new ArrayList<>();
        for (Draft draft : drafts) {
            if (draft.selected) selected.add(draft.content());
        }
        if (selected.isEmpty()) return;
        errorText = 0;
        phase.setValue(Phase.SAVING);
        repository.saveDrafts(subjectId, selected, result -> {
            if (!result.isSuccess()) {
                errorText = errorFor(result);
                phase.setValue(Phase.PREVIEW);
                return;
            }
            phase.setValue(Phase.SAVED);
        });
    }

    private static int errorFor(AuthRepository.Result<?> result) {
        if ("DUPLICATE_FLASHCARD".equals(result.code)) return R.string.node_cards_duplicate;
        if ("FLASHCARD_SOURCE_CHANGED".equals(result.code) || result.status == 404) {
            return R.string.node_cards_source_changed;
        }
        if (result.status == 502 || result.status == 503 || result.status == 504) {
            return R.string.node_cards_ai_unavailable;
        }
        if (result.status == 422) return R.string.node_cards_invalid;
        return AuthErrorText.forResult(result);
    }
}
