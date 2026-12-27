import java.util.Arrays;

public class SequentialDijkstra implements DijkstraSolver {
    @Override
    public PathResult solve(Graph graph, int source) {
        int n = graph.size();
        int[] distance = new int[n];
        int[] predecessor = new int[n];
        boolean[] visited = new boolean[n];

        Arrays.fill(distance, PathResult.INF);
        Arrays.fill(predecessor, -1);
        distance[source] = 0;

        for (int count = 0; count < n; count++) {
            // Find the nearest unvisited vertex
            int u = -1;
            for (int v = 0; v < n; v++) {
                if (!visited[v] && (u == -1 || distance[v] < distance[u])) {
                    u = v;
                }
            }
            visited[u] = true;

            // Update its neighbours
            for (int v = 0; v < n; v++) {
                int newDistance = distance[u] + graph.weight(u, v);
                if (!visited[v] && newDistance < distance[v]) {
                    distance[v] = newDistance;
                    predecessor[v] = u;
                }
            }
        }
        return new PathResult(distance, predecessor);
    }
}