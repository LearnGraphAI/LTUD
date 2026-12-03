package com.example.ltud.feature.review;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.ltud.R;
import com.example.ltud.core.ui.FormValidator;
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
    private ChipGroup chipSubjects;
    private View btnTopBarSearch;
    private View btnTopBarAvatar;
    private View btnAiGenerateFlashcard;
    private View btnSaveAndStart;
    private View btnSaveAndNext;

    public CreateFlashcardFragment() {
        super(R.layout.fragment_create_flashcard);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        root = view;
        initViews(view);
        setupListeners();
    }

    private void initViews(@NonNull View view) {
        TextView tvTopBarTitle = view.findViewById(R.id.tvTopBarTitle);
        tvTopBarTitle.setText(R.string.flashcard_title);

        tvLinkedNodePill = view.findViewById(R.id.tvLinkedNodePill);
        tilFront = view.findViewById(R.id.tilFlashcardFront);
        tilBack = view.findViewById(R.id.tilFlashcardBack);
        edtFront = view.findViewById(R.id.edtFlashcardFront);
        edtBack = view.findViewById(R.id.edtFlashcardBack);
        chipSubjects = view.findViewById(R.id.chipGroupSubjects);
        btnTopBarSearch = view.findViewById(R.id.btnTopBarSearch);
        btnTopBarAvatar = view.findViewById(R.id.btnTopBarAvatar);
        btnAiGenerateFlashcard = view.findViewById(R.id.btnAiGenerateFlashcard);
        btnSaveAndStart = view.findViewById(R.id.btnSaveAndStart);
        btnSaveAndNext = view.findViewById(R.id.btnSaveAndNext);
    }

    private void setupListeners() {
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

        btnTopBarSearch.setOnClickListener(v -> showPreviewNotice(v));
        btnTopBarAvatar.setOnClickListener(v -> {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).selectTab(R.id.nav_profile);
            }
        });
        btnAiGenerateFlashcard.setOnClickListener(v -> showPreviewNotice(v));

        btnSaveAndStart.setOnClickListener(v -> {
            if (validateInputs() && getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).openSpacedRepetition();
            }
        });

        btnSaveAndNext.setOnClickListener(v -> {
            if (validateInputs()) {
                edtFront.setText("");
                edtBack.setText("");
                Snackbar.make(v, R.string.flashcard_saved_next_notice, Snackbar.LENGTH_SHORT).show();
            }
        });
    }

    private boolean validateInputs() {
        boolean isFrontValid = FormValidator.validateRequired(
                tilFront, edtFront, R.string.flashcard_front_error);
        boolean isBackValid = FormValidator.validateRequired(
                tilBack, edtBack, R.string.flashcard_back_error);
        return isFrontValid && isBackValid;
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
        chipSubjects = null;
        btnTopBarSearch = null;
        btnTopBarAvatar = null;
        btnAiGenerateFlashcard = null;
        btnSaveAndStart = null;
        btnSaveAndNext = null;
        super.onDestroyView();
    }
}
