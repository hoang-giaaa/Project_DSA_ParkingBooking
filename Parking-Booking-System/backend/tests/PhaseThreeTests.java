import dsa.ParkingGraph;
import dsa.ParkingGraph.Cell;
import dsa.ParkingGraph.Lane;
import dsa.Pathfinder;
import dsa.Pathfinder.SearchResult;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.Random;

public final class PhaseThreeTests {
    private static final long UNREACHABLE = Long.MAX_VALUE;

    public static void main(String[] args) {
        testShortcutsAndDirections();
        testLargeCosts();
        testAgainstAllPairsShortestPaths();
        System.out.println("Phase 3 pathfinding tests passed.");
    }

    private static void testShortcutsAndDirections() {
        var graph = new ParkingGraph(List.of(new Cell(0, 0), new Cell(100, 0),
                new Cell(1, 0), new Cell(0, 1)), List.of(
                new Lane(0, 2, 7, false),
                new Lane(0, 1, 1, false),
                new Lane(1, 2, 1, false),
                new Lane(0, 3, 1, true),
                new Lane(2, 0, 1, true)));
        var search = Pathfinder.aStar(graph, 0, 2);
        equal(List.of(0, 1, 2), search.route().orElseThrow().vertices(), "cheap long-distance shortcut");
        equal(2L, cost(search), "weighted route");
        equal(UNREACHABLE, cost(Pathfinder.aStar(graph, 0, 3)), "blocked lane");
        equal(UNREACHABLE, cost(Pathfinder.dijkstra(graph, 2, 0)), "no reverse lane");
        equal(List.of(2), Pathfinder.aStar(graph, 2, 2).route().orElseThrow().vertices(), "same vertex");
    }

    private static void testLargeCosts() {
        var graph = new ParkingGraph(List.of(new Cell(Integer.MIN_VALUE, Integer.MIN_VALUE),
                new Cell(Integer.MIN_VALUE + 1, Integer.MIN_VALUE),
                new Cell(Integer.MAX_VALUE, Integer.MAX_VALUE),
                new Cell(Integer.MAX_VALUE - 1, Integer.MAX_VALUE)),
                List.of(new Lane(0, 1, Integer.MAX_VALUE, false),
                        new Lane(2, 3, Integer.MAX_VALUE, false)));
        equal(UNREACHABLE, cost(Pathfinder.aStar(graph, 0, 3)), "large heuristic cannot wrap");
        equal((long) Integer.MAX_VALUE, cost(Pathfinder.aStar(graph, 0, 1)), "large valid cost");
    }

    private static void testAgainstAllPairsShortestPaths() {
        var random = new Random(42);
        int size = 18;
        var cells = new ArrayList<Cell>();
        for (int vertex = 0; vertex < size; vertex++) cells.add(new Cell(vertex % 6, vertex / 6));
        for (int sample = 0; sample < 25; sample++) {
            var lanes = new ArrayList<Lane>();
            long[][] expected = new long[size][size];
            for (int from = 0; from < size; from++) {
                Arrays.fill(expected[from], UNREACHABLE);
                expected[from][from] = 0;
                for (int to = 0; to < size; to++) {
                    if (from == to || random.nextInt(6) != 0) continue;
                    boolean blocked = random.nextInt(5) == 0;
                    int cost = 1 + random.nextInt(30);
                    lanes.add(new Lane(from, to, cost, blocked));
                    if (!blocked) expected[from][to] = cost;
                }
            }
            var graph = new ParkingGraph(cells, lanes);
            for (int via = 0; via < size; via++) {
                for (int from = 0; from < size; from++) {
                    for (int to = 0; to < size; to++) {
                        if (expected[from][via] == UNREACHABLE || expected[via][to] == UNREACHABLE) continue;
                        expected[from][to] = Math.min(expected[from][to],
                                expected[from][via] + expected[via][to]);
                    }
                }
            }
            for (int from = 0; from < size; from++) {
                for (int to = 0; to < size; to++) {
                    verifyRoute(graph, from, to, expected[from][to], Pathfinder.aStar(graph, from, to));
                    verifyRoute(graph, from, to, expected[from][to], Pathfinder.dijkstra(graph, from, to));
                }
            }
        }
    }

    private static void verifyRoute(ParkingGraph graph, int start, int goal, long expected, SearchResult result) {
        equal(expected, cost(result), "shortest cost");
        if (result.route().isEmpty()) return;
        var path = result.route().orElseThrow().vertices();
        equal(start, path.get(0), "start vertex");
        equal(goal, path.get(path.size() - 1), "goal vertex");
        long total = 0;
        for (int index = 1; index < path.size(); index++) {
            int next = path.get(index);
            total += graph.outgoing(path.get(index - 1)).stream()
                    .filter(lane -> lane.to() == next)
                    .mapToInt(Lane::cost).min().orElseThrow();
        }
        equal(expected, total, "route uses legal lanes and sums to the reported cost");
    }

    private static long cost(SearchResult result) {
        return result.route().map(Pathfinder.Route::cost).orElse(UNREACHABLE);
    }

    private static void equal(Object expected, Object actual, String description) {
        if (!Objects.equals(expected, actual)) {
            throw new AssertionError(description + " expected " + expected + ", got " + actual);
        }
    }
}
