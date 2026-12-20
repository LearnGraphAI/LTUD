package com.example.ltud.feature.profile;

import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.core.content.ContextCompat;
import androidx.core.content.res.ResourcesCompat;

import com.example.ltud.R;
import com.example.ltud.core.ui.AmbientAtmosphere;
import com.example.ltud.core.ui.AmbientAtmosphere.Variant;
import com.example.ltud.core.base.BaseActivity;
import com.example.ltud.core.preferences.AppPreferences;
import com.example.ltud.core.ui.FormValidator;
import com.example.ltud.core.ui.SimpleTextWatcher;
import com.example.ltud.core.ui.SystemBarInsets;
import com.example.ltud.data.remote.dto.UserProfileDto;
import com.example.ltud.databinding.ActivityEditProfileBinding;
import com.example.ltud.feature.profile.ProfileFormValidator.ValidationError;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.snackbar.Snackbar;

/**
 * Allows editing profile fields, daily study goal, and staged local avatar image.
 */
public final class EditProfileActivity extends BaseActivity<ActivityEditProfileBinding> {
    private static final String STATE_SELECTED_GOAL = "selected_goal_minutes";
    private static final String STATE_STAGED_AVATAR_PATH = "staged_avatar_path";
    private static final String MIME_TYPE_IMAGE = "image/*";

    private MaterialButton[] goalButtons;
    private AppPreferences appPreferences;
    private ProfileDataSource profileDataSource;
    private int selectedGoalMinutes;
    @Nullable
    private String stagedAvatarPath;
    private int avatarStageGeneration;
    private boolean isSavingOrStaging;
    private boolean savedSuccessfully;
    @Nullable
    private Typeface interSemiBold;
    @Nullable
    private Typeface interMedium;

    private final ActivityResultLauncher<String> pickAvatarLauncher =
            registerForActivityResult(new ActivityResultContracts.GetContent(), this::onAvatarPicked);

    @NonNull
    @Override
    protected ActivityEditProfileBinding createBinding(@NonNull LayoutInflater inflater) {
        return ActivityEditProfileBinding.inflate(inflater);
    }

    @Override
    protected void initViews() {
        ActivityEditProfileBinding binding = getBinding();
        binding.getRoot().setBackground(AmbientAtmosphere.staticBackground(this, Variant.PROFILE));
        appPreferences = new AppPreferences(getApplicationContext());
        profileDataSource = DefaultProfileDataSource.create(getApplicationContext());
        goalButtons = new MaterialButton[]{
                binding.btnGoal15,
                binding.btnGoal30,
                binding.btnGoal45
        };
        interSemiBold = ResourcesCompat.getFont(this, R.font.inter_semibold);
        interMedium = ResourcesCompat.getFont(this, R.font.inter_medium);
        binding.headerEditProfile.applyTopBarInsets();
        SystemBarInsets.applyBottomAndImePadding(binding.scrollEditProfile);
        bindGoalButtonLabels();
    }

    @Override
    protected void initListeners() {
        ActivityEditProfileBinding binding = getBinding();
        View.OnClickListener dismissListener = v -> finish();
        binding.headerEditProfile.setOnBackClickListener(dismissListener);
        binding.btnCancelEdit.setOnClickListener(dismissListener);

        View.OnClickListener saveListener = v -> saveProfileChanges();
        binding.headerEditProfile.setOnTextActionClickListener(saveListener);
        binding.btnSaveChanges.setOnClickListener(saveListener);

        binding.btnChangeAvatar.setOnClickListener(v -> pickAvatarLauncher.launch(MIME_TYPE_IMAGE));

        int[] options = AppPreferences.DAILY_GOAL_OPTIONS;
        for (int i = 0; i < goalButtons.length && i < options.length; i++) {
            final int minutes = options[i];
            goalButtons[i].setOnClickListener(v -> selectGoalMinutes(minutes));
        }

        binding.edtStudentEmail.addTextChangedListener(new SimpleTextWatcher() {
            @Override
            public void afterTextChanged(Editable s) {
                updateEmailVerifiedBadge(s == null ? "" : s.toString().trim());
            }
        });
    }

