package com.example.ltud.feature.profile;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.ltud.core.preferences.AppPreferences;
import com.example.ltud.data.remote.dto.UserProfileDto;
import com.example.ltud.data.repository.AnalyticsRepository;
import com.example.ltud.data.repository.AuthRepository;
import com.example.ltud.data.repository.ProfileRepository;
import com.example.ltud.feature.auth.AuthErrorText;
import com.example.ltud.feature.profile.ProfileDisplayHelper.AffiliationParts;

import java.util.Objects;

/**
 * Default {@link ProfileDataSource} backed by {@link AppPreferences}, {@link AuthRepository},
 * {@link ProfileRepository}, and {@link AnalyticsRepository}.
 */
final class DefaultProfileDataSource implements ProfileDataSource {

    @NonNull
    private final AppPreferences appPreferences;
    @NonNull
    private final AuthRepository authRepository;
    @NonNull
    private final ProfileRepository profileRepository;
    @NonNull
    private final AnalyticsRepository analyticsRepository;

    DefaultProfileDataSource(
            @NonNull AppPreferences appPreferences,
            @NonNull AuthRepository authRepository,
            @NonNull ProfileRepository profileRepository,
            @NonNull AnalyticsRepository analyticsRepository
    ) {
        this.appPreferences = Objects.requireNonNull(appPreferences, "appPreferences");
        this.authRepository = Objects.requireNonNull(authRepository, "authRepository");
        this.profileRepository = Objects.requireNonNull(profileRepository, "profileRepository");
        this.analyticsRepository = Objects.requireNonNull(analyticsRepository, "analyticsRepository");
    }

    @NonNull
    static DefaultProfileDataSource create(@NonNull Context context) {
        Objects.requireNonNull(context, "context");
        Context appContext = context.getApplicationContext();
        AppPreferences preferences = new AppPreferences(appContext);
        AuthRepository authRepository = AuthRepository.get(appContext);
        ProfileRepository profileRepository = new ProfileRepository(appContext);
        AnalyticsRepository analyticsRepository = new AnalyticsRepository(authRepository);
        return new DefaultProfileDataSource(
                preferences,
                authRepository,
                profileRepository,
                analyticsRepository
        );
    }

    @NonNull
    @Override
    public ProfileAccountMode getAccountMode() {
        return ProfileAccountMode.resolve(authRepository.hasSession());
    }

    @Override
    public void fetchRemoteProfile(@NonNull ResultCallback<UserProfileDto> callback) {
        Objects.requireNonNull(callback, "callback");
        if (getAccountMode() == ProfileAccountMode.AUTHENTICATED) {
            profileRepository.fetchProfile(result -> deliverProfileResult(result, callback));
        }
    }

    @Override
    public void fetchAnalyticsStats(@NonNull ResultCallback<ProfileStats> callback) {
        Objects.requireNonNull(callback, "callback");
        if (!getAccountMode().supportsRemoteStats()) {
            return;
        }
        analyticsRepository.fetchOverview(null, result -> {
            if (!result.isSuccess() || result.value == null) {
                callback.onError();
                return;
            }
            ProfileStats stats = ProfileStats.fromAnalytics(
                    result.value.currentStreakDays,
                    result.value.averageRetentionPercent,
                    result.value.reviewedConceptsCount
            );
            callback.onSuccess(stats);
        });
    }

    @Override
    public void saveRemoteProfile(@NonNull ProfileEditDraft draft, @NonNull SaveCallback callback) {
        Objects.requireNonNull(draft, "draft");
        Objects.requireNonNull(callback, "callback");
        ProfileAccountMode mode = getAccountMode();
        if (mode == ProfileAccountMode.LOCAL_ONLY) {
            callback.onSuccess();
            return;
        }
        AffiliationParts parts = ProfileDisplayHelper.splitAffiliation(draft.getSchoolMajor());
        profileRepository.updateProfile(
                draft.getFullName(),
                parts.getUniversity(),
                parts.getMajor(),
                appPreferences.getProfileAvatarUrl(),
                result -> {
                    if (result.isSuccess()) {
                        callback.onSuccess();
                    } else {
                        callback.onError(AuthErrorText.forResult(result));
                    }
                }
        );
    }

    @Override
    public void saveLocalProfile(
            @NonNull ProfileEditDraft draft,
            @Nullable String committedAvatarPath
    ) {
        Objects.requireNonNull(draft, "draft");
        appPreferences.saveProfile(
                draft.getFullName(),
                draft.getEmail(),
                draft.getSchoolMajor(),
                draft.getDailyGoalMinutes(),
                committedAvatarPath
        );
    }

    @Override
    public void logout(@NonNull ActionCallback onComplete) {
        Objects.requireNonNull(onComplete, "onComplete");
        authRepository.logout(result -> onComplete.onComplete(result.isSuccess()));
    }

    private static void deliverProfileResult(
            @NonNull AuthRepository.Result<UserProfileDto> result,
            @NonNull ResultCallback<UserProfileDto> callback
    ) {
        if (result.isSuccess() && result.value != null) {
            callback.onSuccess(result.value);
        } else {
            callback.onError();
        }
    }
}
