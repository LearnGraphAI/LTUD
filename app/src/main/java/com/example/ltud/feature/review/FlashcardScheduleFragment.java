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
import com.example.ltud.databinding.FragmentFlashcardScheduleBinding;
import com.example.ltud.databinding.ItemReviewDayBinding;
import com.example.ltud.databinding.ItemReviewDuePreviewBinding;
import com.example.ltud.feature.home.MainNavigator;

import java.time.LocalDate;
import java.time.format.TextStyle;
import java.util.List;
import java.util.Locale;

public final class FlashcardScheduleFragment extends BaseFragment<FragmentFlashcardScheduleBinding> {
    private FlashcardScheduleViewModel model;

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
        getBinding().subjects.setOnClickListener(v ->
                MainNavigator.withNavigator(this, nav -> nav.openSubjectCards(0)));
        getChildFragmentManager().setFragmentResultListener(ReviewReminderDialog.SAVED,
                getViewLifecycleOwner(), (key, result) -> model.refresh());
    }

    @Override
    protected void observeData() {
        model.overview().observe(getViewLifecycleOwner(), state -> {
            if (state.getData() != null) {
                renderOverview(state.getData());
            } else {
                renderPending(null);
            }
        });
        model.fallback().observe(getViewLifecycleOwner(), state -> {
            if (state.getData() != null) {
                int count = state.getData().size();
                renderQueue(count, state.getData(), count == FlashcardScheduleViewModel.BATCH_SIZE);
                getBinding().summary.setVisibility(View.VISIBLE);
                getBinding().summary.setText(R.string.schedule_unavailable);
            } else if (state.getStatus() == UiState.Status.ERROR) {
                renderPending(state.getErrorMessage());
            }
        });
    }

    @Override
    public void onResume() {
        super.onResume();
        model.refresh();
    }

    private void renderPending(@Nullable String error) {
        FragmentFlashcardScheduleBinding b = getBinding();
        b.count.setText(R.string.remote_data_pending);
        b.message.setText(error == null ? getString(R.string.review_queue_loading) : error);
        b.start.setEnabled(error != null);
        b.start.setText(error == null ? R.string.review_queue_start : R.string.review_queue_retry);
        b.start.setOnClickListener(v -> model.refresh());
        b.duePanel.setVisibility(View.GONE);
        b.upcomingPanel.setVisibility(View.GONE);
        b.summary.setVisibility(View.GONE);
        b.reminder.setEnabled(false);
    }

    private void renderOverview(ReviewOverviewDto data) {
        renderQueue(data.dueCount, data.dueCards, false);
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

    private void renderQueue(int count, List<FlashcardDto> cards, boolean lowerBound) {
        FragmentFlashcardScheduleBinding b = getBinding();
        b.count.setText(lowerBound ? getString(R.string.review_queue_count_at_least, count)
                : cardCount(count));
        b.message.setText(count == 0 ? R.string.spaced_due_empty : R.string.review_queue_ready);
        b.start.setEnabled(count > 0);
        b.start.setText(R.string.review_queue_start);
        b.start.setOnClickListener(v -> start(v, 0));
        b.due.removeAllViews();
        b.duePanel.setVisibility(cards.isEmpty() ? View.GONE : View.VISIBLE);
        for (int i = 0; i < Math.min(5, cards.size()); i++) {
            FlashcardDto card = cards.get(i);
            ItemReviewDuePreviewBinding row = ItemReviewDuePreviewBinding.inflate(
                    getLayoutInflater(), b.due, true);
            row.subject.setText(card.subjectName);
            row.subject.setVisibility(card.subjectName == null ? View.GONE : View.VISIBLE);
            StudyMarkdownRenderer.render(row.question, card.front);
            row.getRoot().setOnClickListener(v -> start(v, card.id));
        }
    }

    private void start(@NonNull View source, long id) {
        MainNavigator.withNavigator(this, nav -> {
            nav.pulseBackground(source);
            nav.openReviewSession(id);
        });
    }
}
