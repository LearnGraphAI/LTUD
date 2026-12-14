package com.example.ltud.core.components;

import android.content.Context;

import androidx.annotation.NonNull;

import com.example.ltud.R;
import com.example.ltud.core.components.KnowledgeGraphData.GraphData;
import com.example.ltud.core.components.KnowledgeGraphData.GraphEdge;
import com.example.ltud.core.components.KnowledgeGraphData.GraphNode;

import java.util.Arrays;

/**
 * Provides static sample 2D knowledge graph payloads shared across Welcome, Home, and Graph
 * preview screens until graph persistence APIs are connected.
 */
public final class SampleKnowledgeGraphData {

    private static final float HOME_DESIGN_WIDTH = 316f;
    private static final float HOME_DESIGN_HEIGHT = 175f;

    private static final GraphNode[] DETAIL_NODES = {
            new GraphNode("n-dp", "Quy hoạch động (42%)", "Tầng 2 • Khái niệm Cốt lõi", 0.52f, 0.52f, 11.0f, KnowledgeGraphData.STATUS_GAP, KnowledgeGraphData.TIER_PRIMARY, true),
            new GraphNode("n-rec", "Đệ quy & Quay lui", "Tầng 1 • Tiền đề trực tiếp", 0.48f, 0.28f, 8.0f, KnowledgeGraphData.STATUS_FRAGILE, KnowledgeGraphData.TIER_SECONDARY, false),
            new GraphNode("n-arr", "Mảng & Con trỏ", "Tầng 0 • Nền tảng", 0.29f, 0.24f, 7.0f, KnowledgeGraphData.STATUS_MASTERED, KnowledgeGraphData.TIER_SECONDARY, false),
            new GraphNode("n-bfs", "Đồ thị BFS/DFS", "Tầng 1 • Khái niệm Cốt lõi", 0.24f, 0.51f, 8.5f, KnowledgeGraphData.STATUS_MASTERED, KnowledgeGraphData.TIER_SECONDARY, false),
            new GraphNode("n-bell", "Bellman-Ford (30%)", "Tầng 2 • Đường đi ngắn nhất", 0.28f, 0.78f, 7.5f, KnowledgeGraphData.STATUS_GAP, KnowledgeGraphData.TIER_SECONDARY, false),
            new GraphNode("n-hash", "Hash Table", "Tầng 1 • Cấu trúc Băm", 0.76f, 0.26f, 7.0f, KnowledgeGraphData.STATUS_FRAGILE, KnowledgeGraphData.TIER_SECONDARY, false),
            new GraphNode("n-tree", "Cây nhị phân", "Tầng 1 • Cấu trúc Cây", 0.36f, 0.39f, 7.0f, KnowledgeGraphData.STATUS_MASTERED, KnowledgeGraphData.TIER_SECONDARY, false),
            new GraphNode("n-knap", "Balo 0/1 (30%)", "Tầng 2 • Bài toán DP", 0.68f, 0.43f, 7.0f, KnowledgeGraphData.STATUS_GAP, KnowledgeGraphData.TIER_SECONDARY, false),
            new GraphNode("n-bit", "Bitmask DP", "Tầng 3 • Nâng cao", 0.67f, 0.71f, 5.5f, KnowledgeGraphData.STATUS_UNEXPLORED, KnowledgeGraphData.TIER_MUTED, false),
            new GraphNode("n-dijk", "Dijkstra", "Tầng 2 • Đồ thị có trọng số", 0.45f, 0.82f, 6.5f, KnowledgeGraphData.STATUS_UNEXPLORED, KnowledgeGraphData.TIER_SECONDARY, false),
            new GraphNode("n-memo", "Memoization", "Tầng 2 • Tối ưu đệ quy", 0.56f, 0.68f, 6.0f, KnowledgeGraphData.STATUS_MASTERED, KnowledgeGraphData.TIER_SECONDARY, false),
            new GraphNode("n-lis", "LIS (62%)", "Tầng 2 • Dãy con tăng", 0.73f, 0.57f, 6.0f, KnowledgeGraphData.STATUS_FRAGILE, KnowledgeGraphData.TIER_MUTED, false),
            new GraphNode("n-coin", "Coin Change", "Tầng 2 • Bài toán DP", 0.86f, 0.51f, 5.0f, KnowledgeGraphData.STATUS_UNEXPLORED, KnowledgeGraphData.TIER_MUTED, false),
            new GraphNode("n-lcs", "LCS", "Tầng 2 • Xâu con chung", 0.82f, 0.65f, 5.0f, KnowledgeGraphData.STATUS_UNEXPLORED, KnowledgeGraphData.TIER_MUTED, false),
            new GraphNode("n-two", "Two Pointers", "Tầng 1 • Kỹ thuật mảng", 0.18f, 0.32f, 5.0f, KnowledgeGraphData.STATUS_MASTERED, KnowledgeGraphData.TIER_MUTED, false),
            new GraphNode("n-bin", "Binary Search", "Tầng 1 • Tìm kiếm", 0.34f, 0.15f, 5.0f, KnowledgeGraphData.STATUS_MASTERED, KnowledgeGraphData.TIER_MUTED, false),
            new GraphNode("n-back", "N-Queens", "Tầng 2 • Quay lui", 0.60f, 0.18f, 5.0f, KnowledgeGraphData.STATUS_UNEXPLORED, KnowledgeGraphData.TIER_MUTED, false),
            new GraphNode("n-trie", "Trie", "Tầng 2 • Cây tiền tố", 0.88f, 0.35f, 5.0f, KnowledgeGraphData.STATUS_UNEXPLORED, KnowledgeGraphData.TIER_MUTED, false),
            new GraphNode("n-bst", "BST", "Tầng 1 • Cây tìm kiếm", 0.15f, 0.44f, 5.0f, KnowledgeGraphData.STATUS_MASTERED, KnowledgeGraphData.TIER_MUTED, false),
            new GraphNode("n-topo", "Topo Sort", "Tầng 2 • DAG", 0.14f, 0.61f, 5.0f, KnowledgeGraphData.STATUS_UNEXPLORED, KnowledgeGraphData.TIER_MUTED, false),
            new GraphNode("n-dsu", "Union-Find", "Tầng 2 • Tập hợp rời", 0.34f, 0.64f, 5.0f, KnowledgeGraphData.STATUS_UNEXPLORED, KnowledgeGraphData.TIER_MUTED, false),
            new GraphNode("n-floyd", "Floyd-Warshall", "Tầng 3 • Mọi cặp đỉnh", 0.56f, 0.87f, 5.0f, KnowledgeGraphData.STATUS_UNEXPLORED, KnowledgeGraphData.TIER_MUTED, false),
            new GraphNode("n-mst", "Kruskal", "Tầng 2 • Cây khung nhỏ nhất", 0.18f, 0.87f, 5.0f, KnowledgeGraphData.STATUS_UNEXPLORED, KnowledgeGraphData.TIER_MUTED, false),
            new GraphNode("n-neg", "Chu trình âm", "Tầng 2 • Cảnh báo đồ thị", 0.38f, 0.73f, 5.0f, KnowledgeGraphData.STATUS_GAP, KnowledgeGraphData.TIER_MUTED, false)
    };

