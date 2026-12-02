package com.example.ltud.feature.graph;

import java.util.Arrays;

/**
 * Temporary mock graph payload matching the future backend API structure.
 */
final class MockKnowledgeGraphData {

    private static final KnowledgeGraphCanvasView.GraphNode[] MOCK_NODES = {
            new KnowledgeGraphCanvasView.GraphNode("n-dp", "Quy hoạch động (42%)", "Tầng 2 • Khái niệm Cốt lõi", 0.52f, 0.52f, 9.5f, KnowledgeGraphCanvasView.STATUS_GAP),
            new KnowledgeGraphCanvasView.GraphNode("n-rec", "Đệ quy & Quay lui", "Tầng 1 • Tiền đề trực tiếp", 0.48f, 0.28f, 7.5f, KnowledgeGraphCanvasView.STATUS_FRAGILE),
            new KnowledgeGraphCanvasView.GraphNode("n-arr", "Mảng & Con trỏ", "Tầng 0 • Nền tảng", 0.29f, 0.24f, 6.0f, KnowledgeGraphCanvasView.STATUS_MASTERED),
            new KnowledgeGraphCanvasView.GraphNode("n-bfs", "Đồ thị BFS/DFS", "Tầng 1 • Khái niệm Cốt lõi", 0.24f, 0.51f, 8.0f, KnowledgeGraphCanvasView.STATUS_MASTERED),
            new KnowledgeGraphCanvasView.GraphNode("n-bell", "Bellman-Ford (30%)", "Tầng 2 • Đường đi ngắn nhất", 0.28f, 0.78f, 7.0f, KnowledgeGraphCanvasView.STATUS_GAP),
            new KnowledgeGraphCanvasView.GraphNode("n-hash", "Hash Table", "Tầng 1 • Cấu trúc Băm", 0.76f, 0.26f, 5.5f, KnowledgeGraphCanvasView.STATUS_FRAGILE),
            new KnowledgeGraphCanvasView.GraphNode("n-tree", "Cây nhị phân", "Tầng 1 • Cấu trúc Cây", 0.36f, 0.39f, 5.5f, KnowledgeGraphCanvasView.STATUS_MASTERED),
            new KnowledgeGraphCanvasView.GraphNode("n-knap", "Balo 0/1", "Tầng 2 • Bài toán DP", 0.68f, 0.43f, 5.0f, KnowledgeGraphCanvasView.STATUS_GAP),
            new KnowledgeGraphCanvasView.GraphNode("n-bit", "Bitmask DP", "Tầng 3 • Nâng cao", 0.67f, 0.71f, 5.5f, KnowledgeGraphCanvasView.STATUS_UNEXPLORED),
            new KnowledgeGraphCanvasView.GraphNode("n-dijk", "Dijkstra", "Tầng 2 • Đồ thị có trọng số", 0.45f, 0.82f, 6.0f, KnowledgeGraphCanvasView.STATUS_UNEXPLORED),
            new KnowledgeGraphCanvasView.GraphNode("n-memo", "Memoization", "Tầng 2 • Tối ưu đệ quy", 0.56f, 0.68f, 4.0f, KnowledgeGraphCanvasView.STATUS_FRAGILE),
            new KnowledgeGraphCanvasView.GraphNode("n-lis", "LIS", "Tầng 2 • Dãy con tăng", 0.73f, 0.57f, 4.5f, KnowledgeGraphCanvasView.STATUS_UNEXPLORED),
            new KnowledgeGraphCanvasView.GraphNode("n-coin", "Coin Change", "Tầng 2 • Bài toán DP", 0.86f, 0.51f, 4.0f, KnowledgeGraphCanvasView.STATUS_UNEXPLORED),
            new KnowledgeGraphCanvasView.GraphNode("n-lcs", "LCS", "Tầng 2 • Xâu con chung", 0.82f, 0.65f, 4.0f, KnowledgeGraphCanvasView.STATUS_UNEXPLORED),
            new KnowledgeGraphCanvasView.GraphNode("n-two", "Two Pointers", "Tầng 1 • Kỹ thuật mảng", 0.18f, 0.32f, 4.0f, KnowledgeGraphCanvasView.STATUS_MASTERED),
            new KnowledgeGraphCanvasView.GraphNode("n-bin", "Binary Search", "Tầng 1 • Tìm kiếm", 0.34f, 0.15f, 4.0f, KnowledgeGraphCanvasView.STATUS_MASTERED),
            new KnowledgeGraphCanvasView.GraphNode("n-back", "N-Queens", "Tầng 2 • Quay lui", 0.60f, 0.18f, 4.5f, KnowledgeGraphCanvasView.STATUS_UNEXPLORED),
            new KnowledgeGraphCanvasView.GraphNode("n-trie", "Trie", "Tầng 2 • Cây tiền tố", 0.88f, 0.35f, 4.0f, KnowledgeGraphCanvasView.STATUS_UNEXPLORED),
            new KnowledgeGraphCanvasView.GraphNode("n-bst", "BST", "Tầng 1 • Cây tìm kiếm", 0.15f, 0.44f, 4.0f, KnowledgeGraphCanvasView.STATUS_MASTERED),
            new KnowledgeGraphCanvasView.GraphNode("n-topo", "Topo Sort", "Tầng 2 • DAG", 0.14f, 0.61f, 4.5f, KnowledgeGraphCanvasView.STATUS_UNEXPLORED),
            new KnowledgeGraphCanvasView.GraphNode("n-dsu", "Union-Find", "Tầng 2 • Tập hợp rời", 0.34f, 0.64f, 4.5f, KnowledgeGraphCanvasView.STATUS_UNEXPLORED),
            new KnowledgeGraphCanvasView.GraphNode("n-floyd", "Floyd-Warshall", "Tầng 3 • Mọi cặp đỉnh", 0.56f, 0.87f, 4.0f, KnowledgeGraphCanvasView.STATUS_UNEXPLORED),
            new KnowledgeGraphCanvasView.GraphNode("n-mst", "Kruskal", "Tầng 2 • Cây khung nhỏ nhất", 0.18f, 0.87f, 4.0f, KnowledgeGraphCanvasView.STATUS_UNEXPLORED),
            new KnowledgeGraphCanvasView.GraphNode("n-neg", "Chu trình âm", "Tầng 2 • Cảnh báo đồ thị", 0.38f, 0.73f, 4.0f, KnowledgeGraphCanvasView.STATUS_GAP)
    };

