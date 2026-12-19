package com.example.ltud.feature.auth;

import android.view.LayoutInflater;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.lifecycle.ViewModelProvider;

import com.example.ltud.R;
import com.example.ltud.core.base.BaseActivity;
import com.example.ltud.core.ui.FormValidator;
import com.example.ltud.core.ui.SystemBarInsets;
import com.example.ltud.data.repository.AuthRepository;
import com.example.ltud.databinding.ActivityResetPasswordBinding;

import java.util.EnumSet;

public final class ResetPasswordActivity extends BaseActivity<ActivityResetPasswordBinding> {
    private AuthFlowState authFlowState;
    private AuthActionViewModel authViewModel;
    private AuthActionObserver actionObserver;

    @NonNull
    @Override
    protected ActivityResetPasswordBinding createBinding(@NonNull LayoutInflater inflater) {
        return ActivityResetPasswordBinding.inflate(inflater);
    }

    @Override
    protected void initViews() {
        SystemBarInsets.applyToPadding(getBinding().rootResetPassword);
        authFlowState = AuthFlowState.get();
        authViewModel = new ViewModelProvider(this).get(AuthActionViewModel.class);
        if (authFlowState.resetToken() == null) {
            finish();
        }
    }

    @Override
    protected void initListeners() {
        AuthFormUi.bindBackButton(this, getBinding().getRoot());
        getBinding().btnResetPassword.setOnClickListener(view -> submitPasswordReset());
    }

    private void submitPasswordReset() {
        if (actionObserver.isActionBlocked(AuthActionViewModel.Action.RESET)) {
            return;
        }
        String token = authFlowState.resetToken();
        if (token == null) {
            Toast.makeText(this, R.string.auth_error_reset_expired, Toast.LENGTH_LONG).show();
            finish();
            return;
        }
        clearValidationErrors();
        String password = FormValidator.getRawText(getBinding().edtResetPassword);
        String confirmation = FormValidator.getRawText(getBinding().edtResetConfirm);
        if (!validateResetPasswords(password, confirmation)) {
            return;
        }
        authViewModel.reset(token, password);
    }

    private boolean validateResetPasswords(@NonNull String password, @NonNull String confirmation) {
        ActivityResetPasswordBinding binding = getBinding();
        if (!AuthFormValidator.isValidNewPassword(password)) {
            AuthFormUi.showFieldError(
                    binding.layoutResetPassword,
                    binding.edtResetPassword,
                    R.string.auth_error_password_requirements
            );
            return false;
        }
        if (!password.equals(confirmation)) {
            AuthFormUi.showFieldError(
                    binding.layoutResetConfirm,
                    binding.edtResetConfirm,
                    R.string.auth_error_password_mismatch
            );
            return false;
        }
        return true;
    }

    private void clearValidationErrors() {
        getBinding().layoutResetPassword.setError(null);
        getBinding().layoutResetConfirm.setError(null);
    }

    @Override
    protected void observeData() {
        actionObserver = AuthActionObserver.observe(
                this,
                authViewModel,
                EnumSet.of(AuthActionViewModel.Action.RESET),
                new AuthActionObserver.Listener() {
                    @Override
                    public void onStatusChanged(@NonNull AuthActionObserver.ActionStatus status) {
                        getBinding().btnResetPassword.setEnabled(
                                !status.isActionBlocked(AuthActionViewModel.Action.RESET));
                    }

                    @Override
                    public void onResult(
                            @NonNull AuthActionViewModel.Action action,
                            @NonNull AuthRepository.Result<?> result
                    ) {
                        handleResetResult(result);
                    }
                }
        );
    }

    private void handleResetResult(@NonNull AuthRepository.Result<?> result) {
        if (result.isSuccess()) {
            authFlowState.clear();
            AuthNavigator.openLoginCleared(this);
            return;
        }
        AuthFormUi.applyServerFieldError(
                result, AuthRepository.FIELD_NEW_PASSWORD, getBinding().layoutResetPassword);
        AuthFormUi.showMessage(getBinding().rootResetPassword, AuthErrorText.forResult(result));
    }
}
