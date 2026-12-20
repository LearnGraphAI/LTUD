package com.example.ltud.feature.auth;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;

import com.example.ltud.R;
import com.example.ltud.core.base.BaseActivity;
import com.example.ltud.core.ui.FormValidator;
import com.example.ltud.core.ui.SystemBarInsets;
import com.example.ltud.data.repository.AuthRepository;
import com.example.ltud.databinding.ActivityForgotPasswordBinding;

import java.util.EnumSet;

public final class ForgotPasswordActivity extends BaseActivity<ActivityForgotPasswordBinding> {
    public static final String EXTRA_PREFILL_EMAIL = "com.example.ltud.PREFILL_EMAIL";

    private AuthFlowState authFlowState;
    private AuthActionViewModel authViewModel;
    private AuthActionObserver actionObserver;

    @NonNull
    @Override
    protected ActivityForgotPasswordBinding createBinding(@NonNull LayoutInflater inflater) {
        return ActivityForgotPasswordBinding.inflate(inflater);
    }

    @Override
    protected void initViews() {
        SystemBarInsets.applyToPadding(getBinding().rootForgotPassword);
        authFlowState = AuthFlowState.get();
        authViewModel = new ViewModelProvider(this).get(AuthActionViewModel.class);
    }

    @Override
    protected void initListeners() {
        ActivityForgotPasswordBinding binding = getBinding();
        AuthFormValidator.bindEmailValidation(binding.layoutRecoveryEmail, binding.edtRecoveryEmail);
        AuthFormUi.bindBackButton(this, binding.getRoot());
        binding.btnBackToLogin.setOnClickListener(view -> finish());
        binding.btnSubmitRecovery.setOnClickListener(view -> submitRecovery());
    }

    private void submitRecovery() {
        if (actionObserver.isActionBlocked(AuthActionViewModel.Action.FORGOT)) {
            return;
        }
        ActivityForgotPasswordBinding binding = getBinding();
        binding.layoutRecoveryEmail.setError(null);
        String email = FormValidator.getTrimmedText(binding.edtRecoveryEmail);
        Integer emailError = AuthFormValidator.validateEmail(email);
        if (emailError != null) {
            AuthFormUi.showFieldError(binding.layoutRecoveryEmail, binding.edtRecoveryEmail, emailError);
            return;
        }
        authViewModel.forgot(email);
    }

    @Override
    protected void observeData() {
        actionObserver = AuthActionObserver.observe(
                this,
                authViewModel,
                EnumSet.of(AuthActionViewModel.Action.FORGOT),
                new AuthActionObserver.Listener() {
                    @Override
                    public void onStatusChanged(@NonNull AuthActionObserver.ActionStatus status) {
                        ActivityForgotPasswordBinding binding = getBinding();
                        binding.edtRecoveryEmail.setEnabled(!status.isLoading());
                        binding.btnSubmitRecovery.setEnabled(
                                !status.isActionBlocked(AuthActionViewModel.Action.FORGOT));
                    }

                    @Override
                    public void onResult(
                            @NonNull AuthActionViewModel.Action action,
                            @NonNull AuthRepository.Result<?> result
                    ) {
                        handleRecoveryResult(result);
                    }
                }
        );
    }

    private void handleRecoveryResult(@NonNull AuthRepository.Result<?> result) {
        if (result.isSuccess() && result.value instanceof AuthRepository.Challenge) {
            AuthNavigator.openOtpChallenge(
                    this,
                    authFlowState,
                    AuthFlowState.Purpose.RECOVERY,
                    (AuthRepository.Challenge) result.value
            );
            return;
        }
        if (result.status == 404 && "USER_NOT_FOUND".equals(result.code)) {
            ActivityForgotPasswordBinding binding = getBinding();
            AuthFormUi.showFieldError(
                    binding.layoutRecoveryEmail,
                    binding.edtRecoveryEmail,
                    R.string.auth_error_recovery_email_not_registered
            );
            return;
        }
        AuthFormUi.applyServerFieldError(
                result, AuthRepository.FIELD_EMAIL, getBinding().layoutRecoveryEmail);
        AuthFormUi.showMessage(getBinding().rootForgotPassword, AuthErrorText.forResult(result));
    }

    @Override
    protected void loadData() {
        prefillEmailIfProvided(getInitialSavedInstanceState());
    }

    private void prefillEmailIfProvided(@Nullable Bundle savedInstanceState) {
        Intent intent = getIntent();
        if (savedInstanceState != null || intent == null) {
            return;
        }
        String prefill = intent.getStringExtra(EXTRA_PREFILL_EMAIL);
        if (!TextUtils.isEmpty(prefill)) {
            getBinding().edtRecoveryEmail.setText(prefill);
            getBinding().edtRecoveryEmail.setSelection(prefill.length());
        }
    }
}
