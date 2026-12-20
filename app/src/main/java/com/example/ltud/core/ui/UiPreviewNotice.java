package com.example.ltud.core.ui;

import android.view.View;

import androidx.annotation.NonNull;

import com.example.ltud.R;
import com.google.android.material.snackbar.Snackbar;

/**
 * Displays the shared notice for UI-preview actions without a connected backend service.
 */
public final class UiPreviewNotice {

    private UiPreviewNotice() {
    }

    public static void show(@NonNull View anchor) {
        Snackbar.make(anchor, R.string.common_ui_preview_notice, Snackbar.LENGTH_SHORT).show();
    }
}
