package com.example.ltud.feature.profile;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.res.Configuration;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.StringRes;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SwitchCompat;

import com.example.ltud.R;
import com.example.ltud.core.components.AppHeaderView;
import com.example.ltud.core.preferences.AppPreferences;
import com.example.ltud.core.security.AuthSessionStore;
import com.example.ltud.data.repository.AnalyticsRepository;
import com.example.ltud.data.repository.AuthRepository;
import com.example.ltud.data.repository.ProfileRepository;
import com.example.ltud.feature.auth.AuthErrorText;
import android.widget.Toast;
import com.example.ltud.core.security.BiometricAuthHelper;
import com.example.ltud.core.ui.LocaleHelper;
import com.example.ltud.core.ui.ThemeModeHelper;
import com.example.ltud.feature.auth.LoginActivity;
import com.example.ltud.feature.home.BottomNavHelper;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.imageview.ShapeableImageView;
import com.google.android.material.snackbar.Snackbar;

public class ProfileActivity extends AppCompatActivity {
    private static final int SAMPLE_STREAK_DAYS = 14;
    private static final int SAMPLE_MASTERY_PERCENT = 78;
    private static final int SAMPLE_CONCEPTS_COUNT = 124;

    private View rootProfile;
    private AppHeaderView headerProfile;
    private ShapeableImageView ivProfileAvatar;
    private TextView tvProfileName;
    private TextView tvProfileSchoolMajor;
    private View btnEditProfile;
    private TextView tvProfileStreakValue;
    private TextView tvProfileMasteryValue;
    private TextView tvProfileConceptsValue;
    private View rowDailyGoal;
    private TextView tvDailyGoalBadge;
    private View rowSpacedRepetition;
    private SwitchCompat switchSpacedRepetition;
    private View rowSocraticAi;
    private SwitchCompat switchSocraticAi;
    private View rowDarkMode;
    private SwitchCompat switchDarkMode;
    private View rowLanguage;
    private TextView tvLanguageBadge;
    private View rowBiometricLogin;
    private SwitchCompat switchBiometricLogin;
    private View rowOfflineSync;
    private View rowLogout;
    private BottomNavigationView bottomNav;

    private AppPreferences appPreferences;
    private AuthSessionStore authSessionStore;
    private AuthRepository authRepository;
    private ProfileRepository profileRepository;
    private AnalyticsRepository analyticsRepository;
    private int currentStreakDays = SAMPLE_STREAK_DAYS;
    private int currentMasteryPercent = SAMPLE_MASTERY_PERCENT;
    private int currentConceptsCount = SAMPLE_CONCEPTS_COUNT;
    private boolean suppressSwitchCallbacks;
    private boolean remoteStatsLoaded;

