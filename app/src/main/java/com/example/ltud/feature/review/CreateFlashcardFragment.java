package com.example.ltud.feature.review;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.lifecycle.ViewModelProvider;

import com.example.ltud.R;
import com.example.ltud.core.base.BaseFragment;
import com.example.ltud.core.state.UiState;
import com.example.ltud.core.ui.FormValidator;
import com.example.ltud.data.remote.dto.FlashcardDto;
import com.example.ltud.data.repository.AuthRepository;
import com.example.ltud.databinding.FragmentCreateFlashcardBinding;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

public final class CreateFlashcardFragment extends BaseFragment<FragmentCreateFlashcardBinding> {
    static final String RESULT_EDITED = "flashcard_edited";
    private static final String CARD_ID = "card_id";
    static final String RESULT_CHANGED = "flashcard_created";
    private static final String SUBJECT_ID = "subject_id";
    private static final String SUBJECT_NAME = "subject_name";
    private static final String FRONT = "front";
    private static final String BACK = "back";
    private static final String LINKED = "linked";
    private static final int FRONT_LIMIT = 2000;
    private static final int BACK_LIMIT = 5000;

    private FlashcardCreateViewModel viewModel;
    @Nullable private OnBackPressedCallback blockBackWhileSaving;

    @NonNull
    static CreateFlashcardFragment forCreate(long subjectId, @NonNull String subjectName) {
        Bundle args = new Bundle();
        args.putLong(SUBJECT_ID, subjectId);
        args.putString(SUBJECT_NAME, subjectName);
        return withArguments(args);
    }

    @NonNull
    static CreateFlashcardFragment forEdit(long cardId, @NonNull String subjectName, @NonNull String front,
                                           @NonNull String back, boolean linked) {
        Bundle args = new Bundle();
        args.putString(SUBJECT_NAME, subjectName);
        args.putLong(CARD_ID, cardId);
        args.putString(FRONT, front);
        args.putString(BACK, back);
        args.putBoolean(LINKED, linked);
        return withArguments(args);
    }

    @NonNull
    private static CreateFlashcardFragment withArguments(@NonNull Bundle args) {
        CreateFlashcardFragment fragment = new CreateFlashcardFragment();
        fragment.setArguments(args);
        return fragment;
    }

    @NonNull
    @Override
    protected FragmentCreateFlashcardBinding createBinding(@NonNull LayoutInflater inflater,
                                                          @Nullable ViewGroup container) {
        return FragmentCreateFlashcardBinding.inflate(inflater, container, false);
    }

    @Override
    protected void initViews() {
        FragmentCreateFlashcardBinding binding = getBinding();
        Bundle args = requireArguments();
        binding.tvFlashcardFormLimit.setText(getString(
                R.string.flashcard_form_limits, FRONT_LIMIT, BACK_LIMIT));
        String subject = args.getString(SUBJECT_NAME, "");

        viewModel = new ViewModelProvider(this).get(FlashcardCreateViewModel.class);
        if (args.containsKey(FRONT)) {
            binding.headerTopBar.setTitle(R.string.flashcard_form_edit_title);
            binding.tvFlashcardFormTitle.setText(R.string.flashcard_form_edit_heading);
            binding.tvFlashcardFormContext.setText(getString(R.string.flashcard_context_format, subject,
                    getString(args.getBoolean(LINKED)
                            ? R.string.flashcard_source_linked : R.string.flashcard_source_unlinked)));
            binding.edtFlashcardFront.setText(args.getString(FRONT));
            binding.edtFlashcardBack.setText(args.getString(BACK));
            binding.btnSaveFlashcard.setText(R.string.flashcard_form_save_changes);
        } else {
            binding.tvFlashcardFormTitle.setText(R.string.flashcard_form_create_heading);
            binding.tvFlashcardFormContext.setText(subject);
        }

        ViewCompat.setOnApplyWindowInsetsListener(binding.getRoot(), (view, insets) -> {
            int keyboard = insets.getInsets(WindowInsetsCompat.Type.ime()).bottom;
            int navigation = insets.getInsets(WindowInsetsCompat.Type.systemBars()).bottom;
            // MainActivity already adds system-bar padding around the fragment host.
            view.setPadding(0, 0, 0, Math.max(0, keyboard - navigation));
            return insets;
        });
    }