    @Override
    protected void loadData() {
        restoreOrLoadFormData(getInitialSavedInstanceState());
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt(STATE_SELECTED_GOAL, selectedGoalMinutes);
        outState.putString(STATE_STAGED_AVATAR_PATH, stagedAvatarPath);
    }

    @Override
    protected void onDestroy() {
        avatarStageGeneration++;
        if (!savedSuccessfully && !isChangingConfigurations()) {
            ProfileAvatarStorage.discardStagingFileAsync(stagedAvatarPath);
        }
        super.onDestroy();
    }

    private void bindGoalButtonLabels() {
        int[] options = AppPreferences.DAILY_GOAL_OPTIONS;
        for (int i = 0; i < goalButtons.length && i < options.length; i++) {
            goalButtons[i].setText(getString(R.string.profile_goal_minutes_format, options[i]));
        }
    }

    private void restoreOrLoadFormData(@Nullable Bundle savedInstanceState) {
        ProfileAccountMode accountMode = profileDataSource.getAccountMode();
        getBinding().edtStudentEmail.setEnabled(accountMode.canEditEmail());

        String defaultSchoolMajor = getString(R.string.profile_default_school_major);
        String savedSchoolMajor = appPreferences.getProfileSchoolMajor(
                accountMode == ProfileAccountMode.LOCAL_ONLY ? defaultSchoolMajor : "");

        if (savedInstanceState == null) {
            populateInitialFields(accountMode, savedSchoolMajor);
        } else {
            restoreSavedState(savedInstanceState);
        }

        updateStudentMeta(savedSchoolMajor);
        updateEmailVerifiedBadge(FormValidator.getTrimmedText(getBinding().edtStudentEmail));
        bindAvatarPreview();
        renderGoalButtons();
    }

    private void populateInitialFields(
            @NonNull ProfileAccountMode accountMode,
            @NonNull String savedSchoolMajor
    ) {
        ActivityEditProfileBinding binding = getBinding();
        binding.edtFullName.setText(
                appPreferences.getProfileName(getString(R.string.profile_default_name)));
        binding.edtStudentEmail.setText(
                appPreferences.getProfileEmail(getString(R.string.profile_default_email)));
        binding.edtSchoolMajor.setText(savedSchoolMajor);
        selectedGoalMinutes = appPreferences.getDailyGoalMinutes();
        stagedAvatarPath = null;
        fetchRemoteProfileIfNeeded(accountMode);
    }

    private void fetchRemoteProfileIfNeeded(@NonNull ProfileAccountMode accountMode) {
        if (accountMode == ProfileAccountMode.LOCAL_ONLY) {
            return;
        }
        profileDataSource.fetchRemoteProfile(new ProfileDataSource.ResultCallback<UserProfileDto>() {
            @Override
            public void onSuccess(@NonNull UserProfileDto profile) {
                if (!isActivityActive()) {
                    return;
                }
                applyRemoteProfile(profile);
            }

            @Override
            public void onError() {
                // Keep cached form values editable if the remote refresh fails.
            }
        });
    }

    private void applyRemoteProfile(@NonNull UserProfileDto profile) {
        ActivityEditProfileBinding binding = getBinding();
        binding.edtFullName.setText(profile.fullName);
        if (profile.email != null) {
            binding.edtStudentEmail.setText(profile.email);
        }
        String affiliation = ProfileDisplayHelper.combineAffiliation(
                profile.university, profile.major);
        binding.edtSchoolMajor.setText(affiliation);
        updateStudentMeta(affiliation);
    }

    private void restoreSavedState(@NonNull Bundle savedInstanceState) {
        selectedGoalMinutes = AppPreferences.normalizeDailyGoalMinutes(
                savedInstanceState.getInt(STATE_SELECTED_GOAL, appPreferences.getDailyGoalMinutes()));
        stagedAvatarPath = savedInstanceState.getString(STATE_STAGED_AVATAR_PATH);
    }

