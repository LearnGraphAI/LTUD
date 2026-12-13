package com.example.ltud.feature.welcome;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.text.SpannableString;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;

import androidx.activity.EdgeToEdge;
import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.view.ViewCompat;

import com.example.ltud.R;
import com.example.ltud.core.components.KnowledgeGraphData;
import com.example.ltud.core.preferences.AppPreferences;
import com.example.ltud.data.repository.AuthRepository;
import com.example.ltud.core.ui.SystemBarInsets;
import com.example.ltud.core.ui.TextSpanHelper;
import com.example.ltud.databinding.ActivityWelcomeBinding;
import com.example.ltud.databinding.ComponentWelcomeFooterBinding;
import com.example.ltud.databinding.ComponentWelcomeVisualsBinding;
import com.example.ltud.databinding.ItemWelcomeFeatureBinding;
import com.example.ltud.feature.auth.LoginActivity;
import com.example.ltud.feature.home.MainActivity;

/**
 * Three-step onboarding screen. Extends {@link AppCompatActivity} directly rather than
 * {@code BaseActivity} so returning users can be routed away before inflating the layout.
 */
public class WelcomeActivity extends AppCompatActivity {
    public static final String EXTRA_FORCE_SHOW = "com.example.ltud.FORCE_SHOW_WELCOME";
    static final int STEP_COUNT = 3;

    private static final String STATE_STEP = "step";
    private static final int FEATURES_PER_STEP = 3;
    private static final int ACTIVE_DOT_WIDTH_DP = 28;
    private static final int INACTIVE_DOT_SIZE_DP = 10;

    private static final int[] FEATURE_ICON_DRAWABLES = {
            R.drawable.ic_welcome_graph,
            R.drawable.ic_welcome_socratic,
            R.drawable.ic_welcome_spaced_repetition
    };
    private static final int[] FEATURE_ICON_BG_COLORS = {
            R.color.tint_purple_soft,
            R.color.welcome_socratic_icon_background,
            R.color.welcome_spaced_icon_background
    };

    enum EntryDestination {
        ONBOARDING,
        GUEST_HOME,
        LOGIN
    }

    private ActivityWelcomeBinding binding;
    private ComponentWelcomeVisualsBinding visualsBinding;
    private ItemWelcomeFeatureBinding[] featureRows;
    private FrameLayout[] dotTargets;
    private View[] dotViews;

    private String[] titles;
    private String[] descriptions;
    private String[] featureTitles;
    private String[] featureDescriptions;

    private int activeDotWidthPx;
    private int inactiveDotSizePx;
    private int currentStep;
    private boolean forceShow;
    private AppPreferences appPreferences;
    private ActivityResultLauncher<String> localNetworkPermissionLauncher;

    @NonNull
    static EntryDestination resolveEntryDestination(
            boolean forceShow,
            boolean guestSelected,
            boolean onboardingCompleted
    ) {
        if (forceShow) {
            return EntryDestination.ONBOARDING;
        }
        if (guestSelected) {
            return EntryDestination.GUEST_HOME;
        }
        if (onboardingCompleted) {
            return EntryDestination.LOGIN;
        }
        return EntryDestination.ONBOARDING;
    }

    static int clampStep(int step) {
        return Math.max(0, Math.min(STEP_COUNT - 1, step));
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        localNetworkPermissionLauncher = registerForActivityResult(
                new ActivityResultContracts.RequestPermission(), granted -> {
                    if (granted) verifySavedSession();
                    else openLogin(true);
                });
        appPreferences = new AppPreferences(getApplicationContext());
        forceShow = getIntent().getBooleanExtra(EXTRA_FORCE_SHOW, false);
        if (routeIfOnboardingNotNeeded()) {
            return;
        }

        EdgeToEdge.enable(this);
        binding = ActivityWelcomeBinding.inflate(getLayoutInflater());
        visualsBinding = ComponentWelcomeVisualsBinding.bind(binding.welcomeVisualContainer);
        setContentView(binding.getRoot());
        initViews();
        loadTextResources();
        setupListeners();
        currentStep = clampStep(
                savedInstanceState == null ? 0 : savedInstanceState.getInt(STATE_STEP, 0));
        showStep();
    }

