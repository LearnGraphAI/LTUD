package com.example.ltud.feature.quiz;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.ltud.R;
import com.example.ltud.core.base.BaseFragment;
import com.example.ltud.core.state.UiState;
import com.example.ltud.data.remote.dto.QuizDtos;
import com.example.ltud.data.remote.dto.SubjectDto;
import com.example.ltud.databinding.FragmentQuizLibraryBinding;
import com.example.ltud.feature.quiz.model.QuizLibraryStatus;
import com.google.android.material.chip.Chip;
import com.google.android.material.snackbar.Snackbar;

import java.util.Collections;
import java.util.List;

/**
 * 06.Q — Quiz AI library screen backed by GET /api/v1/quizzes.
 */
public final class QuizLibraryFragment extends BaseFragment<FragmentQuizLibraryBinding>
        implements QuizLibraryAdapter.Listener {

    private QuizFlowViewModel viewModel;
    private QuizLibraryAdapter adapter;
    @Nullable
    private Long selectedSubjectId;

    @NonNull
    public static QuizLibraryFragment newInstance() {
        return new QuizLibraryFragment();
    }

    @NonNull
    @Override
    protected FragmentQuizLibraryBinding createBinding(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container
    ) {
        return FragmentQuizLibraryBinding.inflate(inflater, container, false);
    }

    @Override
    protected void initViews() {
        viewModel = new ViewModelProvider(requireActivity()).get(QuizFlowViewModel.class);
        adapter = new QuizLibraryAdapter(this);
        FragmentQuizLibraryBinding b = getBinding();
        b.rvQuizzes.setLayoutManager(new LinearLayoutManager(requireContext()));
        b.rvQuizzes.setAdapter(adapter);
    }

    @Override
    protected void initListeners() {
        FragmentQuizLibraryBinding b = getBinding();
        b.headerTopBar.setOnBackClickListener(v -> requireActivity().finish());

        b.toggleStatus.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (!isChecked) return;
            if (checkedId == R.id.btnStatusNotStarted) {
                viewModel.setStatusFilter(QuizLibraryStatus.NOT_STARTED);
            } else if (checkedId == R.id.btnStatusInProgress) {
                viewModel.setStatusFilter(QuizLibraryStatus.IN_PROGRESS);
            } else if (checkedId == R.id.btnStatusCompleted) {
                viewModel.setStatusFilter(QuizLibraryStatus.COMPLETED);
            } else {
                viewModel.setStatusFilter(null);
            }
        });

        View.OnClickListener openCreate = v -> QuizNavigator.withNavigator(
                this, nav -> nav.openCreate(null, selectedSubjectId != null ? selectedSubjectId : 0L));
        b.btnCreateQuiz.setOnClickListener(openCreate);
        b.btnEmptyCta.setOnClickListener(openCreate);
        b.btnOpenFlashcards.setOnClickListener(v ->
                QuizNavigator.withNavigator(this, QuizNavigator::openFlashcards));
    }

    @Override
    protected void observeData() {
        viewModel.getSubjectsState().observe(getViewLifecycleOwner(), this::renderSubjectChips);
        viewModel.getLibraryState().observe(getViewLifecycleOwner(), this::renderLibrary);
    }

    @Override
    protected void loadData() {
        viewModel.loadSubjects();
        viewModel.loadLibrary();
    }

    @Override
    public void onResume() {
        super.onResume();
        if (viewModel != null) {
            viewModel.loadLibrary();
        }
    }

    private void renderSubjectChips(@NonNull UiState<List<SubjectDto>> state) {
        if (!hasBinding() || state.getData() == null) return;
        FragmentQuizLibraryBinding b = getBinding();
        b.chipGroupSubject.setOnCheckedStateChangeListener(null);
        b.chipGroupSubject.removeAllViews();

        Chip allChip = (Chip) getLayoutInflater().inflate(
                R.layout.item_quiz_filter_chip, b.chipGroupSubject, false);
        allChip.setId(View.generateViewId());
        allChip.setText(R.string.quiz_filter_all);
        allChip.setTag(null);
        allChip.setChecked(selectedSubjectId == null);
        b.chipGroupSubject.addView(allChip);

        for (SubjectDto subject : state.getData()) {
            Chip chip = (Chip) getLayoutInflater().inflate(
                    R.layout.item_quiz_filter_chip, b.chipGroupSubject, false);
            chip.setId(View.generateViewId());
            chip.setText(subject.code != null && !subject.code.trim().isEmpty()
                    ? subject.code.trim() : subject.name);
            chip.setTag(subject.id);
            chip.setChecked(selectedSubjectId != null && selectedSubjectId == subject.id);
            b.chipGroupSubject.addView(chip);
        }

        b.chipGroupSubject.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) return;
            View selected = group.findViewById(checkedIds.get(0));
            Object tag = selected != null ? selected.getTag() : null;
            selectedSubjectId = tag instanceof Long ? (Long) tag : null;
            viewModel.setSubjectFilterId(selectedSubjectId);
        });
    }

    private void renderLibrary(@NonNull UiState<List<QuizDtos.LibraryEntryDto>> state) {
        if (!hasBinding()) return;
        FragmentQuizLibraryBinding b = getBinding();
        b.progressLibrary.setVisibility(
                state.getStatus() == UiState.Status.LOADING ? View.VISIBLE : View.GONE);

        if (state.getStatus() == UiState.Status.ERROR) {
            b.layoutEmptyState.setVisibility(View.VISIBLE);
            b.tvEmptyTitle.setText(R.string.quiz_library_empty_title);
            b.tvEmptyBody.setText(state.getErrorMessage() != null
                    ? state.getErrorMessage()
                    : getString(R.string.quiz_err_generic));
            b.btnEmptyCta.setText(R.string.quiz_retry_action);
            b.btnEmptyCta.setOnClickListener(v -> viewModel.loadLibrary());
            adapter.submitList(Collections.emptyList());
            b.tvQuizCount.setText(getString(R.string.quiz_library_count, 0));
            return;
        }

        List<QuizDtos.LibraryEntryDto> items = state.getData();
        if (items == null || items.isEmpty()) {
            adapter.submitList(Collections.emptyList());
            b.layoutEmptyState.setVisibility(
                    state.getStatus() == UiState.Status.LOADING ? View.GONE : View.VISIBLE);
            b.tvEmptyTitle.setText(R.string.quiz_library_empty_title);
            b.tvEmptyBody.setText(R.string.quiz_library_empty_body);
            b.btnEmptyCta.setText(R.string.quiz_library_empty_cta);
            b.btnEmptyCta.setOnClickListener(v -> QuizNavigator.withNavigator(
                    this, nav -> nav.openCreate(null, selectedSubjectId != null ? selectedSubjectId : 0L)));
            b.tvQuizCount.setText(getString(R.string.quiz_library_count, 0));
            return;
        }

        b.layoutEmptyState.setVisibility(View.GONE);
        adapter.submitList(items);
        b.tvQuizCount.setText(getString(R.string.quiz_library_count, items.size()));
    }

    @Override
    public void onPrimaryAction(@NonNull QuizDtos.LibraryEntryDto item) {
        if ("COMPLETED".equals(item.status)) {
            int nextNum = item.sessionCount + 1;
            QuizDialogs.showRetryDialog(
                    requireContext(),
                    nextNum,
                    item.questionCount,
                    item.completedSessionCount,
                    () -> startOrResume(item.subjectId, item.quizId)
            );
            return;
        }
        startOrResume(item.subjectId, item.quizId);
    }

    @Override
    public void onHistoryAction(@NonNull QuizDtos.LibraryEntryDto item) {
        if ("COMPLETED".equals(item.status) && item.latestSession != null) {
            QuizNavigator.withNavigator(this,
                    nav -> nav.openResult(item.subjectId, item.quizId, item.latestSession.sessionId));
            return;
        }
        // In-progress retry: fetch sessions to find the latest completed session ID
        viewModel.listSessions(item.subjectId, item.quizId, result -> {
            if (!hasBinding()) return;
            if (!result.isSuccess() || result.value == null) {
                Snackbar.make(getBinding().getRoot(),
                        QuizErrorMapper.message(requireContext(), result), Snackbar.LENGTH_SHORT).show();
                return;
            }
            for (QuizDtos.SessionSummaryDto s : result.value.sessions) {
                if (s.isCompleted()) {
                    QuizNavigator.withNavigator(QuizLibraryFragment.this,
                            nav -> nav.openResult(item.subjectId, item.quizId, s.sessionId));
                    return;
                }
            }
        });
    }

    @Override
    public void onMenuAction(@NonNull QuizDtos.LibraryEntryDto item) {
        QuizDialogs.showQuizMenuDialog(
                requireContext(),
                item.title,
                () -> QuizDialogs.showRenameQuizDialog(
                        requireContext(),
                        item.title,
                        newTitle -> viewModel.renameQuiz(item.subjectId, item.quizId, newTitle, res -> {
                            if (!hasBinding() || res.isSuccess()) return;
                            Snackbar.make(getBinding().getRoot(),
                                    QuizErrorMapper.message(requireContext(), res), Snackbar.LENGTH_SHORT).show();
                        })
                ),
                () -> QuizDialogs.showDeleteQuizDialog(
                        requireContext(),
                        item.title,
                        item.completedSessionCount,
                        () -> viewModel.deleteQuiz(item.subjectId, item.quizId, res -> {
                            if (!hasBinding() || res.isSuccess()) return;
                            Snackbar.make(getBinding().getRoot(),
                                    QuizErrorMapper.message(requireContext(), res), Snackbar.LENGTH_SHORT).show();
                        })
                )
        );
    }

    private void startOrResume(long subjectId, @NonNull String quizId) {
        viewModel.startOrResumeSession(subjectId, quizId, result -> {
            if (!hasBinding()) return;
            if (!result.isSuccess() || result.value == null || result.value.session == null) {
                Snackbar.make(getBinding().getRoot(),
                        QuizErrorMapper.message(requireContext(), result), Snackbar.LENGTH_SHORT).show();
                return;
            }
            long sessionId = result.value.session.sessionId;
            QuizNavigator.withNavigator(QuizLibraryFragment.this,
                    nav -> nav.openSession(subjectId, quizId, sessionId));
        });
    }

    @Override
    protected void releaseViews() {
        getBinding().rvQuizzes.setAdapter(null);
        adapter = null;
    }
}
