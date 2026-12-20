package com.example.ltud.feature.review;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.ltud.core.state.UiState;
import com.example.ltud.data.remote.dto.ReviewOverviewDto.Reminder;
import com.example.ltud.data.repository.AuthRepository;
import com.example.ltud.data.repository.FlashcardRepository;
import com.example.ltud.feature.auth.AuthErrorText;

public final class ReviewReminderViewModel extends AndroidViewModel {
    private final FlashcardRepository repository;
    private final MutableLiveData<UiState<Reminder>> state = new MutableLiveData<>(UiState.idle());
    private Reminder current;
    private boolean busy;

    public ReviewReminderViewModel(@NonNull Application app) {
        super(app);
        repository = new FlashcardRepository(app);
    }

    public LiveData<UiState<Reminder>> states() {
        return state;
    }

    public void refresh() {
        if (!busy) {
            busy = true;
            state.setValue(UiState.loading());
            repository.getReminder(this::finish);
        }
    }

    public void toggle(boolean enabled) {
        if (current != null) {
            save(enabled, current.time, current.zone.getId());
        }
    }

    void save(boolean enabled, String time, String zone) {
        if (!busy) {
            busy = true;
            state.setValue(UiState.loading());
            repository.saveReminder(enabled, time, zone, this::finish);
        }
    }

    private void finish(AuthRepository.Result<Reminder> result) {
        busy = false;
        if (result.isSuccess() && result.value != null) {
            current = result.value;
            state.setValue(UiState.success(current));
        } else {
            state.setValue(UiState.error(getApplication().getString(AuthErrorText.forResult(result))));
            if (current != null) {
                state.setValue(UiState.success(current));
            }
        }
    }
}
