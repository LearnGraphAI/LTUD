package com.example.ltud.feature.review;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.ltud.core.state.UiState;
import com.example.ltud.data.remote.dto.FlashcardDto;
import com.example.ltud.data.remote.dto.ReviewOverviewDto;
import com.example.ltud.data.repository.FlashcardRepository;
import com.example.ltud.feature.auth.AuthErrorText;

import java.util.List;

public final class FlashcardScheduleViewModel extends AndroidViewModel {
    static final int BATCH_SIZE = 50;
    private final FlashcardRepository repository;
    private final MutableLiveData<UiState<ReviewOverviewDto>> overview = new MutableLiveData<>();
    private final MutableLiveData<UiState<List<FlashcardDto>>> fallback = new MutableLiveData<>();
    private int version;

    public FlashcardScheduleViewModel(@NonNull Application app) {
        super(app);
        repository = new FlashcardRepository(app);
    }

    LiveData<UiState<ReviewOverviewDto>> overview() {
        return overview;
    }

    LiveData<UiState<List<FlashcardDto>>> fallback() {
        return fallback;
    }

    void refresh() {
        int request = ++version;
        fallback.setValue(UiState.idle());
        overview.setValue(UiState.loading());
        repository.overview(result -> {
            if (request != version) {
                return;
            }
            if (result.isSuccess() && result.value != null) {
                overview.setValue(UiState.success(result.value));
                return;
            }
            repository.listDueReviews(null, BATCH_SIZE, due -> {
                if (request == version) {
                    fallback.setValue(due.isSuccess() && due.value != null
                            ? UiState.success(due.value)
                            : UiState.error(getApplication().getString(AuthErrorText.forResult(due))));
                }
            });
        });
    }

    @Override
    protected void onCleared() {
        version++;
    }
}
