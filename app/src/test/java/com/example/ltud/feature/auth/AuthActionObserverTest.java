package com.example.ltud.feature.auth;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.example.ltud.data.repository.AuthRepository;
import com.example.ltud.feature.auth.AuthActionObserver.ActionStatus;
import com.example.ltud.feature.auth.AuthActionViewModel.Action;
import com.example.ltud.feature.auth.AuthActionViewModel.Phase;
import com.example.ltud.feature.auth.AuthActionViewModel.State;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

public class AuthActionObserverTest {

    @Test
    public void onState_ignoresUnwatchedActionsAndResetsOnIdle() {
        List<ActionStatus> statusChanges = new ArrayList<>();
        List<String> events = new ArrayList<>();
        AuthActionObserver observer = new AuthActionObserver(
                EnumSet.of(Action.FORGOT),
                () -> events.add("ack"),
                recordingListener(statusChanges, events)
        );

        observer.onState(new State(Phase.LOADING, Action.LOGIN, null));
        assertFalse(observer.isBlocked());
        assertTrue(statusChanges.isEmpty());

        observer.onState(new State(Phase.LOADING, Action.FORGOT, null));
        assertTrue(observer.status().isLoading());
        assertTrue(observer.isActionBlocked(Action.FORGOT));

        observer.onState(new State(Phase.IDLE, null, null));
        assertFalse(observer.isBlocked());
        assertEquals(Arrays.asList(ActionStatus.loading(), ActionStatus.idle()), statusChanges);
    }

    @Test
    public void onState_cooldownBlocksOnlyMatchingAction() {
        List<ActionStatus> statusChanges = new ArrayList<>();
        List<String> events = new ArrayList<>();
        AuthActionObserver observer = new AuthActionObserver(
                EnumSet.of(Action.VERIFY_RECOVERY, Action.RESEND),
                () -> events.add("ack"),
                recordingListener(statusChanges, events)
        );

        observer.onState(new State(Phase.COOLDOWN, Action.RESEND, null));

        assertFalse(observer.status().isLoading());
        assertTrue(observer.status().isCoolingDown());
        assertTrue(observer.isActionBlocked(Action.RESEND));
        assertFalse(observer.isActionBlocked(Action.VERIFY_RECOVERY));
        assertEquals(List.of(ActionStatus.cooldown(Action.RESEND)), statusChanges);
    }

    @Test
    public void onState_finishedCallsAcknowledgeBeforeDeliveringResult() {
        List<ActionStatus> statusChanges = new ArrayList<>();
        List<String> events = new ArrayList<>();
        AuthActionObserver observer = new AuthActionObserver(
                EnumSet.of(Action.LOGIN),
                () -> events.add("ack"),
                recordingListener(statusChanges, events)
        );

        observer.onState(new State(Phase.LOADING, Action.LOGIN, null));
        observer.onState(new State(Phase.FINISHED, Action.LOGIN, AuthRepository.Result.ok(null)));

        assertFalse(observer.isBlocked());
        assertEquals(Arrays.asList("ack", "result:LOGIN"), events);
        assertEquals(Arrays.asList(ActionStatus.loading(), ActionStatus.idle()), statusChanges);
    }

    @Test
    public void onState_finishedWithNullResultResetsStatusWithoutDeliveringResult() {
        List<ActionStatus> statusChanges = new ArrayList<>();
        List<String> events = new ArrayList<>();
        AuthActionObserver observer = new AuthActionObserver(
                EnumSet.of(Action.RESET),
                () -> events.add("ack"),
                recordingListener(statusChanges, events)
        );

        observer.onState(new State(Phase.LOADING, Action.RESET, null));
        observer.onState(new State(Phase.FINISHED, Action.RESET, null));

        assertFalse(observer.isBlocked());
        assertTrue(events.isEmpty());
        assertEquals(Arrays.asList(ActionStatus.loading(), ActionStatus.idle()), statusChanges);
    }

    @Test
    public void onState_finishedWithSynchronousCooldownEmitsCooldownOnce() {
        List<ActionStatus> statusChanges = new ArrayList<>();
        List<String> events = new ArrayList<>();
        AtomicReference<AuthActionObserver> observerRef = new AtomicReference<>();
        AuthActionObserver observer = new AuthActionObserver(
                EnumSet.of(Action.LOGIN),
                () -> {
                    events.add("ack");
                    observerRef.get().onState(new State(Phase.COOLDOWN, Action.LOGIN, null));
                },
                recordingListener(statusChanges, events)
        );
        observerRef.set(observer);

        observer.onState(new State(Phase.LOADING, Action.LOGIN, null));
        observer.onState(new State(
                Phase.FINISHED,
                Action.LOGIN,
                AuthRepository.Result.fail("RATE_LIMITED", 429, 30)
        ));

        assertTrue(observer.status().isCoolingDown(Action.LOGIN));
        assertEquals(Arrays.asList("ack", "result:LOGIN"), events);
        assertEquals(
                Arrays.asList(ActionStatus.loading(), ActionStatus.cooldown(Action.LOGIN)),
                statusChanges
        );
    }

    private static AuthActionObserver.Listener recordingListener(
            List<ActionStatus> statusChanges,
            List<String> events
    ) {
        return new AuthActionObserver.Listener() {
            @Override
            public void onStatusChanged(ActionStatus status) {
                statusChanges.add(status);
            }

            @Override
            public void onResult(Action action, AuthRepository.Result<?> result) {
                events.add("result:" + action.name());
            }
        };
    }
}
