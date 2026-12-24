package parkingbookingsystem;

import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.util.List;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import model.ParkingBay;
import service.ParkingManagerService;

final class ManageSlotsPanel extends JPanel {
    private final ParkingManagerService service;
    private List<ParkingBay> bays = List.of();
    private final DefaultTableModel rows = new DefaultTableModel(
            new String[]{"Bãi", "Ô", "Cỡ", "Loại", "Trạng thái", "Tầng", "Khu", "Cách lối ra (m)"}, 0) {
        @Override public boolean isCellEditable(int row, int col) { return false; }
    };
    private final JTable table = new JTable(rows);
    private final JPanel actions = new JPanel();

    ManageSlotsPanel(ParkingManagerService service) {
        super(new BorderLayout());
        this.service = service;
        UITheme.styleTable(table);
        add(new JScrollPane(table));
        add(actions, BorderLayout.SOUTH);
        button("Tải lại", this::refresh);
        button("Thêm", () -> edit(null));
        button("Sửa / bảo trì", () -> {
            var bay = selected();
            if (bay != null) edit(bay);
        });
        button("Xóa", () -> {
            var bay = selected();
            if (bay != null && JOptionPane.showConfirmDialog(this, "Xóa ô " + bay.getBayNumber() + "?",
                    "Xóa ô", JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION) {
                run(() -> {
                    service.deleteBay(bay);
                    return service.getAdminBays();
                });
            }
        });
    }

    private void button(String label, Runnable action) {
        var button = new JButton(label);
        UITheme.stylePrimaryButton(button);
        button.addActionListener(event -> action.run());
        actions.add(button);
    }

    private ParkingBay selected() {
        int selected = table.getSelectedRow();
        if (selected < 0) {
            JOptionPane.showMessageDialog(this, "Hãy chọn một ô trong bảng.");
            return null;
        }
        return bays.get(table.convertRowIndexToModel(selected));
    }

    private void edit(ParkingBay original) {
        var lot = new JTextField(original == null ? "" : Integer.toString(original.getLotId()));
        var number = new JTextField(original == null ? "" : original.getBayNumber());
        lot.setEditable(original == null);
        number.setEditable(original == null);
        var size = new JComboBox<>(new String[]{"SMALL", "MEDIUM", "LARGE"});
        var type = new JComboBox<>(new String[]{"STANDARD", "VIP", "EV_CHARGING", "DISABLED"});
        var maintenance = new JCheckBox("Bảo trì");
        if (original != null) {
            size.setSelectedItem(original.getBaySize());
            type.setSelectedItem(original.getBayType());
            maintenance.setSelected("MAINTENANCE".equals(original.getBayStatus()));
        }
        var form = new JPanel(new GridLayout(0, 2, 8, 8));
        form.add(new JLabel("Mã bãi"));
        form.add(lot);
        form.add(new JLabel("Mã ô"));
        form.add(number);
        form.add(new JLabel("Kích thước"));
        form.add(size);
        form.add(new JLabel("Loại"));
        form.add(type);
        form.add(new JLabel("Trạng thái"));
        form.add(maintenance);
        if (JOptionPane.showConfirmDialog(this, form, "Thông tin ô", JOptionPane.OK_CANCEL_OPTION)
                != JOptionPane.OK_OPTION) return;
        String lotId = lot.getText();
        String bayNumber = number.getText();
        String baySize = (String) size.getSelectedItem();
        String bayType = (String) type.getSelectedItem();
        String status = maintenance.isSelected() ? "MAINTENANCE" : "AVAILABLE";
        run(() -> {
            var bay = new ParkingBay(ParkingManagerService.positiveId(lotId), bayNumber, status, baySize, bayType);
            service.saveBay(bay, original == null);
            return service.getAdminBays();
        });
    }

    void refresh() {
        if (actions.getComponent(0).isEnabled()) run(service::getAdminBays);
    }

    private void run(java.util.concurrent.Callable<List<ParkingBay>> request) {
        for (var button : actions.getComponents()) button.setEnabled(false);
        SwingRequest.run(this, request, result -> {
            bays = result;
            rows.setRowCount(0);
            for (var bay : bays) {
                rows.addRow(new Object[]{bay.getLotId(), bay.getBayNumber(), bay.getBaySize(), bay.getBayType(),
                        bay.getBayStatus(), bay.getLevelNo(), bay.getZoneCode(), bay.getDistanceToExitM()});
            }
        }, () -> {
            for (var button : actions.getComponents()) button.setEnabled(true);
        });
    }
}
