package com.example.ltud.feature.quiz;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.ltud.core.state.UiState;
import com.example.ltud.data.remote.dto.QuizDtos;
import com.example.ltud.data.remote.dto.SubjectDto;
import com.example.ltud.data.remote.dto.SubjectGraphDto;
import com.example.ltud.data.repository.AuthRepository;
import com.example.ltud.data.repository.GraphRepository;
import com.example.ltud.data.repository.QuizRepository;
import com.example.ltud.data.repository.SubjectRepository;
import com.example.ltud.feature.quiz.model.QuizLibraryStatus;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Shared ViewModel coordinating QuizRepository, SubjectRepository, and GraphRepository for Quiz AI.
 */
public final class QuizFlowViewModel extends AndroidViewModel {

    @NonNull
    private final QuizRepository quizRepository;
    @NonNull
    private final SubjectRepository subjectRepository;
    @NonNull
    private final GraphRepository graphRepository;

    private final MutableLiveData<UiState<List<SubjectDto>>> subjectsState =
            new MutableLiveData<>(UiState.idle());
    private final MutableLiveData<UiState<List<QuizDtos.LibraryEntryDto>>> libraryState =
            new MutableLiveData<>(UiState.idle());
    private final MutableLiveData<UiState<SubjectGraphDto>> graphState =
            new MutableLiveData<>(UiState.idle());
    private final MutableLiveData<UiState<QuizDtos.QuizDetailDto>> createState =
            new MutableLiveData<>(UiState.idle());

    @Nullable
    private Long subjectFilterId;
    @Nullable
    private QuizLibraryStatus statusFilter;
    @Nullable
    private QuizDtos.QuizDetailDto cachedDetail;
    private boolean actionInFlight;

    public QuizFlowViewModel(@NonNull Application application) {
        super(application);
        this.quizRepository = new QuizRepository(application);
        this.subjectRepository = new SubjectRepository(application);
        this.graphRepository = new GraphRepository(application);
    }

    @NonNull
    public LiveData<UiState<List<SubjectDto>>> getSubjectsState() {
        return subjectsState;
    }

    @NonNull
    public LiveData<UiState<List<QuizDtos.LibraryEntryDto>>> getLibraryState() {
        return libraryState;
    }

    @NonNull
    public LiveData<UiState<SubjectGraphDto>> getGraphState() {
        return graphState;
    }

    @NonNull
    public LiveData<UiState<QuizDtos.QuizDetailDto>> getCreateState() {
        return createState;
    }

    @Nullable
    public QuizDtos.QuizDetailDto getCachedDetail(@NonNull String quizId) {
        return cachedDetail != null && cachedDetail.quizId.equals(quizId) ? cachedDetail : null;
    }

    public void setSubjectFilterId(@Nullable Long subjectId) {
        this.subjectFilterId = subjectId;
        loadLibrary();
    }

    public void setStatusFilter(@Nullable QuizLibraryStatus status) {
        this.statusFilter = status;
        loadLibrary();
    }

    public void loadSubjects() {
        subjectsState.setValue(UiState.loading());
        subjectRepository.listSubjects(1, 100, null, "updated_at_desc", result -> {
            if (result.isSuccess() && result.value != null) {
                List<SubjectDto> list = result.value.subjects;
                subjectsState.setValue(list.isEmpty() ? UiState.empty() : UiState.success(list));
            } else {
                subjectsState.setValue(UiState.error(QuizErrorMapper.message(getApplication(), result)));
            }
        });
    }

    public void loadLibrary() {
        libraryState.setValue(UiState.loading());
        String statusWire = statusFilter == null ? null : statusFilter.name();
        quizRepository.listQuizzes(subjectFilterId, statusWire, 1, 50, result -> {
            if (result.isSuccess() && result.value != null) {
                List<QuizDtos.LibraryEntryDto> items = result.value.items;
                libraryState.setValue(items.isEmpty() ? UiState.empty() : UiState.success(items));
            } else {
                libraryState.setValue(UiState.error(QuizErrorMapper.message(getApplication(), result)));
            }
        });
    }

    public void loadSubjectGraph(long subjectId) {
        graphState.setValue(UiState.loading());
        graphRepository.graph(subjectId, result -> {
            if (result.isSuccess() && result.value != null) {
                try {
                    SubjectGraphDto dto = SubjectGraphDto.fromJson(result.value);
                    graphState.setValue(UiState.success(dto));
                } catch (JSONException error) {
                    graphState.setValue(UiState.error(
                            QuizErrorMapper.message(getApplication(), AuthRepository.Result.fail("MALFORMED_RESPONSE", 200, 0))));
                }
            } else {
                graphState.setValue(UiState.error(QuizErrorMapper.message(getApplication(), result)));
            }
        });
    }

