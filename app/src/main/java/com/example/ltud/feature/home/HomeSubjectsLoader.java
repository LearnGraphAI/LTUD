package com.example.ltud.feature.home;

import androidx.annotation.NonNull;

import java.util.Objects;

/**
 * Pure Java coordinator handling remote loading and stale-callback cancellation for
 * Home dashboard subjects.
 */
final class HomeSubjectsLoader {

    interface Listener {
        void onSubjectsLoaded(@NonNull HomeSubjectsSnapshot snapshot);

        void onSubjectsLoadFailed();
    }

    @NonNull
    private final HomeSubjectsDataSource dataSource;
    private int activeGeneration;

    HomeSubjectsLoader(@NonNull HomeSubjectsDataSource dataSource) {
        this.dataSource = Objects.requireNonNull(dataSource, "dataSource");
    }

    void loadInitial(@NonNull Listener listener) {
        Objects.requireNonNull(listener, "listener");
        activeGeneration++;
        listener.onSubjectsLoaded(HomeSubjectsSnapshot.empty());
    }

    void refreshRemoteSubjects(@NonNull Listener listener) {
        Objects.requireNonNull(listener, "listener");
        if (!dataSource.isRemoteSessionActive()) {
            return;
        }
        final int requestGeneration = ++activeGeneration;
        dataSource.loadRemoteSubjects(new HomeSubjectsDataSource.Callback() {
            @Override
            public void onLoaded(@NonNull HomeSubjectsSnapshot snapshot) {
                if (requestGeneration == activeGeneration) {
                    listener.onSubjectsLoaded(snapshot);
                }
            }

            @Override
            public void onError() {
                if (requestGeneration == activeGeneration) {
                    listener.onSubjectsLoadFailed();
                }
            }
        });
    }

    void cancelPending() {
        activeGeneration++;
    }
}
