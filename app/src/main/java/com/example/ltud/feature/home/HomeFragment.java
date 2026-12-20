package com.example.ltud.feature.home;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.ltud.R;
import com.example.ltud.core.base.BaseFragment;
import com.example.ltud.core.components.GlobalSearchDialog;
import com.example.ltud.core.components.KnowledgeGraphData.GraphNode;
import com.example.ltud.core.components.KnowledgeGraphHelper;
import com.example.ltud.core.components.SampleKnowledgeGraphData;
import com.example.ltud.databinding.FragmentHomeBinding;
import com.example.ltud.databinding.ItemHomeSubjectBinding;
import com.example.ltud.feature.profile.ProfileAvatarStorage;
import com.google.android.material.snackbar.Snackbar;

import java.util.Objects;

/**
 * Primary dashboard tab showing the mini knowledge graph preview, quick actions, and followed subjects.
 */
public final class HomeFragment extends BaseFragment<FragmentHomeBinding> {

    @Nullable
    private KnowledgeGraphHelper graphHelper;
    @Nullable
    private HomeSubjectsLoader subjectsLoader;

    private final HomeSubjectsLoader.Listener subjectsLoadListener = new HomeSubjectsLoader.Listener() {
        @Override
        public void onSubjectsLoaded(@NonNull HomeSubjectsSnapshot snapshot) {
            if (isViewActive()) {
                renderSubjectsSnapshot(snapshot);
            }
        }

        @Override
        public void onSubjectsLoadFailed() {
            if (isViewActive()) {
                showSubjectLoadError();
            }
        }
    };

    public HomeFragment() {
        super();
    }

    @Override
    public void onAttach(@NonNull Context context) {
        super.onAttach(context);
        if (subjectsLoader == null) {
            subjectsLoader = new HomeSubjectsLoader(DefaultHomeSubjectsDataSource.create(context));
        }
    }

    @NonNull
    @Override
    protected FragmentHomeBinding createBinding(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container
    ) {
        return FragmentHomeBinding.inflate(inflater, container, false);
    }

    @Override
    protected void initViews() {
        graphHelper = new KnowledgeGraphHelper(getBinding().miniGraphView);
    }

    @Override
    protected void initListeners() {
        FragmentHomeBinding binding = getBinding();
        initQuickActionListeners(binding);
        initHeaderListeners(binding);
        initMiniGraphListeners(binding);
    }

    @Override
    protected void loadData() {
        if (graphHelper != null) {
            graphHelper.setGraphData(SampleKnowledgeGraphData.getHomeMiniGraph(requireContext()));
        }
        requireSubjectsLoader().loadInitial(subjectsLoadListener);
    }

    @Override
    public void onResume() {
        super.onResume();
        if (isViewActive()) {
            requireSubjectsLoader().refreshRemoteSubjects(subjectsLoadListener);
        }
    }

    @Override
    protected void releaseViews() {
        if (subjectsLoader != null) {
            subjectsLoader.cancelPending();
        }
        if (graphHelper != null) {
            graphHelper.release();
            graphHelper = null;
        }
    }

    private void initQuickActionListeners(@NonNull FragmentHomeBinding binding) {
        binding.fabScanSlide.setOnClickListener(v -> openSlideScanner());
        binding.cardQuickScan.setOnClickListener(v -> openSlideScanner());
        binding.cardQuickTutor.setOnClickListener(v ->
                MainNavigator.withNavigator(this, MainNavigator::openAiTutor));
        binding.btnViewGraphDetails.setOnClickListener(v -> openSubjectsTab());
        binding.btnManageSubjects.setOnClickListener(v -> openSubjectsTab());
        binding.btnStartPath.setOnClickListener(v ->
                MainNavigator.withNavigator(this, MainNavigator::openMicroSession));
    }

    private void initHeaderListeners(@NonNull FragmentHomeBinding binding) {
        ProfileAvatarStorage.bindHeaderOnResume(getViewLifecycleOwner(), binding.headerHome);
        binding.headerHome.setOnActionClickListener(v -> openGlobalSearch());
        BottomNavHelper.bindFragmentProfileAvatar(this, binding.headerHome);
    }

    private void initMiniGraphListeners(@NonNull FragmentHomeBinding binding) {
        if (graphHelper == null) {
            return;
        }
        graphHelper.setOnNodeSelectedListener(this::onGraphNodeSelected);
        graphHelper.bindExpandButton(binding.btnExpandHomeGraph, null);
    }

    private void openGlobalSearch() {
        GlobalSearchDialog.show(
                requireContext(),
                (subjectId, subjectName) -> MainNavigator.withNavigator(
                        this,
                        navigator -> navigator.openKnowledgeGraph(subjectId, subjectName)
                )
        );
    }

    private void onGraphNodeSelected(@NonNull GraphNode node) {
        if (isViewActive()) {
            getBinding().tvHomeGraphStatus.setText(
                    getString(R.string.home_graph_selected_node_format, node.label));
        }
    }

    private void renderSubjectsSnapshot(@NonNull HomeSubjectsSnapshot snapshot) {
        FragmentHomeBinding binding = getBinding();
        binding.btnManageSubjects.setText(
                getString(R.string.home_subjects_manage, snapshot.getTotalSubjectCount()));
        binding.layoutSubjects.removeAllViews();
        LayoutInflater inflater = LayoutInflater.from(requireContext());
        for (HomeSubjectCard card : snapshot.getCards()) {
            binding.layoutSubjects.addView(createSubjectCardView(inflater, card));
        }
    }

    @NonNull
    private View createSubjectCardView(
            @NonNull LayoutInflater inflater,
            @NonNull HomeSubjectCard card
    ) {
        ItemHomeSubjectBinding itemBinding = ItemHomeSubjectBinding.inflate(
                inflater, getBinding().layoutSubjects, false);
        itemBinding.tvSubjectTitle.setText(card.getTitle());
        itemBinding.tvSubjectGpa.setText(card.getSubtitle());
        itemBinding.tvSubjectPercent.setText(
                getString(R.string.home_subject_percent_format, card.getCoveragePercent()));
        itemBinding.progressSubjectCoverage.setProgress(card.getCoveragePercent());
        itemBinding.getRoot().setOnClickListener(v -> onSubjectCardClicked(card));
        return itemBinding.getRoot();
    }

    private void onSubjectCardClicked(@NonNull HomeSubjectCard card) {
        MainNavigator.withNavigator(this, navigator -> {
            if (card.hasSubjectId()) {
                navigator.openKnowledgeGraph(card.getSubjectId(), card.getTitle());
            } else {
                navigator.selectTab(MainTab.SUBJECTS);
            }
        });
    }

    private void openSlideScanner() {
        MainNavigator.withNavigator(this, MainNavigator::openSlideScanner);
    }

    private void openSubjectsTab() {
        MainNavigator.withNavigator(this, navigator -> navigator.selectTab(MainTab.SUBJECTS));
    }

    private void showSubjectLoadError() {
        FragmentHomeBinding binding = getBinding();
        Snackbar.make(binding.homeRoot, R.string.subject_load_failed, Snackbar.LENGTH_SHORT)
                .setAnchorView(binding.fabScanSlide)
                .show();
    }

    private boolean isViewActive() {
        return isAdded() && hasBinding();
    }

    @NonNull
    private HomeSubjectsLoader requireSubjectsLoader() {
        return Objects.requireNonNull(subjectsLoader, "subjectsLoader is unavailable before onAttach");
    }
}
