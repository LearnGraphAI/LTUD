package com.example.ltud.feature.home;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import android.view.View;

import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.example.ltud.R;
import com.example.ltud.feature.graph.KnowledgeGraphFragment;
import com.example.ltud.feature.review.FlashcardLibraryFragment;
import com.example.ltud.feature.review.FlashcardScheduleFragment;
import com.google.android.material.bottomnavigation.BottomNavigationView;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.concurrent.atomic.AtomicReference;

@RunWith(AndroidJUnit4.class)
public class MainTabTransitionTest {

    @Test
    public void switchesRetainTabViewAndNestedBackReturnsToIt() {
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class)) {
            AtomicReference<Fragment> home = new AtomicReference<>();
            scenario.onActivity(activity -> {
                FragmentManager manager = activity.getSupportFragmentManager();
                BottomNavigationView bar = activity.findViewById(R.id.bottomNavigation);
                home.set(manager.getPrimaryNavigationFragment());
                View homeView = home.get().requireView();
                for (MainTab tab : MainTab.values()) {
                    bar.setSelectedItemId(tab.getMenuItemId());
                    assertEquals(tab, MainTab.fromFragment(manager.getPrimaryNavigationFragment()));
                    assertEquals(tab.getMenuItemId(), bar.getSelectedItemId());
                }
                bar.setSelectedItemId(R.id.nav_home);
                assertSame(homeView, manager.getPrimaryNavigationFragment().requireView());
                activity.openKnowledgeGraph(0, null);
            });
            scenario.onActivity(activity -> {
                FragmentManager manager = activity.getSupportFragmentManager();
                manager.executePendingTransactions();
                assertTrue(manager.getPrimaryNavigationFragment() instanceof KnowledgeGraphFragment);
                activity.getOnBackPressedDispatcher().onBackPressed();
                manager.executePendingTransactions();
                assertSame(home.get(), manager.getPrimaryNavigationFragment());
                assertTrue(home.get().requireView().isShown());
                BottomNavigationView bar = activity.findViewById(R.id.bottomNavigation);
                assertEquals(R.id.nav_home, bar.getSelectedItemId());
                bar.setSelectedItemId(R.id.nav_review);
                assertTrue(manager.getPrimaryNavigationFragment() instanceof FlashcardScheduleFragment);
                activity.openFlashcardLibrary(0);
                manager.executePendingTransactions();
                assertTrue(manager.getPrimaryNavigationFragment() instanceof FlashcardLibraryFragment);
                assertFalse(bar.isShown());
                activity.getOnBackPressedDispatcher().onBackPressed();
                manager.executePendingTransactions();
                assertTrue(manager.getPrimaryNavigationFragment() instanceof FlashcardScheduleFragment);
                assertTrue(bar.isShown());
            });
            scenario.recreate();
            scenario.onActivity(activity -> {
                Fragment primary = activity.getSupportFragmentManager().getPrimaryNavigationFragment();
                assertEquals(MainTab.REVIEW, MainTab.fromFragment(primary));
                assertTrue(primary.requireView().isShown());
                BottomNavigationView bar = activity.findViewById(R.id.bottomNavigation);
                assertEquals(R.id.nav_review, bar.getSelectedItemId());
            });
        }
    }
}
