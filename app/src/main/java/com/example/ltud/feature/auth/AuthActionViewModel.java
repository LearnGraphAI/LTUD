package com.example.ltud.feature.auth;

import android.app.Application;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.VisibleForTesting;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.ltud.data.repository.AuthRepository;

/** Retains one pending auth operation through Activity recreation without saving secrets. */
public final class AuthActionViewModel extends AndroidViewModel {
    public enum Action { REGISTER, LOGIN, FORGOT, VERIFY_REGISTRATION, VERIFY_RECOVERY, RESEND, RESET }
    public enum Phase { IDLE, LOADING, FINISHED, COOLDOWN }

    public static final class State {
        public final Phase phase;
        @Nullable public final Action action;
        @Nullable public final AuthRepository.Result<?> result;
        @VisibleForTesting
        State(Phase phase, @Nullable Action action,
              @Nullable AuthRepository.Result<?> result) {
            this.phase = phase;
            this.action = action;
            this.result = result;
        }
    }

    private final AuthRepository repository;
    private final MutableLiveData<State> state = new MutableLiveData<>(
            new State(Phase.IDLE, null, null));
    private long generation;
    private long flowGeneration;
    private long cooldownUntil;
    private Action cooldownAction;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable finishCooldown = () -> state.setValue(new State(Phase.IDLE, null, null));

    public AuthActionViewModel(@NonNull Application application) {
        super(application);
        repository = AuthRepository.get(application);
    }

    public LiveData<State> state() { return state; }
    public boolean isLoading() {
        State current = state.getValue();
        return current != null && current.phase == Phase.LOADING;
    }
    public void acknowledge() {
        if (cooldownAction != null && SystemClock.elapsedRealtime() < cooldownUntil) {
            state.setValue(new State(Phase.COOLDOWN, cooldownAction, null));
            handler.removeCallbacks(finishCooldown);
            handler.postDelayed(finishCooldown, cooldownUntil - SystemClock.elapsedRealtime());
        } else state.setValue(new State(Phase.IDLE, null, null));
    }

    private long begin(Action action) {
        if (isLoading() || (cooldownAction == action
                && SystemClock.elapsedRealtime() < cooldownUntil)) return -1;
        long version = ++generation;
        if (action == Action.VERIFY_REGISTRATION || action == Action.VERIFY_RECOVERY
                || action == Action.RESEND || action == Action.RESET)
            flowGeneration = AuthFlowState.get().generation();
        state.setValue(new State(Phase.LOADING, action, null));
        return version;
    }

    private void finish(long version, Action action, AuthRepository.Result<?> result) {
        if (version != generation) return;
        if ((action == Action.VERIFY_REGISTRATION || action == Action.VERIFY_RECOVERY
                || action == Action.RESEND || action == Action.RESET)
                && flowGeneration != AuthFlowState.get().generation()) {
            state.setValue(new State(Phase.IDLE, null, null));
            return;
        }
        if (result.status == 429 && result.retryAfterSeconds > 0) {
            cooldownAction = action;
            cooldownUntil = SystemClock.elapsedRealtime() + result.retryAfterSeconds * 1000L;
        }
        state.setValue(new State(Phase.FINISHED, action, result));
    }

    public void register(String name, String email, String password,
                         @Nullable String university, @Nullable String major) {
        long version = begin(Action.REGISTER);
        if (version >= 0) repository.register(name, email, password, university, major,
                result -> finish(version, Action.REGISTER, result));
    }
    public void login(String email, String password) {
        long version = begin(Action.LOGIN);
        if (version >= 0) repository.login(email, password,
                result -> finish(version, Action.LOGIN, result));
    }
    public void forgot(String email) {
        long version = begin(Action.FORGOT);
        if (version >= 0) repository.forgot(email,
                result -> finish(version, Action.FORGOT, result));
    }
    public void verifyRegistration(String challenge, String otp) {
        long version = begin(Action.VERIFY_REGISTRATION);
        if (version >= 0) repository.verifyRegistration(challenge, otp,
                result -> finish(version, Action.VERIFY_REGISTRATION, result));
    }
    public void verifyRecovery(String challenge, String otp) {
        long version = begin(Action.VERIFY_RECOVERY);
        if (version >= 0) repository.verifyRecovery(challenge, otp,
                result -> finish(version, Action.VERIFY_RECOVERY, result));
    }
    public void resend(String challenge) {
        long version = begin(Action.RESEND);
        if (version >= 0) repository.resend(challenge,
                result -> finish(version, Action.RESEND, result));
    }
    public void reset(String token, String password) {
        long version = begin(Action.RESET);
        if (version >= 0) repository.reset(token, password,
                result -> finish(version, Action.RESET, result));
    }

    @Override protected void onCleared() {
        generation++;
        handler.removeCallbacks(finishCooldown);
        super.onCleared();
    }
}
