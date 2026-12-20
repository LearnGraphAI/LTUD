package com.example.ltud.feature.review;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.ConcatAdapter;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.ltud.R;
import com.example.ltud.core.base.BaseFragment;
import com.example.ltud.data.remote.dto.FlashcardDto;
import com.example.ltud.data.remote.dto.SubjectDto;
import com.example.ltud.databinding.FragmentFlashcardLibraryBinding;
import com.example.ltud.feature.home.MainNavigator;
import com.example.ltud.feature.home.MainTab;
import com.google.android.material.snackbar.Snackbar;

import java.util.List;

public final class FlashcardLibraryFragment extends BaseFragment<FragmentFlashcardLibraryBinding> {
    private static final String MANAGEMENT = "management";
    private FlashcardLibraryViewModel viewModel;
    private SubjectIntroAdapter intro;

    public static FlashcardLibraryFragment newInstance(long subjectId, boolean management) {
        Bundle args = new Bundle();
        args.putLong(FlashcardLibraryViewModel.SELECTED_SUBJECT_ID, subjectId);
        args.putBoolean(MANAGEMENT, management);
        FlashcardLibraryFragment fragment = new FlashcardLibraryFragment();
        fragment.setArguments(args);
        return fragment;
    }

    public boolean isManagement() {
        return requireArguments().getBoolean(MANAGEMENT);
    }
    private FlashcardLibraryAdapter adapter;
    @Nullable private List<SubjectDto> displayedSubjects;
    @Nullable private SubjectDto selectedSubject;

    @NonNull
    @Override
    protected FragmentFlashcardLibraryBinding createBinding(@NonNull LayoutInflater inflater,
                                                           @Nullable ViewGroup container) {
        return FragmentFlashcardLibraryBinding.inflate(inflater, container, false);
    }

    @Override
    protected void initViews() {
        viewModel = new ViewModelProvider(this).get(FlashcardLibraryViewModel.class);
        adapter = new FlashcardLibraryAdapter(this::openDetail, isManagement());
        FragmentFlashcardLibraryBinding b = getBinding();
        b.description.setVisibility(isManagement() ? View.VISIBLE : View.GONE);
        b.createBar.setVisibility(isManagement() ? View.VISIBLE : View.GONE);
        b.schedule.setVisibility(isManagement() ? View.GONE : View.VISIBLE);
        if (!isManagement()) {
            b.headerTopBar.setTitle(R.string.cards_by_subject);
            intro = new SubjectIntroAdapter(
                    subject -> MainNavigator.withNavigator(this,
                            nav -> nav.openKnowledgeGraph(subject.id, subject.name)),
                    subject -> MainNavigator.withNavigator(this,
                            nav -> nav.openFlashcardLibrary(subject.id)));
        }
        getBinding().rvFlashcards.setLayoutManager(new LinearLayoutManager(requireContext()));
        b.rvFlashcards.setAdapter(isManagement() ? adapter : new ConcatAdapter(intro, adapter));
    }

    @Override
    protected void initListeners() {
        FragmentFlashcardLibraryBinding binding = getBinding();
        binding.headerTopBar.setOnBackClickListener(view -> getParentFragmentManager().popBackStack());
        binding.subjectChoice.setOnItemClickListener((parent, row, index, id) -> {
            if (displayedSubjects != null && index < displayedSubjects.size()) {
                viewModel.selectSubject(displayedSubjects.get(index));
            }
        });
        binding.schedule.setOnClickListener(v ->
                MainNavigator.withNavigator(this, nav -> nav.selectTab(MainTab.REVIEW)));
        binding.btnCreateFlashcard.setOnClickListener(view -> openCreate());
        binding.btnRetryFlashcards.setOnClickListener(view -> viewModel.retry());
        binding.btnLoadMoreFlashcards.setOnClickListener(view -> viewModel.loadMore());
        getParentFragmentManager().setFragmentResultListener(
                CreateFlashcardFragment.RESULT_CHANGED, getViewLifecycleOwner(), (key, result) -> {
                    viewModel.refreshCards();
                    if (result.getBoolean("created")) {
                        Snackbar.make(getBinding().getRoot(), R.string.flashcard_form_created,
                                Snackbar.LENGTH_SHORT).show();
                    }
                });
    }

    @Override
    protected void observeData() {
        viewModel.states().observe(getViewLifecycleOwner(), this::render);
    }