    private static final GraphEdge[] DETAIL_EDGES = {
            new GraphEdge("n-rec", "n-dp"),
            new GraphEdge("n-dp", "n-knap"),
            new GraphEdge("n-memo", "n-dp"),
            new GraphEdge("n-dp", "n-lis"),
            new GraphEdge("n-dp", "n-bit"),
            new GraphEdge("n-bfs", "n-dp"),
            new GraphEdge("n-hash", "n-dp"),
            new GraphEdge("n-arr", "n-rec"),
            new GraphEdge("n-tree", "n-rec"),
            new GraphEdge("n-rec", "n-back"),
            new GraphEdge("n-arr", "n-two"),
            new GraphEdge("n-arr", "n-bin"),
            new GraphEdge("n-arr", "n-tree"),
            new GraphEdge("n-tree", "n-bfs"),
            new GraphEdge("n-tree", "n-bst"),
            new GraphEdge("n-bfs", "n-topo"),
            new GraphEdge("n-bfs", "n-dsu"),
            new GraphEdge("n-bfs", "n-bell"),
            new GraphEdge("n-bfs", "n-dijk"),
            new GraphEdge("n-bell", "n-dijk"),
            new GraphEdge("n-bell", "n-mst"),
            new GraphEdge("n-bell", "n-neg"),
            new GraphEdge("n-dijk", "n-floyd"),
            new GraphEdge("n-dijk", "n-neg"),
            new GraphEdge("n-knap", "n-lis"),
            new GraphEdge("n-knap", "n-coin"),
            new GraphEdge("n-lis", "n-lcs"),
            new GraphEdge("n-memo", "n-bit"),
            new GraphEdge("n-bit", "n-lcs"),
            new GraphEdge("n-hash", "n-back"),
            new GraphEdge("n-hash", "n-trie")
    };

    private SampleKnowledgeGraphData() {
    }

