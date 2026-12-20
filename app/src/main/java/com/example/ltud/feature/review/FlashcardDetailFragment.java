package com.example.ltud.feature.review;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.ltud.R;
import com.example.ltud.core.ui.StudyMarkdownRenderer;
import com.example.ltud.core.base.BaseFragment;
import com.example.ltud.data.remote.dto.FlashcardDto;
import com.example.ltud.data.repository.AuthRepository;
import com.example.ltud.databinding.FragmentFlashcardDetailBinding;
import com.example.ltud.feature.home.MainNavigator;

public final class FlashcardDetailFragment extends BaseFragment<FragmentFlashcardDetailBinding> {
    private static final String CARD_ID = "card_id";
    private static final String SUBJECT_NAME = "subject_name";
    private static final String LINKED = "linked";
    private static final String FRONT = "front";
    private static final String BACK = "back";

    @NonNull
    public static FlashcardDetailFragment newInstance(@NonNull FlashcardDto card,
                                                      @NonNull String subjectName) {
        Bundle args = new Bundle();
        args.putLong(CARD_ID, card.id);
        args.putString("node_title", card.nodeTitle);
        args.putString(SUBJECT_NAME, subjectName);
        args.putBoolean(LINKED, card.nodeId != null);
        args.putString(FRONT, card.front);
        args.putString(BACK, card.back);
        FlashcardDetailFragment fragment = new FlashcardDetailFragment();
        fragment.setArguments(args);
        return fragment;
    }

    @NonNull
    @Override
    protected FragmentFlashcardDetailBinding createBinding(@NonNull LayoutInflater inflater,
                                                          @Nullable ViewGroup container) {
        return FragmentFlashcardDetailBinding.inflate(inflater, container, false);
    }

    @Override
    protected void initViews() {
        Bundle args = requireArguments();
        getBinding().tvFlashcardSubject.setText(args.getString(SUBJECT_NAME));
        getBinding().tvFlashcardSource.setText(args.getBoolean(LINKED)
                ? R.string.flashcard_source_linked : R.string.flashcard_source_unlinked);
        if (args.getString("node_title") != null) {
            getBinding().tvFlashcardSource.setText(getString(R.string.card_node, args.getString("node_title")));
        }
        renderContent(args);
    }

    @Override
    protected void initListeners() {
        getParentFragmentManager().setFragmentResultListener(CreateFlashcardFragment.RESULT_EDITED,
                getViewLifecycleOwner(), (key, result) -> {
                    requireArguments().putString(FRONT, result.getString(FRONT));
                    requireArguments().putString(BACK, result.getString(BACK));
                    renderContent(result);
                });
        getChildFragmentManager().setFragmentResultListener(FlashcardDeleteDialog.TAG,
                getViewLifecycleOwner(), (key, result) -> {
                    getParentFragmentManager().setFragmentResult(CreateFlashcardFragment.RESULT_CHANGED, result);
                    getParentFragmentManager().popBackStack();
                });
        getBinding().headerTopBar.setOnBackClickListener(view -> getParentFragmentManager().popBackStack());
        getBinding().btnEditFlashcard.setOnClickListener(view -> openEdit());
        getBinding().btnDeleteFlashcard.setOnClickListener(view -> {
            if (getChildFragmentManager().findFragmentByTag(FlashcardDeleteDialog.TAG) == null) {
                FlashcardDeleteDialog.create(requireArguments().getLong(CARD_ID))
                        .showNow(getChildFragmentManager(), FlashcardDeleteDialog.TAG);
            }
        });
    }

    @Override
    public void onResume() {
        super.onResume();
        if (!AuthRepository.get(requireContext()).hasSession()) {
            getParentFragmentManager().popBackStack();
        }
    }

    private void renderContent(@NonNull Bundle content) {
        StudyMarkdownRenderer.render(getBinding().tvFlashcardFront, content.getString(FRONT));
        StudyMarkdownRenderer.render(getBinding().tvFlashcardBack, content.getString(BACK));
    }

    private void openEdit() {
        Bundle args = requireArguments();
        MainNavigator.withNavigator(this, navigator -> navigator.openFlashcardForm(
                CreateFlashcardFragment.forEdit(args.getLong(CARD_ID), args.getString(SUBJECT_NAME, ""),
                        args.getString(FRONT, ""), args.getString(BACK, ""), args.getBoolean(LINKED))));
    }
}
