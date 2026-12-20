package com.example.ltud.feature.home;

import androidx.annotation.NonNull;

/**
 * Abstraction for loading Home dashboard subjects from the backend.
 */
interface HomeSubjectsDataSource {

    interface Callback {
        void onLoaded(@NonNull HomeSubjectsSnapshot snapshot);

        void onError();
    }

    boolean isRemoteSessionActive();

    void loadRemoteSubjects(@NonNull Callback callback);
}
