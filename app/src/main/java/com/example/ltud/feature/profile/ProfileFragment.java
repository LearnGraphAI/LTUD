package com.example.ltud.feature.profile;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.res.Configuration;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.appcompat.widget.SwitchCompat;
import androidx.lifecycle.ViewModelProvider;

import com.example.ltud.R;
import com.example.ltud.core.ui.AmbientAtmosphere;
import com.example.ltud.core.ui.LightPulse;
import com.example.ltud.core.base.BaseFragment;
import com.example.ltud.core.preferences.AppPreferences;
import com.example.ltud.core.ui.LocaleHelper;
import com.example.ltud.core.ui.ThemeModeHelper;
import com.example.ltud.databinding.FragmentProfileBinding;
import com.example.ltud.feature.review.ReviewReminderViewModel;
import com.example.ltud.core.state.UiState;
import com.example.ltud.feature.auth.LoginActivity;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;

import java.util.Objects;

/**
 * Profile & Settings tab displaying user summary metrics, preferences, biometric enrollment,
 * and logout actions.
 */
public final class ProfileFragment extends BaseFragment<FragmentProfileBinding> {
    private static final String SHARE_MIME_TYPE = "text/plain";

    @FunctionalInterface
    private interface SwitchToggleHandler {
        void onToggle(boolean isChecked);
    }

    @Nullable
    private AppPreferences appPreferences;
    private ReviewReminderViewModel reminders;
    @Nullable
    private ProfileDataSource profileDataSource;
    @Nullable
    private ProfileSyncLoader syncLoader;
    @Nullable
    private ProfileBiometricController biometricController;
    private boolean suppressSwitchCallbacks;

