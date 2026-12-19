package com.example.ltud.feature.auth;

import android.widget.Toast;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.text.TextUtils;
import android.view.View;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.StringRes;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import android.os.Build;

import com.example.ltud.R;
import com.example.ltud.core.preferences.AppPreferences;
import com.example.ltud.core.security.AuthSessionStore;
import com.example.ltud.core.security.BiometricAuthHelper;
import com.example.ltud.core.ui.FormValidator;
import com.example.ltud.core.ui.PasswordVisibilityHelper;
import com.example.ltud.core.ui.SystemBarInsets;
import com.example.ltud.data.repository.AuthRepository;
import com.example.ltud.feature.home.MainActivity;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

public class LoginActivity extends AppCompatActivity {
    private View rootLogin;
    private TextInputLayout layoutEmail;
    private TextInputLayout layoutPassword;
    private TextInputEditText edtEmail;
    private TextInputEditText edtPassword;
    private View btnSubmitLogin;
    private View cardLoginGoogle;
    private AuthSessionStore authSessionStore;
    private AuthRepository authRepository;
    private AuthActionViewModel authViewModel;
    private GoogleEduAuthManager googleEduAuthManager;
    private boolean isSubmitting;
    private Runnable pendingLocalNetworkAction;
    private ActivityResultLauncher<String> localNetworkPermissionLauncher;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        localNetworkPermissionLauncher = registerForActivityResult(
                new ActivityResultContracts.RequestPermission(), granted -> {
                    Runnable action = pendingLocalNetworkAction;
                    pendingLocalNetworkAction = null;
                    if (granted && action != null) action.run();
                    else if (!granted && new AppPreferences(getApplicationContext()).isGuestSelected()) {
                        navigateToMainCleared();
                    } else if (!granted) {
                        if (authSessionStore != null) authSessionStore.discardPendingBiometricPair();
                        showLocalNetworkPermissionMessage();
                    }
                });
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_login);
        authSessionStore = new AuthSessionStore(getApplicationContext());
        authRepository = AuthRepository.get(getApplicationContext());
        authViewModel = new ViewModelProvider(this).get(AuthActionViewModel.class);
        googleEduAuthManager = new GoogleEduAuthManager();
        initViews();
        setupListeners();
        renderBiometricAvailability();
        authViewModel.state().observe(this, state -> {
            if (state.phase == AuthActionViewModel.Phase.LOADING
                    && state.action == AuthActionViewModel.Action.LOGIN) setSubmitting(true);
            if (state.phase == AuthActionViewModel.Phase.COOLDOWN
                    && state.action == AuthActionViewModel.Action.LOGIN) setSubmitting(true);
            if (state.phase == AuthActionViewModel.Phase.IDLE) setSubmitting(false);
            if (state.phase != AuthActionViewModel.Phase.FINISHED
                    || state.action != AuthActionViewModel.Action.LOGIN || state.result == null) return;
            AuthRepository.Result<?> result = state.result;
            setSubmitting(false);
            authViewModel.acknowledge();
            if (result.isSuccess()) navigateToMainCleared();
            else {
                if (result.hasFieldError("email"))
                    layoutEmail.setError(getString(R.string.auth_error_validation));
                if (result.hasFieldError("password"))
                    layoutPassword.setError(getString(R.string.auth_error_validation));
                showMessage(AuthErrorText.forResult(result));
            }
        });
    }

    private void initViews() {
        rootLogin = findViewById(R.id.rootLogin);
        SystemBarInsets.applyToPadding(rootLogin);
        layoutEmail = findViewById(R.id.layoutLoginEmail);
        layoutPassword = findViewById(R.id.layoutLoginPassword);
        edtEmail = findViewById(R.id.edtLoginEmail);
        edtPassword = findViewById(R.id.edtLoginPassword);
        btnSubmitLogin = findViewById(R.id.btnSubmitLogin);
        cardLoginGoogle = findViewById(R.id.cardLoginGoogle);
    }

    @Override protected void onResume() {
        super.onResume();
        if (authSessionStore != null) renderBiometricAvailability();
    }

    private void renderBiometricAvailability() {
        findViewById(R.id.rowBiometricAuth).setVisibility(authSessionStore.hasBiometricCredential()
                && BiometricAuthHelper.checkCapability(this) == BiometricAuthHelper.Capability.AVAILABLE
                ? View.VISIBLE : View.GONE);
    }

    private void setupListeners() {
        AuthFormValidator.bindEmailValidation(layoutEmail, edtEmail);
        PasswordVisibilityHelper.attach(layoutPassword, edtPassword);

        findViewById(R.id.btnForgotPassword).setOnClickListener(view ->
                runWithLocalNetworkAccess(this::openForgotPassword));
        findViewById(R.id.btnOpenRegister).setOnClickListener(view ->
                runWithLocalNetworkAccess(() -> startActivity(new Intent(this, RegisterActivity.class))));
        btnSubmitLogin.setOnClickListener(view -> submitLogin());
        findViewById(R.id.btnBiometricAuth).setOnClickListener(view -> promptBiometricLogin());
        findViewById(R.id.btnContinueGuest).setOnClickListener(view -> continueAsGuest());
        cardLoginGoogle.setOnClickListener(view -> startGoogleEduSignIn());
    }

    private void promptBiometricLogin() {
        if (isSubmitting) {
            return;
        }
        BiometricAuthHelper.authenticate(this, authSessionStore, false,
                getString(R.string.auth_biometric_prompt_title),
                getString(R.string.auth_biometric_prompt_subtitle),
                getString(R.string.auth_biometric_fallback),
                new BiometricAuthHelper.Callback() {
                    @Override
                    public void onSuccess() {
                        runWithLocalNetworkAccess(() -> {
                            setSubmitting(true);
                            authRepository.restoreBiometric(result -> {
                                if (isDestroyed()) return;
                                if (!result.isSuccess()) {
                                    setSubmitting(false);
                                    renderBiometricAvailability();
                                    showMessage(AuthErrorText.forResult(result));
                                    return;
                                }
                                authRepository.me(meResult -> {
                                    if (isDestroyed()) return;
                                    setSubmitting(false);
                                    if (meResult.isSuccess()) navigateToMainCleared();
                                    else showMessage(AuthErrorText.forResult(meResult));
                                });
                            });
                        });
                    }

                    @Override
                    public void onNotEnrolled() {
                        showMessage(R.string.auth_biometric_not_enrolled);
                    }

                    @Override
                    public void onUnavailable(BiometricAuthHelper.Capability capability) {
                        showMessage(R.string.auth_biometric_unavailable);
                    }

                    @Override
                    public void onNoBoundCredential() {
                        renderBiometricAvailability();
                        showMessage(R.string.auth_biometric_no_credential);
                    }

                    @Override public void onSetupFailure() {
                        showMessage(R.string.profile_biometric_setup_failed);
                    }

                    @Override public void onCredentialInvalidated() {
                        renderBiometricAvailability();
                        showMessage(R.string.auth_biometric_invalidated);
                    }

                    @Override
                    public void onLockout(CharSequence message) {
                        showMessage(R.string.auth_biometric_lockout);
                    }

                    @Override
                    public void onCancelledOrFallback() {
                        showMessage(R.string.auth_biometric_cancelled);
                    }

                    @Override
                    public void onError(CharSequence message) {
                        if (message.length() == 0) showMessage(R.string.auth_biometric_unavailable);
                        else Snackbar.make(rootLogin,
                                getString(R.string.auth_biometric_error_format, message),
                                Snackbar.LENGTH_LONG).show();
                    }
                }
        );
    }

    private void startGoogleEduSignIn() {
        if (isSubmitting) {
            return;
        }
        setSubmitting(true);
        googleEduAuthManager.startSignInWithFeedback(
                rootLogin,
                claims -> navigateToMainCleared(),
                () -> setSubmitting(false)
        );
    }

    private void setSubmitting(boolean submitting) {
        isSubmitting = submitting;
        btnSubmitLogin.setEnabled(!submitting);
        findViewById(R.id.btnBiometricAuth).setEnabled(!submitting);
        cardLoginGoogle.setEnabled(!submitting);
        findViewById(R.id.btnContinueGuest).setEnabled(!submitting);
    }

    private void showMessage(@StringRes int resId) {
        Snackbar.make(rootLogin, resId, Snackbar.LENGTH_LONG).show();
    }

    private void openForgotPassword() {
        Intent intent = new Intent(this, ForgotPasswordActivity.class);
        String email = FormValidator.getTrimmedText(edtEmail);
        if (!TextUtils.isEmpty(email)) {
            intent.putExtra(ForgotPasswordActivity.EXTRA_PREFILL_EMAIL, email);
        }
        startActivity(intent);
    }

    private void continueAsGuest() {
        if (isSubmitting || pendingLocalNetworkAction != null) return;
        setSubmitting(true);
        authRepository.signOutLocal();
        new AppPreferences(getApplicationContext()).selectGuest();
        runWithLocalNetworkAccess(() -> {
            new com.example.ltud.data.repository.ProfileRepository(getApplicationContext())
                    .fetchGuestProfile(result -> {
                        if (isFinishing() || isDestroyed()) return;
                        if (!result.isSuccess()) {
                            Toast.makeText(this, R.string.profile_load_failed, Toast.LENGTH_LONG).show();
                        }
                        navigateToMainCleared();
                    });
        });
    }

    private void navigateToMainCleared() {
        Intent intent = new Intent(this, MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    private void submitLogin() {
        if (isSubmitting) {
            return;
        }
        layoutEmail.setError(null);
        layoutPassword.setError(null);
        String email = FormValidator.getTrimmedText(edtEmail);
        String password = FormValidator.getRawText(edtPassword);

        Integer emailError = AuthFormValidator.validateEmail(email);
        if (emailError != null) {
            layoutEmail.setError(getString(emailError));
            edtEmail.requestFocus();
            return;
        }
        if (TextUtils.isEmpty(password)) {
            layoutPassword.setError(getString(R.string.auth_error_password_required));
            edtPassword.requestFocus();
            return;
        }

        runWithLocalNetworkAccess(() -> {
            setSubmitting(true);
            authViewModel.login(email, password);
        });
    }

    private void runWithLocalNetworkAccess(Runnable action) {
        if ((getApplicationInfo().flags & android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE) == 0
                || Build.VERSION.SDK_INT < 36
                || checkSelfPermission("android.permission.ACCESS_LOCAL_NETWORK")
                == android.content.pm.PackageManager.PERMISSION_GRANTED) {
            action.run();
            return;
        }
        if (pendingLocalNetworkAction != null) return;
        pendingLocalNetworkAction = action;
        localNetworkPermissionLauncher.launch("android.permission.ACCESS_LOCAL_NETWORK");
    }

    private void showLocalNetworkPermissionMessage() {
        Snackbar.make(rootLogin, R.string.auth_local_network_permission_required, Snackbar.LENGTH_LONG)
                .setAction(R.string.auth_open_app_settings, view -> {
                    Intent intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            Uri.parse("package:" + getPackageName()));
                    startActivity(intent);
                })
                .show();
    }
}
