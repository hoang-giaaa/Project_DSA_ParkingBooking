package dsa;

import java.util.ArrayList;
import java.util.List;

/**
 * Đồ thị có hướng mô tả bản đồ, làn đường, trọng số và đường bị chặn cho Pathfinder và RouteDemoFrame.
 */
public final class ParkingGraph {
    public record Cell(int column, int row) {
        long distanceTo(Cell other) {
            return Math.abs((long) column - other.column) + Math.abs((long) row - other.row);
        }
    }

    public record Lane(int from, int to, int cost, boolean blocked) {}

    private final List<Cell> cells;
    private final List<List<Lane>> outgoing;
    private final List<Lane> lanes;
    private final long costPerStep;

    public ParkingGraph(List<Cell> cells, List<Lane> lanes) {
        this.cells = List.copyOf(cells);
        this.lanes = List.copyOf(lanes);
        var adjacency = new ArrayList<List<Lane>>(cells.size());
        for (int vertex = 0; vertex < cells.size(); vertex++) adjacency.add(new ArrayList<>());
        long minRate = Long.MAX_VALUE;
        for (Lane lane : this.lanes) {
            Cell from = cell(lane.from());
            Cell to = cell(lane.to());
            if (lane.cost() <= 0) throw new IllegalArgumentException("Lane cost must be positive");
            if (lane.blocked()) continue;
            adjacency.get(lane.from()).add(lane);
            long steps = from.distanceTo(to);
            if (steps > 0) minRate = Math.min(minRate, lane.cost() / steps);
        }
        outgoing = adjacency.stream().map(List::copyOf).toList();
        costPerStep = minRate == Long.MAX_VALUE ? 0 : minRate;
    }

    public int size() {
        return cells.size();
    }

    public Cell cell(int vertex) {
        return cells.get(vertex);
    }

    public List<Lane> lanes() {
        return lanes;
    }

    public List<Lane> outgoing(int vertex) {
        return outgoing.get(vertex);
    }

    // Each open lane costs at least this rate times its Manhattan length.
    long estimate(int vertex, int goal) {
        long steps = cell(vertex).distanceTo(cell(goal));
        return steps > 0 && costPerStep > Long.MAX_VALUE / steps ? Long.MAX_VALUE : costPerStep * steps;
    }
}
