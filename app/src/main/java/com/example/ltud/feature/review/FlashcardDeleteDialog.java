package com.example.ltud.feature.review;

import android.app.Dialog;
import android.content.DialogInterface;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.DialogFragment;

import androidx.lifecycle.ViewModelProvider;

import com.example.ltud.R;
import com.example.ltud.core.state.UiState;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

public final class FlashcardDeleteDialog extends DialogFragment {
    static final String TAG = "flashcard_delete_confirmation";

    static FlashcardDeleteDialog create(long id) {
        FlashcardDeleteDialog dialog = new FlashcardDeleteDialog();
        Bundle args = new Bundle();
        args.putLong(TAG, id);
        dialog.setArguments(args);
        return dialog;
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        FlashcardDeleteViewModel model = new ViewModelProvider(this).get(FlashcardDeleteViewModel.class);
        AlertDialog dialog = new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.flashcard_detail_delete_title)
                .setMessage(R.string.card_deleted_warning)
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(R.string.flashcard_detail_delete_confirm, null)
                .create();
        dialog.setOnShowListener(ignored -> {
            dialog.getButton(DialogInterface.BUTTON_POSITIVE).setTextColor(
                    requireContext().getColor(R.color.profile_danger));
            dialog.getButton(DialogInterface.BUTTON_POSITIVE).setOnClickListener(
                    v -> model.delete(requireArguments().getLong(TAG)));
            model.states().observe(this, state -> {
                boolean ready = state.getStatus() != UiState.Status.LOADING;
                setCancelable(ready);
                dialog.getButton(DialogInterface.BUTTON_POSITIVE).setEnabled(ready);
                dialog.getButton(DialogInterface.BUTTON_NEGATIVE).setEnabled(ready);
                if (state.getStatus() == UiState.Status.SUCCESS) {
                    getParentFragmentManager().setFragmentResult(TAG, new Bundle());
                    dismiss();
                } else if (state.getStatus() == UiState.Status.ERROR) {
                    dialog.setMessage(getString(R.string.card_deleted_warning) + "\n\n" + state.getErrorMessage());
                }
            });
        });
        return dialog;
    }
}
