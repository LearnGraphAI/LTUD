package com.example.ltud.feature.quiz;

import android.content.Context;
import android.text.InputType;
import android.widget.FrameLayout;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;

import com.example.ltud.R;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.util.function.Consumer;

/**
 * Shared Material 3 confirmation and menu dialogs for Quiz AI screens.
 */
public final class QuizDialogs {

    private QuizDialogs() {
    }

    public static void showRetryDialog(
            @NonNull Context context,
            int nextAttemptNumber,
            int questionCount,
            int completedCount,
            @NonNull Runnable onConfirm
    ) {
        new MaterialAlertDialogBuilder(context)
                .setTitle(R.string.quiz_retry_dialog_title)
                .setMessage(context.getString(
                        R.string.quiz_retry_dialog_body,
                        nextAttemptNumber,
                        questionCount,
                        completedCount
                ))
                .setNegativeButton(R.string.quiz_cancel, null)
                .setPositiveButton(
                        context.getString(R.string.quiz_retry_dialog_confirm, nextAttemptNumber),
                        (dialog, which) -> onConfirm.run()
                )
                .show();
    }

    public static void showExitSessionDialog(
            @NonNull Context context,
            boolean hasUnsavedInput,
            @NonNull Runnable onLeave
    ) {
        new MaterialAlertDialogBuilder(context)
                .setTitle(R.string.quiz_exit_dialog_title)
                .setMessage(hasUnsavedInput
                        ? R.string.quiz_exit_dialog_body_unsaved
                        : R.string.quiz_exit_dialog_body_clean)
                .setNegativeButton(R.string.quiz_exit_dialog_stay, null)
                .setPositiveButton(R.string.quiz_exit_dialog_leave, (dialog, which) -> onLeave.run())
                .show();
    }

    public static void showQuizMenuDialog(
            @NonNull Context context,
            @NonNull String quizTitle,
            @NonNull Runnable onRename,
            @NonNull Runnable onDelete
    ) {
        CharSequence[] items = new CharSequence[]{
                context.getString(R.string.quiz_menu_rename),
                context.getString(R.string.quiz_menu_delete)
        };
        new MaterialAlertDialogBuilder(context)
                .setTitle(quizTitle)
                .setItems(items, (dialog, which) -> {
                    if (which == 0) {
                        onRename.run();
                    } else if (which == 1) {
                        onDelete.run();
                    }
                })
                .setNegativeButton(R.string.quiz_cancel, null)
                .show();
    }

    public static void showRenameQuizDialog(
            @NonNull Context context,
            @NonNull String currentTitle,
            @NonNull Consumer<String> onSave
    ) {
        TextInputLayout inputLayout = new TextInputLayout(context);
        inputLayout.setHint(context.getString(R.string.quiz_rename_hint));
        TextInputEditText editText = new TextInputEditText(context);
        editText.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        editText.setText(currentTitle);
        if (editText.getText() != null) {
            editText.setSelection(editText.getText().length());
        }
        inputLayout.addView(editText);

        FrameLayout container = new FrameLayout(context);
        int pad = context.getResources().getDimensionPixelSize(R.dimen.spacing_screen);
        container.setPadding(pad, pad / 2, pad, 0);
        container.addView(inputLayout);

        AlertDialog dialog = new MaterialAlertDialogBuilder(context)
                .setTitle(R.string.quiz_rename_title)
                .setView(container)
                .setNegativeButton(R.string.quiz_cancel, null)
                .setPositiveButton(R.string.quiz_rename_save, null)
                .create();
        dialog.setOnShowListener(d -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String value = editText.getText() == null ? "" : editText.getText().toString().trim();
            if (value.isEmpty()) {
                inputLayout.setError(context.getString(R.string.quiz_rename_empty_error));
                return;
            }
            inputLayout.setError(null);
            dialog.dismiss();
            onSave.accept(value);
        }));
        dialog.show();
    }

    public static void showDeleteQuizDialog(
            @NonNull Context context,
            @NonNull String quizTitle,
            int completedAttempts,
            @NonNull Runnable onConfirm
    ) {
        new MaterialAlertDialogBuilder(context)
                .setTitle(R.string.quiz_delete_title)
                .setMessage(context.getString(R.string.quiz_delete_body, quizTitle, completedAttempts))
                .setNegativeButton(R.string.quiz_cancel, null)
                .setPositiveButton(R.string.quiz_delete_confirm, (dialog, which) -> onConfirm.run())
                .show();
    }
}
