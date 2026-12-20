package com.example.ltud.feature.home;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.transition.Fade;
import android.transition.TransitionManager;
import android.view.LayoutInflater;
import android.view.View;

import androidx.annotation.IdRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentTransaction;
import androidx.lifecycle.Lifecycle;

import com.example.ltud.R;
import com.example.ltud.core.base.BaseActivity;
import com.example.ltud.core.ui.AmbientAtmosphere.Variant;
import com.example.ltud.core.ui.MotionSettings;
import com.example.ltud.core.ui.SystemBarInsets;
import com.example.ltud.data.remote.dto.FlashcardDto;
import com.example.ltud.databinding.ActivityMainBinding;
import com.example.ltud.feature.graph.KnowledgeGraphFragment;
import com.example.ltud.feature.review.CreateFlashcardFragment;
import com.example.ltud.feature.review.FlashcardDetailFragment;
import com.example.ltud.feature.review.FlashcardLibraryFragment;
import com.example.ltud.feature.review.SpacedReviewSessionFragment;
import com.example.ltud.feature.scanner.SlideScannerActivity;
import com.example.ltud.feature.tutor.AiTutorChatActivity;
import com.example.ltud.feature.tutor.MicroSessionActivity;
import com.google.android.material.bottomnavigation.BottomNavigationView;

import java.util.Objects;

/**
 * Hosts the primary bottom-navigation tabs and dispatches top-level navigation actions.
 */
public final class MainActivity extends BaseActivity<ActivityMainBinding> implements MainNavigator {

    public static final String EXTRA_TARGET_TAB = "com.example.ltud.EXTRA_TARGET_TAB";
    public static final int NO_TAB_ID = 0;
    private static final long TAB_TRANSITION_MS = 220L;
    private static final String TAB_TRANSITION_TARGET = "main_tab";
    private static final String STATE_SELECTED_TAB = "state_selected_tab";

    @NonNull
    private MainTab selectedTab = MainTab.defaultTab();
    private boolean updatingSelectionProgrammatically;
    private boolean suppressBackStackSync;
    private TabTransitionAccent tabAccent;

    @NonNull
    public static Intent createTabIntent(@NonNull Context context, @NonNull MainTab tab) {
        return createTabIntent(context, Objects.requireNonNull(tab, "tab").getMenuItemId());
    }

    @NonNull
    public static Intent createTabIntent(@NonNull Context context, @IdRes int tabId) {
        Objects.requireNonNull(context, "context");
        Intent intent = new Intent(context, MainActivity.class);
        intent.putExtra(EXTRA_TARGET_TAB, tabId);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        return intent;
    }

    public static int getRequestedTab(@Nullable Intent intent) {
        if (intent == null) {
            return NO_TAB_ID;
        }
        return intent.getIntExtra(EXTRA_TARGET_TAB, NO_TAB_ID);
    }

    @NonNull
    @Override
    protected ActivityMainBinding createBinding(@NonNull LayoutInflater inflater) {
        return ActivityMainBinding.inflate(inflater);
    }

    @Override
    protected void initViews() {
        SystemBarInsets.applyToPadding(getBinding().main);
        tabAccent = new TabTransitionAccent(bottomNavigation());
    }

    @Override
    protected void initListeners() {
        BottomNavigationView bottomNav = bottomNavigation();
        bottomNav.setOnItemSelectedListener(item -> handleTabSelected(item.getItemId()));
        bottomNav.setOnItemReselectedListener(item -> handleTabReselected(item.getItemId()));
        getSupportFragmentManager().addOnBackStackChangedListener(this::syncBottomNavWithVisibleFragment);
    }

    @Override
    protected void loadData() {
        restoreOrSelectInitialTab(getInitialSavedInstanceState());
        updateBottomBarVisibility();
        if (currentFragment(getSupportFragmentManager()) instanceof KnowledgeGraphFragment) {
            getBinding().ambientBackground.setVariant(Variant.GRAPH_SURROUND, false);
        }
    }

    @Override
    protected void onNewIntent(@NonNull Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        MainTab tab = MainTab.fromMenuId(getRequestedTab(intent));
        if (tab != null) {
            selectTab(tab);
        }
    }

    @Override
    protected void onStart() {
        super.onStart();
        getBinding().ambientBackground.setStarted(true);
    }

    @Override
    protected void onStop() {
        getBinding().ambientBackground.setStarted(false);
        super.onStop();
    }

    @Override
    protected void onPause() {
        finishTabTransition();
        super.onPause();
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt(STATE_SELECTED_TAB, selectedTab.getMenuItemId());
    }

    @Override
    public void pulseBackground(@NonNull View source) {
        getBinding().ambientBackground.pulseFrom(source);
    }

    @Override
    public void deferBackgroundDrift() {
        getBinding().ambientBackground.deferDriftForScroll();
    }

