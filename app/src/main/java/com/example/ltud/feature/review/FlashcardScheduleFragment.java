package com.example.ltud.feature.review;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;

import com.example.ltud.R;
import com.example.ltud.core.ui.StudyMarkdownRenderer;
import com.example.ltud.core.ui.AmbientAtmosphere;
import com.example.ltud.core.base.BaseFragment;
import com.example.ltud.core.state.UiState;
import com.example.ltud.data.remote.dto.FlashcardDto;
import com.example.ltud.data.remote.dto.ReviewOverviewDto;
import com.example.ltud.data.remote.dto.SubjectDto;
import com.example.ltud.databinding.FragmentFlashcardScheduleBinding;
import com.example.ltud.databinding.ItemReviewDayBinding;
import com.example.ltud.databinding.ItemReviewDuePreviewBinding;
import com.example.ltud.feature.home.MainNavigator;
import com.example.ltud.feature.review.FlashcardScheduleViewModel.DueQueue;

import java.time.LocalDate;
import java.time.format.TextStyle;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

public final class FlashcardScheduleFragment extends BaseFragment<FragmentFlashcardScheduleBinding> {
    private FlashcardScheduleViewModel model;
    private List<SubjectDto> displayedSubjects = Collections.emptyList();

    @NonNull
    @Override
    protected FragmentFlashcardScheduleBinding createBinding(@NonNull LayoutInflater inflater,
                                                             @Nullable ViewGroup container) {
        return FragmentFlashcardScheduleBinding.inflate(inflater, container, false);
    }

    @Override
    protected void initViews() {
        model = new ViewModelProvider(this).get(FlashcardScheduleViewModel.class);
        getBinding().auroraSummary.setBackground(AmbientAtmosphere.staticBackground(requireContext(),
                AmbientAtmosphere.Variant.REVIEW_SUMMARY));
    }

    @Override
    protected void initListeners() {
        FragmentFlashcardScheduleBinding binding = getBinding();
        binding.subjects.setOnClickListener(v ->
                MainNavigator.withNavigator(this, nav -> nav.openSubjectCards(0)));
        binding.reviewSubjectChoice.setOnItemClickListener((parent, row, position, id) -> {
            Long subjectId = position == 0 ? null : displayedSubjects.get(position - 1).id;
            model.selectSubject(subjectId);
        });
        binding.retryReviewSubjects.setOnClickListener(v -> model.refreshSubjects());
        binding.loadMoreDue.setOnClickListener(v -> model.loadMore());
        binding.quizAi.setOnClickListener(v ->
                MainNavigator.withNavigator(this, MainNavigator::openQuizAi));
        getChildFragmentManager().setFragmentResultListener(ReviewReminderDialog.SAVED,
                getViewLifecycleOwner(), (key, result) -> model.refresh());
    }

    @Override
    protected void observeData() {
        model.subjects().observe(getViewLifecycleOwner(), this::renderSubjects);
        model.overview().observe(getViewLifecycleOwner(), state -> {
            if (state.getData() != null) {
                renderOverview(state.getData());
            } else {
                FragmentFlashcardScheduleBinding b = getBinding();
                b.reminder.setEnabled(false);
                b.upcomingPanel.setVisibility(View.GONE);
                boolean unavailable = state.getStatus() == UiState.Status.ERROR;
                b.summary.setVisibility(unavailable ? View.VISIBLE : View.GONE);
                b.summary.setText(R.string.schedule_unavailable);
            }
        });
        model.queue().observe(getViewLifecycleOwner(), state -> {
            if (state.getData() != null) {
                renderQueue(state.getData());
            } else {
                renderPending(state.getErrorMessage());
            }
        });
    }

    @Override
    public void onResume() {
        super.onResume();
        model.refresh();
        model.refreshSubjects();
    }

    private void renderSubjects(UiState<List<SubjectDto>> state) {
        FragmentFlashcardScheduleBinding b = getBinding();
        if (state.getData() != null) {
            displayedSubjects = state.getData();
        }
        Long selectedId = model.selectedSubjectId();
        String[] labels = new String[displayedSubjects.size() + 1];
        labels[0] = getString(R.string.review_all_subjects);
        String selectedLabel = selectedId == null ? labels[0] : "";
        for (int i = 0; i < displayedSubjects.size(); i++) {
            SubjectDto subject = displayedSubjects.get(i);
            labels[i + 1] = subject.code == null || subject.code.isEmpty() ? subject.name
                    : getString(R.string.flashcard_context_format, subject.name, subject.code);
            if (selectedId != null && subject.id == selectedId) {
                selectedLabel = labels[i + 1];
            }
        }
        b.reviewSubjectChoice.setSimpleItems(labels);
        b.reviewSubjectChoice.setText(selectedLabel, false);
        b.reviewSubjectFilter.setEnabled(!displayedSubjects.isEmpty());
        b.reviewSubjectFilter.setHelperText(state.getStatus() == UiState.Status.LOADING
                ? getString(R.string.review_subjects_loading) : null);
        b.reviewSubjectFilter.setError(state.getErrorMessage());
        b.retryReviewSubjects.setVisibility(state.getStatus() == UiState.Status.ERROR
                ? View.VISIBLE : View.GONE);
    }