    private final ActivityResultLauncher<Intent> editProfileLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == Activity.RESULT_OK && isViewActive()) {
                    renderProfileHeader();
                    renderDailyGoalBadge();
                    showFeedback(R.string.profile_updated_message);
                }
            });

    private final ProfileSyncLoader.Listener syncListener = new ProfileSyncLoader.Listener() {
        @Override
        public void onProfileSynced() {
            if (isViewActive()) {
                renderProfileHeader();
            }
        }

        @Override
        public void onProfileSyncFailed() {
            if (isViewActive()) {
                Toast.makeText(requireContext(), R.string.profile_load_failed, Toast.LENGTH_SHORT)
                        .show();
            }
        }

        @Override
        public void onStatsUpdated(@NonNull ProfileStats stats) {
            if (isViewActive()) {
                renderStats(stats);
            }
        }
    };

    private final ProfileBiometricController.Listener biometricListener =
            new ProfileBiometricController.Listener() {
                @Override
                public void onEnabled() {
                    if (isViewActive()) {
                        renderSettings();
                    }
                }

                @Override
                public void onCancelled() {
                    if (isViewActive()) {
                        revertBiometricSwitch();
                    }
                }

                @Override
                public void onFailed(@StringRes int messageResId) {
                    if (isViewActive()) {
                        revertBiometricSwitch();
                        showFeedback(messageResId);
                    }
                }
            };

    public ProfileFragment() {
        super();
    }

    @Override
    public void onAttach(@NonNull Context context) {
        super.onAttach(context);
        if (profileDataSource == null) {
            Context appContext = context.getApplicationContext();
            appPreferences = new AppPreferences(appContext);
            profileDataSource = DefaultProfileDataSource.create(appContext);
            syncLoader = new ProfileSyncLoader(profileDataSource);
            biometricController = ProfileBiometricController.create(appContext);
        }
    }

    @NonNull
    @Override
    protected FragmentProfileBinding createBinding(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container
    ) {
        return FragmentProfileBinding.inflate(inflater, container, false);
    }

    @Override
    protected void initListeners() {
        FragmentProfileBinding binding = getBinding();
        binding.personalHeaderContent.setBackground(AmbientAtmosphere.staticBackground(requireContext(),
                AmbientAtmosphere.Variant.PROFILE_HEADER));
        initHeaderAndProfileListeners(binding);
        initLearningSettingListeners(binding);
        initSystemSettingListeners(binding);
    }

    @Override
    protected void loadData() {
        renderProfileHeader();
        renderDailyGoalBadge();
        renderLanguageBadge();
        renderSettings();
    }

    @Override
    public void onViewStateRestored(@Nullable Bundle savedInstanceState) {
        runWithSwitchCallbacksSuppressed(() -> super.onViewStateRestored(savedInstanceState));
        if (hasBinding()) {
            renderSettings();
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        if (!hasBinding()) {
            return;
        }
        LightPulse.play(getBinding().personalHeaderCard, R.color.atmosphere_violet, .22f, .18f);
        renderProfileHeader();
        reminders.refresh();
        requireSyncLoader().syncOnResume(syncListener);
    }

    @Override
    protected void releaseViews() {
        if (syncLoader != null) {
            syncLoader.cancelPending();
        }
    }

    private void initHeaderAndProfileListeners(@NonNull FragmentProfileBinding binding) {
        binding.headerProfile.setOnActionClickListener(v -> shareProfileSummary());
        binding.btnEditProfile.setOnClickListener(v ->
                editProfileLauncher.launch(new Intent(requireContext(), EditProfileActivity.class)));
    }

    private void initLearningSettingListeners(@NonNull FragmentProfileBinding binding) {
        AppPreferences preferences = requireAppPreferences();
        reminders = new ViewModelProvider(this).get(ReviewReminderViewModel.class);
        reminders.states().observe(getViewLifecycleOwner(), state -> {
            boolean ready = state.getData() != null;
            binding.switchSpacedRepetition.setEnabled(ready);
            binding.rowSpacedRepetition.setEnabled(ready);
            if (ready) {
                preferences.setSpacedRepetitionReminderEnabled(state.getData().enabled);
                runWithSwitchCallbacksSuppressed(() ->
                        binding.switchSpacedRepetition.setChecked(state.getData().enabled));
            } else if (state.getStatus() == UiState.Status.ERROR) {
                renderSettings();
                Snackbar.make(binding.getRoot(), state.getErrorMessage(), Snackbar.LENGTH_SHORT).show();
            }
        });
        binding.rowDailyGoal.setOnClickListener(v -> showDailyGoalPicker());
        bindSwitchRow(
                binding.rowSpacedRepetition,
                binding.switchSpacedRepetition,
                reminders::toggle
        );
        bindSwitchRow(
                binding.rowSocraticAi,
                binding.switchSocraticAi,
                preferences::setSocraticAiEnabled
        );
    }

    private void initSystemSettingListeners(@NonNull FragmentProfileBinding binding) {
        AppPreferences preferences = requireAppPreferences();
        bindSwitchRow(binding.rowDarkMode, binding.switchDarkMode,
                checked -> ThemeModeHelper.applyAndSaveThemeMode(preferences, checked));
        binding.rowLanguage.setOnClickListener(v -> showLanguagePicker());
        bindSwitchRow(
                binding.rowBiometricLogin,
                binding.switchBiometricLogin,
                this::onBiometricSwitchChanged
        );
        binding.rowOfflineSync.setOnClickListener(v -> showFeedback(R.string.profile_offline_sync_message));
        binding.rowLogout.setOnClickListener(v -> showLogoutConfirmationDialog());
    }

    private void bindSwitchRow(
            @NonNull View row,
            @NonNull SwitchCompat toggle,
            @NonNull SwitchToggleHandler handler
    ) {
        row.setOnClickListener(v -> toggle.toggle());
        toggle.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (!suppressSwitchCallbacks) {
                handler.onToggle(isChecked);
            }
        });
    }

    private void renderProfileHeader() {
        FragmentProfileBinding binding = getBinding();
        AppPreferences preferences = requireAppPreferences();
        String name = preferences.getProfileName(getString(R.string.profile_default_name));
        binding.tvProfileName.setText(name);
        binding.tvProfileSchoolMajor.setText(loadCompactAffiliation());
        ProfileAvatarStorage.bindAvatarAsync(
                binding.ivProfileAvatar,
                preferences.getProfileAvatarPath(),
                R.drawable.img_avatar_student
        );
        renderStats(requireSyncLoader().getCurrentStats());
    }

    private void renderStats(@NonNull ProfileStats stats) {
        FragmentProfileBinding binding = getBinding();
        if (!stats.isLoaded()) {
            binding.tvProfileStreakValue.setText(R.string.remote_data_pending);
            binding.tvProfileMasteryValue.setText(R.string.remote_data_pending);
            binding.tvProfileConceptsValue.setText(R.string.remote_data_pending);
            return;
        }
        binding.tvProfileStreakValue.setText(getResources().getQuantityString(
                R.plurals.profile_stat_streak_days, stats.getStreakDays(), stats.getStreakDays()));
        binding.tvProfileMasteryValue.setText(
                getString(R.string.profile_stat_mastery_value, stats.getMasteryPercent()));
        binding.tvProfileConceptsValue.setText(
                getString(R.string.profile_stat_concepts_value, stats.getConceptsCount()));
    }

    private void renderDailyGoalBadge() {
        getBinding().tvDailyGoalBadge.setText(getString(
                R.string.profile_goal_minutes_format,
                requireAppPreferences().getDailyGoalMinutes()
        ));
    }

    private void renderLanguageBadge() {
        boolean isEnglish = AppPreferences.LANGUAGE_EN.equals(requireAppPreferences().getLanguageTag());
        getBinding().tvLanguageBadge.setText(isEnglish
                ? R.string.profile_language_en
                : R.string.profile_language_vi);
    }

    private void renderSettings() {
        FragmentProfileBinding binding = getBinding();
        AppPreferences preferences = requireAppPreferences();
        runWithSwitchCallbacksSuppressed(() -> {
            binding.switchSpacedRepetition.setChecked(preferences.isSpacedRepetitionReminderEnabled());
            binding.switchSocraticAi.setChecked(preferences.isSocraticAiEnabled());
            binding.switchDarkMode.setChecked(resolveCurrentDarkModeState());
            binding.switchBiometricLogin.setChecked(requireBiometricController().isBiometricEnabled());
        });
    }

    @NonNull
    private String loadCompactAffiliation() {
        AppPreferences preferences = requireAppPreferences();
        String fallback = getString(R.string.profile_default_school_major);
        return ProfileDisplayHelper.formatCompactAffiliation(
                preferences.getProfileSchoolMajor(fallback),
                getString(R.string.profile_affiliation_missing)
        );
    }

    private boolean resolveCurrentDarkModeState() {
        AppPreferences preferences = requireAppPreferences();
        if (preferences.hasDarkModePreference()) {
            return preferences.isDarkModeEnabled();
        }
        int nightFlags = getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
        return nightFlags == Configuration.UI_MODE_NIGHT_YES;
    }

    private void showDailyGoalPicker() {
        int[] options = AppPreferences.DAILY_GOAL_OPTIONS;
        String[] labels = new String[options.length];
        AppPreferences preferences = requireAppPreferences();
        int currentMinutes = preferences.getDailyGoalMinutes();
        int checkedIndex = 0;
        for (int i = 0; i < options.length; i++) {
            labels[i] = getString(R.string.profile_goal_minutes_format, options[i]);
            if (options[i] == currentMinutes) {
                checkedIndex = i;
            }
        }
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.profile_goal_picker_title)
                .setSingleChoiceItems(labels, checkedIndex, (dialog, which) -> {
                    preferences.setDailyGoalMinutes(options[which]);
                    if (isViewActive()) {
                        renderDailyGoalBadge();
                    }
                    dialog.dismiss();
                })
                .show();
    }

    private void showLanguagePicker() {
        String[] tags = {AppPreferences.LANGUAGE_VI, AppPreferences.LANGUAGE_EN};
        String[] labels = {
                getString(R.string.profile_language_vi),
                getString(R.string.profile_language_en)
        };
        AppPreferences preferences = requireAppPreferences();
        int checkedIndex = AppPreferences.LANGUAGE_EN.equals(preferences.getLanguageTag()) ? 1 : 0;
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.profile_language_picker_title)
                .setSingleChoiceItems(labels, checkedIndex, (dialog, which) -> {
                    LocaleHelper.applyAndSaveLocale(preferences, tags[which]);
                    if (isViewActive()) {
                        renderLanguageBadge();
                    }
                    dialog.dismiss();
                })
                .show();
    }

    private void shareProfileSummary() {
        String summary = buildShareSummary(requireSyncLoader().getCurrentStats());
        Intent sendIntent = new Intent(Intent.ACTION_SEND);
        sendIntent.setType(SHARE_MIME_TYPE);
        sendIntent.putExtra(Intent.EXTRA_SUBJECT, getString(R.string.profile_share_subject));
        sendIntent.putExtra(Intent.EXTRA_TEXT, summary);
        try {
            startActivity(Intent.createChooser(sendIntent, getString(R.string.profile_share_cd)));
        } catch (ActivityNotFoundException e) {
            showFeedback(R.string.profile_share_unavailable);
        }
    }

    @NonNull
    private String buildShareSummary(@NonNull ProfileStats stats) {
        String name = requireAppPreferences().getProfileName(getString(R.string.profile_default_name));
        String affiliation = loadCompactAffiliation();
        if (!stats.isLoaded()) {
            return name + " (" + affiliation + ") — " + getString(R.string.remote_data_pending);
        }
        String streakText = getResources().getQuantityString(
                R.plurals.profile_stat_streak_days, stats.getStreakDays(), stats.getStreakDays());
        return getString(
                R.string.profile_share_text_format,
                name,
                affiliation,
                streakText,
                stats.getMasteryPercent(),
                stats.getConceptsCount()
        );
    }

    private void showLogoutConfirmationDialog() {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.profile_logout_confirm_title)
                .setMessage(R.string.profile_logout_confirm_message)
                .setNegativeButton(R.string.profile_logout_cancel_action, null)
                .setPositiveButton(R.string.profile_logout_confirm_action,
                        (dialog, which) -> performLogout())
                .show();
    }

    private void onBiometricSwitchChanged(boolean isChecked) {
        if (isChecked) {
            enableBiometricLogin();
        } else {
            disableBiometricLogin();
        }
    }

    private void enableBiometricLogin() {
        ProfileBiometricController.PromptText promptText = new ProfileBiometricController.PromptText(
                getString(R.string.auth_biometric_prompt_title),
                getString(R.string.auth_biometric_prompt_subtitle),
                getString(R.string.auth_biometric_fallback)
        );
        requireBiometricController().enableBiometric(requireActivity(), promptText, biometricListener);
    }

    private void disableBiometricLogin() {
        Integer errorResId = requireBiometricController().disableBiometric();
        if (errorResId != null) {
            setBiometricSwitchChecked(true);
            showFeedback(errorResId);
        }
    }

    private void revertBiometricSwitch() {
        setBiometricSwitchChecked(false);
    }

    private void setBiometricSwitchChecked(boolean checked) {
        runWithSwitchCallbacksSuppressed(() -> getBinding().switchBiometricLogin.setChecked(checked));
    }

    private void runWithSwitchCallbacksSuppressed(@NonNull Runnable action) {
        suppressSwitchCallbacks = true;
        try {
            action.run();
        } finally {
            suppressSwitchCallbacks = false;
        }
    }

    private void performLogout() {
        Context appContext = requireContext().getApplicationContext();
        requireProfileDataSource().logout(success -> {
            if (!success) {
                Toast.makeText(appContext, R.string.auth_error_logout_remote, Toast.LENGTH_LONG).show();
            }
        });
        Intent intent = new Intent(requireContext(), LoginActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        requireActivity().finish();
    }

    private void showFeedback(@StringRes int messageResId) {
        if (!isViewActive()) {
            return;
        }
        Snackbar snackbar = Snackbar.make(getBinding().rootProfile, messageResId, Snackbar.LENGTH_SHORT);
        View bottomNav = requireActivity().findViewById(R.id.bottomNavigation);
        if (bottomNav != null) {
            snackbar.setAnchorView(bottomNav);
        }
        snackbar.show();
    }

    private boolean isViewActive() {
        return isAdded() && hasBinding();
    }

    @NonNull
    private AppPreferences requireAppPreferences() {
        return Objects.requireNonNull(appPreferences, "appPreferences is unavailable before onAttach");
    }

    @NonNull
    private ProfileDataSource requireProfileDataSource() {
        return Objects.requireNonNull(profileDataSource, "profileDataSource is unavailable before onAttach");
    }

    @NonNull
    private ProfileSyncLoader requireSyncLoader() {
        return Objects.requireNonNull(syncLoader, "syncLoader is unavailable before onAttach");
    }

    @NonNull
    private ProfileBiometricController requireBiometricController() {
        return Objects.requireNonNull(biometricController, "biometricController is unavailable before onAttach");
    }
}
