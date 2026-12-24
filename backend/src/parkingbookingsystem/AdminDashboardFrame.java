package parkingbookingsystem;

import java.awt.BorderLayout;
import javax.swing.*;
import service.AuthService;
import service.ParkingManagerService;

final class AdminDashboardFrame extends JFrame {
    private BookingsFrame bookingWindow;
    AdminDashboardFrame(AuthService.Admin admin) {
        super("Parking Booking — Quản trị — " + admin.name());
        var service = new ParkingManagerService();
        var bays = new ManageSlotsPanel(service);
        var gate = new CheckInOutPanel(service, admin.id());
        var statistics = new StatisticsPanel(service);
        var tabs = new JTabbedPane();
        tabs.addTab("Ô đỗ", bays);
        tabs.addTab("Xe vào / ra", gate);
        tabs.addTab("Doanh thu và Benchmark", statistics);
        tabs.addChangeListener(event -> {
            if (tabs.getSelectedComponent() == bays) bays.refresh();
            if (tabs.getSelectedComponent() == statistics) statistics.refresh();
        });
        var logout = new JButton("Đăng xuất");
        UITheme.stylePrimaryButton(logout);
        logout.addActionListener(event -> {
            new LoginFrame().setVisible(true);
            dispose();
        });
        var header = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.RIGHT));
        var bookings = new JButton("Quản lý booking");
        bookings.addActionListener(event -> {
            if (bookingWindow == null || !bookingWindow.isDisplayable()) bookingWindow = new BookingsFrame();
            bookingWindow.setVisible(true);
            bookingWindow.toFront();
        });
        header.add(bookings);
        header.add(logout);
        add(header, BorderLayout.NORTH);
        add(tabs);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setSize(900, 550);
        setLocationByPlatform(true);
        addWindowListener(new java.awt.event.WindowAdapter() {
            @Override public void windowClosed(java.awt.event.WindowEvent event) {
                if (bookingWindow != null) bookingWindow.dispose();
            }
            @Override public void windowOpened(java.awt.event.WindowEvent event) {
                bays.refresh();
            }
        });
    }
}
