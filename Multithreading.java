import java.util.Arrays;
import java.util.List;
import java.util.ArrayList;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

public class Multithreading {

    // Number of vertices in the graph
    private static final int VERTICES = 10;

    // Starting vertex
    private static final int SOURCE = 0;

    // Number of threads used
    private static final int THREAD_COUNT = 4;

    // Represents infinity (when the distance is still unreachable)
    private static final int INF = 1_000_000_000;

    // Number of execution runs
    private static final int RUNS = 5;

    // Stores vertex number and its corresponding distance
    static class VertexInfo {
        int vertex;
        int distance;

        VertexInfo(int vertex, int distance) {
            this.vertex = vertex;
            this.distance = distance;
        }
    }

    // Stores the final shortest distances and predecessors
    static class Result {
        int[] distance;
        int[] predecessor;

        Result(int[] distance, int[] predecessor) {
            this.distance = distance;
            this.predecessor = predecessor;
        }
    }

    public static void main(String[] args)
            throws InterruptedException, ExecutionException {

        // Generate the graph using method from ShortestPath.java
        int[][] graph = ShortestPath.generateGraph(VERTICES);

        System.out.println("PARALLEL DIJKSTRA - MULTITHREADING");
        System.out.println("Number of Threads: " + THREAD_COUNT);
        System.out.println("Source Vertex: V" + SOURCE);

        // Display the adjacency matrix
        System.out.println("\nAdjacency Matrix:");
        for (int[] row : graph) {
            System.out.println(Arrays.toString(row));
        }

        // Create a fixed thread pool
        ExecutorService executor =
                Executors.newFixedThreadPool(THREAD_COUNT);

        long totalTime = 0;
        Result finalResult = null;

        try {
            // Execute the algorithm five times
            for (int run = 1; run <= RUNS; run++) {

                long startTime = System.nanoTime();

                // Execute parallel Dijkstra algorithm
                Result result = dijkstraParallel(graph, executor);

                long endTime = System.nanoTime();

                long executionTime = endTime - startTime;

                totalTime += executionTime;

                // Check whether all runs produce the same results
                if (finalResult == null) {
                    finalResult = result;
                } else if (!Arrays.equals(
                        finalResult.distance, result.distance)
                        || !Arrays.equals(
                        finalResult.predecessor, result.predecessor)) {

                    throw new IllegalStateException(
                            "Different results detected between runs.");
                }

                System.out.printf(
                        "Run %d: %.3f ms%n",
                        run, executionTime / 1_000_000.0);
            }

            // Calculate average execution time
            double averageTime =
                    (totalTime / (double) RUNS) / 1_000_000.0;

            System.out.printf(
                    "%nAverage Execution Time: %.3f ms%n",
                    averageTime);

            // Display final shortest paths
            System.out.println("\nShortest Path Results:");
            printResult(finalResult);

        } finally {
            // Shut down the thread pool
            executor.shutdown();
        }
    }

    // Parallel implementation of Dijkstra's algorithm
    private static Result dijkstraParallel(
            int[][] graph, ExecutorService executor)
            throws InterruptedException, ExecutionException {

        int n = graph.length;

        int[] distance = new int[n];
        int[] predecessor = new int[n];
        boolean[] visited = new boolean[n];

        // Initialise distance and predecessor arrays
        Arrays.fill(distance, INF);
        Arrays.fill(predecessor, -1);

        // Set the source distance to zero
        distance[SOURCE] = 0;

        // Process vertices one by one
        for (int iteration = 0; iteration < n; iteration++) {

            // Store tasks for finding minimum vertices in each partition
            List<Callable<VertexInfo>> minimumTasks =
                    new ArrayList<>();

            // Divide vertices among four threads (data partitioning)
            for (int thread = 0; thread < THREAD_COUNT; thread++) {

                final int start =
                        thread * n / THREAD_COUNT;

                final int end =
                        (thread + 1) * n / THREAD_COUNT;

                minimumTasks.add(() -> {

                    int partitionVertex = -1;
                    int partitionDistance = INF;

                    // Find the minimum unvisited vertex
                    // within this thread's partition
                    for (int v = start; v < end; v++) {

                        if (!visited[v]
                                && distance[v] < partitionDistance) {

                            partitionDistance = distance[v];
                            partitionVertex = v;
                        }
                    }

                    // Return the minimum vertex information from this partition
                    return new VertexInfo(
                            partitionVertex, partitionDistance);
                });
            }

            // Execute all minimum-finding tasks
            List<Future<VertexInfo>> minimumResults =
                    executor.invokeAll(minimumTasks);

            int selectedVertex = -1;
            int minimumDistance = INF;

            // Main thread compares all partition minimum results
            for (Future<VertexInfo> future : minimumResults) {

                VertexInfo info = future.get();

                if (info.vertex != -1
                        && info.distance < minimumDistance) {

                    minimumDistance = info.distance;
                    selectedVertex = info.vertex;
                }
            }

            // Stop if no reachable unvisited vertex remains
            if (selectedVertex == -1) {
                break;
            }

            // Mark the selected vertex as visited
            final int u = selectedVertex;
            visited[u] = true;

            // Store tasks for updating shortest distances (data partitioning)
            List<Callable<Void>> updateTasks =
                    new ArrayList<>();

            // Divide destination vertices among four threads
            for (int thread = 0; thread < THREAD_COUNT; thread++) {

                final int start =
                        thread * n / THREAD_COUNT;

                final int end =
                        (thread + 1) * n / THREAD_COUNT;

                updateTasks.add(() -> {

                    // Update distances in this partition
                    for (int v = start; v < end; v++) {

                        if (!visited[v]
                                && graph[u][v] > 0
                                && distance[u] != INF) {

                            int newDistance =
                                    distance[u] + graph[u][v];

                            if (newDistance < distance[v]) {

                                distance[v] = newDistance;
                                predecessor[v] = u;
                            }
                        }
                    }

                    return null;
                });
            }

            List<Future<Void>> updateResults =
                    executor.invokeAll(updateTasks);

            for (Future<Void> future : updateResults) {
                future.get();
            }
        }

        return new Result(distance, predecessor);
    }

    // Display shortest distances and paths
    private static void printResult(Result result) {

        for (int v = 0; v < VERTICES; v++) {

            System.out.print("V" + v + " | Distance: ");

            if (result.distance[v] == INF) {
                System.out.println("Unreachable");
            } else {
                System.out.print(result.distance[v]);
                System.out.print(" | Path: ");
                System.out.println(
                        buildPath(v, result.predecessor));
            }
        }
    }

    // Reconstruct the shortest path using predecessors
    private static String buildPath(
            int vertex, int[] predecessor) {

        List<Integer> path = new ArrayList<>();

        int current = vertex;

        // Trace backwards until the source is reached
        while (current != -1) {

            path.add(0, current);

            current = predecessor[current];

            // Prevent an infinite loop (if ada cycle)
            if (path.size() > predecessor.length) {
                return "Invalid path";
            }
        }

        StringBuilder pathString = new StringBuilder();

        for (int i = 0; i < path.size(); i++) {

            pathString.append("V").append(path.get(i));

            if (i < path.size() - 1) {
                pathString.append(" -> ");
            }
        }

        return pathString.toString();
    }
}
