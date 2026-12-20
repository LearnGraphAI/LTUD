package com.example.ltud.feature.home;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.util.TypedValue;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.ImageView;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.ltud.R;
import com.example.ltud.core.ui.LightPulse;
import com.example.ltud.core.base.BaseFragment;
import com.example.ltud.core.components.KnowledgeGraphData.GraphNode;
import com.example.ltud.core.components.KnowledgeGraphHelper;
import com.example.ltud.core.components.KnowledgeGraphData;
import com.example.ltud.data.repository.HomeRepository;
import com.example.ltud.data.repository.GraphRepository;
import com.example.ltud.data.remote.dto.SubjectGraphDto;
import com.example.ltud.databinding.FragmentHomeBinding;
import com.example.ltud.databinding.ItemHomeSubjectBinding;
import com.google.android.material.snackbar.Snackbar;

import java.util.Objects;
import java.util.Collections;
import java.time.LocalTime;
import java.time.ZoneId;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/**
 * Primary dashboard tab showing the mini knowledge graph preview, quick actions, and followed subjects.
 */
public final class HomeFragment extends BaseFragment<FragmentHomeBinding> {

    @Nullable
    private KnowledgeGraphHelper graphHelper;
    @Nullable
    private HomeSubjectsLoader subjectsLoader;
    private long focusSubjectId;
    @Nullable private String focusSubjectName;
    @Nullable private String userFullName;
    private boolean firstResume = true;
    private int dashboardGeneration;
    private final Handler greetingHandler = new Handler(Looper.getMainLooper());
    private final Runnable greetingRefresh = new Runnable() {
        @Override public void run() {
            if (!isViewActive()) return;
            refreshGreeting(userFullName);
            greetingHandler.postDelayed(this, 60_000);
        }
    };
    private static final ZoneId VIETNAM_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");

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
        initMiniGraphListeners(binding);
    }

    @Override
    protected void loadData() {
        refreshGreeting(userFullName);
        loadDashboard();
        requireSubjectsLoader().loadInitial(subjectsLoadListener);
    }

    @Override
    public void onResume() {
        super.onResume();
        if (isViewActive()) {
            greetingHandler.removeCallbacks(greetingRefresh);
            greetingHandler.postDelayed(greetingRefresh, 60_000);
            refreshGreeting(userFullName);
            if (firstResume) {
                firstResume = false;
            } else {
                loadDashboard();
            }
            requireSubjectsLoader().refreshRemoteSubjects(subjectsLoadListener);
        }
    }

    @Override
    public void onPause() {
        greetingHandler.removeCallbacks(greetingRefresh);
        super.onPause();
    }

    @Override
    protected void releaseViews() {
        dashboardGeneration++;
        firstResume = true;
        if (subjectsLoader != null) {
            subjectsLoader.cancelPending();
        }
        if (graphHelper != null) {
            graphHelper.release();
            graphHelper = null;
        }
    }

    private void initQuickActionListeners(@NonNull FragmentHomeBinding binding) {
        MainNavigator.prioritizeScrolling(this, binding.scrollHomeContent);
        binding.fabScanSlide.setOnClickListener(v -> {
            reactToAction(v);
            openSlideScanner();
        });
        binding.btnViewGraphDetails.setOnClickListener(v -> {
            reactToAction(v);
            openFocusGraph();
        });
        binding.btnManageSubjects.setOnClickListener(v -> {
            reactToAction(v);
            openSubjectsTab();
        });
    }

    private void reactToAction(@NonNull View source) {
        LightPulse.play(source, R.color.atmosphere_blue, .5f, .5f);
        MainNavigator.withNavigator(this, host -> host.pulseBackground(source));
    }

    private void initMiniGraphListeners(@NonNull FragmentHomeBinding binding) {
        if (graphHelper == null) {
            return;
        }
        graphHelper.setOnNodeSelectedListener(this::onGraphNodeSelected);
        graphHelper.bindExpandButton(binding.btnExpandHomeGraph, null);
    }

    private void refreshGreeting(@Nullable String fullName) {
        int hour = LocalTime.now(VIETNAM_ZONE).getHour();
        int greeting = hour < 11 ? R.string.home_greeting_morning
                : hour < 13 ? R.string.home_greeting_noon
                : hour < 18 ? R.string.home_greeting_afternoon
                : R.string.home_greeting_evening;
        String name = fullName == null || fullName.trim().isEmpty()
                ? getString(R.string.home_greeting_guest) : fullName.trim();
        getBinding().tvHomeGreeting.setText(getString(greeting, name));
    }

    private void loadDashboard() {
        int generation = ++dashboardGeneration;
        new HomeRepository(requireContext()).fetch(result -> {
            if (!isViewActive() || generation != dashboardGeneration) return;
            if (!result.isSuccess() || result.value == null) {
                getBinding().tvHomeGraphStatus.setText(R.string.subject_load_failed);
                return;
            }
            JSONObject data = result.value;
            userFullName = data.optString("full_name");
            refreshGreeting(userFullName);
            int streak = data.optJSONObject("streak") != null
                    ? data.optJSONObject("streak").optInt("current_days", 0) : 0;
            getBinding().tvHomeStreak.setText(getResources().getQuantityString(
                    R.plurals.home_streak_days_live, streak, streak));
            JSONObject focus = data.optJSONObject("focus_subject");
            if (focus == null) {
                focusSubjectId = 0;
                focusSubjectName = null;
                if (graphHelper != null) graphHelper.setGraphData(new KnowledgeGraphData.GraphData(
                        Collections.emptyList(), Collections.emptyList()));
                getBinding().tvHomeGraphSubject.setText(R.string.home_graph_no_subject);
                getBinding().tvHomeGraphGapCount.setVisibility(View.GONE);
                getBinding().tvHomeGraphStatus.setText(R.string.home_graph_empty);
            } else {
                long newSubjectId = focus.optLong("id");
                if (focusSubjectId != newSubjectId && graphHelper != null) {
                    graphHelper.setGraphData(new KnowledgeGraphData.GraphData(
                            Collections.emptyList(), Collections.emptyList()));
                }
                focusSubjectId = newSubjectId;
                focusSubjectName = focus.optString("name");
                getBinding().tvHomeGraphSubject.setText(focusSubjectName);
                getBinding().tvHomeGraphGapCount.setVisibility(View.VISIBLE);
                getBinding().tvHomeGraphGapCount.setText(getString(
                        R.string.home_graph_gaps_live, focus.optInt("gap_count")));
                loadFocusGraph(focusSubjectId, generation);
            }
            renderRecommendations(data.optJSONArray("recommendations"));
        });
    }

    private void loadFocusGraph(long subjectId, int generation) {
        new GraphRepository(requireContext()).graph(subjectId, result -> {
            if (!isViewActive() || focusSubjectId != subjectId
                    || generation != dashboardGeneration) return;
            try {
                if (!result.isSuccess() || result.value == null) throw new JSONException("Graph unavailable");
                SubjectGraphDto graph = SubjectGraphDto.fromJson(result.value);
                if (graphHelper != null) graphHelper.setGraphData(graph.toCanvas());
                getBinding().tvHomeGraphStatus.setText(graph.nodes.isEmpty()
                        ? R.string.home_graph_empty : R.string.home_graph_footer_status);
            } catch (JSONException error) {
                getBinding().tvHomeGraphStatus.setText(R.string.subject_load_failed);
            }
        });
    }

    private void renderRecommendations(@Nullable JSONArray recommendations) {
        FragmentHomeBinding binding = getBinding();
        binding.layoutHomeRecommendations.removeAllViews();
        int count = recommendations == null ? 0 : Math.min(3, recommendations.length());
        for (int i = 0; i < count; i++) {
            JSONObject item = recommendations.optJSONObject(i);
            if (item == null) continue;
            boolean reviewTask = !"LEARN_CONCEPT".equals(item.optString("type"));
            int actionLabel;
            switch (item.optString("type")) {
                case "FILL_GAP": actionLabel = R.string.home_action_fill_gap; break;
                case "LEARN_CONCEPT": actionLabel = R.string.home_action_learn; break;
                case "REVIEW_CONCEPT": actionLabel = R.string.home_action_review_concept; break;
                default: actionLabel = R.string.home_action_review_flashcards;
            }
            int horizontal = (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP,
                    12, getResources().getDisplayMetrics());
            int vertical = (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP,
                    11, getResources().getDisplayMetrics());
            android.widget.LinearLayout card = new android.widget.LinearLayout(requireContext());
            card.setGravity(android.view.Gravity.CENTER_VERTICAL);
            card.setOrientation(android.widget.LinearLayout.HORIZONTAL);
            card.setPadding(horizontal, vertical, horizontal, vertical);
            card.setBackgroundResource(R.drawable.bg_home_task_card);
            card.setElevation(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP,
                    1, getResources().getDisplayMetrics()));
            android.widget.LinearLayout.LayoutParams params = new android.widget.LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            params.bottomMargin = (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP,
                    10, getResources().getDisplayMetrics());
            binding.layoutHomeRecommendations.addView(card, params);
            int accent = requireContext().getColor(reviewTask
                    ? R.color.home_task_review_accent : R.color.color_primary);
            android.widget.FrameLayout iconBox = new android.widget.FrameLayout(requireContext());
            android.widget.LinearLayout.LayoutParams iconBoxParams = new android.widget.LinearLayout.LayoutParams(
                    (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 42, getResources().getDisplayMetrics()),
                    (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 42, getResources().getDisplayMetrics()));
            iconBoxParams.setMarginEnd(horizontal);
            iconBox.setLayoutParams(iconBoxParams);
            iconBox.setBackgroundResource(reviewTask ? R.drawable.bg_home_task_review : R.drawable.bg_home_task_learn);
            ImageView icon = new ImageView(requireContext());
            icon.setImageResource(reviewTask ? R.drawable.ic_check_circle : R.drawable.ic_book_open);
            icon.setColorFilter(accent);
            int iconInset = (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 10, getResources().getDisplayMetrics());
            icon.setPadding(iconInset, iconInset, iconInset, iconInset);
            iconBox.addView(icon, new android.widget.FrameLayout.LayoutParams(-1, -1));
            card.addView(iconBox);
            android.widget.LinearLayout textColumn = new android.widget.LinearLayout(requireContext());
            textColumn.setOrientation(android.widget.LinearLayout.VERTICAL);
            card.addView(textColumn, new android.widget.LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
            TextView type = new TextView(requireContext());
            type.setText(getString(actionLabel));
            type.setTextColor(accent);
            type.setTextSize(11);
            type.setTypeface(typefaceDefault(), Typeface.BOLD);
            type.setMaxLines(1);
            type.setEllipsize(android.text.TextUtils.TruncateAt.END);
            textColumn.addView(type);
            TextView title = new TextView(requireContext());
            String taskTitle = "REVIEW_FLASHCARDS".equals(item.optString("type"))
                    ? getString(R.string.home_action_review_flashcards) : item.optString("title");
            title.setText(taskTitle);
            title.setTextColor(requireContext().getColor(R.color.home_text_primary));
            title.setTextSize(15);
            title.setTypeface(typefaceDefault(), Typeface.BOLD);
            title.setMaxLines(2);
            title.setEllipsize(android.text.TextUtils.TruncateAt.END);
            title.setPadding(0, 2, 0, 0);
            textColumn.addView(title);
            TextView subject = new TextView(requireContext());
            subject.setText(item.optString("description"));
            subject.setTextColor(requireContext().getColor(R.color.home_text_muted));
            subject.setTextSize(12);
            subject.setMaxLines(1);
            subject.setEllipsize(android.text.TextUtils.TruncateAt.END);
            textColumn.addView(subject);
            android.widget.LinearLayout action = new android.widget.LinearLayout(requireContext());
            action.setGravity(android.view.Gravity.CENTER_VERTICAL);
            action.setOrientation(android.widget.LinearLayout.HORIZONTAL);
            action.setPadding(horizontal, 0, 0, 0);
            TextView actionText = new TextView(requireContext());
            actionText.setText(getString(reviewTask ? R.string.home_action_review_cta : R.string.home_action_start_learning));
            actionText.setTextColor(accent);
            actionText.setTextSize(11);
            actionText.setTypeface(typefaceDefault(), Typeface.BOLD);
            actionText.setMaxLines(1);
            action.addView(actionText);
            ImageView arrow = new ImageView(requireContext());
            arrow.setImageResource(R.drawable.ic_chevron_right);
            arrow.setColorFilter(accent);
            int arrowSize = (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 16, getResources().getDisplayMetrics());
            android.widget.LinearLayout.LayoutParams arrowParams = new android.widget.LinearLayout.LayoutParams(arrowSize, arrowSize);
            arrowParams.setMarginStart(2);
            action.addView(arrow, arrowParams);
            card.addView(action);
            card.setContentDescription(getString(actionLabel) + ". " + taskTitle
                    + ". " + item.optString("description") + ". " + actionText.getText());
            card.setClickable(true);
            card.setFocusable(true);
            card.setForeground(requireContext().obtainStyledAttributes(new int[]{android.R.attr.selectableItemBackground}).getDrawable(0));
            card.setOnClickListener(v -> {
                if ("REVIEW_FLASHCARDS".equals(item.optString("type"))) {
                    MainNavigator.withNavigator(this, navigator -> navigator.selectTab(MainTab.REVIEW));
                } else {
                    long subjectId = item.optLong("subject_id");
                    long nodeId = item.optLong("node_id");
                    if (subjectId > 0) MainNavigator.withNavigator(this,
                            navigator -> navigator.openKnowledgeGraphNode(subjectId, null, nodeId));
                }
            });
        }
        if (binding.layoutHomeRecommendations.getChildCount() == 0) {
            TextView empty = new TextView(requireContext());
            empty.setText(R.string.home_recommendations_empty);
            binding.layoutHomeRecommendations.addView(empty);
        }
    }

    private Typeface typefaceDefault() {
        return Typeface.create("sans-serif", Typeface.NORMAL);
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

    private void openFocusGraph() {
        if (focusSubjectId > 0) {
            MainNavigator.withNavigator(this, navigator ->
                    navigator.openKnowledgeGraph(focusSubjectId, focusSubjectName));
        } else {
            openSubjectsTab();
        }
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
