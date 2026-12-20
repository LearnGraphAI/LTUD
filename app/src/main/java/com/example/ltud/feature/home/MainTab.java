package com.example.ltud.feature.home;

import androidx.annotation.IdRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.ltud.R;
import com.example.ltud.core.ui.AmbientAtmosphere.Variant;
import com.example.ltud.feature.profile.ProfileFragment;
import com.example.ltud.feature.review.FlashcardScheduleFragment;
import com.example.ltud.feature.subjects.SubjectsFragment;

import java.util.Objects;
import java.util.function.Supplier;

/**
 * Defines the top-level bottom navigation destinations and their root fragments.
 */
public enum MainTab {
    HOME(R.id.nav_home, HomeFragment.class, HomeFragment::new),
    SUBJECTS(R.id.nav_subjects, SubjectsFragment.class, SubjectsFragment::new),
    REVIEW(R.id.nav_review, FlashcardScheduleFragment.class, FlashcardScheduleFragment::new),
    PROFILE(R.id.nav_profile, ProfileFragment.class, ProfileFragment::new);

    @IdRes
    private final int menuItemId;
    @NonNull
    private final Class<? extends Fragment> rootFragmentClass;
    @NonNull
    private final Supplier<Fragment> rootFragmentFactory;

    MainTab(
            @IdRes int menuItemId,
            @NonNull Class<? extends Fragment> rootFragmentClass,
            @NonNull Supplier<Fragment> rootFragmentFactory
    ) {
        this.menuItemId = menuItemId;
        this.rootFragmentClass = Objects.requireNonNull(rootFragmentClass, "rootFragmentClass");
        this.rootFragmentFactory = Objects.requireNonNull(rootFragmentFactory, "rootFragmentFactory");
    }

    @NonNull
    Variant backgroundVariant() {
        switch (this) {
            case SUBJECTS:
                return Variant.SUBJECTS;
            case REVIEW:
                return Variant.REVIEW;
            case PROFILE:
                return Variant.PROFILE;
            default:
                return Variant.HOME;
        }
    }

    @NonNull
    Fragment createRootFragment() {
        return Objects.requireNonNull(rootFragmentFactory.get(), "rootFragmentFactory");
    }

    @IdRes
    public int getMenuItemId() {
        return menuItemId;
    }

    @NonNull
    public static MainTab defaultTab() {
        return HOME;
    }

    @Nullable
    public static MainTab fromMenuId(@IdRes int menuItemId) {
        for (MainTab tab : values()) {
            if (tab.menuItemId == menuItemId) {
                return tab;
            }
        }
        return null;
    }

    @Nullable
    static MainTab fromName(@Nullable String name) {
        if (name == null || name.isEmpty()) {
            return null;
        }
        for (MainTab tab : values()) {
            if (tab.name().equals(name)) {
                return tab;
            }
        }
        return null;
    }

    @Nullable
    static MainTab fromFragment(@Nullable Fragment fragment) {
        if (fragment == null) {
            return null;
        }
        for (MainTab tab : values()) {
            if (tab.rootFragmentClass.isInstance(fragment)) {
                return tab;
            }
        }
        return null;
    }

    public static boolean isMainTab(@IdRes int menuItemId) {
        return fromMenuId(menuItemId) != null;
    }

    @NonNull
    static MainTab resolveOrDefault(@IdRes int menuItemId) {
        MainTab tab = fromMenuId(menuItemId);
        return tab != null ? tab : defaultTab();
    }
}