    private void bindAvatarPreview() {
        String previewAvatarPath = stagedAvatarPath != null
                ? stagedAvatarPath
                : appPreferences.getProfileAvatarPath();
        ProfileAvatarStorage.bindAvatarAsync(
                getBinding().ivEditAvatar,
                previewAvatarPath,
                R.drawable.img_avatar_student
        );
    }

    private void updateStudentMeta(@NonNull String schoolMajor) {
        ActivityEditProfileBinding binding = getBinding();
        String defaultSchoolMajor = getString(R.string.profile_default_school_major);
        if (defaultSchoolMajor.equals(schoolMajor)) {
            binding.tvEditStudentMeta.setText(R.string.profile_edit_student_meta);
        } else {
            binding.tvEditStudentMeta.setText(ProfileDisplayHelper.formatCompactAffiliation(
                    schoolMajor, getString(R.string.profile_affiliation_missing)));
        }
    }

    private void updateEmailVerifiedBadge(@NonNull String currentEmail) {
        String defaultEmail = getString(R.string.profile_default_email);
        boolean isVerifiedSample = defaultEmail.equalsIgnoreCase(currentEmail);
        getBinding().badgeEmailVerified.setVisibility(isVerifiedSample ? View.VISIBLE : View.GONE);
    }

    private void onAvatarPicked(@Nullable Uri uri) {
        if (uri == null) {
            return;
        }
        setSaveEnabled(false);
        final int requestGeneration = ++avatarStageGeneration;
        ProfileAvatarStorage.stageAvatarAsync(this, uri, new ProfileAvatarStorage.Callback() {
            @Override
            public void onSuccess(@NonNull String savedPath) {
                onAvatarStaged(savedPath, requestGeneration);
            }

            @Override
            public void onError() {
                onAvatarStageFailed(requestGeneration);
            }
        });
    }

    private void onAvatarStaged(@NonNull String newStagedPath, int requestGeneration) {
        if (!isActivityActive() || requestGeneration != avatarStageGeneration) {
            ProfileAvatarStorage.discardStagingFileAsync(newStagedPath);
            return;
        }
        ProfileAvatarStorage.discardStagingFileAsync(stagedAvatarPath);
        stagedAvatarPath = newStagedPath;
        setSaveEnabled(true);
        ProfileAvatarStorage.bindAvatarAsync(
                getBinding().ivEditAvatar,
                stagedAvatarPath,
                R.drawable.img_avatar_student
        );
        showSnackbar(R.string.profile_edit_avatar_updated);
    }

    private void onAvatarStageFailed(int requestGeneration) {
        if (!isActivityActive() || requestGeneration != avatarStageGeneration) {
            return;
        }
        setSaveEnabled(true);
        showSnackbar(R.string.profile_edit_avatar_error);
    }

    private void selectGoalMinutes(int minutes) {
        selectedGoalMinutes = minutes;
        renderGoalButtons();
    }

    private void renderGoalButtons() {
        int[] options = AppPreferences.DAILY_GOAL_OPTIONS;
        for (int i = 0; i < goalButtons.length && i < options.length; i++) {
            styleGoalButton(goalButtons[i], selectedGoalMinutes == options[i]);
        }
    }

    private void styleGoalButton(@NonNull MaterialButton button, boolean selected) {
        int backgroundColor = ContextCompat.getColor(
                this, selected ? R.color.color_primary_deep : R.color.home_surface_chip);
        int textColor = ContextCompat.getColor(
                this, selected ? R.color.color_on_primary : R.color.home_text_slate);
        button.setBackgroundTintList(ColorStateList.valueOf(backgroundColor));
        button.setTextColor(textColor);
        button.setTypeface(selected ? interSemiBold : interMedium);
        button.setElevation(selected ? getResources().getDisplayMetrics().density : 0f);
    }

