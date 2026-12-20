package com.example.ltud.feature.profile;

import androidx.annotation.NonNull;

import com.example.ltud.data.remote.dto.UserProfileDto;

import java.util.Objects;

/**
 * Pure Java coordinator managing remote profile/analytics synchronization and stale-callback
 * cancellation for {@link ProfileFragment}.
 */
final class ProfileSyncLoader {

    interface Listener {
        void onProfileSynced();

        void onProfileSyncFailed();

        void onStatsUpdated(@NonNull ProfileStats stats);
    }

    @NonNull
    private final ProfileDataSource dataSource;
    @NonNull
    private ProfileStats currentStats;
    private int activeGeneration;

    ProfileSyncLoader(@NonNull ProfileDataSource dataSource) {
        this.dataSource = Objects.requireNonNull(dataSource, "dataSource");
        this.currentStats = ProfileStats.pending();
    }

    @NonNull
    ProfileStats getCurrentStats() {
        return currentStats;
    }

    void syncOnResume(@NonNull Listener listener) {
        Objects.requireNonNull(listener, "listener");
        final int requestGeneration = ++activeGeneration;
        ProfileAccountMode mode = dataSource.getAccountMode();
        if (mode == ProfileAccountMode.LOCAL_ONLY) {
            return;
        }

        dataSource.fetchRemoteProfile(new ProfileDataSource.ResultCallback<UserProfileDto>() {
            @Override
            public void onSuccess(@NonNull UserProfileDto data) {
                if (requestGeneration == activeGeneration) {
                    listener.onProfileSynced();
                }
            }

            @Override
            public void onError() {
                if (requestGeneration == activeGeneration) {
                    listener.onProfileSyncFailed();
                }
            }
        });

        if (mode.supportsRemoteStats()) {
            dataSource.fetchAnalyticsStats(new ProfileDataSource.ResultCallback<ProfileStats>() {
                @Override
                public void onSuccess(@NonNull ProfileStats stats) {
                    if (requestGeneration == activeGeneration) {
                        currentStats = stats;
                        listener.onStatsUpdated(stats);
                    }
                }

                @Override
                public void onError() {
                    // Retain the current stats state when overview analytics cannot be fetched.
                }
            });
        }
    }

    void cancelPending() {
        activeGeneration++;
    }
}