    public void resetCreateState() {
        createState.setValue(UiState.idle());
    }

    public void createQuiz(
            long subjectId,
            @NonNull String sourceType,
            @Nullable Long scanId,
            @Nullable List<Long> nodeIds,
            int questionCount,
            int difficulty,
            @NonNull List<String> questionTypes
    ) {
        UiState<QuizDtos.QuizDetailDto> current = createState.getValue();
        if (current != null && current.getStatus() == UiState.Status.LOADING) {
            return;
        }
        createState.setValue(UiState.loading());
        quizRepository.createQuiz(subjectId, sourceType, scanId, nodeIds, questionCount, difficulty, questionTypes,
                result -> {
                    if (result.isSuccess() && result.value != null) {
                        cachedDetail = result.value;
                        createState.setValue(UiState.success(result.value));
                        loadLibrary();
                    } else {
                        createState.setValue(UiState.error(QuizErrorMapper.message(getApplication(), result)));
                    }
                });
    }

    public void getQuizDetail(
            long subjectId,
            @NonNull String quizId,
            @NonNull AuthRepository.Callback<QuizDtos.QuizDetailDto> callback
    ) {
        quizRepository.getQuizDetail(subjectId, quizId, result -> {
            if (result.isSuccess() && result.value != null) {
                cachedDetail = result.value;
            }
            callback.onResult(result);
        });
    }

    public void getSessionDetail(
            long subjectId,
            @NonNull String quizId,
            long sessionId,
            @NonNull AuthRepository.Callback<QuizDtos.QuizDetailDto> callback
    ) {
        quizRepository.getSessionDetail(subjectId, quizId, sessionId, result -> {
            if (result.isSuccess() && result.value != null) {
                cachedDetail = result.value;
            }
            callback.onResult(result);
        });
    }

    public void startOrResumeSession(
            long subjectId,
            @NonNull String quizId,
            @NonNull AuthRepository.Callback<QuizDtos.QuizDetailDto> callback
    ) {
        if (actionInFlight) return;
        actionInFlight = true;
        quizRepository.startOrResumeSession(subjectId, quizId, result -> {
            actionInFlight = false;
            if (result.isSuccess() && result.value != null) {
                cachedDetail = result.value;
                loadLibrary();
            }
            callback.onResult(result);
        });
    }

    public void listSessions(
            long subjectId,
            @NonNull String quizId,
            @NonNull AuthRepository.Callback<QuizDtos.SessionHistoryPageDto> callback
    ) {
        quizRepository.listSessions(subjectId, quizId, 1, 50, callback);
    }

    public void submitAnswer(
            long subjectId,
            @NonNull String quizId,
            long sessionId,
            long questionId,
            @NonNull String userAnswer,
            @NonNull AuthRepository.Callback<QuizDtos.SubmitAnswerResultDto> callback
    ) {
        quizRepository.submitAnswer(subjectId, quizId, sessionId, questionId, userAnswer, callback);
    }

    public void completeSession(
            long subjectId,
            @NonNull String quizId,
            long sessionId,
            @NonNull AuthRepository.Callback<QuizDtos.QuizDetailDto> callback
    ) {
        quizRepository.completeSession(subjectId, quizId, sessionId, result -> {
            if (result.isSuccess() && result.value != null) {
                cachedDetail = result.value;
                loadLibrary();
            }
            callback.onResult(result);
        });
    }

    public void renameQuiz(
            long subjectId,
            @NonNull String quizId,
            @NonNull String title,
            @NonNull AuthRepository.Callback<QuizDtos.QuizInfoDto> callback
    ) {
        quizRepository.renameQuiz(subjectId, quizId, title, result -> {
            if (result.isSuccess()) {
                loadLibrary();
            }
            callback.onResult(result);
        });
    }

    public void deleteQuiz(
            long subjectId,
            @NonNull String quizId,
            @NonNull AuthRepository.Callback<QuizDtos.QuizInfoDto> callback
    ) {
        quizRepository.deleteQuiz(subjectId, quizId, result -> {
            if (result.isSuccess()) {
                loadLibrary();
            }
            callback.onResult(result);
        });
    }
}
