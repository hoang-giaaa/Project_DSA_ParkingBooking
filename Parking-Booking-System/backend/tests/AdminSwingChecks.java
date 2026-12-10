import java.awt.Component;
import java.awt.Container;
import java.awt.Window;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import javax.imageio.ImageIO;
import javax.swing.*;
import parkingbookingsystem.LoginFrame;

final class AdminSwingChecks {
    private AdminSwingChecks() {}

    static void run(String email, char[] password) throws Exception {
        var dashboard = new AtomicReference<JFrame>();
        var login = new AtomicReference<LoginFrame>();
        try {
            SwingUtilities.invokeAndWait(() -> {
                var frame = new LoginFrame();
                login.set(frame);
                find(frame, JTextField.class).setText(email);
                find(frame, JPasswordField.class).setText(new String(password));
                frame.setVisible(true);
                frame.getRootPane().getDefaultButton().doClick(0);
            });
            await(() -> {
                for (Window window : Window.getWindows()) {
                    if (window instanceof JFrame frame && frame.isShowing()
                            && frame.getTitle().startsWith("Parking Booking — Quản trị")) {
                        dashboard.set(frame);
                        var table = find(find(frame, JTabbedPane.class).getSelectedComponent(), JTable.class);
                        return table != null && table.getRowCount() > 0;
                    }
                }
                return false;
            });
            var frame = dashboard.get();
            var tabs = new AtomicReference<JTabbedPane>();
            SwingUtilities.invokeAndWait(() -> tabs.set(find(frame, JTabbedPane.class)));
            capture(frame, "01-o-do.png");
            SwingUtilities.invokeAndWait(() -> tabs.get().setSelectedIndex(1));
            capture(frame, "02-xe-vao-ra.png");
            SwingUtilities.invokeAndWait(() -> tabs.get().setSelectedIndex(2));
            await(() -> {
                var table = find(tabs.get().getSelectedComponent(), JTable.class);
                return table != null && table.getRowCount() > 0;
            });
            capture(frame, "03-doanh-thu.png");
        } finally {
            SwingUtilities.invokeAndWait(() -> {
                if (dashboard.get() != null) dashboard.get().dispose();
                if (login.get() != null) login.get().dispose();
            });
        }
        System.out.println("Admin Swing login, bays, gate and revenue tabs passed.");
    }

    private static void await(java.util.function.BooleanSupplier condition) throws Exception {
        long end = System.nanoTime() + TimeUnit.SECONDS.toNanos(20);
        while (System.nanoTime() < end) {
            var ready = new java.util.concurrent.atomic.AtomicBoolean();
            SwingUtilities.invokeAndWait(() -> ready.set(condition.getAsBoolean()));
            if (ready.get()) return;
            Thread.sleep(50);
        }
        throw new AssertionError("Timed out waiting for admin Swing UI");
    }

    private static void capture(JFrame frame, String file) throws Exception {
        String destination = System.getProperty("parking.adminScreenshots");
        if (destination == null) return;
        var panel = frame.getRootPane();
        var image = new AtomicReference<BufferedImage>();
        SwingUtilities.invokeAndWait(() -> {
            var snapshot = new BufferedImage(panel.getWidth(), panel.getHeight(), BufferedImage.TYPE_INT_RGB);
            var graphics = snapshot.createGraphics();
            try {
                panel.printAll(graphics);
            } finally {
                graphics.dispose();
            }
            image.set(snapshot);
        });
        ImageIO.write(image.get(), "png", Files.createDirectories(Path.of(destination)).resolve(file).toFile());
    }

    private static <T extends Component> T find(Component component, Class<T> type) {
        if (type.isInstance(component)) return type.cast(component);
        if (component instanceof Container container) {
            for (Component child : container.getComponents()) {
                T found = find(child, type);
                if (found != null) return found;
            }
        }
        return null;
    }
}