    @NonNull
    public static GraphData getWelcomePreviewGraph(@NonNull Context context) {
        String[] labels = context.getResources().getStringArray(R.array.welcome_graph_preview_nodes);
        return new GraphData(
                Arrays.asList(
                        new GraphNode("w-dp", KnowledgeGraphData.labelAt(labels, 0), 0.50f, 0.48f, 13f, KnowledgeGraphData.STATUS_GAP, KnowledgeGraphData.TIER_PRIMARY, true),
                        new GraphNode("w-rec", KnowledgeGraphData.labelAt(labels, 1), 0.26f, 0.30f, 8.5f, KnowledgeGraphData.STATUS_MASTERED, KnowledgeGraphData.TIER_SECONDARY, false),
                        new GraphNode("w-memo", KnowledgeGraphData.labelAt(labels, 2), 0.74f, 0.32f, 8.5f, KnowledgeGraphData.STATUS_MASTERED, KnowledgeGraphData.TIER_SECONDARY, false),
                        new GraphNode("w-tree", KnowledgeGraphData.labelAt(labels, 3), 0.31f, 0.70f, 8.5f, KnowledgeGraphData.STATUS_FRAGILE, KnowledgeGraphData.TIER_SECONDARY, false),
                        new GraphNode("w-knap", KnowledgeGraphData.labelAt(labels, 4), 0.71f, 0.68f, 9f, KnowledgeGraphData.STATUS_GAP, KnowledgeGraphData.TIER_SECONDARY, false),
                        new GraphNode("w-div", KnowledgeGraphData.labelAt(labels, 5), 0.52f, 0.20f, 6.5f, KnowledgeGraphData.STATUS_UNEXPLORED, KnowledgeGraphData.TIER_MUTED, false),
                        new GraphNode("w-arr", KnowledgeGraphData.labelAt(labels, 6), 0.18f, 0.54f, 6.5f, KnowledgeGraphData.STATUS_MASTERED, KnowledgeGraphData.TIER_MUTED, false),
                        new GraphNode("w-lis", KnowledgeGraphData.labelAt(labels, 7), 0.82f, 0.54f, 6.5f, KnowledgeGraphData.STATUS_FRAGILE, KnowledgeGraphData.TIER_MUTED, false)
                ),
                Arrays.asList(
                        new GraphEdge("w-rec", "w-dp"),
                        new GraphEdge("w-memo", "w-dp"),
                        new GraphEdge("w-tree", "w-dp"),
                        new GraphEdge("w-dp", "w-knap"),
                        new GraphEdge("w-div", "w-rec"),
                        new GraphEdge("w-div", "w-memo"),
                        new GraphEdge("w-arr", "w-rec"),
                        new GraphEdge("w-arr", "w-tree"),
                        new GraphEdge("w-memo", "w-lis"),
                        new GraphEdge("w-lis", "w-knap"),
                        new GraphEdge("w-tree", "w-knap")
                )
        );
    }

