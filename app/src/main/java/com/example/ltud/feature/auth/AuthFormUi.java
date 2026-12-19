package com.example.ltud.feature.auth;

import android.app.Activity;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.StringRes;

import com.example.ltud.R;
import com.example.ltud.data.repository.AuthRepository;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputLayout;

/** Shared UI feedback and top-bar back wiring helpers for authentication Activities. */
final class AuthFormUi {
    private AuthFormUi() {
    }

    static void bindBackButton(@NonNull Activity activity, @NonNull View root) {
        View backButton = root.findViewById(R.id.btnAuthBack);
        if (backButton != null) {
            backButton.setOnClickListener(view -> activity.finish());
        }
    }

    static void showFieldError(
            @NonNull TextInputLayout layout,
            @NonNull View focusTarget,
            @StringRes int errorResId
    ) {
        layout.setError(layout.getContext().getString(errorResId));
        focusTarget.requestFocus();
    }

    static void applyServerFieldError(
            @NonNull AuthRepository.Result<?> result,
            @NonNull String fieldName,
            @NonNull TextInputLayout layout
    ) {
        if (result.hasFieldError(fieldName)) {
            layout.setError(layout.getContext().getString(R.string.auth_error_validation));
        }
    }

    static void showMessage(@NonNull View anchor, @StringRes int messageResId) {
        Snackbar.make(anchor, messageResId, Snackbar.LENGTH_LONG).show();
    }

    static void showMessage(@NonNull View anchor, @NonNull CharSequence message) {
        Snackbar.make(anchor, message, Snackbar.LENGTH_LONG).show();
    }
}
