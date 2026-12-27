import java.util.*;
import mpi.MPI;

public class MpiDijkstra {
    
    public static void main(String[] args) throws Exception {
        MPI.Init(args);

        int rank = MPI.COMM_WORLD.Rank();
        int p = MPI.COMM_WORLD.Size();

        int[] sizes = {10, 1000, 5000, 10000, 20000};

        String line = "+----------+-----------------+-----------------+";
        String border = "+----------+-----------------+-----------------+---------+";

        List<String> summary = new ArrayList<>();

        for (int n : sizes) {

            int[] counts = new int[p], displs = new int[p];

            for (int r = 0; r < p; r++) {
                displs[r] = r * n / p;
                counts[r] = (r + 1) * n / p - displs[r];
            }

            int start = displs[rank], size = counts[rank];

            int[][] block = new int[n][size];
            Random random = new Random(42);

            for (int i = 0; i < n; i++)
                for (int j = 0; j < n; j++) {
                    
                    int w = (i == j) ? 0 : random.nextInt(100) + 1;
                    
                    if (j >= start && j < start + size) 
                        block[i][j - start] = w;
                }

            double[] mpi = new double[5];
            PathResult result = null;

            for (int run = -3; run < 5; run++) {
                MPI.COMM_WORLD.Barrier();

                long begin = System.nanoTime();
                result = solve(block, n, start, counts, displs, rank);

                if (run >= 0) 
                    mpi[run] = (System.nanoTime() - begin) / 1e6;
            }

            if (rank == 0) {
                Graph graph = new Graph(n, 42);

                SequentialDijkstra sequential = new SequentialDijkstra();
                
                double[] seq = new double[5];
                PathResult expected = null;

                for (int run = -3; run < 5; run++) {
                    
                    long begin = System.nanoTime();
                    expected = sequential.solve(graph, 0);
                    
                    if (run >= 0) 
                        seq[run] = (System.nanoTime() - begin) / 1e6;
                }

                System.out.println("\n  GRAPH: " + n + " vertices, " + p + " processes");
                
                if (n <= 10) 
                    graph.display();


                System.out.println(line);
                System.out.println("| Run      | Sequential (ms) |    MPI (ms)     |");
                System.out.println(line);

                for (int i = 0; i < 5; i++)
                    System.out.printf("| Run %-4d | %15.3f | %15.3f |%n", i + 1, seq[i], mpi[i]);
                
                System.out.println(line);

                double s = Arrays.stream(seq).average().getAsDouble();
                double m = Arrays.stream(mpi).average().getAsDouble();

                System.out.printf("| Average  | %15.3f | %15.3f |%n", s, m);

                System.out.println(line);

                System.out.printf("Speedup: %.2fx    Distances match: %s%n", s / m, Arrays.equals(expected.distance, result.distance) ? "YES" : "NO");

                if (n <= 10) 
                    result.printPaths();

                summary.add(String.format("| %8d | %15.3f | %15.3f | %6.2fx |", n, s, m, s / m));
            }
            MPI.COMM_WORLD.Barrier();   
        }

        if (rank == 0) {

            System.out.println("\n  SUMMARY (average times)");
            System.out.println(border);
            System.out.println("| Vertices | Sequential (ms) |    MPI (ms)     | Speedup |");
            System.out.println(border);

            summary.forEach(System.out::println);
            
            System.out.println(border);
        }
        MPI.Finalize();
    }

    static PathResult solve(int[][] block, int n, int start, int[] counts, int[] displs, int rank) throws Exception {
        int size = counts[rank];
        int[] dist = new int[size], pred = new int[size];
        boolean[] visited = new boolean[size];
        Arrays.fill(dist, PathResult.INF);
        Arrays.fill(pred, -1);

        //  source vertex
        int u = 0, du = 0;

        if (start == 0 && size > 0) {
            dist[0] = 0;
            visited[0] = true;
        }

        // {distance, vertex}
        int[] local = new int[2], global = new int[2];

        for (int step = 0; step < n; step++) {
            local[0] = Integer.MAX_VALUE;
            local[1] = -1;

            for (int v = 0; v < size; v++) {

                if (visited[v]) continue;
                
                if (du + block[u][v] < dist[v]) {
                    dist[v] = du + block[u][v];
                    pred[v] = u;
                }

                if (dist[v] < local[0]) {
                    local[0] = dist[v];
                    local[1] = start + v;
                }
            }

            // Collective: find the global minimum and share it with everyone
            MPI.COMM_WORLD.Allreduce(local, 0, global, 0, 1, MPI.INT2, MPI.MINLOC);
            if (global[1] == -1) 
                break;

            du = global[0];
            u = global[1];
            
            if (u >= start && u < start + size) 
                visited[u - start] = true;
        }
        
        // Collect the results on rank 0
        int[] allDist = new int[n], allPred = new int[n];
        
        MPI.COMM_WORLD.Gatherv(dist, 0, size, MPI.INT, allDist, 0, counts, displs, MPI.INT, 0);
        MPI.COMM_WORLD.Gatherv(pred, 0, size, MPI.INT, allPred, 0, counts, displs, MPI.INT, 0);
        
        return new PathResult(allDist, allPred);
    }
}