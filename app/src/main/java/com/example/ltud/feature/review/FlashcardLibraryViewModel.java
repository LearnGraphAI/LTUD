package com.example.ltud.feature.review;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.SavedStateHandle;

import com.example.ltud.data.remote.dto.FlashcardDto;
import com.example.ltud.data.remote.dto.SubjectDto;
import com.example.ltud.data.repository.FlashcardRepository;
import com.example.ltud.data.repository.SubjectRepository;
import com.example.ltud.feature.auth.AuthErrorText;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class FlashcardLibraryViewModel extends AndroidViewModel {
    private static final String SELECTED_SUBJECT_ID = "selected_subject_id";
    private static final int SUBJECT_PAGE_SIZE = 100;
    private static final int CARD_PAGE_SIZE = 20;

    enum Phase {
        IDLE, SUBJECTS_LOADING, SUBJECTS_FAILED, NO_SUBJECTS, CARDS_LOADING, CARDS_FAILED,
        READY, NEXT_LOADING, NEXT_FAILED
    }

    static final class State {
        final Phase phase;
        final List<SubjectDto> subjects;
        @Nullable final SubjectDto selectedSubject;
        final List<FlashcardDto> cards;
        final boolean hasNext;
        @Nullable final String error;

        private State(@NonNull FlashcardLibraryViewModel source) {
            phase = source.phase;
            subjects = source.subjects;
            selectedSubject = source.selectedSubject;
            cards = source.cards;
            hasNext = source.hasNext;
            error = source.error;
        }
    }

    private final SubjectRepository subjectRepository;
    private final FlashcardRepository cardRepository;
    private final SavedStateHandle savedState;
    private final MutableLiveData<State> state = new MutableLiveData<>();
    private Phase phase = Phase.IDLE;
    private List<SubjectDto> subjects = Collections.emptyList();
    @Nullable private SubjectDto selectedSubject;
    private List<FlashcardDto> cards = Collections.emptyList();
    @Nullable private String error;
    private int nextPage = 1;
    private boolean hasNext;
    private int cardRequestVersion;
    private boolean cleared;

    public FlashcardLibraryViewModel(@NonNull Application application,
                                     @NonNull SavedStateHandle savedState) {
        super(application);
        subjectRepository = new SubjectRepository(application);
        cardRepository = new FlashcardRepository(application);
        this.savedState = savedState;
    }

    LiveData<State> states() {
        return state;
    }

    void start() {
        if (phase == Phase.IDLE) {
            loadSubjects();
        }
    }

    void retry() {
        if (phase == Phase.SUBJECTS_FAILED) {
            loadSubjects();
        } else if (phase == Phase.CARDS_FAILED) {
            refreshCards();
        }
    }

    void selectSubject(@NonNull SubjectDto subject) {
        if (selectedSubject != null && selectedSubject.id == subject.id) {
            return;
        }
        selectedSubject = subject;
        savedState.set(SELECTED_SUBJECT_ID, subject.id);
        refreshCards();
    }

    void refreshCards() {
        if (selectedSubject == null) {
            return;
        }
        cards = Collections.emptyList();
        nextPage = 1;
        hasNext = false;
        loadCards(selectedSubject.id, nextPage);
    }

    void loadMore() {
        if (selectedSubject != null && hasNext && (phase == Phase.READY || phase == Phase.NEXT_FAILED)) {
            loadCards(selectedSubject.id, nextPage);
        }
    }

    private void loadSubjects() {
        error = null;
        setPhase(Phase.SUBJECTS_LOADING);
        loadSubjectPage(1, new LinkedHashMap<>());
    }

    private void loadSubjectPage(int page, @NonNull Map<Long, SubjectDto> loaded) {
        subjectRepository.listSubjects(page, SUBJECT_PAGE_SIZE, null, "name_asc", result -> {
            if (cleared) {
                return;
            }
            if (!result.isSuccess() || result.value == null) {
                error = getApplication().getString(AuthErrorText.forResult(result));
                setPhase(Phase.SUBJECTS_FAILED);
                return;
            }
            for (SubjectDto subject : result.value.subjects) {
                loaded.put(subject.id, subject);
            }
            if (result.value.hasNext && !result.value.subjects.isEmpty()) {
                loadSubjectPage(page + 1, loaded);
                return;
            }
            subjects = Collections.unmodifiableList(new ArrayList<>(loaded.values()));
            if (subjects.isEmpty()) {
                setPhase(Phase.NO_SUBJECTS);
                return;
            }
            Long restoredId = savedState.get(SELECTED_SUBJECT_ID);
            SubjectDto restoredSubject = restoredId == null ? null : loaded.get(restoredId);
            selectSubject(restoredSubject == null ? subjects.get(0) : restoredSubject);
        });
    }

    private void loadCards(long subjectId, int page) {
        int version = ++cardRequestVersion;
        error = null;
        setPhase(page == 1 ? Phase.CARDS_LOADING : Phase.NEXT_LOADING);
        cardRepository.listFlashcardPage(subjectId, page, CARD_PAGE_SIZE, result -> {
            if (cleared || version != cardRequestVersion) {
                return;
            }
            if (!result.isSuccess() || result.value == null) {
                error = getApplication().getString(AuthErrorText.forResult(result));
                setPhase(page == 1 ? Phase.CARDS_FAILED : Phase.NEXT_FAILED);
                return;
            }
            Map<Long, FlashcardDto> merged = new LinkedHashMap<>();
            for (FlashcardDto card : cards) {
                merged.put(card.id, card);
            }
            for (FlashcardDto card : result.value.cards) {
                merged.put(card.id, card);
            }
            cards = Collections.unmodifiableList(new ArrayList<>(merged.values()));
            hasNext = result.value.hasNext;
            nextPage = page + 1;
            setPhase(Phase.READY);
        });
    }

    private void setPhase(@NonNull Phase phase) {
        this.phase = phase;
        state.setValue(new State(this));
    }

    @Override
    protected void onCleared() {
        cleared = true;
    }
}
