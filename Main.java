import java.util.Arrays;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class Main {
    private static final int VERTICES = 1000;
    private static final int THREADS = 4;
    private static final int RUNS = 5;

    public static void main(String[] args) throws Exception {
        int[] sizes = {1000, 5000, 10000, 20000};
        ExecutorService executor = Executors.newFixedThreadPool(THREADS);

        try {
            for (int size : sizes) {
                System.out.println("\n===== " + size + " vertices =====");
                
                Graph graph = new Graph(size, 42);
                
                if (size <= 10) 
                    graph.display();

                PathResult expected = time("Sequential", new SequentialDijkstra(), graph);
                PathResult actual = time("Multithreaded", new MultithreadedDijkstra(executor, THREADS), graph);

                System.out.println("\nDistances match: " + Arrays.equals(expected.distance, actual.distance));
                
                if (size <= 10) 
                    actual.printPaths();
            }
        } finally {
            executor.shutdown();
        }
    }

    private static PathResult time(String name, DijkstraSolver solver, Graph graph) throws Exception {
        // Warm-up runs (not timed)
        for (int i = 0; i < 3; i++) solver.solve(graph, 0);

        System.out.println("\n" + name);
        long total = 0;
        PathResult result = null;

        for (int run = 1; run <= RUNS; run++) {
            long start = System.nanoTime();
            result = solver.solve(graph, 0);
            long elapsed = System.nanoTime() - start;
            total += elapsed;
            System.out.printf("Run %d: %.3f ms%n", run, elapsed / 1e6);
        }
        System.out.printf("Average: %.3f ms%n", total / (RUNS * 1e6));
        return result;
    }
}
