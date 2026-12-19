package com.example.ltud.feature.auth;

import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.lifecycle.ViewModelProvider;

import com.example.ltud.R;
import com.example.ltud.core.base.BaseActivity;
import com.example.ltud.core.preferences.AppPreferences;
import com.example.ltud.core.security.AuthSessionStore;
import com.example.ltud.core.security.LocalNetworkPermissionHelper;
import com.example.ltud.core.ui.FormValidator;
import com.example.ltud.core.ui.PasswordVisibilityHelper;
import com.example.ltud.core.ui.SystemBarInsets;
import com.example.ltud.data.repository.AuthRepository;
import com.example.ltud.data.repository.ProfileRepository;
import com.example.ltud.databinding.ActivityLoginBinding;
import com.google.android.material.snackbar.Snackbar;

import java.util.EnumSet;

public final class LoginActivity extends BaseActivity<ActivityLoginBinding> {
    private AppPreferences appPreferences;
    private AuthRepository authRepository;
    private ProfileRepository profileRepository;
    private BiometricLoginHelper biometricLoginHelper;
    private AuthActionViewModel authViewModel;
    private AuthActionObserver actionObserver;
    private GoogleEduAuthManager googleEduAuthManager;
    private LocalNetworkPermissionHelper.Gate localNetworkGate;

    private boolean isLocalActionRunning;
    @Nullable
    private Runnable pendingLocalNetworkDeniedAction;

    @NonNull
    @Override
    protected ActivityLoginBinding createBinding(@NonNull LayoutInflater inflater) {
        return ActivityLoginBinding.inflate(inflater);
    }

    @Override
    protected void initViews() {
        SystemBarInsets.applyToPadding(getBinding().rootLogin);
        appPreferences = new AppPreferences(getApplicationContext());
        authRepository = AuthRepository.get(getApplicationContext());
        profileRepository = new ProfileRepository(getApplicationContext());
        biometricLoginHelper = new BiometricLoginHelper(
                new AuthSessionStore(getApplicationContext()),
                authRepository
        );
        authViewModel = new ViewModelProvider(this).get(AuthActionViewModel.class);
        googleEduAuthManager = new GoogleEduAuthManager();
        localNetworkGate = LocalNetworkPermissionHelper.registerGate(
                this,
                this::onLocalNetworkPermissionDenied
        );
    }

    @Override
    protected void initListeners() {
        ActivityLoginBinding binding = getBinding();
        AuthFormValidator.bindEmailValidation(binding.layoutLoginEmail, binding.edtLoginEmail);
        PasswordVisibilityHelper.attach(binding.layoutLoginPassword, binding.edtLoginPassword);
        binding.btnForgotPassword.setOnClickListener(view -> openForgotPassword());
        binding.btnOpenRegister.setOnClickListener(view -> openRegister());
        binding.btnSubmitLogin.setOnClickListener(view -> submitLogin());
        binding.btnBiometricAuth.setOnClickListener(view -> promptBiometricLogin());
        binding.btnContinueGuest.setOnClickListener(view -> continueAsGuest());
        binding.cardLoginGoogle.setOnClickListener(view -> startGoogleEduSignIn());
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

    private void renderBiometricAvailability() {
        boolean isAvailable = biometricLoginHelper.isAvailable(this);
        getBinding().rowBiometricAuth.setVisibility(isAvailable ? View.VISIBLE : View.GONE);
    }

    private void renderInteractiveState() {
        ActivityLoginBinding binding = getBinding();
        boolean otherActionsEnabled = !isAnyActionActive();
        binding.btnSubmitLogin.setEnabled(isSubmitLoginEnabled());
        binding.btnBiometricAuth.setEnabled(otherActionsEnabled);
        binding.cardLoginGoogle.setEnabled(otherActionsEnabled);
        binding.btnContinueGuest.setEnabled(otherActionsEnabled);
        binding.btnForgotPassword.setEnabled(otherActionsEnabled);
        binding.btnOpenRegister.setEnabled(otherActionsEnabled);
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
        runNonGuestWithLocalNetwork(() -> AuthNavigator.openForgotPassword(
                this, FormValidator.getTrimmedText(getBinding().edtLoginEmail)));
    }

    private void openRegister() {
        runNonGuestWithLocalNetwork(() -> AuthNavigator.openRegister(this));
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
        runNonGuestWithLocalNetwork(() -> authViewModel.login(email, password));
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
                runNonGuestWithLocalNetwork(LoginActivity.this::restoreBiometricSession);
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

    private void continueAsGuest() {
        if (isAnyActionActive() || localNetworkGate.hasPendingAction()) {
            return;
        }
        beginLocalAction();
        authRepository.signOutLocal();
        appPreferences.selectGuest();
        runWithLocalNetwork(
                this::fetchGuestProfileAndNavigate,
                () -> AuthNavigator.openMainCleared(this)
        );
    }

    private void fetchGuestProfileAndNavigate() {
        profileRepository.fetchGuestProfile(result -> {
            if (!isActivityActive()) {
                return;
            }
            if (!result.isSuccess()) {
                Toast.makeText(this, R.string.profile_load_failed, Toast.LENGTH_LONG).show();
            }
            AuthNavigator.openMainCleared(this);
        });
    }

    private void runNonGuestWithLocalNetwork(@NonNull Runnable onGranted) {
        runWithLocalNetwork(onGranted, this::onNonGuestLocalNetworkDenied);
    }

    private void runWithLocalNetwork(@NonNull Runnable onGranted, @NonNull Runnable onDenied) {
        if (localNetworkGate.hasPendingAction()) {
            return;
        }
        pendingLocalNetworkDeniedAction = onDenied;
        localNetworkGate.runWithPermission(() -> {
            pendingLocalNetworkDeniedAction = null;
            onGranted.run();
        });
    }

    private void onLocalNetworkPermissionDenied() {
        Runnable deniedAction = pendingLocalNetworkDeniedAction;
        pendingLocalNetworkDeniedAction = null;
        if (deniedAction != null) {
            deniedAction.run();
        }
    }

    private void onNonGuestLocalNetworkDenied() {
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
