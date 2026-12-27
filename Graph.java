import java.util.Random;

public class Graph {
    private final int[][] matrix;

    // Create a graph with random weights - diagonal values are 0
    public Graph(int size, long seed) {
        matrix = new int[size][size];
        Random r = new Random(seed);

        for (int i = 0; i < size; i++) {
            for (int j = 0; j < size; j++) {
                matrix[i][j] = (i == j) ? 0 : r.nextInt(100) + 1;
            }
        }
    }

    // Number of vertices
    public int size() {
        return matrix.length;
    }

    // Distance from vertex "from" to vertex "to"
    public int weight(int from, int to) {
        return matrix[from][to];
    }

    public void display() {
        System.out.println("Graph size: " + size() + " x " + size());

        for (int[] row : matrix) {
            for (int value : row) {
                System.out.printf("%4d", value);
            }
            System.out.println();
        }
    }
}