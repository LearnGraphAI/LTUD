package com.example.ltud.feature.quiz;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.ltud.core.state.UiState;
import com.example.ltud.feature.quiz.data.LocalSampleQuizDataSource;
import com.example.ltud.feature.quiz.data.QuizDataSource;
import com.example.ltud.feature.quiz.model.QuizAttempt;
import com.example.ltud.feature.quiz.model.QuizGenerationRequest;
import com.example.ltud.feature.quiz.model.QuizItem;
import com.example.ltud.feature.quiz.model.QuizLibraryStatus;
import com.example.ltud.feature.quiz.model.QuizQuestionAnswer;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Shared ViewModel for the Quiz AI flow hosted in QuizHostActivity.
 */
public final class QuizFlowViewModel extends ViewModel {

    @NonNull
    private final QuizDataSource dataSource;
    private final MutableLiveData<UiState<List<QuizItem>>> libraryState =
            new MutableLiveData<>(UiState.idle());
    private final MutableLiveData<UiState<QuizItem>> createState =
            new MutableLiveData<>(UiState.idle());
    private final MutableLiveData<Boolean> attemptLaunchInFlight = new MutableLiveData<>(false);

    @Nullable
    private String subjectFilter;
    @Nullable
    private QuizLibraryStatus statusFilter;
    @NonNull
    private List<QuizItem> allQuizzes = Collections.emptyList();

    public QuizFlowViewModel() {
        this(LocalSampleQuizDataSource.getInstance());
    }

    public QuizFlowViewModel(@NonNull QuizDataSource dataSource) {
        this.dataSource = Objects.requireNonNull(dataSource, "dataSource");
    }

    @NonNull
    public LiveData<UiState<List<QuizItem>>> getLibraryState() {
        return libraryState;
    }

    @NonNull
    public LiveData<UiState<QuizItem>> getCreateState() {
        return createState;
    }

    @NonNull
    public LiveData<Boolean> isAttemptLaunchInFlight() {
        return attemptLaunchInFlight;
    }

    @Nullable
    public String getSubjectFilter() {
        return subjectFilter;
    }

    @Nullable
    public QuizLibraryStatus getStatusFilter() {
        return statusFilter;
    }

    public void setSubjectFilter(@Nullable String subjectCode) {
        this.subjectFilter = subjectCode;
        publishFilteredLibrary();
    }

    public void setStatusFilter(@Nullable QuizLibraryStatus status) {
        this.statusFilter = status;
        publishFilteredLibrary();
    }

    public void loadLibrary() {
        libraryState.setValue(UiState.loading());
        dataSource.loadLibrary(new QuizDataSource.Callback<List<QuizItem>>() {
            @Override
            public void onSuccess(@NonNull List<QuizItem> data) {
                allQuizzes = new ArrayList<>(data);
                publishFilteredLibrary();
            }

            @Override
            public void onError(@NonNull String errorMessage) {
                libraryState.setValue(UiState.error(errorMessage));
            }
        });
    }

    public void resetCreateState() {
        createState.setValue(UiState.idle());
    }

    public void generateQuiz(@NonNull QuizGenerationRequest request) {
        UiState<QuizItem> current = createState.getValue();
        if (current != null && current.getStatus() == UiState.Status.LOADING) {
            return;
        }
        createState.setValue(UiState.loading());
        dataSource.createQuiz(request, new QuizDataSource.Callback<QuizItem>() {
            @Override
            public void onSuccess(@NonNull QuizItem data) {
                createState.setValue(UiState.success(data));
                loadLibrary();
            }

            @Override
            public void onError(@NonNull String errorMessage) {
                createState.setValue(UiState.error(errorMessage));
            }
        });
    }

    public void renameQuiz(@NonNull String quizId, @NonNull String newTitle, @NonNull Runnable onSuccess) {
        dataSource.renameQuiz(quizId, newTitle, new QuizDataSource.Callback<QuizItem>() {
            @Override
            public void onSuccess(@NonNull QuizItem data) {
                loadLibrary();
                onSuccess.run();
            }

            @Override
            public void onError(@NonNull String errorMessage) {
                libraryState.setValue(UiState.error(errorMessage));
            }
        });
    }

    public void deleteQuiz(@NonNull String quizId, @NonNull Runnable onSuccess) {
        dataSource.deleteQuiz(quizId, new QuizDataSource.Callback<Void>() {
            @Override
            public void onSuccess(@NonNull Void data) {
                loadLibrary();
                onSuccess.run();
            }

            @Override
            public void onError(@NonNull String errorMessage) {
                libraryState.setValue(UiState.error(errorMessage));
            }
        });
    }

    public void loadQuiz(@NonNull String quizId, @NonNull QuizDataSource.Callback<QuizItem> callback) {
        dataSource.getQuiz(quizId, callback);
    }

    public void startOrResumeAttempt(
            @NonNull String quizId,
            boolean forceNewAttempt,
            @NonNull QuizDataSource.Callback<QuizAttempt> callback
    ) {
        if (Boolean.TRUE.equals(attemptLaunchInFlight.getValue())) {
            return;
        }
        attemptLaunchInFlight.setValue(true);
        dataSource.startOrResumeAttempt(quizId, forceNewAttempt, new QuizDataSource.Callback<QuizAttempt>() {
            @Override
            public void onSuccess(@NonNull QuizAttempt data) {
                attemptLaunchInFlight.setValue(false);
                loadLibrary();
                callback.onSuccess(data);
            }

            @Override
            public void onError(@NonNull String errorMessage) {
                attemptLaunchInFlight.setValue(false);
                callback.onError(errorMessage);
            }
        });
    }

    public void submitMcqAnswer(
            @NonNull String quizId,
            @NonNull String attemptId,
            @NonNull String questionId,
            int selectedOptionIndex,
            @NonNull QuizDataSource.Callback<QuizQuestionAnswer> callback
    ) {
        dataSource.submitMcqAnswer(quizId, attemptId, questionId, selectedOptionIndex, callback);
    }

    public void submitEssayAnswer(
            @NonNull String quizId,
            @NonNull String attemptId,
            @NonNull String questionId,
            @NonNull String answerText,
            @NonNull QuizDataSource.Callback<QuizQuestionAnswer> callback
    ) {
        dataSource.submitEssayAnswer(quizId, attemptId, questionId, answerText, callback);
    }

    public void completeAttempt(
            @NonNull String quizId,
            @NonNull String attemptId,
            @NonNull QuizDataSource.Callback<QuizAttempt> callback
    ) {
        dataSource.completeAttempt(quizId, attemptId, new QuizDataSource.Callback<QuizAttempt>() {
            @Override
            public void onSuccess(@NonNull QuizAttempt data) {
                loadLibrary();
                callback.onSuccess(data);
            }

            @Override
            public void onError(@NonNull String errorMessage) {
                callback.onError(errorMessage);
            }
        });
    }

    private void publishFilteredLibrary() {
        List<QuizItem> filtered = new ArrayList<>();
        for (QuizItem item : allQuizzes) {
            if (subjectFilter != null && !subjectFilter.equals(item.getSubjectCode())) {
                continue;
            }
            if (statusFilter != null && statusFilter != item.getLibraryStatus()) {
                continue;
            }
            filtered.add(item);
        }
        if (filtered.isEmpty()) {
            libraryState.setValue(UiState.empty());
        } else {
            libraryState.setValue(UiState.success(Collections.unmodifiableList(filtered)));
        }
    }
}
