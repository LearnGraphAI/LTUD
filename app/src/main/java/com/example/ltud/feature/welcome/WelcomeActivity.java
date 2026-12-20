package com.example.ltud.feature.welcome;

import android.content.Context;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.text.SpannableString;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.view.ViewCompat;

import com.example.ltud.R;
import com.example.ltud.core.components.DotIndicatorView;
import com.example.ltud.core.components.KnowledgeGraph2DView;
import com.example.ltud.core.components.KnowledgeGraphData;
import com.example.ltud.core.components.KnowledgeGraphHelper;
import com.example.ltud.core.components.SampleKnowledgeGraphData;
import com.example.ltud.core.preferences.AppPreferences;
import com.example.ltud.core.security.LocalNetworkPermissionHelper;
import com.example.ltud.core.ui.SystemBarInsets;
import com.example.ltud.core.ui.TextSpanHelper;
import com.example.ltud.data.repository.AuthRepository;
import com.example.ltud.feature.auth.LoginActivity;
import com.example.ltud.feature.home.MainActivity;
import com.google.android.material.button.MaterialButton;

/**
 * Two-step onboarding screen. Extends {@link AppCompatActivity} directly rather than
 * {@code BaseActivity} so returning users can be routed away before inflating the layout.
 */
public class WelcomeActivity extends AppCompatActivity {
    static final int STEP_COUNT = 2;

    private static final int FIRST_STEP_INDEX = 0;
    private static final int LAST_STEP_INDEX = STEP_COUNT - 1;
    private static final int FEATURES_PER_STEP = 3;
    private static final String STATE_STEP = "step";
    private static final String EXTRA_REPLAY_ONBOARDING =
            "com.example.ltud.extra.REPLAY_ONBOARDING";

    private static final int[] FEATURE_ICON_DRAWABLES = {
            R.drawable.ic_welcome_graph,
            R.drawable.ic_scan_viewfinder,
            R.drawable.ic_welcome_spaced_repetition
    };
    private static final int[] FEATURE_ICON_BG_COLORS = {
            R.color.tint_purple_soft,
            R.color.welcome_socratic_icon_background,
            R.color.welcome_spaced_icon_background
    };

    enum EntryDestination {
        ONBOARDING,
        LOGIN
    }

    private ScrollView welcomeContent;
    private TextView tvTitle;
    private TextView tvDescription;
    private LinearLayout layoutFeatures;
    private MaterialButton btnSkip;
    private DotIndicatorView dotIndicator;
    private MaterialButton btnNext;
    private MaterialButton btnBack;
    private MaterialButton btnLogin;
    private KnowledgeGraphHelper graphHelper;
    private View[] stepVisuals;
    private FeatureRowViews[] featureRows;

    private String[] stepTitles;
    private String[] stepDescriptions;
    private String[] featureTitles;
    private String[] featureDescriptions;

    private int currentStep;
    private boolean replayOnboarding;
    private AppPreferences appPreferences;
    @Nullable
    private AuthRepository authRepository;
    private LocalNetworkPermissionHelper.Gate localNetworkGate;

    @NonNull
    public static Intent createReplayIntent(@NonNull Context context) {
        return new Intent(context, WelcomeActivity.class).putExtra(EXTRA_REPLAY_ONBOARDING, true);
    }

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        replayOnboarding = getIntent().getBooleanExtra(EXTRA_REPLAY_ONBOARDING, false);
        if (!replayOnboarding) {
            localNetworkGate = LocalNetworkPermissionHelper.registerGate(this, this::openLoginAndFinish);
            appPreferences = new AppPreferences(getApplicationContext());
            if (routeIfOnboardingNotNeeded()) {
                return;
            }
        }

