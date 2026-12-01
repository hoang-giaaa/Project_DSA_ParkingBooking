package parkingbookingsystem;

import dao.VehicleDAO;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.GridLayout;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.Callable;
import java.util.function.Consumer;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import model.Booking;
import model.Vehicle;
import service.AuthService.Customer;
import service.BookingService;
import service.ParkingManagerService;

public final class UserDashboardFrame extends JFrame {
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm")
            .withResolverStyle(java.time.format.ResolverStyle.STRICT);

    private record Choice(int id, String label) {
        @Override public String toString() { return label; }
    }

    private record Query(int lotId, int vehicleId, LocalDateTime start, LocalDateTime end) {}

    private final Customer customer;
    private final BookingService bookings = new BookingService();
    private final ParkingManagerService lots = new ParkingManagerService();
    private final VehicleDAO vehicles = new VehicleDAO();
    private final JTextField prefix = new JTextField();
    private final JComboBox<Choice> lot = new JComboBox<>();
    private final JComboBox<Choice> vehicle = new JComboBox<>();
    private final JTextField start = new JTextField();
    private final JTextField end = new JTextField();
    private final JPanel map = new JPanel(new GridLayout(0, 5, 6, 6));
    private final JLabel status = new JLabel(" ");
    private final JButton search = new JButton("Tìm bãi");
    private final JButton addVehicle = new JButton("Thêm xe");
    private final JButton preview = new JButton("Xem sơ đồ");
    private final JButton reserve = new JButton("Đặt ô đã chọn");
    private final JButton cancel = new JButton("Hủy lượt đã chọn");
    private final JButton reload = new JButton("Tải lịch sử");
    private final DefaultTableModel historyModel = new DefaultTableModel(
            new Object[]{"Mã", "Bãi", "Ô", "Bắt đầu", "Kết thúc", "Phí", "Trạng thái"}, 0);
    private final JTable history = new JTable(historyModel);
    private Query displayedQuery;
    private String selectedBay;
    private boolean busy;

    public UserDashboardFrame(Customer customer) {
        super("Parking Booking — " + customer.name());
        this.customer = customer;
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        var nextHour = LocalDateTime.now().plusHours(1).withMinute(0).withSecond(0).withNano(0);
        start.setText(DATE.format(nextHour));
        end.setText(DATE.format(nextHour.plusHours(1)));
        history.setDefaultEditor(Object.class, null);
        history.setAutoCreateRowSorter(true);
        history.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        var form = new JPanel(new GridLayout(0, 3, 8, 6));
        form.add(new JLabel("Tên bãi hoặc địa chỉ"));
        form.add(prefix);
        form.add(search);
        form.add(new JLabel("Bãi đỗ"));
        form.add(lot);
        form.add(new JLabel());
        form.add(new JLabel("Xe của bạn"));
        form.add(vehicle);
        form.add(addVehicle);
        form.add(new JLabel("Bắt đầu (yyyy-MM-dd HH:mm)"));
        form.add(start);
        form.add(preview);
        form.add(new JLabel("Kết thúc (yyyy-MM-dd HH:mm)"));
        form.add(end);
        form.add(reserve);

        var mapTab = new JPanel(new BorderLayout());
        mapTab.add(new JLabel("Xanh: trống · Vàng: trùng lịch · Đỏ: đang có xe · Xám: bảo trì/không phù hợp · Viền xanh dương: gợi ý"),
                BorderLayout.NORTH);
        var mapContent = new JPanel(new BorderLayout());
        mapContent.add(map, BorderLayout.NORTH);
        mapTab.add(new JScrollPane(mapContent), BorderLayout.CENTER);
        var historyTab = new JPanel(new BorderLayout());
        var historyActions = new JPanel();
        historyActions.add(reload);
        historyActions.add(cancel);
        historyTab.add(historyActions, BorderLayout.NORTH);
        historyTab.add(new JScrollPane(history), BorderLayout.CENTER);
        var tabs = new JTabbedPane();
        tabs.addTab("Sơ đồ ô đỗ", mapTab);
        tabs.addTab("Lịch sử của tôi", historyTab);

        var footer = new JPanel(new BorderLayout());
        var logout = new JButton("Đăng xuất");
        logout.addActionListener(event -> {
            if (busy) return;
            dispose();
            new LoginFrame().setVisible(true);
        });
        footer.add(status, BorderLayout.CENTER);
        footer.add(logout, BorderLayout.EAST);
        var content = new JPanel(new BorderLayout(0, 10));
        content.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        content.add(form, BorderLayout.NORTH);
        content.add(tabs, BorderLayout.CENTER);
        content.add(footer, BorderLayout.SOUTH);
        setContentPane(content);
        setSize(1000, 620);
        setLocationByPlatform(true);

        search.addActionListener(event -> searchLots());
        prefix.addActionListener(event -> searchLots());
        addVehicle.addActionListener(event -> registerVehicle());
        preview.addActionListener(event -> showPreview());
        reserve.addActionListener(event -> reserve());
        reload.addActionListener(event -> reloadHistory());
        cancel.addActionListener(event -> cancel());
        SwingUtilities.invokeLater(this::loadDashboard);
    }

