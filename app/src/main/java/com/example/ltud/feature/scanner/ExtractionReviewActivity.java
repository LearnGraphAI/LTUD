package com.example.ltud.feature.scanner;

import android.os.Bundle;
import android.app.Dialog;
import android.view.Window;
import android.view.WindowManager;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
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

import java.io.File;
import java.io.FileInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Review is an explicit approval boundary; no extraction is committed automatically. */
public final class ExtractionReviewActivity extends AppCompatActivity {
    public static final String EXTRA_SCAN_ID = "scan_id";
    public static final class ReviewState extends ViewModel {
        public ReviewState() {}
        final List<JSONObject> nodes = new ArrayList<>();
        final List<JSONObject> edges = new ArrayList<>();
        final Set<String> externalKeys = new HashSet<>();
        final MutableLiveData<com.example.ltud.data.repository.AuthRepository.Result<JSONObject>> commitResult = new MutableLiveData<>();
        String markdown;
        String editorDraft;
        boolean editorOpen;
        boolean committing;
    }

    private ReviewState reviewState;
    private List<JSONObject> nodes;
    private List<JSONObject> edges;
    private GraphRepository graphs;
    private long subjectId;
    private long scanId;
    private KnowledgeGraph2DView graphView;
    private LinearLayout nodesList;
    private LinearLayout edgesList;
    private TextView status;
    private TextView nodesCount;
    private TextView edgesCount;
    private View commitButton;

