package com.example.ltud.data.repository;

import android.content.Context;
import androidx.annotation.NonNull;
import org.json.JSONObject;

/** Authenticated home dashboard data. */
public final class HomeRepository {
    private final AuthRepository auth;

    public HomeRepository(@NonNull Context context) {
        auth = AuthRepository.get(context.getApplicationContext());
    }

    public void fetch(@NonNull AuthRepository.Callback<JSONObject> callback) {
        auth.executeAuthorized("GET", "/home", null, response -> {
            if (!response.is(200, "SUCCESS")) return AuthRepository.unexpected(response);
            JSONObject data = response.objectData();
            return data == null
                    ? AuthRepository.Result.fail("UNEXPECTED_RESPONSE", response.status, 0)
                    : AuthRepository.Result.ok(data);
        }, callback);
    }
}