    private void loadDashboard() {
        if (!isDisplayable()) return;
        request(() -> {
            var choices = lots.getLotsSortedByName().stream()
                    .map(item -> new Choice(item.getLotId(), item.getLotName())).toList();
            return new DashboardData(choices, vehicleChoices(), bookings.customerHistory(customer.id()));
        }, result -> {
            setChoices(lot, result.lots());
            setChoices(vehicle, result.vehicles());
            showHistory(result.history());
            status.setText(result.vehicles().isEmpty() ? "Thêm xe để bắt đầu đặt chỗ." : "Chọn bãi, xe và khung giờ.");
        });
    }

    private record DashboardData(List<Choice> lots, List<Choice> vehicles, List<Booking> history) {}

    private void searchLots() {
        String text = prefix.getText();
        request(() -> lots.suggestLots(text, 30).stream()
                        .map(item -> new Choice(item.getLotId(), item.getLotName())).toList(),
                results -> {
                    setChoices(lot, results);
                    clearMap();
                    status.setText(results.isEmpty() ? "Không tìm thấy bãi." : "Chọn bãi để xem sơ đồ.");
                });
    }

    private List<Choice> vehicleChoices() throws SQLException {
        return vehicles.getVehiclesByUserId(customer.id()).stream()
                .map(item -> new Choice(item.getVehicleID(), item.getLicensePlate() + " · " + item.getVehicleSize()))
                .toList();
    }

    private void registerVehicle() {
        var plate = new JTextField(16);
        var make = new JTextField(16);
        var model = new JTextField(16);
        var size = new JComboBox<>(new String[]{"MOTORBIKE", "CAR", "SUV", "VAN"});
        var fields = new JPanel(new GridLayout(0, 2, 8, 6));
        fields.add(new JLabel("Biển số"));
        fields.add(plate);
        fields.add(new JLabel("Hãng xe"));
        fields.add(make);
        fields.add(new JLabel("Mẫu xe"));
        fields.add(model);
        fields.add(new JLabel("Loại xe"));
        fields.add(size);
        if (JOptionPane.showConfirmDialog(this, fields, "Thêm xe", JOptionPane.OK_CANCEL_OPTION)
                != JOptionPane.OK_OPTION) return;
        String license = plate.getText().strip().toUpperCase(Locale.ROOT);
        if (!license.matches("[A-Z0-9][A-Z0-9.-]{0,19}")) {
            status.setText("Biển số cần từ 1 đến 20 ký tự gồm chữ, số, dấu chấm hoặc gạch ngang.");
            return;
        }
        String vehicleMake = make.getText().strip();
        String vehicleModel = model.getText().strip();
        if (vehicleMake.isEmpty() || vehicleMake.length() > 50 || vehicleModel.isEmpty() || vehicleModel.length() > 50) {
            status.setText("Hãng xe và mẫu xe cần từ 1 đến 50 ký tự.");
            return;
        }
        String vehicleSize = (String) size.getSelectedItem();
        request(() -> {
            try {
                int id = vehicles.insertVehicle(new Vehicle(0, license, vehicleMake, vehicleModel, null,
                        vehicleSize, customer.id()));
                if (id <= 0) throw new SQLException("Vehicle ID missing");
                return new Choice(id, license + " · " + vehicleSize);
            } catch (SQLException exception) {
                if (exception.getErrorCode() == 1062) throw new IllegalArgumentException("Biển số đã được đăng ký.");
                throw exception;
            }
        }, added -> {
            vehicle.addItem(added);
            vehicle.setSelectedItem(added);
            clearMap();
            status.setText("Đã thêm xe " + license + ".");
        });
    }

    private static void setChoices(JComboBox<Choice> field, List<Choice> choices) {
        field.setModel(new DefaultComboBoxModel<>(choices.toArray(Choice[]::new)));
    }

    private Query query() {
        var chosenLot = (Choice) lot.getSelectedItem();
        var chosenVehicle = (Choice) vehicle.getSelectedItem();
        if (chosenLot == null || chosenVehicle == null) {
            status.setText("Hãy chọn bãi đỗ và xe.");
            return null;
        }
        try {
            var from = LocalDateTime.parse(start.getText().strip(), DATE);
            var until = LocalDateTime.parse(end.getText().strip(), DATE);
            if (!from.isBefore(until)) {
                status.setText("Giờ kết thúc phải sau giờ bắt đầu.");
                return null;
            }
            return new Query(chosenLot.id(), chosenVehicle.id(), from, until);
        } catch (DateTimeParseException exception) {
            status.setText("Nhập ngày giờ theo định dạng yyyy-MM-dd HH:mm.");
            return null;
        }
    }