    static File previewFile(File cacheDir, long subjectId, long scanId) {
        return new File(cacheDir, "extraction-review-" + subjectId + "-" + scanId + ".json");
    }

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
        findViewById(R.id.reviewMarkdownOpen).setOnClickListener(v -> openMarkdown());
        nodesList = findViewById(R.id.reviewNodes);
        edgesList = findViewById(R.id.reviewEdges);
        status = findViewById(R.id.reviewStatus);
        nodesCount = findViewById(R.id.reviewNodesCount);
        edgesCount = findViewById(R.id.reviewEdgesCount);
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
        try {
            File file = previewFile(getCacheDir(), subjectId, scanId);
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            try (FileInputStream input = new FileInputStream(file)) {
                byte[] buffer = new byte[8192];
                int count;
                while ((count = input.read(buffer)) != -1) {
                    if (bytes.size() + count > 12 * 1024 * 1024) throw new IOException("Preview too large");
                    bytes.write(buffer, 0, count);
                }
            }
            JSONObject handoff = new JSONObject(new String(bytes.toByteArray(), StandardCharsets.UTF_8));
            if (handoff.getLong("subject_id") != subjectId || handoff.getLong("scan_id") != scanId) {
                throw new JSONException("Mismatched review IDs");
            }
            JSONObject extraction = handoff.getJSONObject("extraction");
            if (extraction.getLong("scan_id") != scanId) {
                throw new JSONException("Mismatched extraction scan ID");
            }
            if (reviewState.markdown == null) {
                reviewState.markdown = extraction.optString("extracted_markdown", "");
                copyArray(extraction.optJSONArray("nodes"), nodes);
                copyArray(extraction.optJSONArray("edges"), edges);
                Set<String> extractedKeys = new HashSet<>();
                for (JSONObject node : nodes) extractedKeys.add(node.optString("canonical_key"));
                for (JSONObject edge : edges) {
                    String source = edge.optString("source_canonical_key");
                    String target = edge.optString("target_canonical_key");
                    if (!source.isEmpty() && !extractedKeys.contains(source)) reviewState.externalKeys.add(source);
                    if (!target.isEmpty() && !extractedKeys.contains(target)) reviewState.externalKeys.add(target);
                }
            }
        } catch (IOException | JSONException error) {
            status.setText(R.string.review_load_failed);
            commitButton.setEnabled(false);
        }
        findViewById(R.id.reviewAddNode).setOnClickListener(v -> editNode(-1));
        findViewById(R.id.reviewAddEdge).setOnClickListener(v -> editEdge(-1));
        commitButton.setOnClickListener(v -> confirmCommit());
        findViewById(R.id.reviewCancel).setOnClickListener(v -> finish());
        if (reviewState.committing) {
            commitButton.setEnabled(false);
            status.setText(R.string.review_committing);
        }
        reviewState.commitResult.observe(this, result -> {
            if (result == null) return;
            if (!result.isSuccess()) {
                commitButton.setEnabled(true);
                status.setText(getString(R.string.scanner_error_format, result.code));
                return;
            }
            setResult(RESULT_OK);
            finish();
        });
        render();
        if (reviewState.editorOpen) openMarkdown();
    }

    private static void copyArray(JSONArray source, List<JSONObject> target) throws JSONException {
        if (source == null) return;
        for (int i = 0; i < source.length(); i++) target.add(source.getJSONObject(i));
    }

    @Override protected void onDestroy() {
        if (isFinishing() && subjectId > 0 && scanId > 0) {
            previewFile(getCacheDir(), subjectId, scanId).delete();
        }
        super.onDestroy();
    }

    private EditText field(String value, String hint) {
        EditText edit = new EditText(this);
        edit.setSingleLine(false);
        edit.setHint(hint);
        edit.setText(value);
        return edit;
    }

    private LinearLayout form(EditText... fields) {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        int padding = (int) (16 * getResources().getDisplayMetrics().density);
        layout.setPadding(padding, 0, padding, 0);
        for (EditText field : fields) layout.addView(field);
        return layout;
    }

    private void editNode(int index) {
        JSONObject node = index < 0 ? new JSONObject() : nodes.get(index);
        EditText key = field(node.optString("canonical_key"), getString(R.string.review_key));
        EditText title = field(node.optString("title"), getString(R.string.review_node_title));
        EditText summary = field(node.optString("summary"), getString(R.string.review_summary));
        EditText formula = field(node.optString("formula_latex"), getString(R.string.review_formula));
        key.setEnabled(index < 0); // Existing edges retain their references.
        new MaterialAlertDialogBuilder(this).setTitle(R.string.review_edit_node)
                .setView(form(key, title, summary, formula))
                .setNegativeButton(android.R.string.cancel, null)
                .setNeutralButton(index < 0 ? R.string.review_cancel : R.string.review_remove,
                        (d, w) -> { if (index >= 0) removeNode(index); })
                .setPositiveButton(R.string.review_save, (d, w) -> {
                    String canonical = key.getText().toString().trim();
                    String label = title.getText().toString().trim();
                    String description = summary.getText().toString().trim();
                    if (canonical.isEmpty() || label.isEmpty() || description.isEmpty()
                            || canonical.length() > 128 || label.length() > 255
                            || description.length() > 4000
                            || formula.getText().length() > 2000) {
                        status.setText(R.string.review_invalid_node); return;
                    }
                    for (int i = 0; i < nodes.size(); i++) {
                        if (i != index && canonical.equals(nodes.get(i).optString("canonical_key"))) {
                            status.setText(R.string.review_duplicate_key); return;
                        }
                    }
                    try {
                        node.put("canonical_key", canonical).put("title", label)
                                .put("summary", description)
                                .put("formula_latex", formula.getText().toString().trim());
                        if (index < 0) nodes.add(node);
                        render();
                    } catch (JSONException error) { status.setText(R.string.review_invalid_node); }
                }).show();
    }

    private void removeNode(int index) {
        String key = nodes.remove(index).optString("canonical_key");
        edges.removeIf(edge -> key.equals(edge.optString("source_canonical_key"))
                || key.equals(edge.optString("target_canonical_key")));
        render();
    }

    private void editEdge(int index) {
        JSONObject edge = index < 0 ? new JSONObject() : edges.get(index);
        EditText source = field(edge.optString("source_canonical_key"), getString(R.string.review_source));
        EditText target = field(edge.optString("target_canonical_key"), getString(R.string.review_target));
        EditText type = field(edge.optString("relation_type", "RELATED"), getString(R.string.review_relation));
        EditText weight = field(String.valueOf(edge.optDouble("weight", 1)), getString(R.string.review_weight));
        new MaterialAlertDialogBuilder(this).setTitle(R.string.review_edit_edge)
                .setView(form(source, target, type, weight))
                .setNegativeButton(android.R.string.cancel, null)
                .setNeutralButton(index < 0 ? R.string.review_cancel : R.string.review_remove,
                        (d, w) -> { if (index >= 0) { edges.remove(index); render(); } })
                .setPositiveButton(R.string.review_save, (d, w) -> {
                    String from = source.getText().toString().trim();
                    String to = target.getText().toString().trim();
                    String relation = type.getText().toString().trim();
                    double strength;
                    try { strength = Double.parseDouble(weight.getText().toString()); }
                    catch (NumberFormatException error) { status.setText(R.string.review_invalid_edge); return; }
                    if (!hasNode(from) || !hasNode(to) || from.equals(to)
                            || !(relation.equals("PREREQUISITE") || relation.equals("PART_OF") || relation.equals("RELATED"))
                            || strength < 0 || strength > 1) {
                        status.setText(R.string.review_invalid_edge); return;
                    }
                    try {
                        edge.put("source_canonical_key", from).put("target_canonical_key", to)
                                .put("relation_type", relation).put("weight", strength);
                        if (index < 0) edges.add(edge);
                        render();
                    } catch (JSONException error) { status.setText(R.string.review_invalid_edge); }
                }).show();
    }

    private boolean hasExtractedNode(String key) {
        for (JSONObject node : nodes) if (key.equals(node.optString("canonical_key"))) return true;
        return false;
    }

    private boolean hasNode(String key) {
        return hasExtractedNode(key) || reviewState.externalKeys.contains(key);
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
        Set<String> referencedExternalKeys = new HashSet<>();
        for (JSONObject edge : edges) {
            String source = edge.optString("source_canonical_key");
            String target = edge.optString("target_canonical_key");
            graphEdges.add(new KnowledgeGraphData.GraphEdge(source, target));
            if (reviewState.externalKeys.contains(source) && !hasExtractedNode(source)) referencedExternalKeys.add(source);
            if (reviewState.externalKeys.contains(target) && !hasExtractedNode(target)) referencedExternalKeys.add(target);
        }
        for (String key : referencedExternalKeys) {
            graphNodes.add(new KnowledgeGraphData.GraphNode(key, key, "",
                    Float.NaN, Float.NaN, 3.8f,
                    KnowledgeGraphData.STATUS_UNEXPLORED,
                    KnowledgeGraphData.TIER_MUTED, false));
        }
        graphView.setGraphData(new KnowledgeGraphData.GraphData(graphNodes, graphEdges));
        nodesList.removeAllViews();
        nodesCount.setText(getResources().getQuantityString(R.plurals.review_concept_count,
                nodes.size(), nodes.size()));
        if (nodes.isEmpty()) nodesList.addView(emptyMessage(R.string.review_nodes_empty));
        for (int i = 0; i < nodes.size(); i++) {
            final int index = i;
            JSONObject node = nodes.get(i);
            LinearLayout content = cardContent();
            TextView title = cardText(node.optString("title"), R.color.home_text_primary, 16, true);
            TextView summary = cardText(node.optString("summary"), R.color.home_text_slate, 14, false);
            summary.setMaxLines(3);
            summary.setEllipsize(android.text.TextUtils.TruncateAt.END);
            summary.setPadding(0, dp(6), 0, 0);
            content.addView(title);
            content.addView(summary);
            MaterialCardView card = reviewCard(content, () -> editNode(index));
            card.setContentDescription(getString(R.string.review_node_row,
                    node.optString("title"), node.optString("summary")));
            nodesList.addView(card);
        }
        edgesList.removeAllViews();
        edgesCount.setText(getResources().getQuantityString(R.plurals.review_relation_count,
                edges.size(), edges.size()));
        if (edges.isEmpty()) edgesList.addView(emptyMessage(R.string.review_edges_empty));
        for (int i = 0; i < edges.size(); i++) {
            final int index = i;
            JSONObject edge = edges.get(i);
            LinearLayout content = cardContent();
            TextView relation = cardText(relationLabel(edge.optString("relation_type")),
                    R.color.home_text_muted, 12, true);
            TextView path = cardText(getString(R.string.review_edge_path,
                    nodeTitle(edge.optString("source_canonical_key")),
                    nodeTitle(edge.optString("target_canonical_key"))),
                    R.color.home_text_primary, 14, true);
            path.setPadding(0, dp(6), 0, 0);
            content.addView(relation);
            content.addView(path);
            MaterialCardView card = reviewCard(content, () -> editEdge(index));
            card.setContentDescription(getString(R.string.review_edge_row,
                    nodeTitle(edge.optString("source_canonical_key")),
                    nodeTitle(edge.optString("target_canonical_key")),
                    relationLabel(edge.optString("relation_type"))));
            edgesList.addView(card);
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

    private MaterialCardView reviewCard(LinearLayout content, Runnable action) {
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
        card.setClickable(true);
        card.setFocusable(true);
        card.setOnClickListener(v -> action.run());
        card.addView(content);
        return card;
    }

    private TextView emptyMessage(int message) {
        TextView view = cardText(getString(message), R.color.home_text_muted, 14, false);
        view.setPadding(0, dp(8), 0, dp(8));
        return view;
    }

    private String nodeTitle(String key) {
        for (JSONObject node : nodes) {
            if (key.equals(node.optString("canonical_key"))) return node.optString("title", key);
        }
        return key;
    }

    private String relationLabel(String relation) {
        switch (relation) {
            case "PREREQUISITE": return getString(R.string.review_relation_prerequisite);
            case "PART_OF": return getString(R.string.review_relation_part_of);
            default: return getString(R.string.review_relation_related);
        }
    }

    private void confirmCommit() {
        if (reviewState.committing) return;
        if (nodes.isEmpty() || nodes.size() > 500 || edges.size() > 2000) {
            status.setText(R.string.review_invalid_graph); return;
        }
        Set<String> keys = new HashSet<>();
        for (JSONObject node : nodes) keys.add(node.optString("canonical_key"));
        keys.addAll(reviewState.externalKeys);
        for (JSONObject edge : edges) {
            if (!keys.contains(edge.optString("source_canonical_key"))
                    || !keys.contains(edge.optString("target_canonical_key"))) {
                status.setText(R.string.review_invalid_edge); return;
            }
        }
        new MaterialAlertDialogBuilder(this).setTitle(R.string.review_commit_confirm)
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(R.string.review_commit, (d, w) -> commit()).show();
    }

    private void commit() {
        try {
            JSONArray commitNodes = new JSONArray();
            for (JSONObject node : nodes) {
                JSONObject accepted = new JSONObject()
                        .put("canonical_key", node.getString("canonical_key"))
                        .put("title", node.getString("title"))
                        .put("summary", node.getString("summary"));
                for (String optional : new String[]{"formula_latex", "pos_x", "pos_y", "pos_z"}) {
                    if (node.has(optional) && !node.isNull(optional)) accepted.put(optional, node.get(optional));
                }
                commitNodes.put(accepted);
            }
            JSONObject payload = new JSONObject().put("scan_id", scanId)
                    .put("nodes", commitNodes).put("edges", new JSONArray(edges))
                    .put("extracted_markdown", reviewState.markdown);
            reviewState.committing = true;
            reviewState.commitResult.setValue(null);
            commitButton.setEnabled(false);
            status.setText(R.string.review_committing);
            graphs.commit(subjectId, payload, result -> {
                reviewState.committing = false;
                reviewState.commitResult.setValue(result);
            });
        } catch (JSONException error) {
            status.setText(R.string.review_invalid_graph);
        }
    }

    private void openMarkdown() {
        if (!reviewState.editorOpen) reviewState.editorDraft = reviewState.markdown;
        reviewState.editorOpen = true;
        Dialog dialog = new Dialog(this);
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(dp(16), dp(16), dp(16), dp(16));
        layout.setBackgroundColor(ContextCompat.getColor(this, R.color.home_surface_card));
        TextView heading = cardText(getString(R.string.review_markdown), R.color.home_text_primary, 20, true);
        layout.addView(heading);
        EditText editor = field(reviewState.editorDraft == null ? "" : reviewState.editorDraft,
                getString(R.string.review_markdown_hint));
        editor.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                reviewState.editorDraft = s.toString();
            }
            @Override public void afterTextChanged(Editable s) {}
        });
        editor.setGravity(android.view.Gravity.TOP | android.view.Gravity.START);
        editor.setInputType(android.text.InputType.TYPE_CLASS_TEXT
                | android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        layout.addView(editor, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1));
        com.google.android.material.button.MaterialButton save = new com.google.android.material.button.MaterialButton(this);
        save.setText(R.string.review_editor_done);
        save.setOnClickListener(v -> {
            reviewState.markdown = editor.getText().toString();
            reviewState.editorOpen = false;
            dialog.dismiss();
        });
        layout.addView(save);
        dialog.setOnCancelListener(ignored -> reviewState.editorOpen = false);
        dialog.setContentView(layout);
        dialog.show();
        Window window = dialog.getWindow();
        if (window != null) {
            window.setLayout(WindowManager.LayoutParams.MATCH_PARENT,
                    WindowManager.LayoutParams.MATCH_PARENT);
            window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
                    | WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN);
        }
    }
}
