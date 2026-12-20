package com.example.ltud.feature.home;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import androidx.annotation.NonNull;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class HomeSubjectsLoaderTest {

    @Test
    public void unauthenticatedSession_emitsEmptyAndSkipsRemoteRefresh() {
        FakeDataSource dataSource = new FakeDataSource(false);
        HomeSubjectsLoader loader = new HomeSubjectsLoader(dataSource);
        RecordingListener listener = new RecordingListener();

        loader.loadInitial(listener);
        loader.refreshRemoteSubjects(listener);

        assertEquals(Arrays.asList(HomeSubjectsSnapshot.empty()), listener.loaded);
        assertEquals(0, listener.errors);
        assertEquals(0, dataSource.pendingCallbacks.size());
    }

    @Test
    public void remoteMode_loadInitialEmitsEmptyAndRefreshDeliversResultOrError() {
        HomeSubjectsSnapshot remote = HomeSubjectsSnapshot.of(
                5,
                Arrays.asList(HomeSubjectCard.forRemote(1L, "OS", "CS301", 70))
        );
        FakeDataSource dataSource = new FakeDataSource(true);
        HomeSubjectsLoader loader = new HomeSubjectsLoader(dataSource);
        RecordingListener listener = new RecordingListener();

        loader.loadInitial(listener);
        assertEquals(Arrays.asList(HomeSubjectsSnapshot.empty()), listener.loaded);

        loader.refreshRemoteSubjects(listener);
        assertEquals(1, dataSource.pendingCallbacks.size());
        dataSource.pendingCallbacks.get(0).onLoaded(remote);
        assertEquals(Arrays.asList(HomeSubjectsSnapshot.empty(), remote), listener.loaded);
        assertEquals(0, listener.errors);

        loader.refreshRemoteSubjects(listener);
        assertEquals(2, dataSource.pendingCallbacks.size());
        dataSource.pendingCallbacks.get(1).onError();
        assertEquals(1, listener.errors);
    }

    @Test
    public void refreshRemoteSubjects_ignoresStaleSuccessAndErrorFromPreviousRequest() {
        HomeSubjectsSnapshot first = HomeSubjectsSnapshot.of(
                1,
                Arrays.asList(HomeSubjectCard.forRemote(1L, "Stale", "OLD", 10))
        );
        HomeSubjectsSnapshot second = HomeSubjectsSnapshot.of(
                2,
                Arrays.asList(HomeSubjectCard.forRemote(2L, "Fresh", "NEW", 85))
        );
        FakeDataSource dataSource = new FakeDataSource(true);
        HomeSubjectsLoader loader = new HomeSubjectsLoader(dataSource);
        RecordingListener listener = new RecordingListener();

        loader.refreshRemoteSubjects(listener);
        loader.refreshRemoteSubjects(listener);

        dataSource.pendingCallbacks.get(0).onLoaded(first);
        dataSource.pendingCallbacks.get(0).onError();
        assertTrue(listener.loaded.isEmpty());
        assertEquals(0, listener.errors);

        dataSource.pendingCallbacks.get(1).onLoaded(second);
        assertEquals(Arrays.asList(second), listener.loaded);
        assertEquals(0, listener.errors);
    }

    @Test
    public void cancelPending_suppressesLateSuccessAndErrorCallbacks() {
        HomeSubjectsSnapshot remote = HomeSubjectsSnapshot.of(
                1,
                Arrays.asList(HomeSubjectCard.forRemote(1L, "Late", "LATE", 50))
        );
        FakeDataSource dataSource = new FakeDataSource(true);
        HomeSubjectsLoader loader = new HomeSubjectsLoader(dataSource);
        RecordingListener listener = new RecordingListener();

        loader.refreshRemoteSubjects(listener);
        loader.cancelPending();

        dataSource.pendingCallbacks.get(0).onLoaded(remote);
        dataSource.pendingCallbacks.get(0).onError();

        assertTrue(listener.loaded.isEmpty());
        assertEquals(0, listener.errors);
    }

    @Test
    public void loadInitial_cancelsPriorPendingRemoteRequest() {
        HomeSubjectsSnapshot staleRemote = HomeSubjectsSnapshot.of(
                1,
                Arrays.asList(HomeSubjectCard.forRemote(1L, "Stale", "OLD", 30))
        );
        FakeDataSource dataSource = new FakeDataSource(true);
        HomeSubjectsLoader loader = new HomeSubjectsLoader(dataSource);
        RecordingListener listener = new RecordingListener();

        loader.refreshRemoteSubjects(listener);
        loader.loadInitial(listener);
        dataSource.pendingCallbacks.get(0).onLoaded(staleRemote);
        dataSource.pendingCallbacks.get(0).onError();

        assertEquals(Arrays.asList(HomeSubjectsSnapshot.empty()), listener.loaded);
        assertEquals(0, listener.errors);
    }

    private static final class FakeDataSource implements HomeSubjectsDataSource {
        final boolean remoteActive;
        final List<Callback> pendingCallbacks = new ArrayList<>();

        FakeDataSource(boolean remoteActive) {
            this.remoteActive = remoteActive;
        }

        @Override
        public boolean isRemoteSessionActive() {
            return remoteActive;
        }

        @Override
        public void loadRemoteSubjects(@NonNull Callback callback) {
            pendingCallbacks.add(callback);
        }
    }

    private static final class RecordingListener implements HomeSubjectsLoader.Listener {
        final List<HomeSubjectsSnapshot> loaded = new ArrayList<>();
        int errors;

        @Override
        public void onSubjectsLoaded(@NonNull HomeSubjectsSnapshot snapshot) {
            loaded.add(snapshot);
        }

        @Override
        public void onSubjectsLoadFailed() {
            errors++;
        }
    }
}