    private static final KnowledgeGraphCanvasView.GraphEdge[] MOCK_EDGES = {
            new KnowledgeGraphCanvasView.GraphEdge("n-dp", "n-rec"),
            new KnowledgeGraphCanvasView.GraphEdge("n-dp", "n-knap"),
            new KnowledgeGraphCanvasView.GraphEdge("n-dp", "n-memo"),
            new KnowledgeGraphCanvasView.GraphEdge("n-dp", "n-lis"),
            new KnowledgeGraphCanvasView.GraphEdge("n-dp", "n-bit"),
            new KnowledgeGraphCanvasView.GraphEdge("n-dp", "n-bfs"),
            new KnowledgeGraphCanvasView.GraphEdge("n-dp", "n-hash"),
            new KnowledgeGraphCanvasView.GraphEdge("n-rec", "n-arr"),
            new KnowledgeGraphCanvasView.GraphEdge("n-rec", "n-tree"),
            new KnowledgeGraphCanvasView.GraphEdge("n-rec", "n-back"),
            new KnowledgeGraphCanvasView.GraphEdge("n-arr", "n-two"),
            new KnowledgeGraphCanvasView.GraphEdge("n-arr", "n-bin"),
            new KnowledgeGraphCanvasView.GraphEdge("n-arr", "n-tree"),
            new KnowledgeGraphCanvasView.GraphEdge("n-bfs", "n-tree"),
            new KnowledgeGraphCanvasView.GraphEdge("n-bfs", "n-bst"),
            new KnowledgeGraphCanvasView.GraphEdge("n-bfs", "n-topo"),
            new KnowledgeGraphCanvasView.GraphEdge("n-bfs", "n-dsu"),
            new KnowledgeGraphCanvasView.GraphEdge("n-bfs", "n-bell"),
            new KnowledgeGraphCanvasView.GraphEdge("n-bfs", "n-dijk"),
            new KnowledgeGraphCanvasView.GraphEdge("n-bell", "n-dijk"),
            new KnowledgeGraphCanvasView.GraphEdge("n-bell", "n-mst"),
            new KnowledgeGraphCanvasView.GraphEdge("n-bell", "n-neg"),
            new KnowledgeGraphCanvasView.GraphEdge("n-dijk", "n-floyd"),
            new KnowledgeGraphCanvasView.GraphEdge("n-dijk", "n-neg"),
            new KnowledgeGraphCanvasView.GraphEdge("n-knap", "n-lis"),
            new KnowledgeGraphCanvasView.GraphEdge("n-knap", "n-coin"),
            new KnowledgeGraphCanvasView.GraphEdge("n-lis", "n-lcs"),
            new KnowledgeGraphCanvasView.GraphEdge("n-bit", "n-memo"),
            new KnowledgeGraphCanvasView.GraphEdge("n-bit", "n-lcs"),
            new KnowledgeGraphCanvasView.GraphEdge("n-hash", "n-back"),
            new KnowledgeGraphCanvasView.GraphEdge("n-hash", "n-trie")
    };

    private MockKnowledgeGraphData() {
    }

    static KnowledgeGraphCanvasView.GraphData getDefaultGraph() {
        return new KnowledgeGraphCanvasView.GraphData(
                Arrays.asList(MOCK_NODES),
                Arrays.asList(MOCK_EDGES)
        );
    }
}
