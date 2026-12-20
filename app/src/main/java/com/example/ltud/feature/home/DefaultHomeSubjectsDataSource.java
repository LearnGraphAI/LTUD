package com.example.ltud.feature.home;

import android.content.Context;
import android.content.res.Resources;

import androidx.annotation.NonNull;

import com.example.ltud.R;
import com.example.ltud.data.repository.AuthRepository;
import com.example.ltud.data.repository.SubjectRepository;

import java.util.Objects;

/**
 * Default {@link HomeSubjectsDataSource} backed by {@link AuthRepository} and
 * {@link SubjectRepository}.
 */
final class DefaultHomeSubjectsDataSource implements HomeSubjectsDataSource {

    private static final int DASHBOARD_SUBJECTS_PAGE = 1;
    private static final int DASHBOARD_SUBJECTS_LIMIT = 5;
    private static final String DASHBOARD_SUBJECTS_SORT = "updated_at_desc";

    @NonNull
    private final Resources resources;
    @NonNull
    private final AuthRepository authRepository;
    @NonNull
    private final SubjectRepository subjectRepository;

    DefaultHomeSubjectsDataSource(
            @NonNull Resources resources,
            @NonNull AuthRepository authRepository,
            @NonNull SubjectRepository subjectRepository
    ) {
        this.resources = Objects.requireNonNull(resources, "resources");
        this.authRepository = Objects.requireNonNull(authRepository, "authRepository");
        this.subjectRepository = Objects.requireNonNull(subjectRepository, "subjectRepository");
    }

    @NonNull
    static DefaultHomeSubjectsDataSource create(@NonNull Context context) {
        Objects.requireNonNull(context, "context");
        Context appContext = context.getApplicationContext();
        Resources localizedResources = context.getResources();
        AuthRepository authRepository = AuthRepository.get(appContext);
        SubjectRepository subjectRepository = new SubjectRepository(authRepository);
        return new DefaultHomeSubjectsDataSource(
                localizedResources,
                authRepository,
                subjectRepository
        );
    }

    @Override
    public boolean isRemoteSessionActive() {
        return authRepository.hasSession();
    }

    @Override
    public void loadRemoteSubjects(@NonNull Callback callback) {
        Objects.requireNonNull(callback, "callback");
        subjectRepository.listSubjects(
                DASHBOARD_SUBJECTS_PAGE,
                DASHBOARD_SUBJECTS_LIMIT,
                null,
                DASHBOARD_SUBJECTS_SORT,
                result -> {
                    if (!result.isSuccess() || result.value == null) {
                        callback.onError();
                        return;
                    }
                    HomeSubjectsSnapshot snapshot = HomeSubjectsSnapshot.fromRemotePage(
                            result.value,
                            (documentCount, gapCount) -> resources.getString(
                                    R.string.subject_meta_summary,
                                    documentCount,
                                    gapCount
                            )
                    );
                    callback.onLoaded(snapshot);
                }
        );
    }
}
