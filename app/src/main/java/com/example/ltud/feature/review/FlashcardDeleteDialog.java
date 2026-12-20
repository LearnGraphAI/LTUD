package com.example.ltud.feature.review;

import android.app.Dialog;
import android.content.DialogInterface;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.DialogFragment;

import com.example.ltud.R;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

public final class FlashcardDeleteDialog extends DialogFragment {
    static final String TAG = "flashcard_delete_confirmation";

    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        return new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.flashcard_detail_delete_title)
                .setMessage(R.string.flashcard_detail_delete_unavailable)
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(R.string.flashcard_detail_delete_confirm, null)
                .create();
    }

    @Override
    public void onStart() {
        super.onStart();
        AlertDialog dialog = (AlertDialog) requireDialog();
        dialog.getButton(DialogInterface.BUTTON_POSITIVE).setEnabled(false);
    }
}
