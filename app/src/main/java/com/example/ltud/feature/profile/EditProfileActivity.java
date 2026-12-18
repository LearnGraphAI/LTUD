package com.example.ltud.feature.profile;

import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextUtils;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.content.res.ResourcesCompat;

import android.widget.Toast;

import com.example.ltud.R;
import com.example.ltud.core.components.AppHeaderView;
import com.example.ltud.core.preferences.AppPreferences;
import com.example.ltud.core.ui.FormValidator;
import com.example.ltud.core.ui.SimpleTextWatcher;
import com.example.ltud.core.ui.SystemBarInsets;
import com.example.ltud.data.repository.AuthRepository;
import com.example.ltud.data.repository.ProfileRepository;
import com.example.ltud.feature.auth.AuthErrorText;
import com.example.ltud.feature.auth.AuthFormValidator;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.imageview.ShapeableImageView;
import com.google.android.material.snackbar.Snackbar;

public class EditProfileActivity extends AppCompatActivity {
    private static final String STATE_SELECTED_GOAL = "selected_goal_minutes";
    private static final String STATE_STAGED_AVATAR_PATH = "staged_avatar_path";

    private View rootEditProfile;
    private AppHeaderView headerEditProfile;
    private View scrollEditProfile;
    private View btnChangeAvatar;
    private ShapeableImageView ivEditAvatar;
    private TextView tvEditStudentMeta;
    private EditText edtFullName;
    private TextView tvFullNameError;
    private EditText edtStudentEmail;
    private View badgeEmailVerified;
    private TextView tvStudentEmailError;
    private EditText edtSchoolMajor;
    private TextView tvSchoolMajorError;
    private MaterialButton[] goalButtons;
    private MaterialButton btnSaveChanges;
    private View btnCancelEdit;

    private AppPreferences appPreferences;
    private AuthRepository authRepository;
    private ProfileRepository profileRepository;
    private int selectedGoalMinutes;
    @Nullable
    private String stagedAvatarPath;
    private boolean isSavingOrStaging;
    private boolean savedSuccessfully;
    private Typeface interSemiBold;
    private Typeface interMedium;

