package com.example.ltud.feature.home;

import android.app.Activity;

import androidx.annotation.IdRes;
import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;

import com.example.ltud.core.components.AppHeaderView;
import com.google.android.material.bottomnavigation.BottomNavigationView;

import java.util.Objects;

/**
 * Shared navigation-bar and header profile-avatar routing helpers for secondary Activities and
 * {@link MainActivity}-hosted Fragments.
 */
public final class BottomNavHelper {

    private BottomNavHelper() {
    }

    /**
     * Binds a sub-screen Activity that sits inside a main tab section (such as AI Tutor under
     * Review): tapping another tab or reselecting {@code parentTabId} routes back to
     * {@link MainActivity} on that tab.
     */
    public static void bindSectionSubActivity(
            @NonNull Activity activity,
            @NonNull BottomNavigationView bottomNav,
            @IdRes int parentTabId
    ) {
        Objects.requireNonNull(activity, "activity");
        Objects.requireNonNull(bottomNav, "bottomNav");
        MainTab parentTab = resolveParentTabOrThrow(parentTabId);
        bottomNav.setSelectedItemId(parentTab.getMenuItemId());
        bottomNav.setOnItemSelectedListener(item ->
                handleSubActivityTabSelected(activity, parentTab, item.getItemId()));
        bottomNav.setOnItemReselectedListener(item ->
                handleSubActivityTabReselected(activity, parentTab, item.getItemId()));
    }

    /**
     * Navigates to the Profile tab on {@link MainActivity} and finishes the current Activity.
     */
    public static void openProfileTab(@NonNull Activity activity) {
        openMainTab(activity, MainTab.PROFILE);
    }

    /**
     * Wires {@code header}'s avatar click in a secondary Activity to open Profile and finish.
     */
    public static void bindSecondaryProfileAvatar(
            @NonNull Activity activity,
            @NonNull AppHeaderView header
    ) {
        Objects.requireNonNull(activity, "activity");
        Objects.requireNonNull(header, "header");
        header.setOnAvatarClickListener(v -> openProfileTab(activity));
    }

    /**
     * Wires {@code header}'s avatar click in a {@link MainActivity}-hosted Fragment to open Profile.
     */
    public static void bindFragmentProfileAvatar(
            @NonNull Fragment fragment,
            @NonNull AppHeaderView header
    ) {
        Objects.requireNonNull(fragment, "fragment");
        Objects.requireNonNull(header, "header");
        header.setOnAvatarClickListener(v ->
                MainNavigator.withNavigator(fragment, navigator -> navigator.selectTab(MainTab.PROFILE)));
    }

    /**
     * Navigates to {@code tab} on {@link MainActivity} and finishes the current Activity.
     */
    public static void openMainTab(@NonNull Activity activity, @NonNull MainTab tab) {
        Objects.requireNonNull(tab, "tab");
        openMainTab(activity, tab.getMenuItemId());
    }

    /**
     * Navigates to {@code tabId} on {@link MainActivity} and finishes the current Activity.
     */
    public static void openMainTab(@NonNull Activity activity, @IdRes int tabId) {
        Objects.requireNonNull(activity, "activity");
        activity.startActivity(MainActivity.createTabIntent(activity, tabId));
        activity.finish();
    }

    public static boolean isMainTab(@IdRes int itemId) {
        return MainTab.isMainTab(itemId);
    }

    @NonNull
    static MainTab resolveParentTabOrThrow(@IdRes int parentTabId) {
        MainTab parentTab = MainTab.fromMenuId(parentTabId);
        if (parentTab == null) {
            throw new IllegalArgumentException("Unsupported parent tab id: " + parentTabId);
        }
        return parentTab;
    }

    private static boolean handleSubActivityTabSelected(
            @NonNull Activity activity,
            @NonNull MainTab parentTab,
            @IdRes int itemId
    ) {
        if (itemId == parentTab.getMenuItemId()) {
            return true;
        }
        MainTab targetTab = MainTab.fromMenuId(itemId);
        if (targetTab == null) {
            return false;
        }
        openMainTab(activity, targetTab);
        return true;
    }

    private static void handleSubActivityTabReselected(
            @NonNull Activity activity,
            @NonNull MainTab parentTab,
            @IdRes int itemId
    ) {
        if (itemId == parentTab.getMenuItemId()) {
            openMainTab(activity, parentTab);
        }
    }
}