    private boolean routeIfOnboardingNotNeeded() {
        EntryDestination destination = resolveEntryDestination(
                forceShow,
                appPreferences.isGuestSelected(),
                appPreferences.isOnboardingCompleted()
        );
        if (destination == EntryDestination.GUEST_HOME) {
            openGuestHome();
            return true;
        }
        if (destination == EntryDestination.LOGIN) {
            AuthRepository repository = AuthRepository.get(getApplicationContext());
            if (repository.hasSession()) {
                if (needsLocalNetworkPermission()) {
                    localNetworkPermissionLauncher.launch(
                            "android.permission.ACCESS_LOCAL_NETWORK");
                } else verifySavedSession();
                return true;
            }
            openLogin(true);
            return true;
        }
        return false;
    }

    private boolean needsLocalNetworkPermission() {
        return (getApplicationInfo().flags
                & android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE) != 0
                && Build.VERSION.SDK_INT >= 36
                && checkSelfPermission("android.permission.ACCESS_LOCAL_NETWORK")
                != PackageManager.PERMISSION_GRANTED;
    }

    private void verifySavedSession() {
        AuthRepository repository = AuthRepository.get(getApplicationContext());
        repository.me(result -> {
            if (isDestroyed()) return;
            if (result.isSuccess()) openGuestHome();
            else openLogin(true);
        });
    }

    private void initViews() {
        SystemBarInsets.applyToPadding(binding.rootWelcome);
        initVisualPreviews();
        initFeatureRows();
        initDotIndicators();
        styleLoginLink();
    }

    private void initVisualPreviews() {
        visualsBinding.welcomeGraphPreviewContainer.setClipToOutline(true);
        visualsBinding.socraticPreview.setClipToOutline(true);
        visualsBinding.roadmapPreview.setClipToOutline(true);
        visualsBinding.welcomeGraphPreview.setInteractive(true);
        visualsBinding.welcomeGraphPreview.setGraphData(MockWelcomeGraphData.getPreviewGraph(this));
    }

    private void initFeatureRows() {
        LayoutInflater inflater = LayoutInflater.from(this);
        featureRows = new ItemWelcomeFeatureBinding[FEATURES_PER_STEP];
        for (int index = 0; index < FEATURES_PER_STEP; index++) {
            ItemWelcomeFeatureBinding row = ItemWelcomeFeatureBinding.inflate(
                    inflater, binding.layoutFeatures, false);
            int iconRes = FEATURE_ICON_DRAWABLES[index];
            int bgTintColor = ContextCompat.getColor(this, FEATURE_ICON_BG_COLORS[index]);
            row.ivFeatureIcon.setImageResource(iconRes);
            ViewCompat.setBackgroundTintList(row.ivFeatureIcon, ColorStateList.valueOf(bgTintColor));
            binding.layoutFeatures.addView(row.getRoot());
            featureRows[index] = row;
        }
    }

    private void initDotIndicators() {
        ComponentWelcomeFooterBinding footer = binding.welcomeFooter;
        dotTargets = new FrameLayout[]{
                footer.dotTargetOne, footer.dotTargetTwo, footer.dotTargetThree
        };
        dotViews = new View[]{
                footer.dotOne, footer.dotTwo, footer.dotThree
        };
        float density = getResources().getDisplayMetrics().density;
        activeDotWidthPx = Math.round(ACTIVE_DOT_WIDTH_DP * density);
        inactiveDotSizePx = Math.round(INACTIVE_DOT_SIZE_DP * density);
        for (int step = 0; step < STEP_COUNT; step++) {
            dotTargets[step].setContentDescription(
                    getString(R.string.welcome_step_description, step + 1, STEP_COUNT));
        }
    }

    private void styleLoginLink() {
        String fullText = getString(R.string.welcome_login);
        String action = getString(R.string.welcome_login_action);
        SpannableString spannable = new SpannableString(fullText);
        TextSpanHelper.applyBoldUnderlineColor(
                spannable,
                fullText,
                action,
                ContextCompat.getColor(this, R.color.color_primary_deep)
        );
        binding.welcomeFooter.btnLogin.setText(spannable);
    }

    private void loadTextResources() {
        titles = getResources().getStringArray(R.array.welcome_titles);
        descriptions = getResources().getStringArray(R.array.welcome_descriptions);
        featureTitles = getResources().getStringArray(R.array.welcome_feature_titles);
        featureDescriptions = getResources().getStringArray(R.array.welcome_feature_descriptions);
    }