    @NonNull
    public static GraphData getHomeMiniGraph(@NonNull Context context) {
        String[] labels = context.getResources().getStringArray(R.array.home_graph_node_labels);
        GraphNode[] nodes = {
                new GraphNode("h-ctdl", KnowledgeGraphData.labelAt(labels, 0), 72f / HOME_DESIGN_WIDTH, 44f / HOME_DESIGN_HEIGHT, 7.5f, KnowledgeGraphData.STATUS_MASTERED, KnowledgeGraphData.TIER_SECONDARY, false),
                new GraphNode("h-arr", KnowledgeGraphData.labelAt(labels, 1), 34f / HOME_DESIGN_WIDTH, 62f / HOME_DESIGN_HEIGHT, 4.5f, KnowledgeGraphData.STATUS_MASTERED, KnowledgeGraphData.TIER_MUTED, false),
                new GraphNode("h-hash", KnowledgeGraphData.labelAt(labels, 2), 112f / HOME_DESIGN_WIDTH, 26f / HOME_DESIGN_HEIGHT, 4.5f, KnowledgeGraphData.STATUS_MASTERED, KnowledgeGraphData.TIER_MUTED, false),
                new GraphNode("h-tree", KnowledgeGraphData.labelAt(labels, 3), 76f / HOME_DESIGN_WIDTH, 116f / HOME_DESIGN_HEIGHT, 6.5f, KnowledgeGraphData.STATUS_MASTERED, KnowledgeGraphData.TIER_SECONDARY, false),
                new GraphNode("h-avl", KnowledgeGraphData.labelAt(labels, 4), 36f / HOME_DESIGN_WIDTH, 126f / HOME_DESIGN_HEIGHT, 4.5f, KnowledgeGraphData.STATUS_MASTERED, KnowledgeGraphData.TIER_MUTED, false),
                new GraphNode("h-heap", KnowledgeGraphData.labelAt(labels, 5), 120f / HOME_DESIGN_WIDTH, 146f / HOME_DESIGN_HEIGHT, 4.5f, KnowledgeGraphData.STATUS_UNEXPLORED, KnowledgeGraphData.TIER_MUTED, false),
                new GraphNode("h-graph", KnowledgeGraphData.labelAt(labels, 6), 212f / HOME_DESIGN_WIDTH, 46f / HOME_DESIGN_HEIGHT, 7.5f, KnowledgeGraphData.STATUS_FRAGILE, KnowledgeGraphData.TIER_SECONDARY, false),
                new GraphNode("h-bfs", KnowledgeGraphData.labelAt(labels, 7), 162f / HOME_DESIGN_WIDTH, 56f / HOME_DESIGN_HEIGHT, 5.0f, KnowledgeGraphData.STATUS_MASTERED, KnowledgeGraphData.TIER_MUTED, false),
                new GraphNode("h-dijk", KnowledgeGraphData.labelAt(labels, 8), 262f / HOME_DESIGN_WIDTH, 34f / HOME_DESIGN_HEIGHT, 4.5f, KnowledgeGraphData.STATUS_UNEXPLORED, KnowledgeGraphData.TIER_MUTED, false),
                new GraphNode("h-bell", KnowledgeGraphData.labelAt(labels, 9), 274f / HOME_DESIGN_WIDTH, 76f / HOME_DESIGN_HEIGHT, 5.0f, KnowledgeGraphData.STATUS_GAP, KnowledgeGraphData.TIER_MUTED, false),
                new GraphNode("h-dp", KnowledgeGraphData.labelAt(labels, 10), 214f / HOME_DESIGN_WIDTH, 118f / HOME_DESIGN_HEIGHT, 9.0f, KnowledgeGraphData.STATUS_GAP, KnowledgeGraphData.TIER_PRIMARY, true),
                new GraphNode("h-rec", KnowledgeGraphData.labelAt(labels, 11), 152f / HOME_DESIGN_WIDTH, 98f / HOME_DESIGN_HEIGHT, 5.5f, KnowledgeGraphData.STATUS_FRAGILE, KnowledgeGraphData.TIER_SECONDARY, false),
                new GraphNode("h-knap", KnowledgeGraphData.labelAt(labels, 12), 272f / HOME_DESIGN_WIDTH, 132f / HOME_DESIGN_HEIGHT, 5.0f, KnowledgeGraphData.STATUS_GAP, KnowledgeGraphData.TIER_MUTED, false),
                new GraphNode("h-lis", KnowledgeGraphData.labelAt(labels, 13), 176f / HOME_DESIGN_WIDTH, 150f / HOME_DESIGN_HEIGHT, 4.5f, KnowledgeGraphData.STATUS_UNEXPLORED, KnowledgeGraphData.TIER_MUTED, false),
                new GraphNode("h-bit", KnowledgeGraphData.labelAt(labels, 14), 242f / HOME_DESIGN_WIDTH, 152f / HOME_DESIGN_HEIGHT, 4.5f, KnowledgeGraphData.STATUS_UNEXPLORED, KnowledgeGraphData.TIER_MUTED, false),
                new GraphNode("h-trie", KnowledgeGraphData.labelAt(labels, 15), 120f / HOME_DESIGN_WIDTH, 74f / HOME_DESIGN_HEIGHT, 4.5f, KnowledgeGraphData.STATUS_UNEXPLORED, KnowledgeGraphData.TIER_MUTED, false)
        };
        GraphEdge[] edges = {
                new GraphEdge("h-ctdl", "h-arr"),
                new GraphEdge("h-ctdl", "h-hash"),
                new GraphEdge("h-ctdl", "h-tree"),
                new GraphEdge("h-ctdl", "h-bfs"),
                new GraphEdge("h-ctdl", "h-trie"),
                new GraphEdge("h-tree", "h-avl"),
                new GraphEdge("h-tree", "h-heap"),
                new GraphEdge("h-tree", "h-rec"),
                new GraphEdge("h-tree", "h-trie"),
                new GraphEdge("h-graph", "h-bfs"),
                new GraphEdge("h-graph", "h-dijk"),
                new GraphEdge("h-graph", "h-bell"),
                new GraphEdge("h-graph", "h-dp"),
                new GraphEdge("h-graph", "h-hash"),
                new GraphEdge("h-rec", "h-dp"),
                new GraphEdge("h-dp", "h-knap"),
                new GraphEdge("h-dp", "h-lis"),
                new GraphEdge("h-dp", "h-bit"),
                new GraphEdge("h-dp", "h-bell"),
                new GraphEdge("h-dp", "h-bfs"),
                new GraphEdge("h-rec", "h-ctdl"),
                new GraphEdge("h-rec", "h-bfs"),
                new GraphEdge("h-rec", "h-lis"),
                new GraphEdge("h-bell", "h-dijk"),
                new GraphEdge("h-bell", "h-knap"),
                new GraphEdge("h-bit", "h-knap")
        };
        return new GraphData(Arrays.asList(nodes), Arrays.asList(edges));
    }

    @NonNull
    public static GraphData getDetailGraph() {
        return new GraphData(Arrays.asList(DETAIL_NODES), Arrays.asList(DETAIL_EDGES));
    }
}
