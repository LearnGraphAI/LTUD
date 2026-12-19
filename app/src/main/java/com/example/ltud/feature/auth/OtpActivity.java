package com.example.ltud.feature.auth;

import android.content.Context;
import android.content.Intent;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.lifecycle.ViewModelProvider;

import com.example.ltud.R;
import com.example.ltud.core.base.BaseActivity;
import com.example.ltud.core.ui.FormValidator;
import com.example.ltud.core.ui.SystemBarInsets;
import com.example.ltud.data.repository.AuthRepository;
import com.example.ltud.databinding.ActivityAuthOtpBinding;

import java.util.EnumSet;

/** Registration and recovery share OTP behavior while OtpMode separates their purpose. */
public final class OtpActivity extends BaseActivity<ActivityAuthOtpBinding> {
    private static final String EXTRA_PURPOSE = "com.example.ltud.OTP_PURPOSE";
    private static final long TIMER_TICK_INTERVAL_MS = 1_000L;
    private static final long SECONDS_PER_MINUTE = 60L;

    private enum OtpMode {
        REGISTER(
                R.string.auth_otp_register_description,
                AuthActionViewModel.Action.VERIFY_REGISTRATION
        ) {
            @Override
            void submitVerification(
                    @NonNull AuthActionViewModel viewModel,
                    @NonNull String challengeId,
                    @NonNull String otp
            ) {
                viewModel.verifyRegistration(challengeId, otp);
            }
        },
        RECOVERY(
                R.string.auth_otp_recovery_description,
                AuthActionViewModel.Action.VERIFY_RECOVERY
        ) {
            @Override
            void submitVerification(
                    @NonNull AuthActionViewModel viewModel,
                    @NonNull String challengeId,
                    @NonNull String otp
            ) {
                viewModel.verifyRecovery(challengeId, otp);
            }
        };

        @StringRes
        final int descriptionResId;
        final AuthActionViewModel.Action verifyAction;

        OtpMode(
                @StringRes int descriptionResId,
                @NonNull AuthActionViewModel.Action verifyAction
        ) {
            this.descriptionResId = descriptionResId;
            this.verifyAction = verifyAction;
        }

        abstract void submitVerification(
                @NonNull AuthActionViewModel viewModel,
                @NonNull String challengeId,
                @NonNull String otp
        );

        @NonNull
        static OtpMode fromPurpose(@NonNull AuthFlowState.Purpose purpose) {
            return purpose == AuthFlowState.Purpose.REGISTER ? REGISTER : RECOVERY;
        }
    }

    private final Handler timerHandler = new Handler(Looper.getMainLooper());
    private final Runnable timerTick = new Runnable() {
        @Override
        public void run() {
            renderTimer();
            timerHandler.postDelayed(this, TIMER_TICK_INTERVAL_MS);
        }
    };

    private AuthFlowState authFlowState;
    private AuthActionViewModel authViewModel;
    @Nullable
    private OtpMode otpMode;
    @Nullable
    private AuthActionObserver actionObserver;

    @NonNull
    public static Intent intent(@NonNull Context context, @NonNull AuthFlowState.Purpose purpose) {
        return new Intent(context, OtpActivity.class).putExtra(EXTRA_PURPOSE, purpose.name());
    }

    @NonNull
    @Override
    protected ActivityAuthOtpBinding createBinding(@NonNull LayoutInflater inflater) {
        return ActivityAuthOtpBinding.inflate(inflater);
    }

    @Override
    protected void initViews() {
        SystemBarInsets.applyToPadding(getBinding().rootAuthOtp);
        authFlowState = AuthFlowState.get();
        authViewModel = new ViewModelProvider(this).get(AuthActionViewModel.class);
        AuthFlowState.Purpose purpose = resolveValidPurpose();
        if (purpose == null) {
            finish();
            return;
        }
        otpMode = OtpMode.fromPurpose(purpose);
        getBinding().tvOtpDescription.setText(otpMode.descriptionResId);
    }

    @Nullable
    private AuthFlowState.Purpose resolveValidPurpose() {
        Intent intent = getIntent();
        if (intent == null) {
            return null;
        }
        String rawPurpose = intent.getStringExtra(EXTRA_PURPOSE);
        if (rawPurpose == null || rawPurpose.isEmpty()) {
            return null;
        }
        AuthFlowState.Purpose parsed;
        try {
            parsed = AuthFlowState.Purpose.valueOf(rawPurpose);
        } catch (IllegalArgumentException error) {
            return null;
        }
        return authFlowState.isPurpose(parsed) ? parsed : null;
    }

    @Override
    protected void initListeners() {
        AuthFormUi.bindBackButton(this, getBinding().getRoot());
        getBinding().btnVerifyOtp.setOnClickListener(view -> submitOtpVerification());
        getBinding().btnResendOtp.setOnClickListener(view -> requestOtpResend());
    }

    private void submitOtpVerification() {
        if (otpMode == null || actionObserver == null
                || actionObserver.isActionBlocked(otpMode.verifyAction)
                || authFlowState.secondsUntilExpiry() == 0) {
            return;
        }
        ActivityAuthOtpBinding binding = getBinding();
        String otp = FormValidator.getRawText(binding.edtOtp);
        if (!AuthFormValidator.isValidOtp(otp)) {
            AuthFormUi.showFieldError(binding.layoutOtp, binding.edtOtp, R.string.auth_error_otp_format);
            return;
        }
        String challengeId = authFlowState.challengeId();
        if (challengeId == null) {
            finish();
            return;
        }
        binding.layoutOtp.setError(null);
        otpMode.submitVerification(authViewModel, challengeId, otp);
    }

