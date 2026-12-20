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
import com.example.ltud.databinding.FragmentQuizLibraryBinding;
import com.example.ltud.feature.quiz.data.QuizDataSource;
import com.example.ltud.feature.quiz.model.QuizAttempt;
import com.example.ltud.feature.quiz.model.QuizItem;
import com.example.ltud.feature.quiz.model.QuizLibraryStatus;
import com.google.android.material.snackbar.Snackbar;

import java.util.Collections;
import java.util.List;

/**
 * 06.Q — Quiz AI library screen.
 */
public final class QuizLibraryFragment extends BaseFragment<FragmentQuizLibraryBinding>
        implements QuizLibraryAdapter.Listener {

    private QuizFlowViewModel viewModel;
    private QuizLibraryAdapter adapter;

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

        b.chipGroupSubject.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) return;
            int id = checkedIds.get(0);
            if (id == R.id.chipSubjectCs202) {
                viewModel.setSubjectFilter("CS202");
            } else if (id == R.id.chipSubjectMath204) {
                viewModel.setSubjectFilter("MATH204");
            } else {
                viewModel.setSubjectFilter(null);
            }
        });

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

        View.OnClickListener openCreate = v ->
                QuizNavigator.withNavigator(this, nav -> nav.openCreate(null));
        b.btnCreateQuiz.setOnClickListener(openCreate);
        b.btnEmptyCta.setOnClickListener(openCreate);
        b.btnOpenFlashcards.setOnClickListener(v ->
                QuizNavigator.withNavigator(this, QuizNavigator::openFlashcards));
    }

    @Override
    protected void observeData() {
        viewModel.getLibraryState().observe(getViewLifecycleOwner(), this::render);
    }

    @Override
    protected void loadData() {
        viewModel.loadLibrary();
    }

    @Override
    public void onResume() {
        super.onResume();
        if (viewModel != null) {
            viewModel.loadLibrary();
        }
    }

    private void render(@NonNull UiState<List<QuizItem>> state) {
        if (!hasBinding()) return;
        FragmentQuizLibraryBinding b = getBinding();
        b.progressLibrary.setVisibility(
                state.getStatus() == UiState.Status.LOADING ? View.VISIBLE : View.GONE);

        if (state.getStatus() == UiState.Status.ERROR) {
            b.layoutEmptyState.setVisibility(View.VISIBLE);
            b.tvEmptyTitle.setText(R.string.quiz_library_empty_title);
            b.tvEmptyBody.setText(state.getErrorMessage() != null
                    ? state.getErrorMessage()
                    : getString(R.string.quiz_create_error));
            b.btnEmptyCta.setText(R.string.quiz_retry_action);
            b.btnEmptyCta.setOnClickListener(v -> viewModel.loadLibrary());
            adapter.submitList(Collections.emptyList());
            b.tvQuizCount.setText(getString(R.string.quiz_library_count, 0));
            return;
        }

        List<QuizItem> items = state.getData();
        if (items == null || items.isEmpty()) {
            adapter.submitList(Collections.emptyList());
            b.layoutEmptyState.setVisibility(
                    state.getStatus() == UiState.Status.LOADING ? View.GONE : View.VISIBLE);
            b.tvEmptyTitle.setText(R.string.quiz_library_empty_title);
            b.tvEmptyBody.setText(R.string.quiz_library_empty_body);
            b.btnEmptyCta.setText(R.string.quiz_library_empty_cta);
            b.btnEmptyCta.setOnClickListener(v ->
                    QuizNavigator.withNavigator(this, nav -> nav.openCreate(null)));
            b.tvQuizCount.setText(getString(R.string.quiz_library_count, 0));
            return;
        }

        b.layoutEmptyState.setVisibility(View.GONE);
        adapter.submitList(items);
        b.tvQuizCount.setText(getString(R.string.quiz_library_count, items.size()));
    }

    @Override
    public void onPrimaryAction(@NonNull QuizItem item) {
        QuizAttempt active = item.getActiveAttempt();
        if (active != null) {
            QuizNavigator.withNavigator(this, nav -> nav.openSession(item.getId(), active.getId()));
            return;
        }
        if (item.getLibraryStatus() == QuizLibraryStatus.COMPLETED) {
            int nextNum = item.getNextAttemptNumber();
            int completedCount = item.getCompletedAttemptsNewestFirst().size();
            QuizDialogs.showRetryDialog(
                    requireContext(),
                    nextNum,
                    item.getQuestions().size(),
                    completedCount,
                    () -> startAttempt(item.getId(), true)
            );
            return;
        }
        startAttempt(item.getId(), false);
    }

    @Override
    public void onHistoryAction(@NonNull QuizItem item) {
        QuizAttempt latest = item.getLatestCompletedAttempt();
        String attemptId = latest != null ? latest.getId() : null;
        QuizNavigator.withNavigator(this, nav -> nav.openResult(item.getId(), attemptId));
    }

    @Override
    public void onMenuAction(@NonNull QuizItem item) {
        QuizDialogs.showQuizMenuDialog(
                requireContext(),
                item.getTitle(),
                () -> QuizDialogs.showRenameQuizDialog(
                        requireContext(),
                        item.getTitle(),
                        newTitle -> viewModel.renameQuiz(item.getId(), newTitle, () -> {})
                ),
                () -> QuizDialogs.showDeleteQuizDialog(
                        requireContext(),
                        item.getTitle(),
                        item.getCompletedAttemptsNewestFirst().size(),
                        () -> viewModel.deleteQuiz(item.getId(), () -> {})
                )
        );
    }

    private void startAttempt(@NonNull String quizId, boolean forceNewAttempt) {
        viewModel.startOrResumeAttempt(quizId, forceNewAttempt, new QuizDataSource.Callback<QuizAttempt>() {
            @Override
            public void onSuccess(@NonNull QuizAttempt attempt) {
                if (!hasBinding()) return;
                QuizNavigator.withNavigator(QuizLibraryFragment.this,
                        nav -> nav.openSession(quizId, attempt.getId()));
            }

            @Override
            public void onError(@NonNull String errorMessage) {
                if (!hasBinding()) return;
                Snackbar.make(getBinding().getRoot(), errorMessage, Snackbar.LENGTH_SHORT).show();
            }
        });
    }

    @Override
    protected void releaseViews() {
        getBinding().rvQuizzes.setAdapter(null);
        adapter = null;
    }
}
