package com.example.ltud.feature.review;

import android.app.Dialog;
import android.content.Context;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.DialogFragment;
import androidx.lifecycle.ViewModelProvider;

import com.example.ltud.R;
import com.example.ltud.core.state.UiState;
import com.example.ltud.data.remote.dto.ReviewOverviewDto.Reminder;
import com.example.ltud.databinding.DialogReviewReminderBinding;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

public final class ReviewReminderDialog extends DialogFragment {
    static final String SAVED = "reminder_saved";
    private static final String ENABLED = "enabled";
    private static final String TIME = "time";
    private static final String ZONE = "zone";
    private boolean enabled;
    private String time;

    static ReviewReminderDialog create(Reminder reminder) {
        ReviewReminderDialog dialog = new ReviewReminderDialog();
        Bundle args = new Bundle();
        args.putBoolean(ENABLED, reminder.enabled);
        args.putString(TIME, reminder.time);
        args.putString(ZONE, reminder.zone.getId());
        dialog.setArguments(args);
        return dialog;
    }

    static String label(Context context, boolean enabled, String time) {
        return enabled ? context.getString(R.string.reminder_summary, time)
                : context.getString(R.string.reminder_disabled);
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle state) {
        super.onSaveInstanceState(state);
        state.putBoolean(ENABLED, enabled);
        state.putString(TIME, time);
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        Bundle args = savedInstanceState == null ? requireArguments() : savedInstanceState;
        enabled = args.getBoolean(ENABLED);
        time = args.getString(TIME);
        ReviewReminderViewModel model = new ViewModelProvider(this).get(ReviewReminderViewModel.class);
        DialogReviewReminderBinding b = DialogReviewReminderBinding.inflate(
                requireActivity().getLayoutInflater());
        b.status.setText(label(requireContext(), enabled, time));
        b.morning.setOnClickListener(v -> choose(b, b.morning.getText().toString()));
        b.evening.setOnClickListener(v -> choose(b, b.evening.getText().toString()));
        b.night.setOnClickListener(v -> choose(b, b.night.getText().toString()));
        b.off.setOnClickListener(v -> choose(b, null));
        b.cancel.setOnClickListener(v -> dismiss());
        b.save.setOnClickListener(v -> model.save(enabled, time, requireArguments().getString(ZONE)));
        model.states().observe(this, state -> {
            boolean ready = state.getStatus() != UiState.Status.LOADING;
            setCancelable(ready);
            b.save.setEnabled(ready);
            b.cancel.setEnabled(ready);
            b.off.setEnabled(ready);
            b.morning.setEnabled(ready);
            b.evening.setEnabled(ready);
            b.night.setEnabled(ready);
            if (state.getStatus() == UiState.Status.SUCCESS) {
                getParentFragmentManager().setFragmentResult(SAVED, new Bundle());
                dismiss();
            } else if (state.getStatus() == UiState.Status.ERROR) {
                b.status.setText(state.getErrorMessage());
            }
        });
        return new MaterialAlertDialogBuilder(requireContext()).setView(b.getRoot()).create();
    }

    private void choose(DialogReviewReminderBinding binding, @Nullable String selected) {
        enabled = selected != null;
        if (enabled) {
            time = selected;
        }
        binding.status.setText(label(requireContext(), enabled, time));
    }
}