    private final ActivityResultLauncher<Intent> editProfileLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == RESULT_OK) {
                    renderProfileHeader();
                    renderDailyGoalBadge();
                    showFeedback(R.string.profile_updated_message);
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_profile);
        appPreferences = new AppPreferences(getApplicationContext());
        authSessionStore = new AuthSessionStore(getApplicationContext());
        authRepository = AuthRepository.get(getApplicationContext());
        profileRepository = new ProfileRepository(getApplicationContext());
        analyticsRepository = new AnalyticsRepository(getApplicationContext());
        initViews();
        headerProfile.applyTopBarInsets();
        setupData();
        setupListeners();
    }

    @Override
    protected void onResume() {
        super.onResume();
        renderProfileHeader();
        syncRemoteProfileAndStats();
    }

    private void initViews() {
        rootProfile = findViewById(R.id.rootProfile);
        headerProfile = findViewById(R.id.headerProfile);
        ivProfileAvatar = findViewById(R.id.ivProfileAvatar);
        tvProfileName = findViewById(R.id.tvProfileName);
        tvProfileSchoolMajor = findViewById(R.id.tvProfileSchoolMajor);
        btnEditProfile = findViewById(R.id.btnEditProfile);
        tvProfileStreakValue = findViewById(R.id.tvProfileStreakValue);
        tvProfileMasteryValue = findViewById(R.id.tvProfileMasteryValue);
        tvProfileConceptsValue = findViewById(R.id.tvProfileConceptsValue);
        rowDailyGoal = findViewById(R.id.rowDailyGoal);
        tvDailyGoalBadge = findViewById(R.id.tvDailyGoalBadge);
        rowSpacedRepetition = findViewById(R.id.rowSpacedRepetition);
        switchSpacedRepetition = findViewById(R.id.switchSpacedRepetition);
        rowSocraticAi = findViewById(R.id.rowSocraticAi);
        switchSocraticAi = findViewById(R.id.switchSocraticAi);
        rowDarkMode = findViewById(R.id.rowDarkMode);
        switchDarkMode = findViewById(R.id.switchDarkMode);
        rowLanguage = findViewById(R.id.rowLanguage);
        tvLanguageBadge = findViewById(R.id.tvLanguageBadge);
        rowBiometricLogin = findViewById(R.id.rowBiometricLogin);
        switchBiometricLogin = findViewById(R.id.switchBiometricLogin);
        rowOfflineSync = findViewById(R.id.rowOfflineSync);
        rowLogout = findViewById(R.id.rowLogout);
        bottomNav = findViewById(R.id.bottomNavigation);
    }

    private void setupData() {
        renderProfileHeader();
        renderDailyGoalBadge();
        renderLanguageBadge();
        renderSettings();
    }

    private void renderProfileHeader() {
        String name = appPreferences.getProfileName(getString(R.string.profile_default_name));
        tvProfileName.setText(name);
        tvProfileSchoolMajor.setText(loadCompactAffiliation());
        ProfileAvatarStorage.bindAvatarAsync(
                ivProfileAvatar,
                appPreferences.getProfileAvatarPath(),
                R.drawable.img_avatar_student
        );

        if (!appPreferences.isGuestSelected() && !remoteStatsLoaded) {
            tvProfileStreakValue.setText(R.string.remote_data_pending);
            tvProfileMasteryValue.setText(R.string.remote_data_pending);
            tvProfileConceptsValue.setText(R.string.remote_data_pending);
            return;
        }
        tvProfileStreakValue.setText(getResources().getQuantityString(
                R.plurals.profile_stat_streak_days, currentStreakDays, currentStreakDays));
        tvProfileMasteryValue.setText(
                getString(R.string.profile_stat_mastery_value, currentMasteryPercent));
        tvProfileConceptsValue.setText(
                getString(R.string.profile_stat_concepts_value, currentConceptsCount));
    }

    private void syncRemoteProfileAndStats() {
        if (appPreferences.isGuestSelected()) {
            profileRepository.fetchGuestProfile(result -> {
                if (isFinishing() || isDestroyed()) return;
                if (result.isSuccess()) renderProfileHeader();
                else Toast.makeText(this, R.string.profile_load_failed, Toast.LENGTH_SHORT).show();
            });
            return;
        }
        if (!authRepository.hasSession()) {
            return;
        }
        profileRepository.fetchProfile(result -> {
            if (isFinishing() || isDestroyed()) {
                return;
            }
            if (result.isSuccess()) {
                renderProfileHeader();
            } else {
                Toast.makeText(this, R.string.profile_load_failed, Toast.LENGTH_SHORT).show();
            }
        });
        analyticsRepository.fetchOverview(null, result -> {
            if (isFinishing() || isDestroyed() || !result.isSuccess() || result.value == null) {
                return;
            }
            remoteStatsLoaded = true;
            currentStreakDays = result.value.currentStreakDays;
            currentMasteryPercent = (int) Math.round(result.value.averageRetentionPercent);
            currentConceptsCount = result.value.reviewedConceptsCount;
            renderProfileHeader();
        });
    }

    private void renderDailyGoalBadge() {
        tvDailyGoalBadge.setText(
                getString(R.string.profile_goal_minutes_format, appPreferences.getDailyGoalMinutes()));
    }

    private void renderLanguageBadge() {
        boolean isEnglish = AppPreferences.LANGUAGE_EN.equals(appPreferences.getLanguageTag());
        tvLanguageBadge.setText(isEnglish
                ? R.string.profile_language_en
                : R.string.profile_language_vi);
    }

    private void renderSettings() {
        suppressSwitchCallbacks = true;
        switchSpacedRepetition.setChecked(appPreferences.isSpacedRepetitionReminderEnabled());
        switchSocraticAi.setChecked(appPreferences.isSocraticAiEnabled());
        switchDarkMode.setChecked(resolveCurrentDarkModeState());
        switchBiometricLogin.setChecked(
                authSessionStore.isBiometricLoginEnabled() && authSessionStore.hasBoundCredential());
        suppressSwitchCallbacks = false;
    }

    @NonNull
    private String loadCompactAffiliation() {
        String schoolMajor = appPreferences.getProfileSchoolMajor(
                appPreferences.isGuestSelected() ? "" : getString(R.string.profile_default_school_major));
        return ProfileDisplayHelper.formatCompactAffiliation(
                schoolMajor, getString(R.string.profile_affiliation_missing));
    }

    private void setupListeners() {
        headerProfile.setOnActionClickListener(v -> shareProfileSummary());
        btnEditProfile.setOnClickListener(v ->
                editProfileLauncher.launch(new Intent(this, EditProfileActivity.class)));
        rowDailyGoal.setOnClickListener(v -> showDailyGoalPicker());

        rowSpacedRepetition.setOnClickListener(v -> switchSpacedRepetition.toggle());
        switchSpacedRepetition.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (!suppressSwitchCallbacks) {
                appPreferences.setSpacedRepetitionReminderEnabled(isChecked);
            }
        });

        rowSocraticAi.setOnClickListener(v -> switchSocraticAi.toggle());
        switchSocraticAi.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (!suppressSwitchCallbacks) {
                appPreferences.setSocraticAiEnabled(isChecked);
            }
        });

        rowDarkMode.setOnClickListener(v -> switchDarkMode.toggle());
        switchDarkMode.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (suppressSwitchCallbacks) {
                return;
            }
            appPreferences.setDarkModeEnabled(isChecked);
            ThemeModeHelper.applyThemeMode(isChecked);
        });

        rowLanguage.setOnClickListener(v -> showLanguagePicker());
        rowBiometricLogin.setOnClickListener(v -> switchBiometricLogin.toggle());
        switchBiometricLogin.setOnCheckedChangeListener((buttonView, isChecked) ->
                handleBiometricToggle(isChecked));

        rowOfflineSync.setOnClickListener(v -> showFeedback(R.string.profile_offline_sync_message));
        rowLogout.setOnClickListener(v -> showLogoutConfirmationDialog());

        BottomNavHelper.bindProfileActivity(this, bottomNav);
    }

    private boolean resolveCurrentDarkModeState() {
        if (appPreferences.hasDarkModePreference()) {
            return appPreferences.isDarkModeEnabled();
        }
        int nightFlags = getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
        return nightFlags == Configuration.UI_MODE_NIGHT_YES;
    }

    private void showDailyGoalPicker() {
        int[] options = AppPreferences.DAILY_GOAL_OPTIONS;
        String[] labels = new String[options.length];
        int currentMinutes = appPreferences.getDailyGoalMinutes();
        int checkedIndex = 0;
        for (int i = 0; i < options.length; i++) {
            labels[i] = getString(R.string.profile_goal_minutes_format, options[i]);
            if (options[i] == currentMinutes) {
                checkedIndex = i;
            }
        }

        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.profile_goal_picker_title)
                .setSingleChoiceItems(labels, checkedIndex, (dialog, which) -> {
                    int selectedMinutes = options[which];
                    appPreferences.setDailyGoalMinutes(selectedMinutes);
                    renderDailyGoalBadge();
                    dialog.dismiss();
                })
                .show();
    }

    private void shareProfileSummary() {
        String name = appPreferences.getProfileName(getString(R.string.profile_default_name));
        String streakText = getResources().getQuantityString(
                R.plurals.profile_stat_streak_days, currentStreakDays, currentStreakDays);
        String summary = getString(
                R.string.profile_share_text_format,
                name,
                loadCompactAffiliation(),
                streakText,
                currentMasteryPercent,
                currentConceptsCount
        );

        Intent sendIntent = new Intent(Intent.ACTION_SEND);
        sendIntent.setType("text/plain");
        sendIntent.putExtra(Intent.EXTRA_SUBJECT, getString(R.string.profile_share_subject));
        sendIntent.putExtra(Intent.EXTRA_TEXT, summary);
        try {
            startActivity(Intent.createChooser(sendIntent, getString(R.string.profile_share_cd)));
        } catch (ActivityNotFoundException e) {
            showFeedback(R.string.profile_share_unavailable);
        }
    }

    private void showLogoutConfirmationDialog() {
        MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.profile_logout_confirm_title)
                .setMessage(R.string.profile_logout_confirm_message)
                .setNegativeButton(R.string.profile_logout_cancel_action, null)
                .setPositiveButton(R.string.profile_logout_confirm_action,
                        (dialog, which) -> performLogout());
        if (appPreferences.isGuestSelected()) {
            builder.setNeutralButton(R.string.profile_guest_delete_action,
                    (dialog, which) -> confirmGuestDeletion());
        }
        builder.show();
    }

    private void confirmGuestDeletion() {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.profile_guest_delete_action)
                .setMessage(R.string.profile_guest_delete_confirm)
                .setNegativeButton(R.string.profile_logout_cancel_action, null)
                .setPositiveButton(R.string.profile_guest_delete_action, (dialog, which) ->
                        profileRepository.deleteGuestProfile(result -> {
                            if (isFinishing() || isDestroyed()) return;
                            if (result.isSuccess()) {
                                appPreferences.clearGuestProfile();
                                renderProfileHeader();
                            } else Toast.makeText(this, R.string.profile_guest_delete_failed,
                                    Toast.LENGTH_LONG).show();
                        }))
                .show();
    }

    private void showLanguagePicker() {
        String[] tags = {AppPreferences.LANGUAGE_VI, AppPreferences.LANGUAGE_EN};
        String[] labels = {
                getString(R.string.profile_language_vi),
                getString(R.string.profile_language_en)
        };
        int checkedIndex = AppPreferences.LANGUAGE_EN.equals(appPreferences.getLanguageTag()) ? 1 : 0;
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.profile_language_picker_title)
                .setSingleChoiceItems(labels, checkedIndex, (dialog, which) -> {
                    String selectedTag = tags[which];
                    LocaleHelper.applyAndSaveLocale(appPreferences, selectedTag);
                    renderLanguageBadge();
                    dialog.dismiss();
                })
                .show();
    }

    private void handleBiometricToggle(boolean isChecked) {
        if (suppressSwitchCallbacks) {
            return;
        }
        if (!isChecked) {
            if (!authSessionStore.setBiometricLoginEnabled(false)) {
                suppressSwitchCallbacks = true;
                switchBiometricLogin.setChecked(true);
                suppressSwitchCallbacks = false;
                showFeedback(R.string.auth_biometric_unavailable);
            }
            return;
        }
        BiometricAuthHelper.Capability capability = BiometricAuthHelper.checkCapability(this);
        if (capability == BiometricAuthHelper.Capability.NOT_ENROLLED) {
            revertBiometricSwitch();
            showFeedback(R.string.profile_biometric_not_enrolled);
            return;
        }
        if (capability != BiometricAuthHelper.Capability.AVAILABLE) {
            revertBiometricSwitch();
            showFeedback(R.string.profile_biometric_unsupported);
            return;
        }
        if (appPreferences.isGuestSelected() || authSessionStore.getTokenPair() == null) {
            revertBiometricSwitch();
            showFeedback(R.string.profile_biometric_requires_account);
            return;
        }
        BiometricAuthHelper.authenticate(this, authSessionStore, true,
                getString(R.string.auth_biometric_prompt_title),
                getString(R.string.auth_biometric_prompt_subtitle),
                getString(R.string.auth_biometric_fallback),
                new BiometricAuthHelper.Callback() {
                    @Override public void onSuccess() { renderSettings(); }
                    @Override public void onNotEnrolled() { revertBiometricSwitch(); showFeedback(R.string.profile_biometric_not_enrolled); }
                    @Override public void onUnavailable(BiometricAuthHelper.Capability capability) { revertBiometricSwitch(); showFeedback(R.string.profile_biometric_unsupported); }
                    @Override public void onNoBoundCredential() { revertBiometricSwitch(); showFeedback(R.string.profile_biometric_requires_account); }
                    @Override public void onSetupFailure() { revertBiometricSwitch(); showFeedback(R.string.profile_biometric_setup_failed); }
                    @Override public void onCredentialInvalidated() { revertBiometricSwitch(); showFeedback(R.string.auth_biometric_invalidated); }
                    @Override public void onLockout(CharSequence message) { revertBiometricSwitch(); showFeedback(R.string.auth_biometric_lockout); }
                    @Override public void onCancelledOrFallback() { revertBiometricSwitch(); }
                    @Override public void onError(CharSequence message) { revertBiometricSwitch(); showFeedback(R.string.auth_biometric_unavailable); }
                });
    }

    private void revertBiometricSwitch() {
        suppressSwitchCallbacks = true;
        switchBiometricLogin.setChecked(false);
        suppressSwitchCallbacks = false;
    }

    private void performLogout() {
        AuthRepository repository = AuthRepository.get(getApplicationContext());
        if (appPreferences.isGuestSelected()) repository.signOutLocal();
        else repository.logout(result -> {
            if (!result.isSuccess()) Toast.makeText(getApplicationContext(),
                    R.string.auth_error_logout_remote, Toast.LENGTH_LONG).show();
        });
        Intent intent = new Intent(this, LoginActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    private void showFeedback(@StringRes int messageResId) {
        Snackbar.make(rootProfile, messageResId, Snackbar.LENGTH_SHORT)
                .setAnchorView(bottomNav)
                .show();
    }
}