    @Override
    protected void loadData() {
        viewModel.start();
        if (!isManagement() && viewModel.states().getValue() != null
                && viewModel.states().getValue().phase == FlashcardLibraryViewModel.Phase.READY) {
            viewModel.refreshCards();
        }
    }

    private void render(@NonNull FlashcardLibraryViewModel.State state) {
        FragmentFlashcardLibraryBinding binding = getBinding();
        selectedSubject = state.selectedSubject;
        renderSubjects(state);
        adapter.submitList(state.cards);
        if (intro != null) {
            intro.submitList(selectedSubject == null ? java.util.Collections.emptyList()
                    : java.util.Collections.singletonList(state));
        }

        boolean loading = state.phase == FlashcardLibraryViewModel.Phase.SUBJECTS_LOADING
                || state.phase == FlashcardLibraryViewModel.Phase.CARDS_LOADING
                || state.phase == FlashcardLibraryViewModel.Phase.NEXT_LOADING;
        binding.progressFlashcards.setVisibility(loading ? View.VISIBLE : View.GONE);
        binding.btnCreateFlashcard.setEnabled(selectedSubject != null);
        binding.btnRetryFlashcards.setVisibility(
                state.phase == FlashcardLibraryViewModel.Phase.SUBJECTS_FAILED
                        || state.phase == FlashcardLibraryViewModel.Phase.CARDS_FAILED
                        ? View.VISIBLE : View.GONE);
        binding.btnLoadMoreFlashcards.setVisibility(state.hasNext ? View.VISIBLE : View.GONE);
        binding.btnLoadMoreFlashcards.setEnabled(!loading);
        binding.btnLoadMoreFlashcards.setText(state.phase == FlashcardLibraryViewModel.Phase.NEXT_FAILED
                ? R.string.review_queue_retry : R.string.flashcard_library_load_more);

        String message = state.error;
        if (state.phase == FlashcardLibraryViewModel.Phase.NO_SUBJECTS) {
            message = getString(R.string.flashcard_library_no_subjects);
        } else if (state.phase == FlashcardLibraryViewModel.Phase.READY && state.cards.isEmpty()) {
            message = getString(R.string.flashcard_library_empty);
        }
        binding.tvFlashcardState.setText(message);
        binding.tvFlashcardState.setVisibility(message == null ? View.GONE : View.VISIBLE);
    }

    private void renderSubjects(@NonNull FlashcardLibraryViewModel.State state) {
        FragmentFlashcardLibraryBinding binding = getBinding();
        if (displayedSubjects != state.subjects) {
            displayedSubjects = state.subjects;
            String[] names = new String[displayedSubjects.size()];
            for (int i = 0; i < names.length; i++) {
                names[i] = subjectLabel(displayedSubjects.get(i));
            }
            binding.subjectChoice.setSimpleItems(names);
        }
        binding.subjectPicker.setVisibility(isManagement() || selectedSubject == null
                || state.subjects.size() < 2 ? View.GONE : View.VISIBLE);
        binding.managementSubject.setVisibility(isManagement() && selectedSubject != null
                ? View.VISIBLE : View.GONE);
        if (selectedSubject != null) {
            binding.managementSubject.setText(selectedSubject.name);
            if (!isManagement()) {
                binding.headerTopBar.setSubtitle(selectedSubject.name);
            }
        }
        binding.subjectChoice.setText(selectedSubject == null ? "" : subjectLabel(selectedSubject), false);
    }

    @NonNull
    private String subjectLabel(@NonNull SubjectDto subject) {
        if (subject.code == null || subject.code.isEmpty()) {
            return subject.name;
        }
        return getString(R.string.flashcard_context_format, subject.name, subject.code);
    }

    private void openCreate() {
        SubjectDto subject = selectedSubject;
        if (subject != null) {
            MainNavigator.withNavigator(this, navigator -> navigator.openFlashcardForm(
                    CreateFlashcardFragment.forCreate(subject.id, subject.name)));
        }
    }

    private void openDetail(@NonNull FlashcardDto card) {
        SubjectDto subject = selectedSubject;
        if (subject != null && card.subjectId == subject.id) {
            MainNavigator.withNavigator(this, navigator -> navigator.openFlashcardDetail(card, subject.name));
        }
    }

    @Override
    protected void releaseViews() {
        getBinding().rvFlashcards.setAdapter(null);
        displayedSubjects = null;
        selectedSubject = null;
        adapter = null;
        intro = null;
    }
}
