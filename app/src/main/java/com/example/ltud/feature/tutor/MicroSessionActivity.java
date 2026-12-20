package com.example.ltud.feature.tutor;

import android.content.Context;
import android.content.Intent;
import android.graphics.Typeface;
import android.os.Build;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.ColorInt;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.content.res.ResourcesCompat;

import com.example.ltud.R;
import com.example.ltud.core.ui.AmbientAtmosphere;
import com.example.ltud.core.ui.AmbientAtmosphere.Variant;
import com.example.ltud.core.components.AppHeaderView;
import com.example.ltud.core.ui.SystemBarInsets;
import com.example.ltud.feature.home.BottomNavHelper;
import com.example.ltud.feature.profile.ProfileAvatarStorage;
import com.example.ltud.feature.tutor.data.LocalSampleTutorDataSource;
import com.example.ltud.feature.tutor.data.TutorDataSource;
import com.example.ltud.feature.tutor.model.MicroSession;
import com.example.ltud.feature.tutor.model.MicroSessionPile;
import com.example.ltud.feature.tutor.model.MicroSessionStep;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Data-driven progressive Micro-Session screen backed by {@link TutorDataSource}.
 */
public class MicroSessionActivity extends AppCompatActivity {

    public static final String EXTRA_MICRO_SESSION_ID = "extra_micro_session_id";
    public static final String EXTRA_FROM_TUTOR = "extra_from_tutor";
    private static final String KEY_CURRENT_STEP = "current_step";
    private static final String KEY_SELECTED_DURATION_MINUTES = "selected_duration_minutes";

    private static final int DURATION_GAP_DP = 4;
    private static final int SEGMENT_GAP_DP = 6;
    private static final int PILE_GAP_DP = 6;
    private static final int SELECTED_ELEVATION_DP = 1;

    private int currentStep = 1;
    private int selectedDurationMinutes = -1;

    private AppHeaderView headerMicroSession;
    private TextView tvMicroTopicPill;
    private TextView tvMicroGoalTitle;
    private TextView tvMicroGoalSubtitle;
    private LinearLayout layoutDurationOptions;
    private TextView tvStepCounter;
    private LinearLayout layoutProgressSegments;
    private LinearLayout layoutStepsContainer;
    private TextView tvContinueStep;
    private View layoutCelebrationOverlay;
    private View cardCelebration;
    private View layoutCelebrationIcon;
    private TextView tvCelebrationXp;
    private ConfettiCelebrationView confettiCelebrationView;

