package dsa;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.PriorityQueue;

/**
 * Tìm đường A* và Dijkstra trên ParkingGraph; trả đường đi, chi phí và thứ tự duyệt cho RouteDemoFrame.
 */
public final class Pathfinder {
    public record Route(List<Integer> vertices, long cost) {
        public Route {
            vertices = List.copyOf(vertices);
        }
    }

    public record SearchResult(Optional<Route> route, List<Integer> expanded) {
        public SearchResult {
            expanded = List.copyOf(expanded);
        }
    }

    private record Step(int vertex, long cost, long priority) {}

    private Pathfinder() {}

    public static SearchResult aStar(ParkingGraph graph, int start, int goal) {
        return search(graph, start, goal, true);
    }

    public static SearchResult dijkstra(ParkingGraph graph, int start, int goal) {
        return search(graph, start, goal, false);
    }

    private static SearchResult search(ParkingGraph graph, int start, int goal, boolean useEstimate) {
        if (start < 0 || start >= graph.size() || goal < 0 || goal >= graph.size()) {
            throw new IllegalArgumentException("Start and goal must be vertices in the graph");
        }
        long[] best = new long[graph.size()];
        Arrays.fill(best, Long.MAX_VALUE);
        int[] parent = new int[graph.size()];
        Arrays.fill(parent, -1);
        var expanded = new ArrayList<Integer>();
        var frontier = new PriorityQueue<>(Comparator.comparingLong(Step::priority)
                .thenComparing(Comparator.comparingLong(Step::cost).reversed())
                .thenComparingInt(Step::vertex));
        best[start] = 0;
        frontier.add(new Step(start, 0, useEstimate ? graph.estimate(start, goal) : 0));

        while (!frontier.isEmpty()) {
            Step current = frontier.remove();
            // A later relaxation can leave an obsolete entry in the queue.
            if (current.cost() != best[current.vertex()]) continue;
            expanded.add(current.vertex());
            if (current.vertex() == goal) {
                var path = new ArrayList<Integer>();
                for (int vertex = goal; vertex != -1; vertex = parent[vertex]) path.add(vertex);
                Collections.reverse(path);
                return new SearchResult(Optional.of(new Route(path, current.cost())), expanded);
            }
            for (var lane : graph.outgoing(current.vertex())) {
                long cost = current.cost() + lane.cost();
                if (cost >= best[lane.to()]) continue;
                best[lane.to()] = cost;
                parent[lane.to()] = current.vertex();
                long estimate = useEstimate ? graph.estimate(lane.to(), goal) : 0;
                long priority = estimate > Long.MAX_VALUE - cost ? Long.MAX_VALUE : cost + estimate;
                frontier.add(new Step(lane.to(), cost, priority));
            }
        }
        return new SearchResult(Optional.empty(), expanded);
    }
}
