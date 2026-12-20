package com.example.ltud.feature.auth;

import android.content.res.Configuration;
import android.os.LocaleList;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.EditText;

import androidx.annotation.NonNull;
import androidx.annotation.StringRes;
import androidx.lifecycle.ViewModelProvider;

import com.example.ltud.R;
import com.example.ltud.core.base.BaseActivity;
import com.example.ltud.core.security.AuthSessionStore;
import com.example.ltud.core.security.LocalNetworkPermissionHelper;
import com.example.ltud.core.ui.FormValidator;
import com.example.ltud.core.ui.PasswordVisibilityHelper;
import com.example.ltud.core.ui.SystemBarInsets;
import com.example.ltud.data.repository.AuthRepository;
import com.example.ltud.databinding.ActivityLoginBinding;
import com.google.android.material.snackbar.Snackbar;

import java.util.EnumSet;

public final class LoginActivity extends BaseActivity<ActivityLoginBinding> {
    private BiometricLoginHelper biometricLoginHelper;
    private AuthActionViewModel authViewModel;
    private AuthActionObserver actionObserver;
    private LocalNetworkPermissionHelper.Gate localNetworkGate;
    private LocaleList formLocales;

    private boolean isLocalActionRunning;

    @NonNull
    @Override
    protected ActivityLoginBinding createBinding(@NonNull LayoutInflater inflater) {
        return ActivityLoginBinding.inflate(inflater);
    }

    @Override
    protected void initViews() {
        formLocales = getResources().getConfiguration().getLocales();
        biometricLoginHelper = new BiometricLoginHelper(
                new AuthSessionStore(getApplicationContext()),
                AuthRepository.get(getApplicationContext())
        );
        authViewModel = new ViewModelProvider(this).get(AuthActionViewModel.class);
        localNetworkGate = LocalNetworkPermissionHelper.registerGate(
                this,
                this::onLocalNetworkPermissionDenied
        );
    }

    @Override
    protected void initListeners() {
        ActivityLoginBinding binding = getBinding();
        SystemBarInsets.applyToPadding(binding.rootLogin);
        binding.rootLogin.requestApplyInsets();
        AuthFormValidator.bindEmailValidation(binding.layoutLoginEmail, binding.edtLoginEmail);
        PasswordVisibilityHelper.attach(binding.layoutLoginPassword, binding.edtLoginPassword);
        binding.btnForgotPassword.setOnClickListener(view -> openForgotPassword());
        binding.btnOpenRegister.setOnClickListener(view -> openRegister());
        binding.btnOpenIntroduction.setOnClickListener(view -> AuthNavigator.openIntroduction(this));
        binding.btnSubmitLogin.setOnClickListener(view -> submitLogin());
        binding.btnBiometricAuth.setOnClickListener(view -> promptBiometricLogin());
    }

    @Override
    protected void observeData() {
        actionObserver = AuthActionObserver.observe(
                this,
                authViewModel,
                EnumSet.of(AuthActionViewModel.Action.LOGIN),
                new AuthActionObserver.Listener() {
                    @Override
                    public void onStatusChanged(@NonNull AuthActionObserver.ActionStatus status) {
                        renderInteractiveState();
                    }

                    @Override
                    public void onResult(
                            @NonNull AuthActionViewModel.Action action,
                            @NonNull AuthRepository.Result<?> result
                    ) {
                        handleLoginResult(result);
                    }
                }
        );
    }

    private void handleLoginResult(@NonNull AuthRepository.Result<?> result) {
        if (result.isSuccess()) {
            AuthNavigator.openMainCleared(this);
            return;
        }
        ActivityLoginBinding binding = getBinding();
        AuthFormUi.applyServerFieldError(result, AuthRepository.FIELD_EMAIL, binding.layoutLoginEmail);
        AuthFormUi.applyServerFieldError(
                result, AuthRepository.FIELD_PASSWORD, binding.layoutLoginPassword);
        AuthFormUi.showMessage(binding.rootLogin, AuthErrorText.forResult(result));
    }

    @Override
    protected void loadData() {
        renderBiometricAvailability();
    }

    @Override
    protected void onResume() {
        super.onResume();
        renderBiometricAvailability();
    }

    @Override
    public void onConfigurationChanged(@NonNull Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        LocaleList locales = getResources().getConfiguration().getLocales();
        if (formLocales == null || locales.equals(formLocales)) {
            return;
        }
        formLocales = locales;

        // Updating the form inside the existing window keeps its input channel active.
        ActivityLoginBinding previous = getBinding();
        View focused = getCurrentFocus();
        inflateContent();
        initListeners();
        ActivityLoginBinding current = getBinding();
        restoreInput(previous.edtLoginEmail, current.edtLoginEmail);
        restoreInput(previous.edtLoginPassword, current.edtLoginPassword);
        current.checkRememberLogin.setChecked(previous.checkRememberLogin.isChecked());
        if (focused != null && focused.getId() != View.NO_ID) {
            View replacement = current.getRoot().findViewById(focused.getId());
            if (replacement != null) {
                replacement.requestFocus();
            }
        }
        current.rowBiometricAuth.setVisibility(previous.rowBiometricAuth.getVisibility());
        renderInteractiveState();
    }

    private static void restoreInput(EditText previous, EditText current) {
        current.setText(previous.getText());
        int start = previous.getSelectionStart();
        int end = previous.getSelectionEnd();
        if (start >= 0 && end >= 0 && start <= current.length() && end <= current.length()) {
            current.setSelection(start, end);
        }
    }

