import java.util.Random;

public class ShortestPath {
    public static void main(String[] args) {
        int v = 10;     // graph dimension size
        
        // Create Graph and random value - diagonal value mesti 0 sbb distance dari node sendiri
        int[][] graph = generateGraph(v); 

        //  Display graph
        displayGraph(graph);
    }

    public static int[][] generateGraph(int size) {
        int[][] graph = new int[size][size];   // 10 x 10 - dimension for example
        Random r = new Random(42);

        // put number in the array (node dalam graph)
        for (int i = 0; i < size ; i++) {
            for (int j = 0; j < size; j++) {
                
                // kalau diagonal, value 0 
                graph[i][j] = (i == j) ? 0 : r.nextInt(100) + 1;    
            } 
        }
        return graph;
    }

    public static void displayGraph(int[][] graph) {
        int rowSize = graph.length;             // no of rows
        int columnSize = graph[0].length;       // no of columns
        
        System.out.println("row size = " + rowSize);
        System.out.println("column size = " + columnSize);

        for (int i = 0; i < rowSize ; i++) {
            for (int j = 0; j < columnSize; j++) {
                System.out.printf("%4d", graph[i][j]);
            } 
            System.out.println();
        }
    }
}