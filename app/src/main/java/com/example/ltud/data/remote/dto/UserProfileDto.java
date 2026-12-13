package com.example.ltud.data.remote.dto;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.time.Instant;
import java.util.Objects;

import org.json.JSONException;
import org.json.JSONObject;

/** Transport DTO for GET /users/me and PUT /users/me responses. */
public final class UserProfileDto {
    @NonNull public final String id;
    @NonNull public final String fullName;
    @Nullable public final String email;
    @Nullable public final String avatarUrl;
    @Nullable public final String university;
    @Nullable public final String major;
    @NonNull public final String authProvider;
    @NonNull public final Instant createdAt;

    public final boolean universityPresent;
    public final boolean majorPresent;
    public final boolean avatarUrlPresent;

    public UserProfileDto(
            @NonNull String id,
            @NonNull String fullName,
            @Nullable String email,
            @Nullable String avatarUrl,
            @Nullable String university,
            @Nullable String major,
            @NonNull String authProvider,
            @NonNull Instant createdAt,
            boolean universityPresent,
            boolean majorPresent,
            boolean avatarUrlPresent
    ) {
        this.id = id;
        this.fullName = fullName;
        this.email = email;
        this.avatarUrl = avatarUrl;
        this.university = university;
        this.major = major;
        this.authProvider = authProvider;
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt");
        this.universityPresent = universityPresent;
        this.majorPresent = majorPresent;
        this.avatarUrlPresent = avatarUrlPresent;
    }

    @NonNull
    public static UserProfileDto fromJson(@NonNull JSONObject json) throws JSONException {
        String id = JsonHelper.optNullableString(json, "id");
        String fullName = JsonHelper.optNullableString(json, "full_name");
        if (id == null || id.trim().isEmpty() || fullName == null || fullName.trim().isEmpty()) {
            throw new JSONException("Missing required user profile fields");
        }
        String authProvider = JsonHelper.optNullableString(json, "auth_provider");
        return new UserProfileDto(
                id,
                fullName,
                JsonHelper.optNullableString(json, "email"),
                JsonHelper.optNullableString(json, "avatar_url"),
                JsonHelper.optNullableString(json, "university"),
                JsonHelper.optNullableString(json, "major"),
                authProvider != null ? authProvider : "EMAIL",
                JsonHelper.requiredTimestamp(json, "created_at"),
                json.has("university"),
                json.has("major"),
                json.has("avatar_url")
        );
    }
}
