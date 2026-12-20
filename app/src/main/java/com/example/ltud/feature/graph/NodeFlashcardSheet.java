package com.example.ltud.feature.graph;

import android.app.Dialog;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import androidx.fragment.app.FragmentManager;
import androidx.lifecycle.ViewModelProvider;

import com.example.ltud.R;
import com.example.ltud.data.remote.dto.FlashcardDraftDto;
import com.example.ltud.data.repository.FlashcardRepository;
import com.example.ltud.databinding.ItemNodeFlashcardDraftBinding;
import com.example.ltud.databinding.SheetNodeFlashcardsBinding;
import com.example.ltud.core.ui.StudyMarkdownRenderer;
import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.google.android.material.checkbox.MaterialCheckBox;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.util.ArrayList;
import java.util.List;

public final class NodeFlashcardSheet extends BottomSheetDialogFragment {
    private static final String TAG = "node_flashcards";
    private static final String SUBJECT = "subject_id";
    private static final String NODE = "node_id";
    private static final String TITLE = "node_title";

    private SheetNodeFlashcardsBinding binding;
    private NodeFlashcardViewModel model;
    private final List<ItemNodeFlashcardDraftBinding> rows = new ArrayList<>();
    private boolean updatingSelectAll;

    public NodeFlashcardSheet() {
        super(R.layout.sheet_node_flashcards);
    }

    static void show(FragmentManager manager, long subjectId, long nodeId, String title) {
        if (manager.isStateSaved() || manager.findFragmentByTag(TAG) != null) return;
        NodeFlashcardSheet sheet = new NodeFlashcardSheet();
        Bundle arguments = new Bundle();
        arguments.putLong(SUBJECT, subjectId);
        arguments.putLong(NODE, nodeId);
        arguments.putString(TITLE, title);
        sheet.setArguments(arguments);
        sheet.showNow(manager, TAG);
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle state) {
        BottomSheetDialog dialog = (BottomSheetDialog) super.onCreateDialog(state);
        BottomSheetBehavior<?> behavior = dialog.getBehavior();
        int height = requireActivity().findViewById(android.R.id.content).getHeight();
        if (height > 0) behavior.setMaxHeight(Math.round(height * 0.92f));
        behavior.setSkipCollapsed(true);
        behavior.setState(BottomSheetBehavior.STATE_EXPANDED);
        return dialog;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle state) {
        super.onViewCreated(view, state);
        binding = SheetNodeFlashcardsBinding.bind(view);
        model = new ViewModelProvider(this).get(NodeFlashcardViewModel.class);

        Bundle args = requireArguments();
        long subjectId = args.getLong(SUBJECT);
        long nodeId = args.getLong(NODE);
        binding.nodeCardsNode.setText(args.getString(TITLE));
        binding.nodeCardsSlider.setValueTo(FlashcardRepository.MAX_NODE_DRAFTS);
        binding.nodeCardsSlider.setValue(model.count);
        showCount();
        binding.nodeCardsSlider.addOnChangeListener((slider, value, fromUser) -> {
            model.count = (int) value;
            showCount();
        });
        binding.nodeCardsCancel.setOnClickListener(button -> dismiss());
        binding.nodeCardsAction.setOnClickListener(button -> {
            if (model.phase.getValue() == NodeFlashcardViewModel.Phase.SETUP) {
                model.generate(subjectId, nodeId);
            } else if (validateSelected()) {
                hideEditorKeyboard();
                model.save(subjectId);
            }
        });
        binding.nodeCardsSelectAll.addOnCheckedStateChangedListener((button, stateValue) -> {
            if (updatingSelectAll) return;
            updatingSelectAll = true;
            boolean keep = stateValue == MaterialCheckBox.STATE_CHECKED;
            for (ItemNodeFlashcardDraftBinding row : rows) row.nodeCardKeep.setChecked(keep);
            updatingSelectAll = false;
            updateSelection();
        });
        model.phase.observe(getViewLifecycleOwner(), this::render);
    }

    private void showCount() {
        binding.nodeCardsCount.setText(getString(R.string.node_cards_count, model.count,
                FlashcardRepository.MAX_NODE_DRAFTS));
    }

    private void render(NodeFlashcardViewModel.Phase phase) {
        if (phase == NodeFlashcardViewModel.Phase.SAVED) {
            Toast.makeText(requireContext(), R.string.node_cards_saved, Toast.LENGTH_SHORT).show();
            dismissAllowingStateLoss();
            return;
        }
        boolean setup = phase == NodeFlashcardViewModel.Phase.SETUP;
        boolean preview = phase == NodeFlashcardViewModel.Phase.PREVIEW;
        boolean saving = phase == NodeFlashcardViewModel.Phase.SAVING;
        boolean busy = phase == NodeFlashcardViewModel.Phase.GENERATING || saving;
        setCancelable(!saving);
        binding.nodeCardsSetup.setVisibility(setup ? View.VISIBLE : View.GONE);
        binding.nodeCardsLoading.setVisibility(busy ? View.VISIBLE : View.GONE);
        binding.nodeCardsLoadingText.setText(saving ? R.string.node_cards_saving
                : R.string.node_cards_generating);
        binding.nodeCardsCancel.setVisibility(saving ? View.GONE : View.VISIBLE);
        binding.nodeCardsSelectAll.setVisibility(preview ? View.VISIBLE : View.GONE);
        binding.nodeCardsScroll.setVisibility(preview ? View.VISIBLE : View.GONE);
        binding.nodeCardsAction.setVisibility(busy ? View.GONE : View.VISIBLE);
        binding.nodeCardsError.setVisibility(model.errorText == 0 ? View.GONE : View.VISIBLE);
        if (model.errorText != 0) binding.nodeCardsError.setText(model.errorText);
        if (setup) {
            binding.nodeCardsAction.setText(R.string.node_cards_generate);
            binding.nodeCardsAction.setEnabled(true);
        }
        if (preview) {
            if (rows.isEmpty()) bindDrafts();
            updateSelection();
        }
    }

