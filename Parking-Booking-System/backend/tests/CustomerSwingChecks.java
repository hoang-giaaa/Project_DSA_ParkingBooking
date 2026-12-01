import java.awt.Component;
import java.awt.Container;
import java.awt.Window;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;
import javax.swing.*;
import parkingbookingsystem.LoginFrame;
import parkingbookingsystem.UserDashboardFrame;

final class CustomerSwingChecks {
    private CustomerSwingChecks() {}

    static void run(String email, char[] password, LocalDate day) throws Exception {
        try {
            SwingUtilities.invokeAndWait(() -> {
                var login = new LoginFrame();
                first(login, JTextField.class).setText(email);
                first(login, JPasswordField.class).setText(new String(password));
                login.setVisible(true);
                button(login, "Đăng nhập").doClick(0);
            });
            await("dashboard load", () -> {
                var dashboard = dashboard();
                return dashboard != null && button(dashboard, "Xem sơ đồ").isEnabled() && combos(dashboard).get(0).getItemCount() > 0;
            });
            SwingUtilities.invokeAndWait(() -> {
                var dashboard = dashboard();
                first(dashboard, JTextField.class).setText("DSA Central");
                button(dashboard, "Tìm bãi").doClick(0);
            });
            await("Trie search", () -> combos(dashboard()).get(0).getItemCount() == 1
                    && "DSA Central".equals(combos(dashboard()).get(0).getSelectedItem().toString()));
            SwingUtilities.invokeAndWait(() -> {
                var dashboard = dashboard();
                var dates = components(dashboard, JTextField.class);
                dates.get(1).setText(day + " 10:00");
                dates.get(2).setText(day + " 11:00");
                button(dashboard, "Xem sơ đồ").doClick(0);
            });
            await("heap recommendation", () -> button(dashboard(), "Đặt ô đã chọn").isEnabled());
            SwingUtilities.invokeAndWait(() -> button(dashboard(), "Đặt ô đã chọn").doClick(0));
            await("new reservation in history", () -> {
                var history = first(dashboard(), JTable.class).getModel();
                return history.getRowCount() == 2 && "PENDING".equals(history.getValueAt(0, 6));
            });
            SwingUtilities.invokeAndWait(() -> {
                var dashboard = dashboard();
                first(dashboard, JTabbedPane.class).setSelectedIndex(1);
                first(dashboard, JTable.class).setRowSelectionInterval(0, 0);
                // The confirmation is modal, so post the action and wait from the test thread.
                SwingUtilities.invokeLater(() -> button(dashboard, "Hủy lượt đã chọn").doClick(0));
            });
            await("cancel confirmation", () -> {
                for (Window window : Window.getWindows()) {
                    if (!(window instanceof JDialog dialog) || !dialog.isShowing()) continue;
                    var options = components(dialog, JOptionPane.class);
                    if (options.isEmpty()) continue;
                    options.get(0).setValue(JOptionPane.YES_OPTION);
                    return true;
                }
                return false;
            });
            await("cancelled reservation in history", () -> "CANCELLED".equals(
                    first(dashboard(), JTable.class).getModel().getValueAt(0, 6)));
            System.out.println("Swing buttons: login, Trie search, bay preview, reserve, history and cancel passed.");
        } finally {
            SwingUtilities.invokeAndWait(() -> {
                for (Window window : Window.getWindows()) window.dispose();
            });
        }
    }

    private static void await(String description, BooleanSupplier condition) throws Exception {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(15);
        var passed = new boolean[1];
        do {
            SwingUtilities.invokeAndWait(() -> passed[0] = condition.getAsBoolean());
            if (passed[0]) return;
            Thread.sleep(50);
        } while (System.nanoTime() < deadline);
        throw new AssertionError("Swing check timed out: " + description);
    }

    private static UserDashboardFrame dashboard() {
        for (Window window : Window.getWindows()) {
            if (window instanceof UserDashboardFrame dashboard && dashboard.isShowing()) return dashboard;
        }
        return null;
    }

    private static List<JComboBox<?>> combos(Container root) {
        var fields = new ArrayList<JComboBox<?>>();
        for (var item : components(root, JComboBox.class)) fields.add(item);
        return fields;
    }

    private static JButton button(Container root, String text) {
        return components(root, JButton.class).stream().filter(button -> text.equals(button.getText()))
                .findFirst().orElseThrow();
    }

    private static <T extends Component> T first(Container root, Class<T> type) {
        return components(root, type).get(0);
    }

    private static <T extends Component> List<T> components(Container root, Class<T> type) {
        var matches = new ArrayList<T>();
        for (Component child : root.getComponents()) {
            if (type.isInstance(child)) matches.add(type.cast(child));
            if (child instanceof Container branch) matches.addAll(components(branch, type));
        }
        return matches;
    }
}