    @Override
    public void selectTab(@NonNull MainTab tab) {
        Objects.requireNonNull(tab, "tab");
        switchToTab(tab);
        updateBottomNavItem(tab);
    }

    @Override
    public void openKnowledgeGraph(long subjectId, @Nullable String subjectName) {
        openSubFragment(
                MainTab.SUBJECTS,
                KnowledgeGraphFragment.newInstance(subjectId, subjectName)
        );
    }

    @Override
    public void openKnowledgeGraphNode(long subjectId, @Nullable String subjectName, long nodeId) {
        openSubFragment(MainTab.SUBJECTS,
                KnowledgeGraphFragment.newInstance(subjectId, subjectName, nodeId));
    }

    @Override
    public void openSubjectCards(long subjectId) {
        openSubFragment(MainTab.REVIEW, FlashcardLibraryFragment.newInstance(subjectId, false));
    }

    @Override
    public void openFlashcardLibrary(long subjectId) {
        openSubFragment(MainTab.REVIEW, FlashcardLibraryFragment.newInstance(subjectId, true));
    }

    @Override
    public void openFlashcardDetail(@NonNull FlashcardDto card, @NonNull String subjectName) {
        openSubFragment(MainTab.REVIEW, FlashcardDetailFragment.newInstance(card, subjectName));
    }

    @Override
    public void openFlashcardForm(@NonNull CreateFlashcardFragment form) {
        openSubFragment(MainTab.REVIEW, form);
    }

    @Override
    public void openReviewSession(long firstCardId) {
        openSubFragment(MainTab.REVIEW, SpacedReviewSessionFragment.newInstance(firstCardId));
    }

    @Override
    public void openSlideScanner() {
        openActivity(SlideScannerActivity.class);
    }

    @Override
    public void openAiTutor() {
        openActivity(AiTutorChatActivity.class);
    }

    @Override
    public void openMicroSession() {
        openActivity(MicroSessionActivity.class);
    }

    private void restoreOrSelectInitialTab(@Nullable Bundle savedInstanceState) {
        if (savedInstanceState != null) {
            int savedTabId = savedInstanceState.getInt(
                    STATE_SELECTED_TAB,
                    MainTab.defaultTab().getMenuItemId()
            );
            syncBottomNavSelection(MainTab.resolveOrDefault(savedTabId));
            return;
        }
        selectTab(MainTab.resolveOrDefault(getRequestedTab(getIntent())));
    }

    private boolean handleTabSelected(@IdRes int itemId) {
        if (updatingSelectionProgrammatically) {
            return true;
        }
        MainTab tab = MainTab.fromMenuId(itemId);
        if (tab == null) {
            return false;
        }
        switchToTab(tab);
        return true;
    }

    private void handleTabReselected(@IdRes int itemId) {
        handleTabSelected(itemId);
    }

    private void updateBottomBarVisibility() {
        Fragment current = currentFragment(getSupportFragmentManager());
        getBinding().layoutBottomNav.getRoot().setVisibility(
                current instanceof SpacedReviewSessionFragment
                        || current instanceof CreateFlashcardFragment
                        || current instanceof FlashcardDetailFragment
                        || (current instanceof FlashcardLibraryFragment
                            && ((FlashcardLibraryFragment) current).isManagement())
                        ? View.GONE : View.VISIBLE);
    }

    private void switchToTab(@NonNull MainTab tab) {
        FragmentManager manager = getSupportFragmentManager();
        manager.executePendingTransactions();
        MainTab previousTab = selectedTab;
        selectedTab = tab;
        boolean hadNestedScreen = manager.getBackStackEntryCount() > 0;
        Fragment outgoing = currentFragment(manager);
        if (!hadNestedScreen && MainTab.fromFragment(outgoing) == tab) {
            return;
        }
        TransitionManager.endTransitions(getBinding().fragmentContainer);
        if (hadNestedScreen) {
            clearBackStackSilently(manager);
            outgoing = currentFragment(manager);
        }
        Fragment incoming = findRoot(manager, tab);
        if (incoming == outgoing && outgoing != null) {
            updateBottomBarVisibility();
            getBinding().ambientBackground.setVariant(tab.backgroundVariant(), false);
            return;
        }
        boolean animate = outgoing != null && getBinding().fragmentContainer.isLaidOut()
                && getLifecycle().getCurrentState().isAtLeast(Lifecycle.State.RESUMED)
                && MotionSettings.animationsEnabled(this);
        if (animate) {
            Fade fade = new Fade();
            fade.addTarget(TAB_TRANSITION_TARGET);
            fade.setDuration(TAB_TRANSITION_MS);
            TransitionManager.beginDelayedTransition(getBinding().fragmentContainer, fade);
        }
        FragmentTransaction transaction = manager.beginTransaction().setReorderingAllowed(true);
        if (outgoing != null) {
            transaction.hide(outgoing).setMaxLifecycle(outgoing, Lifecycle.State.STARTED);
        }
        if (incoming == null) {
            incoming = tab.createRootFragment();
            transaction.add(R.id.fragmentContainer, incoming, tab.name());
        } else {
            transaction.show(incoming).setMaxLifecycle(incoming, Lifecycle.State.RESUMED);
        }
        transaction.setPrimaryNavigationFragment(incoming).commitNow();
        updateBottomBarVisibility();
        getBinding().ambientBackground.setVariant(tab.backgroundVariant(), animate);
        if (animate) {
            tabAccent.start(previousTab.getMenuItemId(), tab.getMenuItemId());
            if (tab == MainTab.PROFILE) {
                getBinding().ambientBackground.pulseAt(.48f, .14f);
            }
        } else {
            tabAccent.stop();
        }
    }

