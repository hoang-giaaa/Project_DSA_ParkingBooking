package parkingbookingsystem;

import java.awt.BorderLayout;
import java.awt.GridLayout;
import javax.swing.*;
import service.ParkingManagerService;

final class CheckInOutPanel extends JPanel {
    private final JTextField lot = new JTextField(12);
    private final JTextField bay = new JTextField(12);
    private final JTextField plate = new JTextField(12);
    private final JTextField booking = new JTextField(12);
    private final JTextField ticket = new JTextField(12);
    private final JButton in = new JButton("Check-in");
    private final JButton out = new JButton("Check-out");
    private final JLabel status = new JLabel(" ");

    CheckInOutPanel(ParkingManagerService service, int staff) {
        super(new BorderLayout(10, 10));
        var form = new JPanel(new GridLayout(0, 2, 10, 10));
        field(form, "Mã bãi khi vào", lot);
        field(form, "Mã ô khi vào", bay);
        field(form, "Biển số xe", plate);
        field(form, "Mã đặt chỗ khi vào (nếu có)", booking);
        field(form, "Mã vé khi ra (hoặc dùng biển số)", ticket);
        for (var button : new JButton[]{in, out}) {
            UITheme.stylePrimaryButton(button);
            form.add(button);
        }
        form.add(status);
        form.setBorder(BorderFactory.createEmptyBorder(18, 18, 18, 18));
        add(form, BorderLayout.NORTH);
        in.addActionListener(event -> {
            String lotId = lot.getText(), number = bay.getText(), license = plate.getText(), reservation = booking.getText();
            submit(() -> "Mã vé " + service.checkIn(lotId, number, license, reservation, staff));
        });
        out.addActionListener(event -> {
            String license = plate.getText(), code = ticket.getText();
            submit(() -> "Phí gửi xe " + service.checkOut(license, code).toPlainString());
        });
    }

    private void submit(java.util.concurrent.Callable<String> request) {
        in.setEnabled(false);
        out.setEnabled(false);
        status.setText("Đang xử lý…");
        SwingRequest.run(this, request, status::setText, () -> {
            in.setEnabled(true);
            out.setEnabled(true);
            if ("Đang xử lý…".equals(status.getText())) status.setText(" ");
        });
    }

    private static void field(JPanel form, String label, JTextField input) {
        form.add(new JLabel(label));
        UITheme.styleTextField(input);
        form.add(input);
    }
}
