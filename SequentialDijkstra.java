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

        int u = source;
        visited[source] = true;

        for (int step = 0; step < n; step++) {
            int min = -1;

            for (int v = 0; v < n; v++) {
                if (visited[v]) 
                    continue;

                int d = distance[u] + graph.weight(u, v);
                
                if (d < distance[v]) {
                    distance[v] = d;
                    predecessor[v] = u;
                }

                if (min == -1 || distance[v] < distance[min]) min = v;
            }

            if (min == -1) 
                break;
            
            u = min;
            visited[u] = true;
        }
        
        return new PathResult(distance, predecessor);
    }
}