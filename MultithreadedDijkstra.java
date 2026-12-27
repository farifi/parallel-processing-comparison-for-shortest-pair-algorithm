import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Future;
import java.util.concurrent.CyclicBarrier;

public class MultithreadedDijkstra implements DijkstraSolver {
    private final ExecutorService executor;
    private final int threads;

    public MultithreadedDijkstra(ExecutorService executor, int threads) {
        this.executor = executor;
        this.threads = threads;
    }

    @Override
    public PathResult solve(Graph graph, int source) throws Exception {
        int n = graph.size();
        int[] distance = new int[n];
        int[] predecessor = new int[n];
        boolean[] visited = new boolean[n];

        Arrays.fill(distance, PathResult.INF);
        Arrays.fill(predecessor, -1);
        distance[source] = 0;
        visited[source] = true;

        int[] current = {source};
        int[] best = new int[threads];

        // Runs once per step, after all threads arrive
        CyclicBarrier barrier = new CyclicBarrier(threads, () -> {
            int s = -1;
            for (int v : best)
                if (v != -1 && (s == -1 || distance[v] < distance[s])) s = v;
            if (s != -1) {
                visited[s] = true;
                current[0] = s;
            }
        });

        List<Callable<Void>> workers = new ArrayList<>();
        for (int t = 0; t < threads; t++) {
            int id = t, start = t * n / threads, end = (t + 1) * n / threads;
            workers.add(() -> {
                for (int step = 0; step < n; step++) {
                    int u = current[0], min = -1;
                    for (int v = start; v < end; v++) {
                        if (visited[v]) continue;
                        int d = distance[u] + graph.weight(u, v);
                        if (d < distance[v]) {
                            distance[v] = d;
                            predecessor[v] = u;
                        }
                        if (min == -1 || distance[v] < distance[min]) min = v;
                    }
                    best[id] = min;
                    barrier.await();
                }
                return null;
            });
        }

        for (Future<Void> f : executor.invokeAll(workers)) f.get();
        return new PathResult(distance, predecessor);
    }
}