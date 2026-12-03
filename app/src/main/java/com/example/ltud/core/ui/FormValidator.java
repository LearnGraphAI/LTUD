package com.example.ltud.core.ui;

import android.text.TextUtils;
import android.widget.EditText;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;

import com.google.android.material.textfield.TextInputLayout;

/** Shared form input helpers for trimming text and validating required fields. */
public final class FormValidator {

    private FormValidator() {
    }

    @NonNull
    public static String getTrimmedText(@Nullable EditText editText) {
        if (editText == null || editText.getText() == null) {
            return "";
        }
        return editText.getText().toString().trim();
    }

    public static boolean validateRequired(
            @NonNull TextInputLayout layout,
            @Nullable EditText editText,
            @StringRes int errorResId
    ) {
        EditText target = editText != null ? editText : layout.getEditText();
        if (TextUtils.isEmpty(getTrimmedText(target))) {
            layout.setError(layout.getContext().getString(errorResId));
            return false;
        }
        layout.setError(null);
        return true;
    }

    public static boolean validateRequired(
            @NonNull TextInputLayout layout,
            @StringRes int errorResId
    ) {
        return validateRequired(layout, layout.getEditText(), errorResId);
    }
}
