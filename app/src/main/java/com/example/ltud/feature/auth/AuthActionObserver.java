package com.example.ltud.feature.auth;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.LifecycleOwner;

import com.example.ltud.data.repository.AuthRepository;

import java.util.EnumSet;
import java.util.Objects;
import java.util.Set;

/** Coordinates AuthActionViewModel state transitions, cooldown tracking, and acknowledgement. */
final class AuthActionObserver {

    static final class ActionStatus {
        private static final ActionStatus IDLE = new ActionStatus(false, null);
        private static final ActionStatus LOADING = new ActionStatus(true, null);

        private final boolean loading;
        @Nullable
        private final AuthActionViewModel.Action coolingDownAction;

        private ActionStatus(
                boolean loading,
                @Nullable AuthActionViewModel.Action coolingDownAction
        ) {
            this.loading = loading;
            this.coolingDownAction = coolingDownAction;
        }

        @NonNull
        static ActionStatus idle() {
            return IDLE;
        }

        @NonNull
        static ActionStatus loading() {
            return LOADING;
        }

        @NonNull
        static ActionStatus cooldown(@NonNull AuthActionViewModel.Action action) {
            return new ActionStatus(false, Objects.requireNonNull(action, "action"));
        }

        boolean isLoading() {
            return loading;
        }

        boolean isCoolingDown() {
            return coolingDownAction != null;
        }

        boolean isCoolingDown(@NonNull AuthActionViewModel.Action action) {
            return coolingDownAction == action;
        }

        boolean isActionBlocked(@NonNull AuthActionViewModel.Action action) {
            return loading || coolingDownAction == action;
        }

        boolean isBlocked() {
            return loading || coolingDownAction != null;
        }

        @Override
        public boolean equals(@Nullable Object other) {
            if (this == other) {
                return true;
            }
            if (!(other instanceof ActionStatus)) {
                return false;
            }
            ActionStatus that = (ActionStatus) other;
            return loading == that.loading && coolingDownAction == that.coolingDownAction;
        }

        @Override
        public int hashCode() {
            return Objects.hash(loading, coolingDownAction);
        }
    }

    interface Listener {
        void onStatusChanged(@NonNull ActionStatus status);

        void onResult(
                @NonNull AuthActionViewModel.Action action,
                @NonNull AuthRepository.Result<?> result
        );
    }

    private final Set<AuthActionViewModel.Action> watchedActions;
    private final Runnable acknowledgeAction;
    private final Listener listener;
    private ActionStatus status = ActionStatus.idle();

    AuthActionObserver(
            @NonNull Set<AuthActionViewModel.Action> watchedActions,
            @NonNull Runnable acknowledgeAction,
            @NonNull Listener listener
    ) {
        this.watchedActions = EnumSet.copyOf(Objects.requireNonNull(watchedActions, "watchedActions"));
        this.acknowledgeAction = Objects.requireNonNull(acknowledgeAction, "acknowledgeAction");
        this.listener = Objects.requireNonNull(listener, "listener");
    }

    @NonNull
    static AuthActionObserver observe(
            @NonNull LifecycleOwner owner,
            @NonNull AuthActionViewModel viewModel,
            @NonNull Set<AuthActionViewModel.Action> watchedActions,
            @NonNull Listener listener
    ) {
        AuthActionObserver observer = new AuthActionObserver(
                watchedActions,
                viewModel::acknowledge,
                listener
        );
        viewModel.state().observe(owner, observer::onState);
        return observer;
    }

    @NonNull
    ActionStatus status() {
        return status;
    }

    boolean isBlocked() {
        return status.isBlocked();
    }

    boolean isActionBlocked(@NonNull AuthActionViewModel.Action action) {
        return status.isActionBlocked(action);
    }

    void onState(@NonNull AuthActionViewModel.State state) {
        if (state.phase == AuthActionViewModel.Phase.IDLE) {
            updateStatus(ActionStatus.idle());
            return;
        }
        if (state.action == null || !watchedActions.contains(state.action)) {
            return;
        }
        switch (state.phase) {
            case LOADING:
                updateStatus(ActionStatus.loading());
                break;
            case COOLDOWN:
                updateStatus(ActionStatus.cooldown(state.action));
                break;
            case FINISHED:
                consumeFinished(state);
                break;
            default:
                break;
        }
    }

    private void consumeFinished(@NonNull AuthActionViewModel.State state) {
        if (state.result == null || state.action == null) {
            updateStatus(ActionStatus.idle());
            return;
        }
        AuthActionViewModel.Action action = state.action;
        AuthRepository.Result<?> result = state.result;
        status = ActionStatus.idle();
        acknowledgeAction.run();
        if (status.equals(ActionStatus.idle())) {
            listener.onStatusChanged(status);
        }
        listener.onResult(action, result);
    }

    private void updateStatus(@NonNull ActionStatus nextStatus) {
        if (status.equals(nextStatus)) {
            return;
        }
        status = nextStatus;
        listener.onStatusChanged(status);
    }
}
