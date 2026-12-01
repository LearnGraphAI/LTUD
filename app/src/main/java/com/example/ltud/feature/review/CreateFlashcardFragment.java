package com.example.ltud.feature.review;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.ltud.R;
import com.example.ltud.feature.home.MainActivity;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

public final class CreateFlashcardFragment extends Fragment {

    private View root;
    private TextView tvLinkedNodePill;
    private TextInputLayout tilFront;
    private TextInputLayout tilBack;
    private TextInputEditText edtFront;
    private TextInputEditText edtBack;

    public CreateFlashcardFragment() {
        super(R.layout.fragment_create_flashcard);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        root = view;

        TextView tvTopBarTitle = view.findViewById(R.id.tvTopBarTitle);
        tvTopBarTitle.setText(R.string.flashcard_title);

        tvLinkedNodePill = view.findViewById(R.id.tvLinkedNodePill);
        tilFront = view.findViewById(R.id.tilFlashcardFront);
        tilBack = view.findViewById(R.id.tilFlashcardBack);
        edtFront = view.findViewById(R.id.edtFlashcardFront);
        edtBack = view.findViewById(R.id.edtFlashcardBack);

        ChipGroup chipSubjects = view.findViewById(R.id.chipGroupSubjects);
        chipSubjects.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) return;
            int id = checkedIds.get(0);
            if (id == R.id.chipSubjectMath204) {
                tvLinkedNodePill.setText(R.string.flashcard_linked_math204);
            } else if (id == R.id.chipSubjectCs201) {
                tvLinkedNodePill.setText(R.string.flashcard_linked_cs201);
            } else {
                tvLinkedNodePill.setText(R.string.flashcard_linked_cs202);
            }
        });

        view.findViewById(R.id.btnTopBarSearch).setOnClickListener(v -> showPreviewNotice(v));
        view.findViewById(R.id.btnTopBarAvatar).setOnClickListener(v -> {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).selectTab(R.id.nav_profile);
            }
        });
        view.findViewById(R.id.btnAiGenerateFlashcard).setOnClickListener(v -> showPreviewNotice(v));

        view.findViewById(R.id.btnSaveAndStart).setOnClickListener(v -> {
            if (validateInputs() && getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).openSpacedRepetition();
            }
        });

        view.findViewById(R.id.btnSaveAndNext).setOnClickListener(v -> {
            if (validateInputs()) {
                edtFront.setText("");
                edtBack.setText("");
                Snackbar.make(v, R.string.flashcard_saved_next_notice, Snackbar.LENGTH_SHORT).show();
            }
        });
    }

    private boolean validateInputs() {
        String front = edtFront.getText() != null ? edtFront.getText().toString().trim() : "";
        String back = edtBack.getText() != null ? edtBack.getText().toString().trim() : "";
        boolean valid = true;

        if (TextUtils.isEmpty(front)) {
            tilFront.setError(getString(R.string.flashcard_front_error));
            valid = false;
        } else {
            tilFront.setError(null);
        }

        if (TextUtils.isEmpty(back)) {
            tilBack.setError(getString(R.string.flashcard_back_error));
            valid = false;
        } else {
            tilBack.setError(null);
        }
        return valid;
    }

    private void showPreviewNotice(@NonNull View anchor) {
        if (getActivity() instanceof MainActivity) {
            ((MainActivity) getActivity()).showUiPreviewNotice(anchor);
        }
    }

    @Override
    public void onDestroyView() {
        root = null;
        tvLinkedNodePill = null;
        tilFront = null;
        tilBack = null;
        edtFront = null;
        edtBack = null;
        super.onDestroyView();
    }
}
