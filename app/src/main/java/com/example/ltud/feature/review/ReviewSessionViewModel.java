package com.example.ltud.feature.review;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.SavedStateHandle;
import androidx.lifecycle.MutableLiveData;

import com.example.ltud.R;
import com.example.ltud.data.remote.dto.FlashcardDto;
import com.example.ltud.data.repository.FlashcardRepository;
import com.example.ltud.feature.auth.AuthErrorText;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class ReviewSessionViewModel extends AndroidViewModel {
    enum Stage { LOADING, FAILED, EMPTY, FRONT, BACK, SAVING, COMPLETE }

    private final MutableLiveData<Stage> stage = new MutableLiveData<>();
    private final FlashcardRepository repository;
    private List<FlashcardDto> cards = Collections.emptyList();
    private final int[] counts = new int[3];
    static final String FIRST_CARD = "first_card";
    private final long firstCardId;
    private int index;
    private int error;

    public ReviewSessionViewModel(@NonNull Application application, @NonNull SavedStateHandle saved) {
        super(application);
        Long requested = saved.get(FIRST_CARD);
        firstCardId = requested == null ? 0 : requested;
        repository = new FlashcardRepository(application);
        load();
    }

    LiveData<Stage> stage() {
        return stage;
    }

    int total() {
        return cards.size();
    }

    int position() {
        return index + 1;
    }

    int count(int quality) {
        return counts[quality - 3];
    }

    int errorText() {
        return error;
    }

    FlashcardDto currentCard() {
        return cards.get(index);
    }

    String text() {
        FlashcardDto card = cards.get(index);
        return stage.getValue() == Stage.FRONT ? card.front : card.back;
    }

    void load() {
        if (stage.getValue() != null && stage.getValue() != Stage.FAILED) {
            return;
        }
        stage.setValue(Stage.LOADING);
        repository.listDueReviews(null, FlashcardScheduleViewModel.BATCH_SIZE, result -> {
            if (!result.isSuccess() || result.value == null) {
                stage.setValue(Stage.FAILED);
                return;
            }
            cards = new ArrayList<>(result.value);
            for (int i = 1; i < cards.size(); i++) {
                if (cards.get(i).id == firstCardId) {
                    cards.add(0, cards.remove(i));
                    break;
                }
            }
            stage.setValue(cards.isEmpty() ? Stage.EMPTY : Stage.FRONT);
        });
    }

    void flip() {
        error = 0;
        if (stage.getValue() == Stage.FRONT) {
            stage.setValue(Stage.BACK);
        } else if (stage.getValue() == Stage.BACK) {
            stage.setValue(Stage.FRONT);
        }
    }

    void rate(int quality) {
        if (stage.getValue() != Stage.BACK || quality < 3 || quality > 5) {
            return;
        }
        error = 0;
        stage.setValue(Stage.SAVING);
        repository.submitReview(cards.get(index).id, quality, result -> {
            if (!result.isSuccess() || result.value == null) {
                error = AuthErrorText.forResult(result);
                stage.setValue(Stage.BACK);
                return;
            }
            counts[result.value.quality - 3]++;
            index++;
            stage.setValue(index == total() ? Stage.COMPLETE : Stage.FRONT);
        });
    }
}
