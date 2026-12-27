import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class Main {
    private static final int THREADS = 2;
    private static final int RUNS = 5;
    private static final String LINE = "+----------+-----------------+-----------------+";

    public static void main(String[] args) throws Exception {
        
        int[] sizes = {10, 1000, 5000, 10000, 20000};
        List<String> summary = new ArrayList<>();
        ExecutorService executor = Executors.newFixedThreadPool(THREADS);

        try {
            for (int size : sizes) {

                Graph graph = new Graph(size, 42);
                System.out.println("\n  GRAPH: " + size + " vertices, " + THREADS + " threads");
                                
                if (size <= 10) 
                    graph.display();

                double[] seq = new double[RUNS], par = new double[RUNS];
                PathResult expected = time(new SequentialDijkstra(), graph, seq);
                PathResult actual = time(new MultithreadedDijkstra(executor, THREADS), graph, par);

                System.out.println(LINE);
                System.out.println("| Run      | Sequential (ms) |   Threads (ms)  |");
                System.out.println(LINE);

                for (int i = 0; i < RUNS; i++) 
                    row("Run " + (i + 1), seq[i], par[i]);
                
                System.out.println(LINE);

                double s = Arrays.stream(seq).average().getAsDouble();
                double p = Arrays.stream(par).average().getAsDouble();

                row("Average", s, p);

                System.out.println(LINE);

                boolean match = Arrays.equals(expected.distance, actual.distance);

                System.out.printf("Speedup: %.2fx    Distances match: %s%n", s / p, match ? "YES" : "NO");

                if (size <= 10) 
                    actual.printPaths();

                summary.add(String.format("| %8d | %15.3f | %15.3f | %6.2fx |", size, s, p, s / p));
            }
        } finally {
            executor.shutdown();
        }

        // Result Output
        String border = "+----------+-----------------+-----------------+---------+";
        System.out.println("\n  SUMMARY (average times)");
        System.out.println(border);
        System.out.println("| Vertices | Sequential (ms) |   Threads (ms)  | Speedup |");
        System.out.println(border);
        summary.forEach(System.out::println);
        System.out.println(border);

    }

    private static void row(String label, double seq, double par) {
        System.out.printf("| %-8s | %15.3f | %15.3f |%n", label, seq, par);
    }

    private static PathResult time(DijkstraSolver solver, Graph graph, double[] times) throws Exception {
        // Warm-up runs 
        for (int i = 0; i < 3; i++) 
            solver.solve(graph, 0);   

        PathResult result = null;

        for (int i = 0; i < times.length; i++) {
            long start = System.nanoTime();
            result = solver.solve(graph, 0);
            times[i] = (System.nanoTime() - start) / 1e6;
        }
        return result;
    }
}