        EdgeToEdge.enable(this);
        initViews();
        loadTextResources();
        setupListeners();
        currentStep = restoreStep(savedInstanceState);
        renderCurrentStep();
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        outState.putInt(STATE_STEP, currentStep);
        super.onSaveInstanceState(outState);
    }

    @Override
    protected void onDestroy() {
        if (dotIndicator != null) {
            dotIndicator.setOnDotSelectedListener(null);
            dotIndicator = null;
        }
        welcomeContent = null;
        tvTitle = null;
        tvDescription = null;
        layoutFeatures = null;
        btnSkip = null;
        btnNext = null;
        btnBack = null;
        btnLogin = null;
        stepVisuals = null;
        featureRows = null;
        if (graphHelper != null) {
            graphHelper.release();
            graphHelper = null;
        }
        super.onDestroy();
    }

    private boolean routeIfOnboardingNotNeeded() {
        if (resolveEntryDestination(appPreferences.isOnboardingCompleted())
                == EntryDestination.LOGIN) {
            routeReturningUser();
            return true;
        }
        return false;
    }

    private void routeReturningUser() {
        if (!getAuthRepository().hasSession()) {
            openLoginAndFinish();
            return;
        }
        localNetworkGate.runWithPermission(this::verifySavedSession);
    }

    private void verifySavedSession() {
        getAuthRepository().me(result -> {
            if (isFinishing() || isDestroyed()) {
                return;
            }
            if (result.isSuccess()) {
                openMainAndFinish();
            } else {
                openLoginAndFinish();
            }
        });
    }

    @NonNull
    private AuthRepository getAuthRepository() {
        if (authRepository == null) {
            authRepository = AuthRepository.get(getApplicationContext());
        }
        return authRepository;
    }

    private void openMainAndFinish() {
        startActivity(new Intent(this, MainActivity.class));
        finish();
    }

    private void openLoginAndFinish() {
        openLoginKeepingBackStack();
        finish();
    }

    private void openLoginKeepingBackStack() {
        startActivity(new Intent(this, LoginActivity.class));
    }

    private void initViews() {
        setContentView(R.layout.activity_welcome);
        View rootWelcome = findViewById(R.id.rootWelcome);
        SystemBarInsets.applyToPadding(rootWelcome);

        welcomeContent = findViewById(R.id.welcomeContent);
        tvTitle = findViewById(R.id.tvTitle);
        tvDescription = findViewById(R.id.tvDescription);
        layoutFeatures = findViewById(R.id.layoutFeatures);
        btnSkip = findViewById(R.id.btnSkip);
        dotIndicator = findViewById(R.id.dotIndicator);
        btnNext = findViewById(R.id.btnNext);
        btnBack = findViewById(R.id.btnBack);
        btnLogin = findViewById(R.id.btnLogin);

        initVisualPreviews();
        initFeatureRows();
        styleLoginLink();
    }

    private void initVisualPreviews() {
        stepVisuals = new View[] {
                findViewById(R.id.welcomeGraphPreviewContainer),
                findViewById(R.id.flashcardPreview)
        };
        for (View visual : stepVisuals) {
            visual.setClipToOutline(true);
        }
        KnowledgeGraph2DView graphPreview = findViewById(R.id.welcomeGraphPreview);
        graphHelper = new KnowledgeGraphHelper(graphPreview);
        graphHelper.setInteractive(true);
        graphHelper.setGraphData(SampleKnowledgeGraphData.getWelcomePreviewGraph(this));
    }

    private void initFeatureRows() {
        LayoutInflater inflater = LayoutInflater.from(this);
        featureRows = new FeatureRowViews[FEATURES_PER_STEP];
        for (int index = 0; index < FEATURES_PER_STEP; index++) {
            View rowView = inflater.inflate(R.layout.item_welcome_feature, layoutFeatures, false);
            ImageView ivFeatureIcon = rowView.findViewById(R.id.ivFeatureIcon);
            TextView tvFeatureTitle = rowView.findViewById(R.id.tvFeatureTitle);
            TextView tvFeatureDescription = rowView.findViewById(R.id.tvFeatureDescription);

            int bgTintColor = ContextCompat.getColor(this, FEATURE_ICON_BG_COLORS[index]);
            ivFeatureIcon.setImageResource(FEATURE_ICON_DRAWABLES[index]);
            ViewCompat.setBackgroundTintList(ivFeatureIcon, ColorStateList.valueOf(bgTintColor));
            layoutFeatures.addView(rowView);
            featureRows[index] = new FeatureRowViews(rowView, tvFeatureTitle, tvFeatureDescription);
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
        btnLogin.setText(spannable);
    }

    private void loadTextResources() {
        stepTitles = getResources().getStringArray(R.array.welcome_titles);
        stepDescriptions = getResources().getStringArray(R.array.welcome_descriptions);
        featureTitles = getResources().getStringArray(R.array.welcome_feature_titles);
        featureDescriptions = getResources().getStringArray(R.array.welcome_feature_descriptions);
    }

    private void setupListeners() {
        btnNext.setOnClickListener(view -> handleNextStep());
        btnBack.setOnClickListener(view -> goToPreviousStep());
        btnSkip.setOnClickListener(view -> exitOnboarding(false));
        btnLogin.setOnClickListener(view -> exitOnboarding(true));
        dotIndicator.setOnDotSelectedListener(this::goToStep);
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (isFirstStep()) {
                    setEnabled(false);
                    getOnBackPressedDispatcher().onBackPressed();
                } else {
                    goToPreviousStep();
                }
            }
        });
    }

    private static int restoreStep(@Nullable Bundle savedInstanceState) {
        int rawStep = savedInstanceState == null
                ? FIRST_STEP_INDEX
                : savedInstanceState.getInt(STATE_STEP, FIRST_STEP_INDEX);
        return clampStep(rawStep);
    }

    private void handleNextStep() {
        if (isLastStep()) {
            exitOnboarding(false);
            return;
        }
        goToStep(currentStep + 1);
    }

    private void exitOnboarding(boolean keepWelcomeInBackStack) {
        if (replayOnboarding) {
            finish();
            return;
        }
        appPreferences.completeOnboarding();
        openLoginKeepingBackStack();
        if (!keepWelcomeInBackStack) {
            finish();
        }
    }

    private void goToPreviousStep() {
        if (!isFirstStep()) {
            goToStep(currentStep - 1);
        }
    }

    private void goToStep(int step) {
        int targetStep = clampStep(step);
        if (targetStep == currentStep) {
            return;
        }
        currentStep = targetStep;
        renderCurrentStep();
    }

    private boolean isFirstStep() {
        return currentStep <= FIRST_STEP_INDEX;
    }

    private boolean isLastStep() {
        return currentStep >= LAST_STEP_INDEX;
    }

    private void renderCurrentStep() {
        renderStepCopy();
        renderStepControls();
        renderStepVisual();
        renderStepFeatures();
        welcomeContent.smoothScrollTo(0, 0);
    }

    private void renderStepCopy() {
        tvTitle.setText(KnowledgeGraphData.labelAt(stepTitles, currentStep));
        tvDescription.setText(KnowledgeGraphData.labelAt(stepDescriptions, currentStep));
    }

    private void renderStepControls() {
        btnNext.setText(isLastStep()
                ? getString(R.string.welcome_get_started)
                : getString(R.string.welcome_continue_step, currentStep + 1, STEP_COUNT));
        btnBack.setVisibility(isFirstStep() ? View.INVISIBLE : View.VISIBLE);
        btnSkip.setVisibility(isLastStep() ? View.GONE : View.VISIBLE);
        dotIndicator.setSelectedIndex(currentStep);
    }

    private void renderStepVisual() {
        for (int index = 0; index < stepVisuals.length; index++) {
            stepVisuals[index].setVisibility(index == currentStep ? View.VISIBLE : View.GONE);
        }
    }

    private void renderStepFeatures() {
        int firstFeatureIndex = currentStep * FEATURES_PER_STEP;
        for (int offset = 0; offset < FEATURES_PER_STEP; offset++) {
            int dataIndex = firstFeatureIndex + offset;
            FeatureRowViews row = featureRows[offset];
            boolean hasFeature = dataIndex < featureTitles.length;
            row.root.setVisibility(hasFeature ? View.VISIBLE : View.GONE);
            if (!hasFeature) {
                continue;
            }
            row.title.setText(KnowledgeGraphData.labelAt(featureTitles, dataIndex));
            row.description.setText(
                    KnowledgeGraphData.labelAt(featureDescriptions, dataIndex));
        }
    }

    private static final class FeatureRowViews {
        private final View root;
        private final TextView title;
        private final TextView description;

        private FeatureRowViews(@NonNull View root, @NonNull TextView title,
                               @NonNull TextView description) {
            this.root = root;
            this.title = title;
            this.description = description;
        }
    }

    static int clampStep(int step) {
        return Math.max(FIRST_STEP_INDEX, Math.min(LAST_STEP_INDEX, step));
    }

    @NonNull
    static EntryDestination resolveEntryDestination(boolean onboardingCompleted) {
        return onboardingCompleted ? EntryDestination.LOGIN : EntryDestination.ONBOARDING;
    }
}
