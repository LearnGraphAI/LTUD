package com.example.ltud.feature.home;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import androidx.activity.EdgeToEdge;
import androidx.annotation.IdRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;

import com.example.ltud.R;
import com.example.ltud.core.ui.SystemBarInsets;
import com.example.ltud.feature.graph.KnowledgeGraphFragment;
import com.example.ltud.feature.review.CreateFlashcardFragment;
import com.example.ltud.feature.review.ReviewAnalyticsFragment;
import com.example.ltud.feature.review.SpacedRepetitionFragment;
import com.example.ltud.feature.subjects.SubjectsFragment;
import com.example.ltud.feature.welcome.WelcomeActivity;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.snackbar.Snackbar;

public class MainActivity extends AppCompatActivity {

    private static final String STATE_SELECTED_TAB = "state_selected_tab";

    private BottomNavigationView bottomNavigation;
    private int selectedTabId = R.id.nav_home;
    private boolean updatingSelectionProgrammatically;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);
        View main = findViewById(R.id.main);
        SystemBarInsets.applyToPadding(main);

        bottomNavigation = findViewById(R.id.bottomNavigation);
        if (savedInstanceState != null) {
            selectedTabId = savedInstanceState.getInt(STATE_SELECTED_TAB, R.id.nav_home);
        }

        setupNavigation(savedInstanceState == null);
    }

    private void setupNavigation(boolean isInitialCreate) {
        bottomNavigation.setOnItemSelectedListener(item -> {
            if (updatingSelectionProgrammatically) {
                return true;
            }
            int itemId = item.getItemId();
            switchToTab(itemId);
            return true;
        });

        bottomNavigation.setOnItemReselectedListener(item -> {
            getSupportFragmentManager().popBackStack(null, FragmentManager.POP_BACK_STACK_INCLUSIVE);
            switchToTab(item.getItemId());
        });

        if (isInitialCreate) {
            selectTab(selectedTabId);
        }
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt(STATE_SELECTED_TAB, selectedTabId);
    }

    public void selectTab(@IdRes int menuItemId) {
        selectedTabId = menuItemId;
        updatingSelectionProgrammatically = true;
        bottomNavigation.setSelectedItemId(menuItemId);
        updatingSelectionProgrammatically = false;
        switchToTab(menuItemId);
    }

    private void switchToTab(@IdRes int menuItemId) {
        selectedTabId = menuItemId;
        FragmentManager fm = getSupportFragmentManager();
        fm.popBackStack(null, FragmentManager.POP_BACK_STACK_INCLUSIVE);

        Fragment target;
        if (menuItemId == R.id.nav_subjects) {
            target = new SubjectsFragment();
        } else if (menuItemId == R.id.nav_review) {
            target = new ReviewAnalyticsFragment();
        } else if (menuItemId == R.id.nav_profile) {
            target = new ProfilePlaceholderFragment();
        } else {
            target = new HomeFragment();
        }

        fm.beginTransaction()
                .replace(R.id.fragmentContainer, target)
                .commit();
    }

    public void openKnowledgeGraph(@Nullable String subjectName) {
        setBottomNavChecked(R.id.nav_subjects);
        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.fragmentContainer, KnowledgeGraphFragment.newInstance(subjectName))
                .addToBackStack(null)
                .commit();
    }

    public void openCreateFlashcard() {
        setBottomNavChecked(R.id.nav_review);
        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.fragmentContainer, new CreateFlashcardFragment())
                .addToBackStack(null)
                .commit();
    }

    public void openSpacedRepetition() {
        setBottomNavChecked(R.id.nav_review);
        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.fragmentContainer, new SpacedRepetitionFragment())
                .addToBackStack(null)
                .commit();
    }

    public void replayWelcome() {
        Intent intent = new Intent(this, WelcomeActivity.class);
        intent.putExtra(WelcomeActivity.EXTRA_FORCE_SHOW, true);
        startActivity(intent);
    }

    public void showUiPreviewNotice(@NonNull View anchor) {
        Snackbar.make(anchor, R.string.common_ui_preview_notice, Snackbar.LENGTH_SHORT).show();
    }

    private void setBottomNavChecked(@IdRes int menuItemId) {
        selectedTabId = menuItemId;
        updatingSelectionProgrammatically = true;
        bottomNavigation.setSelectedItemId(menuItemId);
        updatingSelectionProgrammatically = false;
    }
}
