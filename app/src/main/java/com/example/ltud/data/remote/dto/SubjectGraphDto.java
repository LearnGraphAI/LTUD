package com.example.ltud.data.remote.dto;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.ltud.core.components.KnowledgeGraphData;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/** Backend graph projection. Original 3D positions stay available on each node. */
public final class SubjectGraphDto {
    public final List<Node> nodes = new ArrayList<>();
    public final List<ScanDto> scans = new ArrayList<>();
    public final List<JSONObject> edges = new ArrayList<>();

    public static final class Node {
        public final long id;
        public final String key;
        public final String title;
        public final String summary;
        public final String masteryStatus;
        public final String tier;
        public final double radius;
        @Nullable public final Double posX;
        @Nullable public final Double posY;
        @Nullable public final Double posZ;
        @NonNull public final Instant createdAt;

        Node(JSONObject json) throws JSONException {
            id = json.getLong("id");
            key = json.getString("canonical_key");
            title = json.getString("title");
            summary = json.optString("summary", "");
            masteryStatus = json.optString("mastery_status", "UNEXPLORED");
            tier = json.optString("tier", "MUTED");
            radius = json.optDouble("suggested_radius_dp", 3.8);
            posX = JsonHelper.optNullableDouble(json, "pos_x");
            posY = JsonHelper.optNullableDouble(json, "pos_y");
            posZ = JsonHelper.optNullableDouble(json, "pos_z");
            createdAt = JsonHelper.requiredTimestamp(json, "created_at");
        }
    }

    public static SubjectGraphDto fromJson(JSONObject data) throws JSONException {
        SubjectGraphDto graph = new SubjectGraphDto();
        JSONArray nodes = data.getJSONArray("nodes");
        JSONArray edges = data.getJSONArray("edges");
        JSONArray scans = data.getJSONArray("scans");
        for (int i = 0; i < nodes.length(); i++) graph.nodes.add(new Node(nodes.getJSONObject(i)));
        for (int i = 0; i < edges.length(); i++) graph.edges.add(edges.getJSONObject(i));
        for (int i = 0; i < scans.length(); i++) graph.scans.add(ScanDto.fromJson(scans.getJSONObject(i)));
        return graph;
    }

    public KnowledgeGraphData.GraphData toCanvas() {
        List<KnowledgeGraphData.GraphNode> canvasNodes = new ArrayList<>();
        List<KnowledgeGraphData.GraphEdge> canvasEdges = new ArrayList<>();
        for (Node node : nodes) {
            float x = Float.NaN;
            float y = Float.NaN;
            if (valid(node.posX) && valid(node.posY)) {
                double depth = valid(node.posZ) ? node.posZ - 0.5 : 0;
                x = clamp(node.posX + 0.15 * depth);
                y = clamp(node.posY - 0.15 * depth);
            }
            canvasNodes.add(new KnowledgeGraphData.GraphNode(String.valueOf(node.id), node.title,
                    node.summary, x, y, (float) Math.max(3, node.radius),
                    status(node.masteryStatus), tier(node.tier), false));
        }
        for (JSONObject edge : edges) {
            canvasEdges.add(new KnowledgeGraphData.GraphEdge(
                    String.valueOf(edge.optLong("source_node_id")),
                    String.valueOf(edge.optLong("target_node_id"))));
        }
        return new KnowledgeGraphData.GraphData(canvasNodes, canvasEdges);
    }

    public boolean needsLayout() {
        for (Node node : nodes) {
            if (!valid(node.posX) || !valid(node.posY)) return true;
        }
        return false;
    }

    private static boolean valid(Double value) {
        return value != null && Double.isFinite(value) && value >= 0 && value <= 1;
    }
    private static float clamp(double value) { return (float) Math.max(0, Math.min(1, value)); }
    private static int status(String value) {
        switch (value) {
            case "MASTERED": return KnowledgeGraphData.STATUS_MASTERED;
            case "FRAGILE": return KnowledgeGraphData.STATUS_FRAGILE;
            case "GAP": return KnowledgeGraphData.STATUS_GAP;
            default: return KnowledgeGraphData.STATUS_UNEXPLORED;
        }
    }
    private static int tier(String value) {
        switch (value) {
            case "PRIMARY": return KnowledgeGraphData.TIER_PRIMARY;
            case "SECONDARY": return KnowledgeGraphData.TIER_SECONDARY;
            default: return KnowledgeGraphData.TIER_MUTED;
        }
    }
}