    private TutorDataSource dataSource;
    @Nullable
    private MicroSession currentSession;
    @Nullable
    private Typeface interSemiBold;
    @Nullable
    private Typeface interMedium;
    private final List<DurationOptionBinding> durationBindings = new ArrayList<>();
    private final List<View> progressSegmentViews = new ArrayList<>();
    private final List<StepViewHolder> stepHolders = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_micro_session);
        if (savedInstanceState != null) {
            currentStep = savedInstanceState.getInt(KEY_CURRENT_STEP, 1);
            selectedDurationMinutes = savedInstanceState.getInt(KEY_SELECTED_DURATION_MINUTES, -1);
        }
        initViews();
        setupDataSource();
        setupListeners();
        loadData();
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt(KEY_CURRENT_STEP, currentStep);
        outState.putInt(KEY_SELECTED_DURATION_MINUTES, selectedDurationMinutes);
    }

    private void initViews() {
        findViewById(R.id.rootMicroSession).setBackground(
                AmbientAtmosphere.staticBackground(this, Variant.REVIEW));
        View mainContent = findViewById(R.id.layoutMicroMain);
        SystemBarInsets.applyToPadding(mainContent);
        headerMicroSession = findViewById(R.id.headerMicroSession);
        tvMicroTopicPill = findViewById(R.id.tvMicroTopicPill);
        tvMicroGoalTitle = findViewById(R.id.tvMicroGoalTitle);
        tvMicroGoalSubtitle = findViewById(R.id.tvMicroGoalSubtitle);
        layoutDurationOptions = findViewById(R.id.layoutDurationOptions);
        tvStepCounter = findViewById(R.id.tvStepCounter);
        layoutProgressSegments = findViewById(R.id.layoutProgressSegments);
        layoutStepsContainer = findViewById(R.id.layoutStepsContainer);
        tvContinueStep = findViewById(R.id.tvContinueStep);
        layoutCelebrationOverlay = findViewById(R.id.layoutCelebrationOverlay);
        cardCelebration = findViewById(R.id.cardCelebration);
        layoutCelebrationIcon = findViewById(R.id.layoutCelebrationIcon);
        tvCelebrationXp = findViewById(R.id.tvCelebrationXp);
        confettiCelebrationView = findViewById(R.id.confettiCelebrationView);
        interSemiBold = ResourcesCompat.getFont(this, R.font.inter_semibold);
        interMedium = ResourcesCompat.getFont(this, R.font.inter_medium);
    }

    private void setupDataSource() {
        dataSource = new LocalSampleTutorDataSource(this);
    }

    private void setupListeners() {
        ProfileAvatarStorage.bindHeaderOnResume(this, headerMicroSession);
        headerMicroSession.setOnBackClickListener(v -> finish());
        BottomNavHelper.bindSecondaryProfileAvatar(this, headerMicroSession);
        findViewById(R.id.btnAskAi).setOnClickListener(v -> navigateToAiTutor());
        findViewById(R.id.btnContinueStep).setOnClickListener(v -> handleContinueClick());
        findViewById(R.id.btnCelebrationBackTutor).setOnClickListener(v -> navigateToAiTutor());
        findViewById(R.id.btnCelebrationReview).setOnClickListener(v -> dismissCelebrationOverlay());
        layoutCelebrationOverlay.setOnClickListener(v -> dismissCelebrationOverlay());
        cardCelebration.setOnClickListener(v -> {
            // Consume clicks inside the celebration card so tapping it does not dismiss the overlay.
        });
    }

    private void navigateToAiTutor() {
        if (getIntent().getBooleanExtra(EXTRA_FROM_TUTOR, false)) {
            finish();
            return;
        }
        Intent intent = new Intent(this, AiTutorChatActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        startActivity(intent);
        finish();
    }

    private void loadData() {
        String sessionId = getIntent().getStringExtra(EXTRA_MICRO_SESSION_ID);
        if (sessionId == null || sessionId.isEmpty()) {
            sessionId = LocalSampleTutorDataSource.DEFAULT_MICRO_SESSION_ID;
        }
        dataSource.loadMicroSession(sessionId, new TutorDataSource.Callback<>() {
            @Override
            public void onSuccess(@NonNull MicroSession session) {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                bindSession(session);
            }

            @Override
            public void onError(@NonNull String errorMessage) {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                Toast.makeText(MicroSessionActivity.this, errorMessage, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void bindSession(@NonNull MicroSession session) {
        currentSession = session;
        if (selectedDurationMinutes < 0) {
            selectedDurationMinutes = session.getDefaultDurationMinutes();
        }
        tvMicroTopicPill.setText(session.getTopicBadge());
        tvMicroGoalTitle.setText(session.getGoalTitle());
        tvMicroGoalSubtitle.setText(session.getGoalSubtitle());

        buildDurationOptions(session.getDurationOptionsMinutes());
        buildProgressSegments(session.getSteps().size());
        buildStepCards(session.getSteps());

        if (currentStep < 1 || currentStep > session.getSteps().size()) {
            currentStep = 1;
        }
        renderDurationSelection(false);
        renderStepState(false);
    }

    private void buildDurationOptions(@NonNull List<Integer> options) {
        layoutDurationOptions.removeAllViews();
        durationBindings.clear();
        LayoutInflater inflater = LayoutInflater.from(this);
        int gapPx = TutorAnimations.dpToPx(this, DURATION_GAP_DP);
        for (int i = 0; i < options.size(); i++) {
            int minutes = options.get(i);
            TextView optionView = (TextView) inflater.inflate(
                    R.layout.item_micro_duration_option, layoutDurationOptions, false);
            LinearLayout.LayoutParams params = (LinearLayout.LayoutParams) optionView.getLayoutParams();
            if (i > 0) {
                params.setMarginStart(gapPx);
            }
            optionView.setText(getString(R.string.micro_duration_format, minutes));
            optionView.setOnClickListener(v -> {
                if (selectedDurationMinutes != minutes) {
                    selectedDurationMinutes = minutes;
                    renderDurationSelection(true);
                }
            });
            layoutDurationOptions.addView(optionView);
            durationBindings.add(new DurationOptionBinding(minutes, optionView));
        }
    }

    private void renderDurationSelection(boolean animate) {
        if (animate) {
            TutorAnimations.beginSmoothTransition(layoutDurationOptions);
        }
        float selectedElevation = TutorAnimations.dpToPx(this, SELECTED_ELEVATION_DP);
        @ColorInt int selectedTextColor = ContextCompat.getColor(this, R.color.color_primary);
        @ColorInt int unselectedTextColor = ContextCompat.getColor(this, R.color.auth_muted);

        for (DurationOptionBinding binding : durationBindings) {
            boolean selected = binding.minutes == selectedDurationMinutes;
            TextView view = binding.view;
            if (selected) {
                view.setBackgroundResource(R.drawable.bg_card_panel_8);
                view.setElevation(selectedElevation);
                view.setTextColor(selectedTextColor);
                view.setTypeface(interSemiBold);
            } else {
                view.setBackground(null);
                view.setElevation(0f);
                view.setTextColor(unselectedTextColor);
                view.setTypeface(interMedium);
            }
        }
    }

    private void buildProgressSegments(int count) {
        layoutProgressSegments.removeAllViews();
        progressSegmentViews.clear();
        int gapPx = TutorAnimations.dpToPx(this, SEGMENT_GAP_DP);
        for (int i = 0; i < count; i++) {
            View segment = new View(this);
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.MATCH_PARENT, 1f);
            if (i > 0) {
                params.setMarginStart(gapPx);
            }
            segment.setLayoutParams(params);
            layoutProgressSegments.addView(segment);
            progressSegmentViews.add(segment);
        }
    }

    private void buildStepCards(@NonNull List<MicroSessionStep> steps) {
        layoutStepsContainer.removeAllViews();
        stepHolders.clear();
        LayoutInflater inflater = LayoutInflater.from(this);
        int pileGapPx = TutorAnimations.dpToPx(this, PILE_GAP_DP);
        for (MicroSessionStep step : steps) {
            View cardView = inflater.inflate(R.layout.item_micro_step, layoutStepsContainer, false);
            StepViewHolder holder = new StepViewHolder(cardView, pileGapPx);
            holder.bind(step);
            holder.headerStep.setOnClickListener(v -> {
                if (currentStep != step.getStepNumber()) {
                    currentStep = step.getStepNumber();
                    renderStepState(true);
                }
            });
            layoutStepsContainer.addView(cardView);
            stepHolders.add(holder);
        }
    }

    private void renderStepState(boolean animate) {
        if (currentSession == null || currentSession.getSteps().isEmpty()) {
            return;
        }
        if (animate) {
            TutorAnimations.beginSmoothTransition(layoutStepsContainer);
        }
        int totalSteps = currentSession.getSteps().size();
        tvStepCounter.setText(getString(R.string.micro_step_counter_total, currentStep, totalSteps));
        updateProgressSegments(animate);
        for (StepViewHolder holder : stepHolders) {
            holder.renderState(currentStep, animate);
        }
        updateContinueButton(totalSteps, currentSession.getRewardXp());
    }

    private void updateProgressSegments(boolean animate) {
        for (int i = 0; i < progressSegmentViews.size(); i++) {
            int stepIndex = i + 1;
            boolean active = stepIndex <= currentStep;
            View segment = progressSegmentViews.get(i);
            segment.setBackgroundResource(active
                    ? R.drawable.bg_micro_progress_active
                    : R.drawable.bg_micro_progress_inactive);
            if (animate && stepIndex == currentStep) {
                TutorAnimations.animatePop(segment);
            }
        }
    }

    private void updateContinueButton(int totalSteps, int rewardXp) {
        if (currentStep < totalSteps) {
            tvContinueStep.setText(getString(R.string.micro_continue_step_xp, currentStep + 1, rewardXp));
        } else {
            tvContinueStep.setText(getString(R.string.micro_complete_session_xp, rewardXp));
        }
    }

    private void handleContinueClick() {
        if (currentSession == null) {
            return;
        }
        int totalSteps = currentSession.getSteps().size();
        if (currentStep < totalSteps) {
            currentStep++;
            renderStepState(true);
        } else {
            showCelebrationOverlay(currentSession.getRewardXp());
        }
    }

    private void showCelebrationOverlay(int rewardXp) {
        tvCelebrationXp.setText(getString(R.string.micro_celebration_xp, rewardXp));
        TutorAnimations.showCelebration(
                layoutCelebrationOverlay, cardCelebration, layoutCelebrationIcon, tvCelebrationXp);
        confettiCelebrationView.startBurst();
    }

    private void dismissCelebrationOverlay() {
        confettiCelebrationView.cancelBurst();
        TutorAnimations.hideCelebration(layoutCelebrationOverlay);
    }

    @Override
    public void finish() {
        super.finish();
        applyCloseTransition();
    }

    @SuppressWarnings("deprecation")
    private void applyCloseTransition() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            overrideActivityTransition(OVERRIDE_TRANSITION_CLOSE, R.anim.slide_in_left, R.anim.slide_out_right);
        } else {
            overridePendingTransition(R.anim.slide_in_left, R.anim.slide_out_right);
        }
    }

    private static final class DurationOptionBinding {
        final int minutes;
        final TextView view;

        DurationOptionBinding(int minutes, @NonNull TextView view) {
            this.minutes = minutes;
            this.view = view;
        }
    }

    private static final class StepViewHolder {
        final Context context;
        final int pileGapPx;
        final View headerStep;
        final TextView tvStepNumber;
        final TextView tvStepTitle;
        final TextView tvStepBadge;
        final ImageView ivStepChevron;
        final View layoutStepBody;
        final TextView tvStepBody;
        final LinearLayout layoutStepPiles;
        final View layoutStepTip;
        final TextView tvStepTip;
        int stepNumber;
        boolean hasBadge;

        StepViewHolder(@NonNull View itemView, int pileGapPx) {
            this.context = itemView.getContext();
            this.pileGapPx = pileGapPx;
            headerStep = itemView.findViewById(R.id.headerStep);
            tvStepNumber = itemView.findViewById(R.id.tvStepNumber);
            tvStepTitle = itemView.findViewById(R.id.tvStepTitle);
            tvStepBadge = itemView.findViewById(R.id.tvStepBadge);
            ivStepChevron = itemView.findViewById(R.id.ivStepChevron);
            layoutStepBody = itemView.findViewById(R.id.layoutStepBody);
            tvStepBody = itemView.findViewById(R.id.tvStepBody);
            layoutStepPiles = itemView.findViewById(R.id.layoutStepPiles);
            layoutStepTip = itemView.findViewById(R.id.layoutStepTip);
            tvStepTip = itemView.findViewById(R.id.tvStepTip);
        }

        void bind(@NonNull MicroSessionStep step) {
            stepNumber = step.getStepNumber();
            tvStepNumber.setText(String.valueOf(stepNumber));
            tvStepTitle.setText(step.getTitle());

            String badge = step.getBadgeText();
            hasBadge = badge != null && !badge.isEmpty();
            if (hasBadge) {
                tvStepBadge.setText(badge);
                tvStepBadge.setVisibility(View.VISIBLE);
                ivStepChevron.setVisibility(View.GONE);
            } else {
                tvStepBadge.setVisibility(View.GONE);
                ivStepChevron.setVisibility(View.VISIBLE);
            }

            tvStepBody.setText(TutorTextFormatter.formatBoldKeyword(
                    context, step.getBody(), step.getBodyHighlightToken()));
            bindPiles(step.getPiles());
            bindTip(step.getTipText(), step.getTipHighlightToken());
        }

        private void bindPiles(@NonNull List<MicroSessionPile> piles) {
            layoutStepPiles.removeAllViews();
            if (piles.isEmpty()) {
                layoutStepPiles.setVisibility(View.GONE);
                return;
            }
            layoutStepPiles.setVisibility(View.VISIBLE);
            LayoutInflater inflater = LayoutInflater.from(context);
            for (int i = 0; i < piles.size(); i++) {
                MicroSessionPile pile = piles.get(i);
                View pileView = inflater.inflate(R.layout.item_micro_pile_card, layoutStepPiles, false);
                LinearLayout.LayoutParams params = (LinearLayout.LayoutParams) pileView.getLayoutParams();
                if (i > 0) {
                    params.setMarginStart(pileGapPx);
                }
                TextView tvVal = pileView.findViewById(R.id.tvPileValue);
                TextView tvCaption = pileView.findViewById(R.id.tvPileCaption);
                tvVal.setText(pile.getValueText());
                tvCaption.setText(pile.getCaptionText());
                if (pile.isHighlighted()) {
                    tvCaption.setTextColor(ContextCompat.getColor(context, R.color.auth_success));
                    tvCaption.setTypeface(ResourcesCompat.getFont(context, R.font.inter_semibold));
                }
                layoutStepPiles.addView(pileView);
            }
        }

        private void bindTip(@Nullable String tipText, @Nullable String highlightToken) {
            if (tipText == null || tipText.isEmpty()) {
                layoutStepTip.setVisibility(View.GONE);
                return;
            }
            layoutStepTip.setVisibility(View.VISIBLE);
            List<String> tokens = highlightToken != null && !highlightToken.isEmpty()
                    ? Collections.singletonList(highlightToken)
                    : Collections.emptyList();
            tvStepTip.setText(TutorTextFormatter.formatInlineCode(
                    context, tipText, tokens, R.color.surface_pill_blue, R.color.color_primary));
        }

        void renderState(int activeStep, boolean animate) {
            boolean expanded = stepNumber == activeStep;
            boolean reached = stepNumber <= activeStep;
            boolean wasVisible = layoutStepBody.getVisibility() == View.VISIBLE;
            layoutStepBody.setVisibility(expanded ? View.VISIBLE : View.GONE);
            tvStepNumber.setBackgroundResource(reached
                    ? R.drawable.bg_circle_primary
                    : R.drawable.bg_circle_pill_blue);
            tvStepNumber.setTextColor(ContextCompat.getColor(context,
                    reached ? R.color.color_on_primary : R.color.auth_muted));
            if (!hasBadge) {
                if (animate) {
                    TutorAnimations.animateChevron(ivStepChevron, expanded);
                } else {
                    ivStepChevron.setRotation(expanded ? 180f : 0f);
                }
            }
            if (expanded && !wasVisible && layoutStepPiles.getVisibility() == View.VISIBLE) {
                for (int i = 0; i < layoutStepPiles.getChildCount(); i++) {
                    TutorAnimations.animatePileCardIn(layoutStepPiles.getChildAt(i), i);
                }
            }
        }
    }
}
