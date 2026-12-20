package com.example.ltud.feature.review;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.ltud.core.state.UiState;
import com.example.ltud.data.remote.dto.FlashcardDto;
import com.example.ltud.data.repository.FlashcardRepository;
import com.example.ltud.feature.auth.AuthErrorText;

public final class FlashcardCreateViewModel extends AndroidViewModel {
    private static final int DEFAULT_DIFFICULTY = 2;

    private final FlashcardRepository repository;
    private final MutableLiveData<UiState<FlashcardDto>> state =
            new MutableLiveData<>(UiState.idle());
    private boolean cleared;

    public FlashcardCreateViewModel(@NonNull Application application) {
        super(application);
        repository = new FlashcardRepository(application);
    }

    LiveData<UiState<FlashcardDto>> states() {
        return state;
    }

    boolean isSaving() {
        UiState<FlashcardDto> current = state.getValue();
        return current != null && current.getStatus() == UiState.Status.LOADING;
    }

    void create(long subjectId, @NonNull String front, @NonNull String back) {
        UiState<FlashcardDto> current = state.getValue();
        if (isSaving() || (current != null && current.getStatus() == UiState.Status.SUCCESS)) {
            return;
        }
        state.setValue(UiState.loading());
        repository.createFlashcard(subjectId, null, front, back, DEFAULT_DIFFICULTY, false, result -> {
            if (cleared) {
                return;
            }
            if (!result.isSuccess() || result.value == null) {
                state.setValue(UiState.error(getApplication().getString(AuthErrorText.forResult(result))));
                return;
            }
            state.setValue(UiState.success(result.value));
        });
    }

    void consumeSuccess() {
        state.setValue(UiState.idle());
    }

    @Override
    protected void onCleared() {
        cleared = true;
    }
}