    private void showPreview() {
        Query query = query();
        if (query == null) return;
        clearMap();
        request(() -> bookings.preview(query.lotId(), query.vehicleId(),
                Timestamp.valueOf(query.start()), Timestamp.valueOf(query.end())), availability -> {
            displayedQuery = query;
            selectedBay = availability.suggestedBay().map(bay -> bay.getBayNumber()).orElse(null);
            String suggested = selectedBay;
            for (var state : availability.bays()) {
                String number = state.bay().getBayNumber();
                boolean occupied = "OCCUPIED".equals(state.bay().getBayStatus());
                var tile = new JButton(number);
                tile.setBackground(occupied ? new Color(246, 172, 164) : state.overlaps() ? new Color(250, 220, 125)
                        : state.canBook() ? new Color(175, 225, 181) : new Color(218, 220, 224));
                if (number.equals(suggested)) tile.setBorder(BorderFactory.createLineBorder(new Color(20, 88, 165), 3));
                tile.setEnabled(state.canBook());
                tile.setToolTipText(occupied ? "Đang có xe hiện tại. Khả năng đặt phụ thuộc khung giờ."
                        : state.overlaps() ? "Có lịch đặt trùng khung giờ."
                        : state.canBook() ? "Có thể đặt trong khung giờ này." : "Bảo trì hoặc không phù hợp với xe.");
                tile.addActionListener(event -> {
                    if (busy) return;
                    selectedBay = number;
                    reserve.setEnabled(true);
                    status.setText("Đã chọn ô " + number + ".");
                });
                map.add(tile);
            }
            map.revalidate();
            map.repaint();
            status.setText(suggested == null ? "Không có ô phù hợp trong khung giờ này." : "Gợi ý ô " + suggested + ".");
        });
    }

    private void reserve() {
        Query query = query();
        if (query == null) return;
        if (!query.equals(displayedQuery) || selectedBay == null) {
            status.setText("Hãy xem lại sơ đồ cho bãi, xe và khung giờ vừa chọn.");
            return;
        }
        String number = selectedBay;
        clearMap();
        request(() -> bookings.reserveForCustomer(customer.id(), query.vehicleId(), query.lotId(), number,
                Timestamp.valueOf(query.start()), Timestamp.valueOf(query.end())), booked -> {
            status.setText("Đã đặt ô " + number + ". Mã lượt đặt " + booked.getBookingID() + ".");
            SwingUtilities.invokeLater(this::reloadHistory);
        });
    }

    private void cancel() {
        int row = history.getSelectedRow();
        if (row < 0) {
            status.setText("Chọn một lượt đặt trong lịch sử.");
            return;
        }
        int id = (int) historyModel.getValueAt(history.convertRowIndexToModel(row), 0);
        if (JOptionPane.showConfirmDialog(this, "Hủy lượt đặt " + id + "?", "Xác nhận",
                JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return;
        request(() -> bookings.cancelForCustomer(customer.id(), id), cancelled -> {
            clearMap();
            status.setText(cancelled ? "Đã hủy lượt đặt " + id + "." : "Lượt đặt này không thể hủy.");
            SwingUtilities.invokeLater(this::reloadHistory);
        });
    }

    private void clearMap() {
        displayedQuery = null;
        selectedBay = null;
        reserve.setEnabled(false);
        map.removeAll();
        map.revalidate();
        map.repaint();
    }

    private void reloadHistory() {
        if (isDisplayable()) request(() -> bookings.customerHistory(customer.id()), this::showHistory);
    }

    private void showHistory(List<Booking> entries) {
        historyModel.setRowCount(0);
        for (Booking entry : entries) {
            historyModel.addRow(new Object[]{entry.getBookingID(), entry.getLotId(), entry.getBayNumber(),
                    entry.getStartTime(), entry.getEndTime(), entry.getTotalAmount(), entry.getBookingStatus()});
        }
    }

    private <T> void request(Callable<T> work, Consumer<T> success) {
        if (busy) return;
        setBusy(true);
        SwingRequest.run(this, work, success, () -> setBusy(false));
    }

    private void setBusy(boolean value) {
        busy = value;
        for (var control : new JComponent[]{search, prefix, lot, vehicle, addVehicle, start, end, preview, cancel, reload}) {
            control.setEnabled(!value);
        }
        reserve.setEnabled(!value && selectedBay != null);
    }
}