    private void renderPending(@Nullable String error) {
        FragmentFlashcardScheduleBinding b = getBinding();
        b.count.setText(R.string.remote_data_pending);
        b.message.setText(error == null ? getString(R.string.review_queue_loading) : error);
        b.start.setEnabled(error != null);
        b.start.setText(error == null ? R.string.review_queue_start : R.string.review_queue_retry);
        b.start.setOnClickListener(v -> model.refresh());
        b.duePanel.setVisibility(View.GONE);
        b.due.removeAllViews();
    }

    private void renderOverview(ReviewOverviewDto data) {
        FragmentFlashcardScheduleBinding b = getBinding();
        b.reminder.setEnabled(true);
        b.reminder.setOnClickListener(v -> {
            if (getChildFragmentManager().findFragmentByTag(ReviewReminderDialog.SAVED) == null) {
                ReviewReminderDialog.create(data.reminder)
                        .showNow(getChildFragmentManager(), ReviewReminderDialog.SAVED);
            }
        });
        b.summary.setVisibility(View.VISIBLE);
        b.summary.setText(ReviewReminderDialog.label(requireContext(),
                data.reminder.enabled, data.reminder.time));
        b.upcoming.removeAllViews();
        b.upcomingPanel.setVisibility(View.VISIBLE);
        if (data.laterToday > 0) {
            addDay(getString(R.string.schedule_later), data.laterToday);
        }
        LocalDate tomorrow = LocalDate.now(data.reminder.zone).plusDays(1);
        Locale locale = getResources().getConfiguration().getLocales().get(0);
        for (ReviewOverviewDto.Day day : data.upcoming) {
            addDay(day.date.equals(tomorrow) ? getString(R.string.schedule_tomorrow)
                    : day.date.getDayOfWeek().getDisplayName(TextStyle.FULL, locale), day.count);
        }
        if (b.upcoming.getChildCount() == 0) {
            addDay(getString(R.string.schedule_none), 0);
        }
    }

    private void addDay(String label, int count) {
        ItemReviewDayBinding row = ItemReviewDayBinding.inflate(getLayoutInflater(),
                getBinding().upcoming, true);
        row.day.setText(label);
        row.count.setVisibility(count == 0 ? View.GONE : View.VISIBLE);
        row.count.setText(cardCount(count));
    }

    private String cardCount(int count) {
        return getResources().getQuantityString(R.plurals.review_queue_count, count, count);
    }

    private void renderQueue(DueQueue queue) {
        FragmentFlashcardScheduleBinding b = getBinding();
        List<FlashcardDto> cards = queue.cards;
        b.count.setText(cardCount(queue.total));
        b.message.setText(cards.isEmpty() ? R.string.spaced_due_empty : R.string.review_queue_ready);
        b.start.setEnabled(!cards.isEmpty());
        b.start.setText(R.string.review_queue_start);
        Long subjectId = model.selectedSubjectId();
        b.start.setOnClickListener(v -> start(v, 0, subjectId));
        b.duePanel.setVisibility(cards.isEmpty() ? View.GONE : View.VISIBLE);
        b.loadMoreDue.setVisibility(queue.hasNext ? View.VISIBLE : View.GONE);
        b.loadMoreDue.setEnabled(!queue.loadingMore);
        b.loadMoreDue.setText(queue.pageError == null
                ? R.string.flashcard_library_load_more : R.string.review_queue_retry);
        b.duePageMessage.setText(queue.loadingMore
                ? getString(R.string.review_queue_loading) : queue.pageError);
        b.duePageMessage.setVisibility(queue.loadingMore || queue.pageError != null
                ? View.VISIBLE : View.GONE);
        for (int i = b.due.getChildCount(); i < cards.size(); i++) {
            FlashcardDto card = cards.get(i);
            ItemReviewDuePreviewBinding row = ItemReviewDuePreviewBinding.inflate(
                    getLayoutInflater(), b.due, true);
            row.subject.setText(card.subjectName);
            row.subject.setVisibility(card.subjectName == null ? View.GONE : View.VISIBLE);
            StudyMarkdownRenderer.render(row.question, card.front);
            row.getRoot().setOnClickListener(v -> start(v, card.id, subjectId));
        }
    }

    private void start(@NonNull View source, long id, @Nullable Long subjectId) {
        MainNavigator.withNavigator(this, nav -> {
            nav.pulseBackground(source);
            nav.openReviewSession(id, subjectId);
        });
    }
}
