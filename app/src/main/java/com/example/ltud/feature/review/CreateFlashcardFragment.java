package com.example.ltud.feature.review;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.widget.SwitchCompat;
import androidx.fragment.app.Fragment;

import com.example.ltud.R;
import com.example.ltud.core.components.AppHeaderView;
import com.example.ltud.core.components.GlobalSearchDialog;
import com.example.ltud.core.preferences.AppPreferences;
import com.example.ltud.core.ui.FormValidator;
import com.example.ltud.data.remote.dto.SubjectDto;
import com.example.ltud.data.repository.AuthRepository;
import com.example.ltud.data.repository.FlashcardRepository;
import com.example.ltud.data.repository.SubjectRepository;
import com.example.ltud.feature.auth.AuthErrorText;
import com.example.ltud.feature.home.BottomNavHelper;
import com.example.ltud.feature.home.MainActivity;
import com.example.ltud.feature.profile.ProfileAvatarStorage;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

public final class CreateFlashcardFragment extends Fragment {

    private AppHeaderView headerTopBar;
    private TextView tvLinkedNodePill;
    private TextInputLayout tilFront;
    private TextInputLayout tilBack;
    private TextInputEditText edtFront;
    private TextInputEditText edtBack;
    private ChipGroup chipSubjects;
    private ChipGroup chipDifficulty;
    private SwitchCompat switchAddToSm2;
    private View btnAiGenerateFlashcard;
    private View btnSaveAndStart;
    private View btnSaveAndNext;
    private AppPreferences appPreferences;
    private AuthRepository authRepository;
    private SubjectRepository subjectRepository;
    private FlashcardRepository flashcardRepository;
    private long selectedRemoteSubjectId = -1L;
    private boolean savingInProgress = false;

    public CreateFlashcardFragment() {
        super(R.layout.fragment_create_flashcard);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        appPreferences = new AppPreferences(requireContext().getApplicationContext());
        authRepository = AuthRepository.get(requireContext().getApplicationContext());
        subjectRepository = new SubjectRepository(requireContext().getApplicationContext());
        flashcardRepository = new FlashcardRepository(requireContext().getApplicationContext());
        initViews(view);
        setupListeners();
        if (isRemoteSessionActive()) {
            loadRemoteSubjects();
        }
    }

    private boolean isRemoteSessionActive() {
        return appPreferences != null
                && authRepository != null
                && !appPreferences.isGuestSelected()
                && authRepository.hasSession();
    }

    private void initViews(@NonNull View view) {
        headerTopBar = view.findViewById(R.id.headerTopBar);
        tvLinkedNodePill = view.findViewById(R.id.tvLinkedNodePill);
        tilFront = view.findViewById(R.id.tilFlashcardFront);
        tilBack = view.findViewById(R.id.tilFlashcardBack);
        edtFront = view.findViewById(R.id.edtFlashcardFront);
        edtBack = view.findViewById(R.id.edtFlashcardBack);
        chipSubjects = view.findViewById(R.id.chipGroupSubjects);
        chipDifficulty = view.findViewById(R.id.chipGroupDifficulty);
        switchAddToSm2 = view.findViewById(R.id.switchAddToSm2);
        btnAiGenerateFlashcard = view.findViewById(R.id.btnAiGenerateFlashcard);
        btnSaveAndStart = view.findViewById(R.id.btnSaveAndStart);
        btnSaveAndNext = view.findViewById(R.id.btnSaveAndNext);
    }

