package com.example.ltud.feature.review;

import android.view.LayoutInflater;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.ltud.R;
import com.example.ltud.core.base.BaseFragment;
import com.example.ltud.core.components.AppHeaderView;
import com.example.ltud.core.components.GlobalSearchDialog;
import com.example.ltud.core.preferences.AppPreferences;
import com.example.ltud.data.remote.dto.FlashcardDto;
import com.example.ltud.data.repository.AuthRepository;
import com.example.ltud.data.repository.FlashcardRepository;
import com.example.ltud.databinding.FragmentSpacedRepetitionBinding;
import com.example.ltud.feature.home.BottomNavHelper;
import com.example.ltud.feature.home.MainActivity;
import com.example.ltud.feature.profile.ProfileAvatarStorage;

import java.util.ArrayList;
import java.util.List;

public final class SpacedRepetitionFragment extends BaseFragment<FragmentSpacedRepetitionBinding> {

    private AppHeaderView headerTopBar;
    private AppPreferences appPreferences;
    private AuthRepository authRepository;
    private FlashcardRepository flashcardRepository;
    private final List<FlashcardDto> dueCards = new ArrayList<>();

    public SpacedRepetitionFragment() {
        super();
    }

    @NonNull
    @Override
    protected FragmentSpacedRepetitionBinding createBinding(@NonNull LayoutInflater inflater,
                                                              @Nullable ViewGroup container) {
        return FragmentSpacedRepetitionBinding.inflate(inflater, container, false);
    }

    @Override
    protected void initViews() {
        headerTopBar = getBinding().headerTopBar;
        appPreferences = new AppPreferences(requireContext().getApplicationContext());
        authRepository = AuthRepository.get(requireContext().getApplicationContext());
        flashcardRepository = new FlashcardRepository(requireContext().getApplicationContext());
    }

    @Override
    public void onResume() {
        super.onResume();
        if (isRemoteSessionActive()) {
            loadRemoteQueue();
        }
    }

    @Override
    protected void initListeners() {
        ProfileAvatarStorage.bindHeaderOnResume(getViewLifecycleOwner(), headerTopBar);
        headerTopBar.setOnActionClickListener(v -> GlobalSearchDialog.show(
                requireContext(),
                (subjectId, subjectName) -> MainActivity.withHost(
                        this, host -> host.openKnowledgeGraph(subjectId, subjectName))
        ));
        BottomNavHelper.bindFragmentProfileAvatar(this, headerTopBar);
        getBinding().btnStartSpacedSession.setOnClickListener(v -> {
            if (!isRemoteSessionActive()) {
                MainActivity.showPreviewNotice(this, v);
                return;
            }
            if (dueCards.isEmpty()) {
                Toast.makeText(requireContext(), R.string.spaced_due_empty, Toast.LENGTH_SHORT)
                        .show();
                return;
            }
            SpacedReviewSessionDialog.show(
                    requireContext(), dueCards, flashcardRepository, this::loadRemoteQueue);
        });
        if (isRemoteSessionActive()) {
            loadRemoteQueue();
        }
    }

    private boolean isRemoteSessionActive() {
        return appPreferences != null
                && authRepository != null
                && !appPreferences.isGuestSelected()
                && authRepository.hasSession();
    }

    private void loadRemoteQueue() {
        if (flashcardRepository == null) {
            return;
        }
        flashcardRepository.listDueReviews(null, 50, result -> {
            if (!isAdded() || !hasBinding()) {
                return;
            }
            if (!result.isSuccess() || result.value == null) {
                Toast.makeText(requireContext(), R.string.spaced_load_failed, Toast.LENGTH_SHORT)
                        .show();
                return;
            }
            dueCards.clear();
            dueCards.addAll(result.value);
            int dueCount = dueCards.size();
            getBinding().tvSpacedDueCount.setText(String.valueOf(dueCount));
            getBinding().tvSpacedTodayBadge.setText(dueCount > 0
                    ? getString(R.string.spaced_due_schedule_summary, dueCount)
                    : getString(R.string.spaced_schedule_clear));
        });
        flashcardRepository.listFlashcards(null, 1, 50, result -> {
            if (!isAdded() || !hasBinding() || !result.isSuccess() || result.value == null) {
                return;
            }
            int total = result.value.size();
            int mastered = 0;
            for (FlashcardDto card : result.value) {
                if (card.intervalDays >= 21 || card.repetitions >= 3) {
                    mastered++;
                }
            }
            int learning = Math.max(0, total - mastered);
            int percent = total == 0 ? 0 : Math.round((mastered * 100f) / total);
            getBinding().tvSpacedLearningCount.setText(String.valueOf(learning));
            getBinding().tvSpacedMasteredCount.setText(String.valueOf(mastered));
            getBinding().progressSpacedMastery.setProgress(percent);
        });
    }

    @Override
    protected void releaseViews() {
        headerTopBar = null;
    }
}