    private void requestOtpResend() {
        if (otpMode == null || actionObserver == null
                || actionObserver.isActionBlocked(AuthActionViewModel.Action.RESEND)
                || authFlowState.secondsUntilResend() > 0) {
            return;
        }
        String challengeId = authFlowState.challengeId();
        if (challengeId == null) {
            finish();
            return;
        }
        authViewModel.resend(challengeId);
    }

    @Override
    protected void observeData() {
        if (otpMode == null) {
            return;
        }
        actionObserver = AuthActionObserver.observe(
                this,
                authViewModel,
                EnumSet.of(otpMode.verifyAction, AuthActionViewModel.Action.RESEND),
                new AuthActionObserver.Listener() {
                    @Override
                    public void onStatusChanged(@NonNull AuthActionObserver.ActionStatus status) {
                        renderTimer();
                    }

                    @Override
                    public void onResult(
                            @NonNull AuthActionViewModel.Action action,
                            @NonNull AuthRepository.Result<?> result
                    ) {
                        handleOtpResult(action, result);
                    }
                }
        );
    }

    private void handleOtpResult(
            @NonNull AuthActionViewModel.Action action,
            @NonNull AuthRepository.Result<?> result
    ) {
        if (result.isSuccess()) {
            handleOtpSuccess(action, result);
        } else {
            handleOtpFailure(result);
        }
        renderTimer();
    }

    private void handleOtpSuccess(
            @NonNull AuthActionViewModel.Action action,
            @NonNull AuthRepository.Result<?> result
    ) {
        if (action == AuthActionViewModel.Action.RESEND
                && result.value instanceof AuthRepository.Challenge) {
            applyResentChallenge((AuthRepository.Challenge) result.value);
            return;
        }
        if (action == AuthActionViewModel.Action.VERIFY_REGISTRATION) {
            authFlowState.clear();
            AuthNavigator.openLoginCleared(this);
            return;
        }
        if (action == AuthActionViewModel.Action.VERIFY_RECOVERY
                && result.value instanceof AuthRepository.ResetGrant) {
            AuthNavigator.openResetPassword(
                    this, authFlowState, (AuthRepository.ResetGrant) result.value);
        }
    }

    private void applyResentChallenge(@NonNull AuthRepository.Challenge challenge) {
        authFlowState.replaceChallenge(challenge);
        getBinding().edtOtp.setText(null);
        getBinding().layoutOtp.setError(null);
    }

    private void handleOtpFailure(@NonNull AuthRepository.Result<?> result) {
        if (AuthRepository.ERROR_OTP_ATTEMPTS_EXCEEDED.equals(result.code)) {
            abortExceededAttempts(result);
            return;
        }
        if (result.retryAfterSeconds > 0) {
            authFlowState.deferResend(result.retryAfterSeconds);
        }
        AuthFormUi.applyServerFieldError(result, AuthRepository.FIELD_OTP, getBinding().layoutOtp);
        AuthFormUi.showMessage(getBinding().rootAuthOtp, AuthErrorText.forResult(result));
    }

    private void abortExceededAttempts(@NonNull AuthRepository.Result<?> result) {
        authFlowState.clear();
        Toast.makeText(this, AuthErrorText.forResult(result), Toast.LENGTH_LONG).show();
        finish();
    }

    @Override
    protected void onStart() {
        super.onStart();
        if (otpMode != null) {
            timerHandler.post(timerTick);
        }
    }

    @Override
    protected void onStop() {
        timerHandler.removeCallbacks(timerTick);
        super.onStop();
    }

    private void renderTimer() {
        if (otpMode == null) {
            return;
        }
        renderExpiryState();
        renderResendState();
    }

    private void renderExpiryState() {
        long remainingSeconds = authFlowState.secondsUntilExpiry();
        ActivityAuthOtpBinding binding = getBinding();
        binding.tvOtpTimer.setText(remainingSeconds == 0
                ? getString(R.string.auth_otp_expired)
                : getString(
                        R.string.auth_otp_remaining,
                        remainingSeconds / SECONDS_PER_MINUTE,
                        remainingSeconds % SECONDS_PER_MINUTE
                ));
        boolean verifyBlocked = actionObserver != null
                && actionObserver.isActionBlocked(otpMode.verifyAction);
        binding.btnVerifyOtp.setEnabled(!verifyBlocked && remainingSeconds > 0);
    }

    private void renderResendState() {
        long resendSeconds = authFlowState.secondsUntilResend();
        ActivityAuthOtpBinding binding = getBinding();
        boolean resendBlocked = actionObserver != null
                && actionObserver.isActionBlocked(AuthActionViewModel.Action.RESEND);
        binding.btnResendOtp.setEnabled(!resendBlocked && resendSeconds == 0);
        binding.btnResendOtp.setText(resendSeconds > 0
                ? getResources().getQuantityString(
                        R.plurals.auth_otp_resend_after, (int) resendSeconds, resendSeconds)
                : getString(R.string.auth_otp_resend));
    }
}
