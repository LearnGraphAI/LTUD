package com.example.ltud.feature.review;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.ltud.core.state.UiState;
import com.example.ltud.data.repository.FlashcardRepository;
import com.example.ltud.feature.auth.AuthErrorText;

public final class FlashcardDeleteViewModel extends AndroidViewModel {

    private final FlashcardRepository repository;
    private final MutableLiveData<UiState<Long>> state =
            new MutableLiveData<>(UiState.idle());
    private boolean cleared;

    public FlashcardDeleteViewModel(@NonNull Application application) {
        super(application);
        repository = new FlashcardRepository(application);
    }

    LiveData<UiState<Long>> states() {
        return state;
    }

    boolean isSaving() {
        UiState<Long> current = state.getValue();
        return current != null && current.getStatus() == UiState.Status.LOADING;
    }

    void delete(long cardId) {
        if (isSaving()) {
            return;
        }
        state.setValue(UiState.loading());
        repository.deleteFlashcard(cardId, result -> {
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

    @Override
    protected void onCleared() {
        cleared = true;
    }
}