    private void setupListeners() {
        ComponentWelcomeFooterBinding footer = binding.welcomeFooter;
        footer.btnNext.setOnClickListener(view -> handleNextStep());
        footer.btnBack.setOnClickListener(view -> moveToPreviousStep());
        binding.welcomeHeader.btnSkip.setOnClickListener(view -> goToStep(STEP_COUNT - 1));
        footer.btnLogin.setOnClickListener(view -> handleLoginClick());
        for (int step = 0; step < dotTargets.length; step++) {
            final int selectedStep = step;
            dotTargets[step].setOnClickListener(view -> goToStep(selectedStep));
        }
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (!moveToPreviousStep()) {
                    setEnabled(false);
                    getOnBackPressedDispatcher().onBackPressed();
                }
            }
        });
    }

    private void handleNextStep() {
        if (currentStep < STEP_COUNT - 1) {
            goToStep(currentStep + 1);
            return;
        }
        appPreferences.completeOnboarding();
        if (forceShow && appPreferences.isGuestSelected()) {
            finish();
        } else {
            openLogin(true);
        }
    }

    private void handleLoginClick() {
        appPreferences.completeOnboarding();
        openLogin(false);
    }

    private boolean moveToPreviousStep() {
        if (currentStep <= 0) {
            return false;
        }
        goToStep(currentStep - 1);
        return true;
    }

    private void goToStep(int step) {
        int targetStep = clampStep(step);
        if (targetStep == currentStep) {
            return;
        }
        currentStep = targetStep;
        showStep();
    }

    private void showStep() {
        ComponentWelcomeFooterBinding footer = binding.welcomeFooter;
        binding.tvTitle.setText(KnowledgeGraphData.labelAt(titles, currentStep));
        binding.tvDescription.setText(KnowledgeGraphData.labelAt(descriptions, currentStep));
        footer.btnNext.setText(currentStep == STEP_COUNT - 1
                ? getString(R.string.welcome_continue_guest)
                : getString(R.string.welcome_continue_step, currentStep + 1, STEP_COUNT));
        footer.btnBack.setVisibility(currentStep == 0 ? View.INVISIBLE : View.VISIBLE);
        binding.welcomeHeader.btnSkip.setVisibility(
                currentStep == STEP_COUNT - 1 ? View.INVISIBLE : View.VISIBLE);
        renderVisual();
        renderFeatures();
        renderDots();
        binding.welcomeContent.smoothScrollTo(0, 0);
    }

    private void renderVisual() {
        visualsBinding.welcomeGraphPreviewContainer.setVisibility(
                currentStep == 0 ? View.VISIBLE : View.GONE);
        visualsBinding.socraticPreview.setVisibility(currentStep == 1 ? View.VISIBLE : View.GONE);
        visualsBinding.roadmapPreview.setVisibility(currentStep == 2 ? View.VISIBLE : View.GONE);
    }

    private void renderFeatures() {
        int firstFeatureIndex = currentStep * FEATURES_PER_STEP;
        for (int offset = 0; offset < FEATURES_PER_STEP; offset++) {
            int dataIndex = firstFeatureIndex + offset;
            ItemWelcomeFeatureBinding row = featureRows[offset];
            row.tvFeatureTitle.setText(KnowledgeGraphData.labelAt(featureTitles, dataIndex));
            row.tvFeatureDescription.setText(
                    KnowledgeGraphData.labelAt(featureDescriptions, dataIndex));
        }
    }

    private void renderDots() {
        int activeColor = ContextCompat.getColor(this, R.color.color_primary);
        int inactiveColor = ContextCompat.getColor(this, R.color.welcome_pill_bg);
        for (int step = 0; step < STEP_COUNT; step++) {
            boolean selected = step == currentStep;
            View dot = dotViews[step];
            int targetWidth = selected ? activeDotWidthPx : inactiveDotSizePx;
            ViewGroup.LayoutParams params = dot.getLayoutParams();
            if (params.width != targetWidth || params.height != inactiveDotSizePx) {
                params.width = targetWidth;
                params.height = inactiveDotSizePx;
                dot.setLayoutParams(params);
            }
            ViewCompat.setBackgroundTintList(
                    dot, ColorStateList.valueOf(selected ? activeColor : inactiveColor));
        }
    }

    private void openGuestHome() {
        startActivity(new Intent(this, MainActivity.class));
        finish();
    }

    private void openLogin(boolean finishCurrent) {
        startActivity(new Intent(this, LoginActivity.class));
        if (finishCurrent) {
            finish();
        }
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        outState.putInt(STATE_STEP, currentStep);
        super.onSaveInstanceState(outState);
    }
}
