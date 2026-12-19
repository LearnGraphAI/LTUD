package com.example.ltud.feature.scanner;

import android.os.Bundle;
import android.app.Dialog;
import android.view.Window;
import android.view.WindowManager;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;
import androidx.lifecycle.ViewModelProvider;

import com.example.ltud.R;
import com.example.ltud.core.components.AppHeaderView;
import com.example.ltud.core.components.KnowledgeGraph2DView;
import com.example.ltud.core.components.KnowledgeGraphData;
import com.example.ltud.core.ui.SystemBarInsets;
import com.example.ltud.data.repository.GraphRepository;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/** Review is an explicit approval boundary; no extraction is committed automatically. */
public final class ExtractionReviewActivity extends AppCompatActivity {
    public static final String EXTRA_SCAN_ID = "scan_id";
    public static final class ReviewState extends ViewModel {
        public ReviewState() {}
        final List<JSONObject> nodes = new ArrayList<>();
        final List<JSONObject> edges = new ArrayList<>();
        final MutableLiveData<com.example.ltud.data.repository.AuthRepository.Result<JSONObject>> commitResult = new MutableLiveData<>();
        final MutableLiveData<com.example.ltud.data.repository.AuthRepository.Result<Void>> discardResult = new MutableLiveData<>();
        String markdown;
        boolean committing;
        boolean discarding;
        boolean previewLoaded;
    }

    private ReviewState reviewState;
    private List<JSONObject> nodes;
    private List<JSONObject> edges;
    private GraphRepository graphs;
    private long subjectId;
    private long scanId;
    private KnowledgeGraph2DView graphView;
    private LinearLayout nodesList;
    private TextView status;
    private TextView nodesCount;
    private View commitButton;
    private View discardButton;

