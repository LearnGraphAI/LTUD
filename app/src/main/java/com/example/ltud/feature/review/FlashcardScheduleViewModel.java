package com.example.ltud.feature.review;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.SavedStateHandle;

import com.example.ltud.core.state.UiState;
import com.example.ltud.data.remote.dto.FlashcardDto;
import com.example.ltud.data.remote.dto.ReviewOverviewDto;
import com.example.ltud.data.remote.dto.SubjectDto;
import com.example.ltud.data.repository.FlashcardRepository;
import com.example.ltud.data.repository.SubjectRepository;
import com.example.ltud.feature.auth.AuthErrorText;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public final class FlashcardScheduleViewModel extends AndroidViewModel {
    private static final int DUE_PAGE_SIZE = 10;
    private static final int SUBJECT_PAGE_SIZE = 100;
    private static final String SELECTED_SUBJECT_ID = "review_subject_id";

    private final FlashcardRepository repository;
    private final SubjectRepository subjectRepository;
    private final SavedStateHandle savedState;
    private final MutableLiveData<UiState<List<SubjectDto>>> subjects = new MutableLiveData<>();
    private final MutableLiveData<UiState<ReviewOverviewDto>> overview = new MutableLiveData<>();
    private final MutableLiveData<UiState<DueQueue>> queue = new MutableLiveData<>();
    private final Map<Long, FlashcardDto> loadedCards = new LinkedHashMap<>();
    private int nextPage;
    private int version;
    private int subjectVersion;

    static final class DueQueue {
        final List<FlashcardDto> cards;
        final int total;
        final boolean hasNext;
        final boolean loadingMore;
        @Nullable final String pageError;

        DueQueue(List<FlashcardDto> cards, int total, boolean hasNext, boolean loadingMore,
                 @Nullable String pageError) {
            this.cards = cards;
            this.total = total;
            this.hasNext = hasNext;
            this.loadingMore = loadingMore;
            this.pageError = pageError;
        }
    }

    public FlashcardScheduleViewModel(@NonNull Application app, @NonNull SavedStateHandle savedState) {
        super(app);
        this.savedState = savedState;
        repository = new FlashcardRepository(app);
        subjectRepository = new SubjectRepository(app);
    }

    LiveData<UiState<List<SubjectDto>>> subjects() {
        return subjects;
    }

    @Nullable Long selectedSubjectId() {
        return savedState.get(SELECTED_SUBJECT_ID);
    }

    void selectSubject(@Nullable Long subjectId) {
        if (!Objects.equals(selectedSubjectId(), subjectId)) {
            savedState.set(SELECTED_SUBJECT_ID, subjectId);
            refresh();
        }
    }

    void refreshSubjects() {
        int request = ++subjectVersion;
        UiState<List<SubjectDto>> current = subjects.getValue();
        if (current == null || current.getData() == null) {
            subjects.setValue(UiState.loading());
        }
        loadSubjectPage(request, 1, new LinkedHashMap<>());
    }

    private void loadSubjectPage(int request, int page, Map<Long, SubjectDto> loaded) {
        subjectRepository.listSubjects(page, SUBJECT_PAGE_SIZE, null, "name_asc", result -> {
            if (request != subjectVersion) {
                return;
            }
            if (!result.isSuccess() || result.value == null) {
                subjects.setValue(UiState.error(getApplication().getString(AuthErrorText.forResult(result))));
                return;
            }
            for (SubjectDto subject : result.value.subjects) {
                loaded.put(subject.id, subject);
            }
            if (result.value.hasNext && !result.value.subjects.isEmpty()) {
                loadSubjectPage(request, page + 1, loaded);
                return;
            }
            Long selected = selectedSubjectId();
            if (selected != null && !loaded.containsKey(selected)) {
                selectSubject(null);
            }
            subjects.setValue(UiState.success(new ArrayList<>(loaded.values())));
        });
    }

    LiveData<UiState<ReviewOverviewDto>> overview() {
        return overview;
    }

    LiveData<UiState<DueQueue>> queue() {
        return queue;
    }

    void refresh() {
        int request = ++version;
        Long subjectId = selectedSubjectId();
        loadedCards.clear();
        nextPage = 1;
        queue.setValue(UiState.loading());
        overview.setValue(UiState.loading());
        loadDuePage(request, subjectId, nextPage);
        repository.overview(subjectId, result -> {
            if (request != version) {
                return;
            }
            overview.setValue(result.isSuccess() && result.value != null
                    ? UiState.success(result.value)
                    : UiState.error(getApplication().getString(AuthErrorText.forResult(result))));
        });
    }

    void loadMore() {
        UiState<DueQueue> state = queue.getValue();
        DueQueue current = state == null ? null : state.getData();
        if (current == null || !current.hasNext || current.loadingMore) {
            return;
        }
        queue.setValue(UiState.success(new DueQueue(current.cards, current.total, true, true, null)));
        loadDuePage(version, selectedSubjectId(), nextPage);
    }

    private void loadDuePage(int request, @Nullable Long subjectId, int page) {
        repository.listDueReviewPage(subjectId, page, DUE_PAGE_SIZE, true, result -> {
            if (request != version) {
                return;
            }
            if (!result.isSuccess() || result.value == null) {
                String error = getApplication().getString(AuthErrorText.forResult(result));
                if (page == 1) {
                    queue.setValue(UiState.error(error));
                } else {
                    DueQueue previous = queue.getValue().getData();
                    queue.setValue(UiState.success(new DueQueue(
                            previous.cards, previous.total, true, false, error)));
                }
                return;
            }
            for (FlashcardDto card : result.value.cards) {
                loadedCards.putIfAbsent(card.id, card);
            }
            nextPage = page + 1;
            List<FlashcardDto> cards = Collections.unmodifiableList(new ArrayList<>(loadedCards.values()));
            queue.setValue(UiState.success(new DueQueue(cards, result.value.totalItems,
                    result.value.hasNext && !result.value.cards.isEmpty(), false, null)));
        });
    }

    @Override
    protected void onCleared() {
        version++;
        subjectVersion++;
    }
}
