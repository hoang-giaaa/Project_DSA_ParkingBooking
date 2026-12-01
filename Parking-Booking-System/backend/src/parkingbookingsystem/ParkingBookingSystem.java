package parkingbookingsystem;

import javax.swing.SwingUtilities;

public class ParkingBookingSystem {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            if (args.length == 1 && "--customer".equals(args[0])) {
                new LoginFrame().setVisible(true);
            } else {
                new BookingsFrame().setVisible(true);
            }
        });
    }
}
