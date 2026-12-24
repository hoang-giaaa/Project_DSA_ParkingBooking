package parkingbookingsystem;

import benchmark.PerformanceBenchmark;
import dao.ParkingOperationsDAO.Revenue;
import java.awt.BorderLayout;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import service.ParkingManagerService;

final class StatisticsPanel extends JPanel {
    private final ParkingManagerService service;
    private final JButton reload = new JButton("Tải doanh thu");
    private final JButton benchmark = new JButton("Chạy Benchmark");
    private final JComboBox<String> sort = new JComboBox<>(new String[]{"MergeSort", "QuickSort"});
    private final JCheckBox full = new JCheckBox("Đo đủ SelectionSort");
    private final JLabel revenue = new JLabel(" ");
    private final JLabel status = new JLabel(" ");
    private final DefaultTableModel rows = new DefaultTableModel(
            new String[]{"Mã vé", "Mã bãi", "Ô", "Biển số", "Giờ ra", "Phí"}, 0) {
        @Override public boolean isCellEditable(int row, int col) { return false; }
    };

    StatisticsPanel(ParkingManagerService service) {
        super(new BorderLayout(8, 8));
        this.service = service;
        var table = new JTable(rows);
        UITheme.styleTable(table);
        var buttons = new JPanel();
        for (var button : new JButton[]{reload, benchmark}) UITheme.stylePrimaryButton(button);
        buttons.add(sort);
        buttons.add(reload);
        buttons.add(full);
        buttons.add(benchmark);
        buttons.add(revenue);
        add(buttons, BorderLayout.NORTH);
        add(new JScrollPane(table));
        add(status, BorderLayout.SOUTH);
        reload.addActionListener(event -> refresh());
        sort.addActionListener(event -> refresh());
        benchmark.addActionListener(event -> benchmark());
    }

    void refresh() {
        if (!reload.isEnabled()) return;
        boolean quick = sort.getSelectedIndex() == 1;
        reload.setEnabled(false);
        sort.setEnabled(false);
        SwingRequest.run(this, () -> service.getRevenue(quick), result -> {
            rows.setRowCount(0);
            BigDecimal total = BigDecimal.ZERO;
            for (Revenue row : result) {
                rows.addRow(new Object[]{row.ticket(), row.lot(), row.bay(), row.plate(), row.exit(), row.fee()});
                total = total.add(row.fee());
            }
            revenue.setText("Tổng phí " + total.toPlainString());
        }, () -> {
            reload.setEnabled(true);
            sort.setEnabled(true);
        });
    }

    private void benchmark() {
        boolean fullSort = full.isSelected();
        benchmark.setEnabled(false);
        full.setEnabled(false);
        status.setText("Đang đo hiệu năng…");
        SwingRequest.run(this, () -> {
            Path directory = Files.createTempDirectory(Files.createDirectories(Path.of("bin")), "admin-benchmark-");
            Path offPeak = directory.resolve("off-peak.csv");
            Path peak = directory.resolve("peak.csv");
            Path results = directory.resolve("results.csv");
            generate(offPeak, "off-peak");
            generate(peak, "peak");
            String[] args = {offPeak.toString(), peak.toString(), results.toString()};
            if (fullSort) args = new String[]{args[0], args[1], args[2], "--full-sort"};
            PerformanceBenchmark.main(args);
            return results;
        }, results -> status.setText("Kết quả " + results), () -> {
            if ("Đang đo hiệu năng…".equals(status.getText())) status.setText("Benchmark chưa hoàn tất.");
            benchmark.setEnabled(true);
            full.setEnabled(true);
        });
    }

    private static void generate(Path destination, String profile) throws Exception {
        try {
            String executable = System.getenv("PARKING_PYTHON");
            if (executable == null || executable.isBlank()) {
                Path local = Path.of(".venv", "Scripts", "python.exe");
                executable = Files.isRegularFile(local) ? local.toString() : "python";
            }
            var python = new ProcessBuilder(executable, "backend/benchmark/generate_benchmark_requests.py",
                    destination.toString(), "--profile", profile, "--seed", "42").inheritIO().start();
            if (python.waitFor() != 0) {
                throw new IllegalArgumentException("Không tạo được CSV cho kịch bản " + profile + ".");
            }
        } catch (java.io.IOException exception) {
            throw new IllegalArgumentException("Cần Python 3 trên PATH để tạo dữ liệu benchmark.", exception);
        }
    }
}
