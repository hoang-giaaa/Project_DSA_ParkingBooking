package parkingbookingsystem;

import dsa.ParkingGraph;
import dsa.ParkingGraph.Cell;
import dsa.ParkingGraph.Lane;
import dsa.Pathfinder;
import dsa.Pathfinder.SearchResult;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Point;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutionException;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSlider;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;

public final class RouteDemoFrame extends JFrame {
    private static final int COLUMNS = 17;
    private static final int ROWS = 11;
    private static final int START = vertex(0, 5);
    private static final int[] DESTINATIONS = {vertex(16, 2), vertex(16, 5), vertex(16, 8)};
    private final ParkingGraph graph = buildGraph();
    private final RoutePanel map = new RoutePanel();
    private final JComboBox<String> target = new JComboBox<>(new String[]{"Ô A", "Ô B", "Ô C"});
    private final JButton run = new JButton("So sánh đường đi");
    private final JComboBox<String> view = new JComboBox<>(new String[]{"A*", "Dijkstra"});
    private final JSlider step = new JSlider(0, 0, 0);
    private final JLabel progress = new JLabel("0 / 0");
    private final JLabel status = new JLabel("Chọn ô đỗ rồi chạy. Xám: tường · Xanh nhạt: đã duyệt · Xanh đậm: đường đi");
    private Comparison result;

    private record Comparison(SearchResult aStar, SearchResult dijkstra) {}

    public RouteDemoFrame() {
        super("Mô phỏng tìm đường trong bãi đỗ");
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        var controls = new JPanel();
        controls.add(target);
        controls.add(run);
        controls.add(view);
        controls.add(new JLabel("Bước duyệt"));
        controls.add(step);
        controls.add(progress);
        add(controls, BorderLayout.NORTH);
        add(map, BorderLayout.CENTER);
        add(status, BorderLayout.SOUTH);
        run.addActionListener(event -> compare());
        view.addActionListener(event -> resetSteps());
        step.addChangeListener(event -> {
            progress.setText(step.getValue() + " / " + step.getMaximum());
            map.repaint();
        });
        target.addActionListener(event -> {
            result = null;
            status.setText("Đã đổi ô đỗ. Chạy lại để xem kết quả.");
            resetSteps();
        });
        resetSteps();
        pack();
        setLocationByPlatform(true);
    }

    private void compare() {
        int goal = DESTINATIONS[target.getSelectedIndex()];
        run.setEnabled(false);
        target.setEnabled(false);
        result = null;
        status.setText("Đang tìm đường...");
        resetSteps();
        new SwingWorker<Comparison, Void>() {
            @Override
            protected Comparison doInBackground() {
                return new Comparison(Pathfinder.aStar(graph, START, goal),
                        Pathfinder.dijkstra(graph, START, goal));
            }

            @Override
            protected void done() {
                try {
                    result = get();
                    String cost = result.aStar().route().map(route -> Long.toString(route.cost()))
                            .orElse("không đến được");
                    status.setText("Chi phí " + cost + "  |  A* duyệt " + result.aStar().expanded().size()
                            + " nút  |  Dijkstra duyệt " + result.dijkstra().expanded().size() + " nút");
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    status.setText("Đã ngắt tìm đường.");
                } catch (ExecutionException exception) {
                    status.setText("Lỗi khi tìm đường: " + exception.getCause().getMessage());
                } finally {
                    target.setEnabled(true);
                    run.setEnabled(true);
                    resetSteps();
                }
            }
        }.execute();
    }

    private SearchResult selectedResult() {
        if (result == null) return null;
        return view.getSelectedIndex() == 0 ? result.aStar() : result.dijkstra();
    }

    private void resetSteps() {
        SearchResult selected = selectedResult();
        int count = selected == null ? 0 : selected.expanded().size();
        step.setMaximum(count);
        step.setValue(count);
        step.setEnabled(count > 0);
        map.repaint();
    }

    private final class RoutePanel extends JPanel {
        RoutePanel() {
            setPreferredSize(new Dimension(700, 460));
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            int side = Math.min(getWidth() / COLUMNS, getHeight() / ROWS);
            int goal = DESTINATIONS[target.getSelectedIndex()];
            SearchResult selected = selectedResult();
            Set<Integer> expanded = selected == null ? Set.of()
                    : new HashSet<>(selected.expanded().subList(0, step.getValue()));
            List<Integer> path = selected == null || step.getValue() < step.getMaximum() ? List.of()
                    : selected.route().map(Pathfinder.Route::vertices).orElse(List.of());

            for (int vertex = 0; vertex < graph.size(); vertex++) {
                Cell cell = graph.cell(vertex);
                graphics.setColor(wall(cell.column(), cell.row()) ? Color.DARK_GRAY
                        : expanded.contains(vertex) ? new Color(190, 222, 246) : Color.WHITE);
                graphics.fillRect(cell.column() * side, cell.row() * side, side, side);
                graphics.setColor(Color.LIGHT_GRAY);
                graphics.drawRect(cell.column() * side, cell.row() * side, side, side);
            }
            graphics.setColor(new Color(20, 90, 155));
            for (int index = 1; index < path.size(); index++) {
                Point from = center(path.get(index - 1), side);
                Point to = center(path.get(index), side);
                graphics.drawLine(from.x, from.y, to.x, to.y);
                graphics.fillOval(to.x - 3, to.y - 3, 7, 7);
            }
            graphics.setColor(Color.BLACK);
            Point entrance = center(START, side);
            Point destination = center(goal, side);
            graphics.drawString("Vào", entrance.x - 12, entrance.y - 5);
            graphics.drawString("Đỗ", destination.x - 8, destination.y - 5);
        }

        private Point center(int vertex, int side) {
            Cell cell = graph.cell(vertex);
            return new Point(cell.column() * side + side / 2, cell.row() * side + side / 2);
        }
    }

    private static ParkingGraph buildGraph() {
        var cells = new ArrayList<Cell>();
        var lanes = new ArrayList<Lane>();
        int[][] directions = {{1, 0}, {0, -1}, {0, 1}, {-1, 0}};
        for (int row = 0; row < ROWS; row++) {
            for (int column = 0; column < COLUMNS; column++) {
                cells.add(new Cell(column, row));
                if (wall(column, row)) continue;
                for (int[] direction : directions) {
                    int x = column + direction[0];
                    int y = row + direction[1];
                    if (x < 0 || y < 0 || x >= COLUMNS || y >= ROWS || wall(x, y)) continue;
                    int cost = row == 5 && y == 5 ? 3 : 1;
                    boolean blocked = row == 5 && y == 5 && x < column;
                    lanes.add(new Lane(vertex(column, row), vertex(x, y), cost, blocked));
                }
            }
        }
        return new ParkingGraph(cells, lanes);
    }

    private static boolean wall(int column, int row) {
        return (column == 5 && row < 8 && row != 3) || (column == 11 && row > 2 && row != 7);
    }

    private static int vertex(int column, int row) {
        return row * COLUMNS + column;
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new RouteDemoFrame().setVisible(true));
    }
}