    private void setupListeners() {
        chipSubjects.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) {
                return;
            }
            int id = checkedIds.get(0);
            if (id == R.id.chipSubjectMath204) {
                tvLinkedNodePill.setText(R.string.flashcard_linked_math204);
            } else if (id == R.id.chipSubjectCs201) {
                tvLinkedNodePill.setText(R.string.flashcard_linked_cs201);
            } else {
                tvLinkedNodePill.setText(R.string.flashcard_linked_cs202);
            }
        });

        ProfileAvatarStorage.bindHeaderOnResume(getViewLifecycleOwner(), headerTopBar);
        headerTopBar.setOnActionClickListener(v -> GlobalSearchDialog.show(
                requireContext(),
                (subjectId, subjectName) -> MainActivity.withHost(
                        this, host -> host.openKnowledgeGraph(subjectId, subjectName))
        ));
        BottomNavHelper.bindFragmentProfileAvatar(this, headerTopBar);
        btnAiGenerateFlashcard.setOnClickListener(v -> MainActivity.showPreviewNotice(this, v));

        btnSaveAndStart.setOnClickListener(v -> {
            if (!validateInputs()) {
                return;
            }
            if (isRemoteSessionActive()) {
                submitRemoteFlashcard(v, true);
                return;
            }
            MainActivity.withHost(this, MainActivity::openSpacedRepetition);
        });

        btnSaveAndNext.setOnClickListener(v -> {
            if (!validateInputs()) {
                return;
            }
            if (isRemoteSessionActive()) {
                submitRemoteFlashcard(v, false);
                return;
            }
            edtFront.setText("");
            edtBack.setText("");
            Snackbar.make(v, R.string.flashcard_saved_next_notice, Snackbar.LENGTH_SHORT).show();
        });
    }

    private void loadRemoteSubjects() {
        if (subjectRepository == null) {
            return;
        }
        subjectRepository.listSubjects(1, 30, null, "updated_at_desc", result -> {
            if (!isAdded() || chipSubjects == null) {
                return;
            }
            if (!result.isSuccess() || result.value == null || result.value.subjects.isEmpty()) {
                selectedRemoteSubjectId = -1L;
                return;
            }
            chipSubjects.removeAllViews();
            boolean first = true;
            for (SubjectDto subject : result.value.subjects) {
                Chip chip = new Chip(requireContext());
                int chipViewId = View.generateViewId();
                chip.setId(chipViewId);
                chip.setText(subject.name);
                chip.setCheckable(true);
                chip.setTag(subject);
                chipSubjects.addView(chip);
                if (first) {
                    chipSubjects.check(chipViewId);
                    selectedRemoteSubjectId = subject.id;
                    tvLinkedNodePill.setText(subject.name);
                    first = false;
                }
            }
            chipSubjects.setOnCheckedStateChangeListener((group, checkedIds) -> {
                if (checkedIds.isEmpty()) {
                    return;
                }
                View checked = group.findViewById(checkedIds.get(0));
                if (checked != null && checked.getTag() instanceof SubjectDto) {
                    SubjectDto selected = (SubjectDto) checked.getTag();
                    selectedRemoteSubjectId = selected.id;
                    tvLinkedNodePill.setText(selected.name);
                }
            });
        });
    }

    private void submitRemoteFlashcard(@NonNull View anchor, boolean startSessionAfterSave) {
        if (savingInProgress) {
            return;
        }
        if (selectedRemoteSubjectId <= 0) {
            Toast.makeText(requireContext(), R.string.flashcard_subject_required,
                    Toast.LENGTH_SHORT).show();
            return;
        }
        String front = FormValidator.getTrimmedText(edtFront);
        String back = FormValidator.getTrimmedText(edtBack);
        int difficulty = resolveSelectedDifficulty();
        boolean isSuspended = switchAddToSm2 != null && !switchAddToSm2.isChecked();

        setSaveButtonsEnabled(false);
        flashcardRepository.createFlashcard(
                selectedRemoteSubjectId,
                null,
                front,
                back,
                difficulty,
                isSuspended,
                result -> {
                    if (!isAdded()) {
                        return;
                    }
                    setSaveButtonsEnabled(true);
                    if (!result.isSuccess()) {
                        Toast.makeText(requireContext(), AuthErrorText.forResult(result),
                                Toast.LENGTH_SHORT).show();
                        return;
                    }
                    edtFront.setText("");
                    edtBack.setText("");
                    if (startSessionAfterSave) {
                        MainActivity.withHost(this, MainActivity::openSpacedRepetition);
                    } else {
                        Snackbar.make(anchor, R.string.flashcard_saved_next, Snackbar.LENGTH_SHORT)
                                .show();
                    }
                }
        );
    }

    private int resolveSelectedDifficulty() {
        if (chipDifficulty == null) {
            return 2;
        }
        int checkedId = chipDifficulty.getCheckedChipId();
        if (checkedId == R.id.chipDiffEasy) {
            return 1;
        }
        if (checkedId == R.id.chipDiffHard) {
            return 3;
        }
        return 2;
    }

    private void setSaveButtonsEnabled(boolean enabled) {
        savingInProgress = !enabled;
        if (btnSaveAndStart != null) {
            btnSaveAndStart.setEnabled(enabled);
        }
        if (btnSaveAndNext != null) {
            btnSaveAndNext.setEnabled(enabled);
        }
    }

    private boolean validateInputs() {
        boolean isFrontValid = FormValidator.validateRequired(
                tilFront, edtFront, R.string.flashcard_front_error);
        boolean isBackValid = FormValidator.validateRequired(
                tilBack, edtBack, R.string.flashcard_back_error);
        return isFrontValid && isBackValid;
    }

    @Override
    public void onDestroyView() {
        headerTopBar = null;
        tvLinkedNodePill = null;
        tilFront = null;
        tilBack = null;
        edtFront = null;
        edtBack = null;
        chipSubjects = null;
        chipDifficulty = null;
        switchAddToSm2 = null;
        btnAiGenerateFlashcard = null;
        btnSaveAndStart = null;
        btnSaveAndNext = null;
        super.onDestroyView();
    }
}