    @Override
    protected void initListeners() {
        getBinding().headerTopBar.setOnBackClickListener(view -> closeForm());
        getBinding().btnCancelFlashcard.setOnClickListener(view -> closeForm());
        blockBackWhileSaving = new OnBackPressedCallback(false) {
            @Override
            public void handleOnBackPressed() {
                // Keep the still-running submission on screen.
            }
        };
        requireActivity().getOnBackPressedDispatcher().addCallback(
                getViewLifecycleOwner(), blockBackWhileSaving);
        getBinding().btnSaveFlashcard.setOnClickListener(view -> saveFlashcard());
    }

    @Override
    protected void observeData() {
        viewModel.states().observe(getViewLifecycleOwner(), this::renderSubmission);
    }

    @Override
    public void onResume() {
        super.onResume();
        if (!AuthRepository.get(requireContext()).hasSession()) {
            getParentFragmentManager().popBackStack();
        }
    }

    private void saveFlashcard() {
        if (viewModel.isSaving()) {
            return;
        }
        FragmentCreateFlashcardBinding binding = getBinding();
        boolean validFront = validate(binding.tilFlashcardFront, binding.edtFlashcardFront,
                R.string.flashcard_front_error, FRONT_LIMIT);
        boolean validBack = validate(binding.tilFlashcardBack, binding.edtFlashcardBack,
                R.string.flashcard_back_error, BACK_LIMIT);
        long subjectId = requireArguments().getLong(SUBJECT_ID);
        long cardId = requireArguments().getLong(CARD_ID);
        if (subjectId <= 0 && cardId <= 0) {
            showMessage(getString(R.string.flashcard_subject_required));
        } else if (validFront && validBack) {
            viewModel.save(subjectId, cardId, FormValidator.getTrimmedText(binding.edtFlashcardFront),
                    FormValidator.getTrimmedText(binding.edtFlashcardBack));
        }
    }

    private boolean validate(@NonNull TextInputLayout layout, @NonNull TextInputEditText input,
                             int requiredError, int maxCharacters) {
        if (!FormValidator.validateRequired(layout, input, requiredError)) {
            return false;
        }
        String value = FormValidator.getTrimmedText(input);
        if (value.codePointCount(0, value.length()) > maxCharacters) {
            layout.setError(getString(R.string.flashcard_form_length_error, maxCharacters));
            return false;
        }
        return true;
    }

    private void renderSubmission(@NonNull UiState<FlashcardDto> state) {
        FragmentCreateFlashcardBinding binding = getBinding();
        boolean saving = state.getStatus() == UiState.Status.LOADING;
        binding.btnSaveFlashcard.setEnabled(!saving);
        binding.btnCancelFlashcard.setEnabled(!saving);
        binding.edtFlashcardFront.setEnabled(!saving);
        binding.edtFlashcardBack.setEnabled(!saving);
        if (blockBackWhileSaving != null) {
            blockBackWhileSaving.setEnabled(saving);
        }

        if (state.getStatus() == UiState.Status.SUCCESS) {
            viewModel.consumeSuccess();
            Bundle result = new Bundle();
            FlashcardDto card = state.getData();
            if (card != null && requireArguments().containsKey(CARD_ID)) {
                result.putString(FRONT, card.front);
                result.putString(BACK, card.back);
                getParentFragmentManager().setFragmentResult(RESULT_EDITED, result);
            }
            result.putBoolean("created", !requireArguments().containsKey(CARD_ID));
            getParentFragmentManager().setFragmentResult(RESULT_CHANGED, result);
            getParentFragmentManager().popBackStack();
        } else if (saving) {
            showMessage(getString(R.string.flashcard_form_saving));
        } else {
            showMessage(state.getErrorMessage());
        }
    }

    private void showMessage(@Nullable String message) {
        getBinding().tvFlashcardFormState.setText(message);
        getBinding().tvFlashcardFormState.setVisibility(message == null ? View.GONE : View.VISIBLE);
    }

    private void closeForm() {
        if (!viewModel.isSaving()) {
            getParentFragmentManager().popBackStack();
        }
    }

    @Override
    protected void releaseViews() {
        blockBackWhileSaving = null;
    }
}
