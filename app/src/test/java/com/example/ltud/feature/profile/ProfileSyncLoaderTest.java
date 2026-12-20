package com.example.ltud.feature.profile;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.ltud.data.remote.dto.UserProfileDto;

import org.junit.Test;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class ProfileSyncLoaderTest {

    private static final UserProfileDto SAMPLE_USER = new UserProfileDto(
            "user-1",
            "Student",
            "student@ptit.edu.vn",
            null,
            "PTIT",
            "CNTT",
            "EMAIL",
            Instant.parse("2026-12-20T00:00:00.000Z"),
            true,
            true,
            false
    );

    @Test
    public void profileStats_pendingAndClampingBehaveAsExpected() {
        ProfileStats pending = ProfileStats.pending();
        assertFalse(pending.isLoaded());
        assertEquals(0, pending.getStreakDays());
        assertEquals(0, pending.getMasteryPercent());
        assertEquals(0, pending.getConceptsCount());

        ProfileStats clamped = ProfileStats.fromAnalytics(-3, 145.6, -7);
        assertTrue(clamped.isLoaded());
        assertEquals(0, clamped.getStreakDays());
        assertEquals(100, clamped.getMasteryPercent());
        assertEquals(0, clamped.getConceptsCount());

        ProfileStats rounded = ProfileStats.fromAnalytics(5, 82.6, 19);
        assertEquals(83, rounded.getMasteryPercent());
        assertNotEquals(rounded, ProfileStats.pending());
    }

    @Test
    public void localOnlyMode_skipsAllRemoteCalls() {
        FakeDataSource dataSource = new FakeDataSource(ProfileAccountMode.LOCAL_ONLY);
        ProfileSyncLoader loader = new ProfileSyncLoader(dataSource);
        RecordingListener listener = new RecordingListener();

        loader.syncOnResume(listener);

        assertTrue(dataSource.profileCallbacks.isEmpty());
        assertTrue(dataSource.statsCallbacks.isEmpty());
        assertEquals(ProfileStats.pending(), loader.getCurrentStats());
    }

    @Test
    public void authenticatedMode_updatesStatsAndReportsProfileErrors() {
        FakeDataSource dataSource = new FakeDataSource(ProfileAccountMode.AUTHENTICATED);
        ProfileSyncLoader loader = new ProfileSyncLoader(dataSource);
        RecordingListener listener = new RecordingListener();

        assertFalse(loader.getCurrentStats().isLoaded());

        loader.syncOnResume(listener);
        assertEquals(1, dataSource.profileCallbacks.size());
        assertEquals(1, dataSource.statsCallbacks.size());

        ProfileStats freshStats = ProfileStats.fromAnalytics(9, 74.2, 40);
        dataSource.statsCallbacks.get(0).onSuccess(freshStats);
        dataSource.profileCallbacks.get(0).onError();

        assertEquals(freshStats, loader.getCurrentStats());
        assertEquals(Arrays.asList(freshStats), listener.statsUpdates);
        assertEquals(1, listener.profileFailedCount);
    }

    @Test
    public void syncOnResume_ignoresStaleCallbacksFromSupersededRequests() {
        FakeDataSource dataSource = new FakeDataSource(ProfileAccountMode.AUTHENTICATED);
        ProfileSyncLoader loader = new ProfileSyncLoader(dataSource);
        RecordingListener listener = new RecordingListener();

        loader.syncOnResume(listener);
        loader.syncOnResume(listener);

        ProfileStats staleStats = ProfileStats.fromAnalytics(1, 10.0, 2);
        ProfileStats freshStats = ProfileStats.fromAnalytics(12, 91.0, 88);

        dataSource.profileCallbacks.get(0).onSuccess(SAMPLE_USER);
        dataSource.profileCallbacks.get(0).onError();
        dataSource.statsCallbacks.get(0).onSuccess(staleStats);

        assertEquals(0, listener.profileSyncedCount);
        assertEquals(0, listener.profileFailedCount);
        assertTrue(listener.statsUpdates.isEmpty());
        assertEquals(ProfileStats.pending(), loader.getCurrentStats());

        dataSource.profileCallbacks.get(1).onSuccess(SAMPLE_USER);
        dataSource.statsCallbacks.get(1).onSuccess(freshStats);

        assertEquals(1, listener.profileSyncedCount);
        assertEquals(Arrays.asList(freshStats), listener.statsUpdates);
        assertEquals(freshStats, loader.getCurrentStats());
    }

    @Test
    public void cancelPending_suppressesLateProfileAndStatsCallbacks() {
        FakeDataSource dataSource = new FakeDataSource(ProfileAccountMode.AUTHENTICATED);
        ProfileSyncLoader loader = new ProfileSyncLoader(dataSource);
        RecordingListener listener = new RecordingListener();

        loader.syncOnResume(listener);
        loader.cancelPending();

        dataSource.profileCallbacks.get(0).onSuccess(SAMPLE_USER);
        dataSource.profileCallbacks.get(0).onError();
        dataSource.statsCallbacks.get(0).onSuccess(ProfileStats.fromAnalytics(5, 60.0, 20));

        assertEquals(0, listener.profileSyncedCount);
        assertEquals(0, listener.profileFailedCount);
        assertTrue(listener.statsUpdates.isEmpty());
        assertEquals(ProfileStats.pending(), loader.getCurrentStats());
    }

    private static final class FakeDataSource implements ProfileDataSource {
        @NonNull
        final ProfileAccountMode mode;
        final List<ResultCallback<UserProfileDto>> profileCallbacks = new ArrayList<>();
        final List<ResultCallback<ProfileStats>> statsCallbacks = new ArrayList<>();

        FakeDataSource(@NonNull ProfileAccountMode mode) {
            this.mode = mode;
        }

        @NonNull
        @Override
        public ProfileAccountMode getAccountMode() {
            return mode;
        }

        @Override
        public void fetchRemoteProfile(@NonNull ResultCallback<UserProfileDto> callback) {
            profileCallbacks.add(callback);
        }

        @Override
        public void fetchAnalyticsStats(@NonNull ResultCallback<ProfileStats> callback) {
            statsCallbacks.add(callback);
        }

        @Override
        public void saveRemoteProfile(@NonNull ProfileEditDraft draft, @NonNull SaveCallback callback) {
            callback.onSuccess();
        }

        @Override
        public void saveLocalProfile(@NonNull ProfileEditDraft draft, @Nullable String committedAvatarPath) {
        }

        @Override
        public void logout(@NonNull ActionCallback onComplete) {
            onComplete.onComplete(true);
        }
    }

    private static final class RecordingListener implements ProfileSyncLoader.Listener {
        int profileSyncedCount;
        int profileFailedCount;
        final List<ProfileStats> statsUpdates = new ArrayList<>();

        @Override
        public void onProfileSynced() {
            profileSyncedCount++;
        }

        @Override
        public void onProfileSyncFailed() {
            profileFailedCount++;
        }

        @Override
        public void onStatsUpdated(@NonNull ProfileStats stats) {
            statsUpdates.add(stats);
        }
    }
}
