import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class PathResult {
    public static final int INF  = 1_000_000_000;

    final int[] distance;
    final int[] predecessor;

    public PathResult(int[] distance, int[] predecessor) {
        this.distance = distance;
        this.predecessor = predecessor;
    }

    public void printPaths() {
        for (int v = 0; v < distance.length; v++) {
            if (distance[v] == INF) {
                System.out.println("V" + v + " | Unreachable");
            } else {
                System.out.println(
                    "V" + v + " | Distance: " + distance[v] + " | Path: " + buildPath(v));
            }
        }
    }

    private String buildPath(int vertex) {
        List<String> path = new ArrayList<>();
        for (int v = vertex; v != -1; v = predecessor[v]) {
            path.add("V" + v);
        }

        Collections.reverse(path);

        return String.join(" -> " , path);
    }
}