    private void bindDrafts() {
        for (int index = 0; index < model.drafts.size(); index++) {
            NodeFlashcardViewModel.Draft draft = model.drafts.get(index);
            ItemNodeFlashcardDraftBinding row = ItemNodeFlashcardDraftBinding.inflate(
                    getLayoutInflater(), binding.nodeCardsList, false);
            row.getRoot().setSaveFromParentEnabled(false);
            rows.add(row);
            binding.nodeCardsList.addView(row.getRoot());
            row.nodeCardKeep.setText(getString(R.string.node_cards_keep, index + 1));
            row.nodeCardKeep.setChecked(draft.selected);
            row.nodeCardKeep.setOnCheckedChangeListener((button, checked) -> {
                draft.selected = checked;
                if (!updatingSelectAll) updateSelection();
            });
            row.nodeCardFrontInput.setText(draft.front);
            row.nodeCardBackInput.setText(draft.back);
            row.nodeCardEdit.setOnClickListener(button -> {
                if (draft.editing) {
                    readEdits(row, draft);
                    if (!validateFields(row, draft)) return;
                    hideEditorKeyboard();
                }
                showEditing(row, draft, !draft.editing);
            });
            showEditing(row, draft, draft.editing);
        }
    }

    private void updateSelection() {
        int checked = 0;
        for (NodeFlashcardViewModel.Draft draft : model.drafts) {
            if (draft.selected) checked++;
        }
        updatingSelectAll = true;
        binding.nodeCardsSelectAll.setCheckedState(checked == 0 ? MaterialCheckBox.STATE_UNCHECKED
                : checked == rows.size() ? MaterialCheckBox.STATE_CHECKED
                : MaterialCheckBox.STATE_INDETERMINATE);
        updatingSelectAll = false;
        binding.nodeCardsAction.setText(getResources().getQuantityString(R.plurals.node_cards_save,
                checked, checked));
        binding.nodeCardsAction.setEnabled(checked > 0);
    }

    private void showEditing(ItemNodeFlashcardDraftBinding row, NodeFlashcardViewModel.Draft draft,
                             boolean editing) {
        draft.editing = editing;
        row.nodeCardFields.setVisibility(editing ? View.VISIBLE : View.GONE);
        row.nodeCardPreview.setVisibility(editing ? View.GONE : View.VISIBLE);
        row.nodeCardEdit.setText(editing ? R.string.node_cards_preview : R.string.flashcard_form_edit);
        if (!editing) {
            StudyMarkdownRenderer.render(row.nodeCardFront, draft.front);
            StudyMarkdownRenderer.render(row.nodeCardBack, draft.back);
        }
    }

    private static void readEdits(ItemNodeFlashcardDraftBinding row, NodeFlashcardViewModel.Draft draft) {
        draft.front = row.nodeCardFrontInput.getText().toString();
        draft.back = row.nodeCardBackInput.getText().toString();
    }

    private void hideEditorKeyboard() {
        View root = binding.getRoot();
        View focused = root.findFocus();
        if (focused instanceof TextInputEditText) focused.clearFocus();
        WindowInsetsControllerCompat controller = ViewCompat.getWindowInsetsController(root);
        if (controller != null) controller.hide(WindowInsetsCompat.Type.ime());
    }

    private boolean validateSelected() {
        for (int i = 0; i < rows.size(); i++) {
            NodeFlashcardViewModel.Draft draft = model.drafts.get(i);
            if (!draft.selected) continue;
            ItemNodeFlashcardDraftBinding row = rows.get(i);
            readEdits(row, draft);
            if (!validateFields(row, draft)) {
                showEditing(row, draft, true);
                if (row.nodeCardFrontField.getError() != null) {
                    row.nodeCardFrontInput.requestFocus();
                } else {
                    row.nodeCardBackInput.requestFocus();
                }
                return false;
            }
            // Keep the rendered preview in sync if saving fails.
            showEditing(row, draft, false);
        }
        return true;
    }

    private boolean validateFields(ItemNodeFlashcardDraftBinding row, NodeFlashcardViewModel.Draft draft) {
        boolean frontValid = validateField(row.nodeCardFrontField, draft.front,
                FlashcardDraftDto.FRONT_LIMIT, R.string.flashcard_front_error);
        boolean backValid = validateField(row.nodeCardBackField, draft.back,
                FlashcardDraftDto.BACK_LIMIT, R.string.flashcard_back_error);
        return frontValid && backValid;
    }

    private boolean validateField(TextInputLayout field, String value, int limit, int blankMessage) {
        String text = value.trim();
        String error = text.isEmpty() ? getString(blankMessage)
                : text.codePointCount(0, text.length()) > limit
                ? getString(R.string.flashcard_form_length_error, limit) : null;
        field.setError(error);
        return error == null;
    }

    @Override
    public void onDestroyView() {
        for (int i = 0; i < rows.size(); i++) readEdits(rows.get(i), model.drafts.get(i));
        rows.clear();
        binding = null;
        super.onDestroyView();
    }
}