    private void finishTabTransition() {
        TransitionManager.endTransitions(getBinding().fragmentContainer);
        tabAccent.stop();
    }

    @Nullable
    private Fragment currentFragment(@NonNull FragmentManager manager) {
        Fragment primary = manager.getPrimaryNavigationFragment();
        return primary != null ? primary : manager.findFragmentById(R.id.fragmentContainer);
    }

    @Nullable
    private Fragment findRoot(@NonNull FragmentManager manager, @NonNull MainTab tab) {
        for (Fragment fragment : manager.getFragments()) {
            if (MainTab.fromFragment(fragment) == tab) {
                return fragment;
            }
        }
        return null;
    }

    private void clearBackStackSilently(@NonNull FragmentManager fragmentManager) {
        suppressBackStackSync = true;
        try {
            fragmentManager.popBackStackImmediate(null, FragmentManager.POP_BACK_STACK_INCLUSIVE);
        } finally {
            suppressBackStackSync = false;
        }
    }

    private void syncBottomNavWithVisibleFragment() {
        if (suppressBackStackSync) {
            return;
        }
        updateBottomBarVisibility();
        MainTab visibleTab = resolveVisibleTab(getSupportFragmentManager());
        if (visibleTab != null) {
            selectedTab = visibleTab;
            Variant backdrop = currentFragment(getSupportFragmentManager()) instanceof KnowledgeGraphFragment
                    ? Variant.GRAPH_SURROUND : visibleTab.backgroundVariant();
            getBinding().ambientBackground.setVariant(backdrop, true);
            updateBottomNavItem(visibleTab);
        }
    }

    @Nullable
    private MainTab resolveVisibleTab(@NonNull FragmentManager fragmentManager) {
        int backStackCount = fragmentManager.getBackStackEntryCount();
        if (backStackCount > 0) {
            String entryName = fragmentManager.getBackStackEntryAt(backStackCount - 1).getName();
            MainTab stackedTab = MainTab.fromName(entryName);
            if (stackedTab != null) {
                return stackedTab;
            }
        }
        Fragment current = currentFragment(fragmentManager);
        return MainTab.fromFragment(current);
    }

    private void openSubFragment(@NonNull MainTab parentTab, @NonNull Fragment fragment) {
        selectedTab = parentTab;
        updateBottomNavItem(parentTab);
        finishTabTransition();
        FragmentManager manager = getSupportFragmentManager();
        manager.executePendingTransactions();
        Fragment current = currentFragment(manager);
        FragmentTransaction transaction = manager.beginTransaction().setReorderingAllowed(true);
        if (current != null) {
            transaction.remove(current);
        }
        transaction.add(R.id.fragmentContainer, fragment)
                .setPrimaryNavigationFragment(fragment)
                .addToBackStack(parentTab.name())
                .commit();
    }

    private void syncBottomNavSelection(@NonNull MainTab tab) {
        selectedTab = tab;
        getBinding().ambientBackground.setVariant(tab.backgroundVariant(), false);
        updateBottomNavItem(tab);
    }

    private void updateBottomNavItem(@NonNull MainTab tab) {
        BottomNavigationView bottomNav = bottomNavigation();
        int targetMenuId = tab.getMenuItemId();
        if (bottomNav.getSelectedItemId() == targetMenuId) {
            return;
        }
        selectBottomNavItemSilently(bottomNav, targetMenuId);
    }

    private void selectBottomNavItemSilently(
            @NonNull BottomNavigationView bottomNav,
            @IdRes int targetMenuId
    ) {
        updatingSelectionProgrammatically = true;
        try {
            bottomNav.setSelectedItemId(targetMenuId);
        } finally {
            updatingSelectionProgrammatically = false;
        }
    }

    private void openActivity(@NonNull Class<? extends Activity> activityClass) {
        startActivity(new Intent(this, activityClass));
    }

    @NonNull
    private BottomNavigationView bottomNavigation() {
        return getBinding().layoutBottomNav.bottomNavigation;
    }
}