    @Override protected void onCreate(@Nullable Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_extraction_review);
        subjectId = getIntent().getLongExtra(SlideScannerActivity.EXTRA_SUBJECT_ID, -1);
        scanId = getIntent().getLongExtra(EXTRA_SCAN_ID, -1);
        reviewState = new ViewModelProvider(this).get(ReviewState.class);
        nodes = reviewState.nodes;
        edges = reviewState.edges;
        graphs = new GraphRepository(this);
        graphView = findViewById(R.id.reviewGraph);
        graphView.setPreserveInputPositions(true);
        View markdownButton = findViewById(R.id.reviewMarkdownOpen);
        markdownButton.setEnabled(false);
        markdownButton.setOnClickListener(v -> openMarkdown());
        nodesList = findViewById(R.id.reviewNodes);
        status = findViewById(R.id.reviewStatus);
        nodesCount = findViewById(R.id.reviewNodesCount);
        commitButton = findViewById(R.id.reviewCommit);
        SystemBarInsets.applyBottomBarPadding(findViewById(R.id.reviewFooter));
        AppHeaderView header = findViewById(R.id.reviewHeader);
        header.applyTopBarInsets();
        header.setOnBackClickListener(v -> finish());
        status.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                status.setVisibility(s.length() == 0 ? View.GONE : View.VISIBLE);
            }
            @Override public void afterTextChanged(Editable s) {}
        });
        if (subjectId <= 0 || scanId <= 0) { finish(); return; }
        findViewById(R.id.reviewAddNode).setVisibility(View.GONE);
        commitButton.setOnClickListener(v -> confirmCommit());
        discardButton = findViewById(R.id.reviewCancel);
        discardButton.setEnabled(false);
        discardButton.setOnClickListener(v -> new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.review_discard_confirm)
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(R.string.review_discard, (dialog, which) -> discard()).show());
        if (reviewState.committing) {
            commitButton.setEnabled(false);
            status.setText(R.string.review_committing);
        }
        reviewState.commitResult.observe(this, result -> {
            if (result == null) return;
            if (!result.isSuccess()) {
                boolean unavailable = "SCAN_EXPIRED".equals(result.code)
                        || "SCAN_FAILED".equals(result.code)
                        || "SCAN_NOT_IN_PREVIEW".equals(result.code);
                commitButton.setEnabled(!unavailable && reviewState.previewLoaded && !reviewState.discarding);
                discardButton.setEnabled(!unavailable && reviewState.previewLoaded && !reviewState.discarding);
                status.setText(previewError(result.code));
                return;
            }
            setResult(RESULT_OK);
            finish();
        });
        reviewState.discardResult.observe(this, result -> {
            if (result == null) return;
            if (result.isSuccess()) {
                finish();
                return;
            }
            status.setText(previewError(result.code));
            commitButton.setEnabled(reviewState.previewLoaded);
            discardButton.setEnabled(reviewState.previewLoaded);
        });
        commitButton.setEnabled(false);
        status.setText(R.string.subject_detail_loading);
        graphs.preview(subjectId, scanId, result -> {
            if (isFinishing() || isDestroyed()) return;
            if (!result.isSuccess() || result.value == null) {
                status.setText(previewError(result.code));
                return;
            }
            JSONObject extraction = result.value;
            if (extraction.optLong("scan_id", -1) != scanId
                    || extraction.optLong("subject_id", -1) != subjectId
                    || !"PREVIEW".equals(extraction.optString("status"))) {
                status.setText(R.string.review_load_failed);
                return;
            }
            try {
                nodes.clear();
                edges.clear();
                reviewState.markdown = extraction.optString("extracted_markdown", "");
                copyArray(extraction.getJSONArray("nodes"), nodes);
                copyArray(extraction.getJSONArray("edges"), edges);
                render();
                status.setText("");
                reviewState.previewLoaded = true;
                commitButton.setEnabled(!reviewState.committing && !reviewState.discarding);
                discardButton.setEnabled(!reviewState.committing && !reviewState.discarding);
                markdownButton.setEnabled(true);
            } catch (JSONException error) {
                status.setText(R.string.review_load_failed);
            }
        });
    }

    private static void copyArray(JSONArray source, List<JSONObject> target) throws JSONException {
        if (source == null) return;
        for (int i = 0; i < source.length(); i++) target.add(source.getJSONObject(i));
    }

    private String previewError(String code) {
        if ("SCAN_EXPIRED".equals(code)) return getString(R.string.review_preview_expired);
        if ("SCAN_FAILED".equals(code) || "SCAN_NOT_IN_PREVIEW".equals(code)) {
            return getString(R.string.review_preview_unavailable);
        }
        return getString(R.string.scanner_error_format, code);
    }

    private void render() {
        List<KnowledgeGraphData.GraphNode> graphNodes = new ArrayList<>();
        List<KnowledgeGraphData.GraphEdge> graphEdges = new ArrayList<>();
        for (JSONObject node : nodes) {
            String tier = node.optString("tier", "MUTED");
            int visualTier = "PRIMARY".equals(tier) ? KnowledgeGraphData.TIER_PRIMARY
                    : "SECONDARY".equals(tier) ? KnowledgeGraphData.TIER_SECONDARY
                    : KnowledgeGraphData.TIER_MUTED;
            double x = node.optDouble("pos_x", Double.NaN);
            double y = node.optDouble("pos_y", Double.NaN);
            graphNodes.add(new KnowledgeGraphData.GraphNode(node.optString("canonical_key"),
                    node.optString("title"), node.optString("summary"),
                    (float) x, (float) y,
                    (float) node.optDouble("suggested_radius_dp", 3.8),
                    KnowledgeGraphData.STATUS_UNEXPLORED, visualTier, false));
        }
        for (JSONObject edge : edges) {
            String source = edge.optString("source_canonical_key");
            String target = edge.optString("target_canonical_key");
            graphEdges.add(new KnowledgeGraphData.GraphEdge(source, target));
        }
        graphView.setGraphData(new KnowledgeGraphData.GraphData(graphNodes, graphEdges));
        nodesList.removeAllViews();
        nodesCount.setText(getResources().getQuantityString(R.plurals.review_concept_count,
                nodes.size(), nodes.size()));
        if (nodes.isEmpty()) nodesList.addView(emptyMessage(R.string.review_nodes_empty));
        for (int i = 0; i < nodes.size(); i++) {
            JSONObject node = nodes.get(i);
            LinearLayout content = cardContent();
            TextView title = cardText(node.optString("title"), R.color.home_text_primary, 16, true);
            TextView summary = cardText(node.optString("summary"), R.color.home_text_slate, 14, false);
            summary.setMaxLines(3);
            summary.setEllipsize(android.text.TextUtils.TruncateAt.END);
            summary.setPadding(0, dp(6), 0, 0);
            content.addView(title);
            content.addView(summary);
            MaterialCardView card = reviewCard(content);
            card.setContentDescription(getString(R.string.review_node_row,
                    node.optString("title"), node.optString("summary")));
            nodesList.addView(card);
        }
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private LinearLayout cardContent() {
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(14), dp(12), dp(14), dp(12));
        return content;
    }

    private TextView cardText(String text, int color, int sizeSp, boolean bold) {
        TextView view = new TextView(this);
        view.setText(text);
        view.setTextColor(ContextCompat.getColor(this, color));
        view.setTextSize(sizeSp);
        if (bold) view.setTypeface(view.getTypeface(), android.graphics.Typeface.BOLD);
        return view;
    }

    private MaterialCardView reviewCard(LinearLayout content) {
        MaterialCardView card = new MaterialCardView(this);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        params.bottomMargin = dp(8);
        card.setLayoutParams(params);
        card.setCardBackgroundColor(ContextCompat.getColor(this, R.color.home_surface_subtle));
        card.setStrokeColor(ContextCompat.getColor(this, R.color.home_border_slate));
        card.setStrokeWidth(dp(1));
        card.setRadius(dp(12));
        card.setMinimumHeight(dp(48));
        card.addView(content);
        return card;
    }

    private TextView emptyMessage(int message) {
        TextView view = cardText(getString(message), R.color.home_text_muted, 14, false);
        view.setPadding(0, dp(8), 0, dp(8));
        return view;
    }

    private void confirmCommit() {
        if (!reviewState.previewLoaded || reviewState.committing || reviewState.discarding) return;
        new MaterialAlertDialogBuilder(this).setTitle(R.string.review_commit_confirm)
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(R.string.review_commit, (d, w) -> commit()).show();
    }

    private void commit() {
        if (!reviewState.previewLoaded || reviewState.committing || reviewState.discarding) return;
        try {
            JSONObject payload = new JSONObject().put("scan_id", scanId);
            reviewState.committing = true;
            reviewState.commitResult.setValue(null);
            commitButton.setEnabled(false);
            discardButton.setEnabled(false);
            status.setText(R.string.review_committing);
            graphs.commit(subjectId, payload, result -> {
                reviewState.committing = false;
                reviewState.commitResult.setValue(result);
            });
        } catch (JSONException error) {
            status.setText(R.string.review_invalid_graph);
        }
    }

    private void discard() {
        if (!reviewState.previewLoaded || reviewState.committing || reviewState.discarding) return;
        reviewState.discarding = true;
        reviewState.discardResult.setValue(null);
        commitButton.setEnabled(false);
        discardButton.setEnabled(false);
        graphs.deleteScan(subjectId, scanId, result -> {
            reviewState.discarding = false;
            reviewState.discardResult.setValue(result);
        });
    }

    private void openMarkdown() {
        Dialog dialog = new Dialog(this);
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(dp(16), dp(16), dp(16), dp(16));
        layout.setBackgroundColor(ContextCompat.getColor(this, R.color.home_surface_card));
        TextView heading = cardText(getString(R.string.review_markdown), R.color.home_text_primary, 20, true);
        layout.addView(heading);
        ScrollView scroll = new ScrollView(this);
        TextView markdown = cardText(reviewState.markdown == null ? "" : reviewState.markdown,
                R.color.home_text_primary, 14, false);
        scroll.addView(markdown);
        layout.addView(scroll, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1));
        com.google.android.material.button.MaterialButton save = new com.google.android.material.button.MaterialButton(this);
        save.setText(R.string.review_editor_done);
        save.setOnClickListener(v -> dialog.dismiss());
        layout.addView(save);
        dialog.setContentView(layout);
        dialog.show();
        Window window = dialog.getWindow();
        if (window != null) {
            window.setLayout(WindowManager.LayoutParams.MATCH_PARENT,
                    WindowManager.LayoutParams.MATCH_PARENT);
        }
    }
}