    private void saveProfileChanges() {
        if (isSavingOrStaging) {
            return;
        }
        clearErrors();
        ProfileEditDraft draft = readFormDraft();
        ValidationError validationError = ProfileFormValidator.validate(draft);
        if (validationError != null) {
            showValidationError(validationError);
            return;
        }

        setSaveEnabled(false);
        profileDataSource.saveRemoteProfile(draft, new ProfileDataSource.SaveCallback() {
            @Override
            public void onSuccess() {
                if (!isActivityActive()) {
                    return;
                }
                commitAvatarAndFinishSave(draft);
            }

            @Override
            public void onError(@Nullable @StringRes Integer detailErrorResId) {
                if (!isActivityActive()) {
                    return;
                }
                setSaveEnabled(true);
                showSaveError(detailErrorResId);
            }
        });
    }

    @NonNull
    private ProfileEditDraft readFormDraft() {
        ActivityEditProfileBinding binding = getBinding();
        return new ProfileEditDraft(
                FormValidator.getTrimmedText(binding.edtFullName),
                FormValidator.getTrimmedText(binding.edtStudentEmail),
                FormValidator.getTrimmedText(binding.edtSchoolMajor),
                selectedGoalMinutes
        );
    }

    private void commitAvatarAndFinishSave(@NonNull ProfileEditDraft draft) {
        if (stagedAvatarPath == null) {
            finishLocalProfileSave(draft, null);
            return;
        }
        String previousCommittedPath = appPreferences.getProfileAvatarPath();
        ProfileAvatarStorage.commitStagedAvatarAsync(
                this,
                stagedAvatarPath,
                previousCommittedPath,
                new ProfileAvatarStorage.Callback() {
                    @Override
                    public void onSuccess(@NonNull String committedPath) {
                        if (!isActivityActive()) {
                            return;
                        }
                        stagedAvatarPath = null;
                        finishLocalProfileSave(draft, committedPath);
                    }

                    @Override
                    public void onError() {
                        if (!isActivityActive()) {
                            return;
                        }
                        setSaveEnabled(true);
                        showSnackbar(R.string.profile_edit_avatar_error);
                    }
                }
        );
    }

    private void finishLocalProfileSave(
            @NonNull ProfileEditDraft draft,
            @Nullable String committedAvatarPath
    ) {
        profileDataSource.saveLocalProfile(draft, committedAvatarPath);
        savedSuccessfully = true;
        setResult(RESULT_OK);
        finish();
    }

    private void showSaveError(@Nullable @StringRes Integer detailErrorResId) {
        String message = detailErrorResId == null
                ? getString(R.string.profile_save_failed)
                : getString(R.string.profile_save_failed) + " " + getString(detailErrorResId);
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }

    private void showValidationError(@NonNull ValidationError error) {
        ActivityEditProfileBinding binding = getBinding();
        switch (error.getField()) {
            case FULL_NAME:
                showFieldError(binding.tvFullNameError, binding.edtFullName, error.getMessageResId());
                break;
            case EMAIL:
                showFieldError(
                        binding.tvStudentEmailError, binding.edtStudentEmail, error.getMessageResId());
                break;
            case SCHOOL_MAJOR:
                showFieldError(
                        binding.tvSchoolMajorError, binding.edtSchoolMajor, error.getMessageResId());
                break;
        }
    }

    private void setSaveEnabled(boolean enabled) {
        isSavingOrStaging = !enabled;
        ActivityEditProfileBinding binding = getBinding();
        binding.headerEditProfile.setTextActionEnabled(enabled);
        binding.btnSaveChanges.setEnabled(enabled);
    }

    private void clearErrors() {
        ActivityEditProfileBinding binding = getBinding();
        binding.tvFullNameError.setVisibility(View.GONE);
        binding.tvStudentEmailError.setVisibility(View.GONE);
        binding.tvSchoolMajorError.setVisibility(View.GONE);
    }

    private void showFieldError(
            @NonNull TextView errorView,
            @NonNull EditText inputView,
            @StringRes int errorMessageResId
    ) {
        errorView.setText(errorMessageResId);
        errorView.setVisibility(View.VISIBLE);
        inputView.requestFocus();
    }

    private void showSnackbar(@StringRes int messageResId) {
        Snackbar.make(getBinding().rootEditProfile, messageResId, Snackbar.LENGTH_SHORT).show();
    }

    private boolean isActivityActive() {
        return !isFinishing() && !isDestroyed();
    }
}