    private void renderBiometricAvailability() {
        boolean isAvailable = biometricLoginHelper.isAvailable(this);
        getBinding().rowBiometricAuth.setVisibility(isAvailable ? View.VISIBLE : View.GONE);
    }

    private void renderInteractiveState() {
        ActivityLoginBinding binding = getBinding();
        boolean otherActionsEnabled = !isAnyActionActive();
        binding.btnSubmitLogin.setEnabled(isSubmitLoginEnabled());
        binding.btnBiometricAuth.setEnabled(otherActionsEnabled);
        binding.btnForgotPassword.setEnabled(otherActionsEnabled);
        binding.btnOpenRegister.setEnabled(otherActionsEnabled);
        binding.btnOpenIntroduction.setEnabled(otherActionsEnabled);
    }

    private boolean isSubmitLoginEnabled() {
        return !isAnyActionActive()
                && (actionObserver == null
                        || !actionObserver.status().isCoolingDown(AuthActionViewModel.Action.LOGIN));
    }

    private boolean isAnyActionActive() {
        return isLocalActionRunning
                || (actionObserver != null && actionObserver.status().isLoading());
    }

    private void beginLocalAction() {
        isLocalActionRunning = true;
        renderInteractiveState();
    }

    private void endLocalAction() {
        isLocalActionRunning = false;
        renderInteractiveState();
    }

    private void openForgotPassword() {
        runWithLocalNetwork(() -> AuthNavigator.openForgotPassword(
                this, FormValidator.getTrimmedText(getBinding().edtLoginEmail)));
    }

    private void openRegister() {
        runWithLocalNetwork(() -> AuthNavigator.openRegister(this));
    }

    private void submitLogin() {
        if (!isSubmitLoginEnabled()) {
            return;
        }
        ActivityLoginBinding binding = getBinding();
        binding.layoutLoginEmail.setError(null);
        binding.layoutLoginPassword.setError(null);
        String email = FormValidator.getTrimmedText(binding.edtLoginEmail);
        String password = FormValidator.getRawText(binding.edtLoginPassword);
        if (!validateLoginInputs(email, password)) {
            return;
        }
        runWithLocalNetwork(() -> authViewModel.login(email, password));
    }

    private boolean validateLoginInputs(@NonNull String email, @NonNull String password) {
        ActivityLoginBinding binding = getBinding();
        Integer emailError = AuthFormValidator.validateEmail(email);
        if (emailError != null) {
            AuthFormUi.showFieldError(binding.layoutLoginEmail, binding.edtLoginEmail, emailError);
            return false;
        }
        if (TextUtils.isEmpty(password)) {
            AuthFormUi.showFieldError(
                    binding.layoutLoginPassword,
                    binding.edtLoginPassword,
                    R.string.auth_error_password_required
            );
            return false;
        }
        return true;
    }

    private void promptBiometricLogin() {
        if (isAnyActionActive()) {
            return;
        }
        biometricLoginHelper.authenticate(this, new BiometricLoginHelper.PromptListener() {
            @Override
            public void onBiometricUnlocked() {
                runWithLocalNetwork(LoginActivity.this::restoreBiometricSession);
            }

            @Override
            public void onBiometricMessage(@StringRes int messageResId) {
                AuthFormUi.showMessage(getBinding().rootLogin, messageResId);
            }

            @Override
            public void onBiometricAvailabilityChanged(@StringRes int messageResId) {
                renderBiometricAvailability();
                AuthFormUi.showMessage(getBinding().rootLogin, messageResId);
            }

            @Override
            public void onBiometricDetailError(@NonNull CharSequence detail) {
                AuthFormUi.showMessage(
                        getBinding().rootLogin,
                        getString(R.string.auth_biometric_error_format, detail)
                );
            }
        });
    }

    private void restoreBiometricSession() {
        beginLocalAction();
        biometricLoginHelper.restoreSession(
                this::isActivityActive,
                new BiometricLoginHelper.RestoreListener() {
                    @Override
                    public void onSessionRestored() {
                        AuthNavigator.openMainCleared(LoginActivity.this);
                    }

                    @Override
                    public void onRestoreFailed(@StringRes int messageResId) {
                        endLocalAction();
                        renderBiometricAvailability();
                        AuthFormUi.showMessage(getBinding().rootLogin, messageResId);
                    }

                    @Override
                    public void onSessionVerificationFailed(@StringRes int messageResId) {
                        endLocalAction();
                        AuthFormUi.showMessage(getBinding().rootLogin, messageResId);
                    }
                }
        );
    }

    /* Google sign-in is temporarily disabled with its login UI.
    private void startGoogleEduSignIn() {
        if (isAnyActionActive()) {
            return;
        }
        beginLocalAction();
        googleEduAuthManager.startSignInWithFeedback(
                getBinding().rootLogin,
                claims -> AuthNavigator.openMainCleared(this),
                this::endLocalAction
        );
    }
    */

    private void runWithLocalNetwork(@NonNull Runnable onGranted) {
        if (localNetworkGate.hasPendingAction()) {
            return;
        }
        localNetworkGate.runWithPermission(onGranted);
    }

    private void onLocalNetworkPermissionDenied() {
        biometricLoginHelper.discardPendingCredential();
        Snackbar.make(
                        getBinding().rootLogin,
                        R.string.auth_local_network_permission_required,
                        Snackbar.LENGTH_LONG
                )
                .setAction(R.string.auth_open_app_settings, view -> AuthNavigator.openAppSettings(this))
                .show();
    }

    private boolean isActivityActive() {
        return !isFinishing() && !isDestroyed();
    }
}
