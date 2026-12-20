package com.example.ltud.feature.profile;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;

import com.example.ltud.data.remote.dto.UserProfileDto;

/**
 * Data boundary abstracting profile reads, writes, analytics stats, and logout.
 */
interface ProfileDataSource {

    interface ResultCallback<T> {
        void onSuccess(@NonNull T data);

        void onError();
    }

    interface SaveCallback {
        void onSuccess();

        void onError(@Nullable @StringRes Integer detailErrorResId);
    }

    interface ActionCallback {
        void onComplete(boolean success);
    }

    @NonNull
    ProfileAccountMode getAccountMode();

    void fetchRemoteProfile(@NonNull ResultCallback<UserProfileDto> callback);

    void fetchAnalyticsStats(@NonNull ResultCallback<ProfileStats> callback);

    void saveRemoteProfile(@NonNull ProfileEditDraft draft, @NonNull SaveCallback callback);

    void saveLocalProfile(@NonNull ProfileEditDraft draft, @Nullable String committedAvatarPath);

    void logout(@NonNull ActionCallback onComplete);
}
