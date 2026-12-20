package com.example.ltud.feature.auth;

import android.content.res.Configuration;
import android.os.Bundle;
import android.text.SpannableString;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ArrayAdapter;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.ViewModelProvider;

import com.example.ltud.R;
import com.example.ltud.core.base.BaseActivity;
import com.example.ltud.core.preferences.AppPreferences;
import com.example.ltud.core.ui.FormValidator;
import com.example.ltud.core.ui.PasswordVisibilityHelper;
import com.example.ltud.core.ui.SimpleTextWatcher;
import com.example.ltud.core.ui.SystemBarInsets;
import com.example.ltud.core.ui.TextSpanHelper;
import com.example.ltud.data.repository.AuthRepository;
import com.example.ltud.databinding.ActivityRegisterBinding;
import com.google.android.material.textfield.TextInputLayout;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public final class RegisterActivity extends BaseActivity<ActivityRegisterBinding> {
    private static final String STATE_SELECTED_UNIVERSITY = "selected_university";

    private static final class InputField {
        final TextInputLayout layout;
        final View focusTarget;

        InputField(@NonNull TextInputLayout layout, @NonNull View focusTarget) {
            this.layout = layout;
            this.focusTarget = focusTarget;
        }
    }

    private Map<RegistrationForm.Field, InputField> formInputs;
    private Map<String, TextInputLayout> serverErrorLayouts;
    private PasswordStrengthViewHelper passwordStrengthViewHelper;
    private AuthFlowState authFlowState;
    private AuthActionViewModel authViewModel;
    private AuthActionObserver actionObserver;
    private final Map<String, String> universityNamesByLabel = new HashMap<>();

    @NonNull
    @Override
    protected ActivityRegisterBinding createBinding(@NonNull LayoutInflater inflater) {
        return ActivityRegisterBinding.inflate(inflater);
    }

    @Override
    protected void initViews() {
        ActivityRegisterBinding binding = getBinding();
        SystemBarInsets.applyToPadding(binding.rootRegister);
        authFlowState = AuthFlowState.get();
        authViewModel = new ViewModelProvider(this).get(AuthActionViewModel.class);
        passwordStrengthViewHelper = new PasswordStrengthViewHelper(binding.rootRegister);
        initFieldMaps();
        styleTermsText();
        setupUniversityDropdown();
    }

    private void initFieldMaps() {
        ActivityRegisterBinding binding = getBinding();
        formInputs = new EnumMap<>(RegistrationForm.Field.class);
        formInputs.put(RegistrationForm.Field.FULL_NAME,
                new InputField(binding.layoutRegisterName, binding.edtRegisterName));
        formInputs.put(RegistrationForm.Field.EMAIL,
                new InputField(binding.layoutRegisterEmail, binding.edtRegisterEmail));
        formInputs.put(RegistrationForm.Field.PASSWORD,
                new InputField(binding.layoutRegisterPassword, binding.edtRegisterPassword));
        formInputs.put(RegistrationForm.Field.CONFIRM_PASSWORD,
                new InputField(binding.layoutRegisterConfirm, binding.edtRegisterConfirm));
        formInputs.put(RegistrationForm.Field.UNIVERSITY,
                new InputField(binding.layoutRegisterUniversity, binding.actvRegisterUniversity));
        formInputs.put(RegistrationForm.Field.MAJOR,
                new InputField(binding.layoutRegisterMajor, binding.edtRegisterMajor));

        serverErrorLayouts = new HashMap<>();
        serverErrorLayouts.put(AuthRepository.FIELD_FULL_NAME, binding.layoutRegisterName);
        serverErrorLayouts.put(AuthRepository.FIELD_EMAIL, binding.layoutRegisterEmail);
        serverErrorLayouts.put(AuthRepository.FIELD_PASSWORD, binding.layoutRegisterPassword);
        serverErrorLayouts.put(AuthRepository.FIELD_UNIVERSITY, binding.layoutRegisterUniversity);
        serverErrorLayouts.put(AuthRepository.FIELD_MAJOR, binding.layoutRegisterMajor);
    }

    private void styleTermsText() {
        String fullText = getString(R.string.auth_terms_full);
        SpannableString spannable = new SpannableString(fullText);
        int linkColor = ContextCompat.getColor(this, R.color.color_primary_deep);
        TextSpanHelper.applyBoldColor(
                spannable, fullText, getString(R.string.auth_terms_highlight_tos), linkColor);
        TextSpanHelper.applyBoldColor(
                spannable, fullText, getString(R.string.auth_terms_highlight_privacy), linkColor);
        getBinding().checkRegisterTerms.setText(spannable);
    }

    private void setupUniversityDropdown() {
        String[] labels = getResources().getStringArray(R.array.auth_university_options);
        Configuration vietnamese = new Configuration(getResources().getConfiguration());
        vietnamese.setLocale(Locale.forLanguageTag(AppPreferences.LANGUAGE_VI));
        // Both locale arrays follow the source workbook order. Send the source name to the API.
        String[] names = createConfigurationContext(vietnamese).getResources()
                .getStringArray(R.array.auth_university_options);
        for (int index = 0; index < labels.length; index++) {
            universityNamesByLabel.put(labels[index], names[index]);
        }
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this,
                R.layout.item_register_university,
                labels
        );
        getBinding().actvRegisterUniversity.setAdapter(adapter);
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        String label = FormValidator.getTrimmedText(getBinding().actvRegisterUniversity);
        outState.putString(STATE_SELECTED_UNIVERSITY, universityNamesByLabel.get(label));
    }

    @Override
    protected void onRestoreInstanceState(@NonNull Bundle savedInstanceState) {
        super.onRestoreInstanceState(savedInstanceState);
        String name = savedInstanceState.getString(STATE_SELECTED_UNIVERSITY);
        if (name == null) {
            return;
        }
        for (Map.Entry<String, String> option : universityNamesByLabel.entrySet()) {
            if (name.equals(option.getValue())) {
                getBinding().actvRegisterUniversity.setText(option.getKey(), false);
                return;
            }
        }
    }

    @Nullable
    private String readUniversity() {
        String label = FormValidator.getTrimmedText(getBinding().actvRegisterUniversity);
        return AuthFormValidator.normalizeOptionalProfileField(
                universityNamesByLabel.getOrDefault(label, label));
    }

    @Override
    protected void initListeners() {
        ActivityRegisterBinding binding = getBinding();
        AuthFormUi.bindBackButton(this, binding.getRoot());
        binding.btnRegisterToLogin.setOnClickListener(view -> finish());
        binding.btnSubmitRegister.setOnClickListener(view -> submitRegistration());
        binding.checkRegisterTerms.setOnCheckedChangeListener((button, checked) -> {
            if (checked) {
                binding.tvRegisterTermsError.setVisibility(View.GONE);
            }
        });
        AuthFormValidator.bindEmailValidation(binding.layoutRegisterEmail, binding.edtRegisterEmail);
        PasswordVisibilityHelper.attach(binding.layoutRegisterPassword, binding.edtRegisterPassword);
        PasswordVisibilityHelper.attach(binding.layoutRegisterConfirm, binding.edtRegisterConfirm);
        setupPasswordWatchers();
    }

    private void setupPasswordWatchers() {
        ActivityRegisterBinding binding = getBinding();
        binding.edtRegisterPassword.addTextChangedListener(new SimpleTextWatcher() {
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                passwordStrengthViewHelper.render(
                        FormValidator.getRawText(binding.edtRegisterPassword));
                updateConfirmMatchIndicator();
            }
        });
        binding.edtRegisterConfirm.addTextChangedListener(new SimpleTextWatcher() {
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                updateConfirmMatchIndicator();
            }
        });
    }

    /* Google sign-up is temporarily disabled with its registration UI.
    private void startGoogleEduSignIn() {
        googleEduAuthManager.startSignInWithFeedback(
                getBinding().rootRegister,
                claims -> finish()
        );
    }
    */

    private void submitRegistration() {
        if (actionObserver.isActionBlocked(AuthActionViewModel.Action.REGISTER)) {
            return;
        }
        clearValidationErrors();
        RegistrationForm form = readRegistrationForm();
        RegistrationForm.ValidationError error = form.validate();
        if (error != null) {
            showValidationError(error);
            return;
        }
        authViewModel.register(form.name, form.email, form.password, form.university, form.major);
    }

    private RegistrationForm readRegistrationForm() {
        ActivityRegisterBinding binding = getBinding();
        return new RegistrationForm(
                FormValidator.getTrimmedText(binding.edtRegisterName),
                FormValidator.getTrimmedText(binding.edtRegisterEmail),
                FormValidator.getRawText(binding.edtRegisterPassword),
                FormValidator.getRawText(binding.edtRegisterConfirm),
                readUniversity(),
                AuthFormValidator.normalizeOptionalProfileField(
                        FormValidator.getRawText(binding.edtRegisterMajor)),
                binding.checkRegisterTerms.isChecked()
        );
    }

    private void showValidationError(@NonNull RegistrationForm.ValidationError error) {
        if (error.field == RegistrationForm.Field.TERMS) {
            getBinding().tvRegisterTermsError.setVisibility(View.VISIBLE);
            getBinding().checkRegisterTerms.requestFocus();
            return;
        }
        InputField target = formInputs.get(error.field);
        if (target == null) {
            return;
        }
        AuthFormUi.showFieldError(target.layout, target.focusTarget, error.messageResId);
    }

    private void clearValidationErrors() {
        for (InputField input : formInputs.values()) {
            input.layout.setError(null);
        }
        getBinding().tvRegisterTermsError.setVisibility(View.GONE);
    }

    @Override
    protected void observeData() {
        actionObserver = AuthActionObserver.observe(
                this,
                authViewModel,
                EnumSet.of(AuthActionViewModel.Action.REGISTER),
                new AuthActionObserver.Listener() {
                    @Override
                    public void onStatusChanged(@NonNull AuthActionObserver.ActionStatus status) {
                        getBinding().btnSubmitRegister.setEnabled(
                                !status.isActionBlocked(AuthActionViewModel.Action.REGISTER));
                    }

                    @Override
                    public void onResult(
                            @NonNull AuthActionViewModel.Action action,
                            @NonNull AuthRepository.Result<?> result
                    ) {
                        handleRegistrationResult(result);
                    }
                }
        );
    }

    private void handleRegistrationResult(@NonNull AuthRepository.Result<?> result) {
        if (result.isSuccess() && result.value instanceof AuthRepository.Challenge) {
            AuthNavigator.openOtpChallenge(
                    this,
                    authFlowState,
                    AuthFlowState.Purpose.REGISTER,
                    (AuthRepository.Challenge) result.value
            );
            return;
        }
        applyServerFieldErrors(result);
        AuthFormUi.showMessage(getBinding().rootRegister, AuthErrorText.forResult(result));
    }

    private void applyServerFieldErrors(@NonNull AuthRepository.Result<?> result) {
        for (Map.Entry<String, TextInputLayout> entry : serverErrorLayouts.entrySet()) {
            AuthFormUi.applyServerFieldError(result, entry.getKey(), entry.getValue());
        }
    }

    @Override
    protected void loadData() {
        passwordStrengthViewHelper.render(
                FormValidator.getRawText(getBinding().edtRegisterPassword));
        updateConfirmMatchIndicator();
    }

    private void updateConfirmMatchIndicator() {
        ActivityRegisterBinding binding = getBinding();
        boolean matched = AuthFormValidator.passwordsMatch(
                FormValidator.getRawText(binding.edtRegisterPassword),
                FormValidator.getRawText(binding.edtRegisterConfirm)
        );
        if (matched && binding.layoutRegisterConfirm.getError() != null) {
            binding.layoutRegisterConfirm.setError(null);
        }
        binding.ivConfirmMatchCheck.setVisibility(matched ? View.VISIBLE : View.GONE);
    }
}