    private final ActivityResultLauncher<String> pickAvatarLauncher =
            registerForActivityResult(new ActivityResultContracts.GetContent(), this::onAvatarPicked);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_edit_profile);
        appPreferences = new AppPreferences(getApplicationContext());
        authRepository = AuthRepository.get(getApplicationContext());
        profileRepository = new ProfileRepository(getApplicationContext());
        initViews();
        headerEditProfile.applyTopBarInsets();
        SystemBarInsets.applyBottomAndImePadding(scrollEditProfile);
        setupData(savedInstanceState);
        setupListeners();
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt(STATE_SELECTED_GOAL, selectedGoalMinutes);
        outState.putString(STATE_STAGED_AVATAR_PATH, stagedAvatarPath);
    }

    @Override
    protected void onDestroy() {
        if (!savedSuccessfully && !isChangingConfigurations()) {
            ProfileAvatarStorage.discardStagingFileAsync(stagedAvatarPath);
        }
        super.onDestroy();
    }

    private void initViews() {
        rootEditProfile = findViewById(R.id.rootEditProfile);
        headerEditProfile = findViewById(R.id.headerEditProfile);
        scrollEditProfile = findViewById(R.id.scrollEditProfile);
        btnChangeAvatar = findViewById(R.id.btnChangeAvatar);
        ivEditAvatar = findViewById(R.id.ivEditAvatar);
        tvEditStudentMeta = findViewById(R.id.tvEditStudentMeta);
        edtFullName = findViewById(R.id.edtFullName);
        tvFullNameError = findViewById(R.id.tvFullNameError);
        edtStudentEmail = findViewById(R.id.edtStudentEmail);
        badgeEmailVerified = findViewById(R.id.badgeEmailVerified);
        tvStudentEmailError = findViewById(R.id.tvStudentEmailError);
        edtSchoolMajor = findViewById(R.id.edtSchoolMajor);
        tvSchoolMajorError = findViewById(R.id.tvSchoolMajorError);
        goalButtons = new MaterialButton[]{
                findViewById(R.id.btnGoal15),
                findViewById(R.id.btnGoal30),
                findViewById(R.id.btnGoal45)
        };
        btnSaveChanges = findViewById(R.id.btnSaveChanges);
        btnCancelEdit = findViewById(R.id.btnCancelEdit);
        interSemiBold = ResourcesCompat.getFont(this, R.font.inter_semibold);
        interMedium = ResourcesCompat.getFont(this, R.font.inter_medium);
    }

    private void setupData(@Nullable Bundle savedInstanceState) {
        int[] options = AppPreferences.DAILY_GOAL_OPTIONS;
        for (int i = 0; i < goalButtons.length && i < options.length; i++) {
            goalButtons[i].setText(getString(R.string.profile_goal_minutes_format, options[i]));
        }

        boolean authenticated = !appPreferences.isGuestSelected() && authRepository.hasSession();
        edtStudentEmail.setEnabled(!authenticated && !appPreferences.isGuestSelected());
        String defaultSchoolMajor = getString(R.string.profile_default_school_major);
        String savedSchoolMajor = appPreferences.getProfileSchoolMajor(defaultSchoolMajor);
        if (savedInstanceState == null) {
            edtFullName.setText(
                    appPreferences.getProfileName(getString(R.string.profile_default_name)));
            edtStudentEmail.setText(
                    appPreferences.getProfileEmail(getString(R.string.profile_default_email)));
            edtSchoolMajor.setText(savedSchoolMajor);
            if (authenticated) {
                profileRepository.fetchProfile(result -> {
                    if (isFinishing() || isDestroyed() || !result.isSuccess()
                            || result.value == null) {
                        return;
                    }
                    edtFullName.setText(result.value.fullName);
                    if (result.value.email != null) {
                        edtStudentEmail.setText(result.value.email);
                    }
                    String combined = combineAffiliation(
                            result.value.university, result.value.major);
                    edtSchoolMajor.setText(combined.isEmpty() ? defaultSchoolMajor : combined);
                });
            }
            selectedGoalMinutes = appPreferences.getDailyGoalMinutes();
            stagedAvatarPath = null;
        } else {
            selectedGoalMinutes = AppPreferences.normalizeDailyGoalMinutes(
                    savedInstanceState.getInt(STATE_SELECTED_GOAL, appPreferences.getDailyGoalMinutes()));
            stagedAvatarPath = savedInstanceState.getString(STATE_STAGED_AVATAR_PATH);
        }
        if (appPreferences.isGuestSelected() && savedInstanceState == null) {
            profileRepository.fetchGuestProfile(result -> {
                if (isFinishing() || isDestroyed() || !result.isSuccess() || result.value == null) return;
                edtFullName.setText(result.value.fullName);
                String affiliation = combineAffiliation(result.value.university, result.value.major);
                edtSchoolMajor.setText(affiliation);
            });
        }

        updateStudentMeta(savedSchoolMajor);
        updateEmailVerifiedBadge(FormValidator.getTrimmedText(edtStudentEmail));

        String previewAvatarPath = stagedAvatarPath != null
                ? stagedAvatarPath
                : appPreferences.getProfileAvatarPath();
        ProfileAvatarStorage.bindAvatarAsync(
                ivEditAvatar,
                previewAvatarPath,
                R.drawable.img_avatar_student
        );
        renderGoalButtons();
    }

    private void setupListeners() {
        View.OnClickListener dismissListener = v -> finish();
        headerEditProfile.setOnBackClickListener(dismissListener);
        btnCancelEdit.setOnClickListener(dismissListener);

        View.OnClickListener saveListener = v -> saveProfileChanges();
        headerEditProfile.setOnTextActionClickListener(saveListener);
        btnSaveChanges.setOnClickListener(saveListener);

        btnChangeAvatar.setOnClickListener(v -> pickAvatarLauncher.launch("image/*"));

        int[] options = AppPreferences.DAILY_GOAL_OPTIONS;
        for (int i = 0; i < goalButtons.length && i < options.length; i++) {
            final int minutes = options[i];
            goalButtons[i].setOnClickListener(v -> selectGoalMinutes(minutes));
        }

        edtStudentEmail.addTextChangedListener(new SimpleTextWatcher() {
            @Override
            public void afterTextChanged(Editable s) {
                updateEmailVerifiedBadge(s == null ? "" : s.toString().trim());
            }
        });
    }

    private void updateStudentMeta(@NonNull String schoolMajor) {
        String defaultSchoolMajor = getString(R.string.profile_default_school_major);
        if (defaultSchoolMajor.equals(schoolMajor)) {
            tvEditStudentMeta.setText(R.string.profile_edit_student_meta);
        } else {
            tvEditStudentMeta.setText(ProfileDisplayHelper.formatCompactAffiliation(
                    schoolMajor, getString(R.string.profile_affiliation_missing)));
        }
    }

    private void updateEmailVerifiedBadge(@NonNull String currentEmail) {
        String defaultEmail = getString(R.string.profile_default_email);
        boolean isVerifiedSample = defaultEmail.equalsIgnoreCase(currentEmail);
        badgeEmailVerified.setVisibility(isVerifiedSample ? View.VISIBLE : View.GONE);
    }

    private void onAvatarPicked(@Nullable Uri uri) {
        if (uri == null) {
            return;
        }
        setSaveEnabled(false);
        String previousStagedPath = stagedAvatarPath;
        ProfileAvatarStorage.stageAvatarAsync(this, uri, new ProfileAvatarStorage.Callback() {
            @Override
            public void onSuccess(@NonNull String savedPath) {
                onAvatarStaged(savedPath, previousStagedPath);
            }

            @Override
            public void onError() {
                onAvatarStageFailed();
            }
        });
    }

    private void onAvatarStaged(@NonNull String newStagedPath, @Nullable String previousStagedPath) {
        if (isFinishing() || isDestroyed()) {
            ProfileAvatarStorage.discardStagingFileAsync(newStagedPath);
            return;
        }
        ProfileAvatarStorage.discardStagingFileAsync(previousStagedPath);
        stagedAvatarPath = newStagedPath;
        setSaveEnabled(true);
        ProfileAvatarStorage.bindAvatarAsync(
                ivEditAvatar,
                stagedAvatarPath,
                R.drawable.img_avatar_student
        );
        Snackbar.make(rootEditProfile, R.string.profile_edit_avatar_updated,
                Snackbar.LENGTH_SHORT).show();
    }

    private void onAvatarStageFailed() {
        if (isFinishing() || isDestroyed()) {
            return;
        }
        setSaveEnabled(true);
        Snackbar.make(rootEditProfile, R.string.profile_edit_avatar_error,
                Snackbar.LENGTH_SHORT).show();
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
        String fullName = FormValidator.getTrimmedText(edtFullName);
        String email = FormValidator.getTrimmedText(edtStudentEmail);
        String schoolMajor = FormValidator.getTrimmedText(edtSchoolMajor);

        if (TextUtils.isEmpty(fullName)) {
            showFieldError(tvFullNameError, edtFullName, R.string.auth_error_name_required);
            return;
        }
        Integer emailError = AuthFormValidator.validateEmail(email);
        if (emailError != null) {
            showFieldError(tvStudentEmailError, edtStudentEmail, emailError);
            return;
        }
        if (TextUtils.isEmpty(schoolMajor)) {
            showFieldError(tvSchoolMajorError, edtSchoolMajor,
                    R.string.profile_edit_error_school_required);
            return;
        }

        if (stagedAvatarPath == null) {
            completeProfileSave(fullName, email, schoolMajor, null);
            return;
        }

        setSaveEnabled(false);
        String previousCommittedPath = appPreferences.getProfileAvatarPath();
        ProfileAvatarStorage.commitStagedAvatarAsync(
                this,
                stagedAvatarPath,
                previousCommittedPath,
                new ProfileAvatarStorage.Callback() {
                    @Override
                    public void onSuccess(@NonNull String committedPath) {
                        if (isFinishing() || isDestroyed()) {
                            return;
                        }
                        stagedAvatarPath = null;
                        completeProfileSave(fullName, email, schoolMajor, committedPath);
                    }

                    @Override
                    public void onError() {
                        if (isFinishing() || isDestroyed()) {
                            return;
                        }
                        setSaveEnabled(true);
                        Snackbar.make(rootEditProfile, R.string.profile_edit_avatar_error,
                                Snackbar.LENGTH_SHORT).show();
                    }
                }
        );
    }

    private void completeProfileSave(
            @NonNull String fullName,
            @NonNull String email,
            @NonNull String schoolMajor,
            @Nullable String committedAvatarPath
    ) {
        if (appPreferences.isGuestSelected()) {
            String[] parts = splitAffiliation(schoolMajor);
            profileRepository.updateGuestProfile(fullName, parts[0], parts[1], result -> {
                if (isFinishing() || isDestroyed()) return;
                if (result.isSuccess()) finishLocalProfileSave(fullName, email, schoolMajor, committedAvatarPath);
                else {
                    setSaveEnabled(true);
                    Toast.makeText(this, R.string.profile_save_failed, Toast.LENGTH_LONG).show();
                }
            });
            return;
        }
        if (!authRepository.hasSession()) {
            finishLocalProfileSave(fullName, email, schoolMajor, committedAvatarPath);
            return;
        }
        String[] parts = splitAffiliation(schoolMajor);
        profileRepository.updateProfile(
                fullName,
                parts[0],
                parts[1],
                appPreferences.getProfileAvatarUrl(),
                result -> {
                    if (isFinishing() || isDestroyed()) {
                        return;
                    }
                    if (result.isSuccess()) {
                        finishLocalProfileSave(fullName, email, schoolMajor, committedAvatarPath);
                        return;
                    }
                    setSaveEnabled(true);
                    Toast.makeText(
                            this,
                            getString(R.string.profile_save_failed) + " "
                                    + getString(AuthErrorText.forResult(result)),
                            Toast.LENGTH_LONG
                    ).show();
                }
        );
    }

    private void finishLocalProfileSave(
            @NonNull String fullName,
            @NonNull String email,
            @NonNull String schoolMajor,
            @Nullable String committedAvatarPath
    ) {
        appPreferences.saveProfile(
                fullName,
                email,
                schoolMajor,
                selectedGoalMinutes,
                committedAvatarPath
        );
        savedSuccessfully = true;
        setResult(RESULT_OK);
        finish();
    }

    @NonNull
    private static String combineAffiliation(@Nullable String university, @Nullable String major) {
        String uni = university == null ? "" : university.trim();
        String maj = major == null ? "" : major.trim();
        if (!uni.isEmpty() && !maj.isEmpty()) {
            return uni + " - " + maj;
        }
        return !uni.isEmpty() ? uni : maj;
    }

    @NonNull
    private static String[] splitAffiliation(@NonNull String combined) {
        String trimmed = combined.trim();
        if (trimmed.isEmpty()) {
            return new String[]{null, null};
        }
        int separatorIndex = trimmed.indexOf(" - ");
        if (separatorIndex < 0) {
            return new String[]{trimmed, null};
        }
        String university = trimmed.substring(0, separatorIndex).trim();
        String major = trimmed.substring(separatorIndex + 3).trim();
        return new String[]{
                university.isEmpty() ? null : university,
                major.isEmpty() ? null : major
        };
    }

    private void setSaveEnabled(boolean enabled) {
        isSavingOrStaging = !enabled;
        headerEditProfile.setTextActionEnabled(enabled);
        btnSaveChanges.setEnabled(enabled);
    }

    private void clearErrors() {
        tvFullNameError.setVisibility(View.GONE);
        tvStudentEmailError.setVisibility(View.GONE);
        tvSchoolMajorError.setVisibility(View.GONE);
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
}
