package parkingbookingsystem;

import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.util.Arrays;
import javax.swing.*;
import service.AuthService;

public final class LoginFrame extends JFrame {
    private final AuthService auth = new AuthService();
    private final JTextField email = new JTextField(24);
    private final JPasswordField password = new JPasswordField(24);
    private final JButton login = new JButton("Đăng nhập");
    private final JButton register = new JButton("Tạo tài khoản");
    private final JLabel status = new JLabel(" ");

    public LoginFrame() {
        super("Parking Booking — Đăng nhập");
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        var fields = new JPanel(new GridLayout(0, 2, 8, 8));
        fields.add(new JLabel("Email"));
        fields.add(email);
        fields.add(new JLabel("Mật khẩu"));
        fields.add(password);
        fields.add(register);
        fields.add(login);
        var content = new JPanel(new BorderLayout(0, 8));
        content.setBorder(BorderFactory.createEmptyBorder(18, 18, 18, 18));
        content.add(fields, BorderLayout.CENTER);
        content.add(status, BorderLayout.SOUTH);
        setContentPane(content);
        getRootPane().setDefaultButton(login);
        login.addActionListener(event -> login());
        register.addActionListener(event -> new RegisterFrame(this, auth, email::setText).setVisible(true));
        pack();
        setLocationByPlatform(true);
    }

    private void login() {
        String address = email.getText();
        char[] secret = password.getPassword();
        password.setText("");
        login.setEnabled(false);
        register.setEnabled(false);
        status.setText("Đang đăng nhập…");
        SwingRequest.run(this, () -> {
            try {
                return auth.loginAccount(address, secret);
            } finally {
                Arrays.fill(secret, '\0');
            }
        }, account -> {
            if (account.isEmpty()) {
                status.setText("Thông tin đăng nhập không hợp lệ.");
                return;
            }
            var session = account.orElseThrow();
            if (session instanceof AuthService.Admin admin) new AdminDashboardFrame(admin).setVisible(true);
            if (session instanceof AuthService.Customer customer) new UserDashboardFrame(customer).setVisible(true);
            dispose();
        }, () -> {
            login.setEnabled(true);
            register.setEnabled(true);
            if ("Đang đăng nhập…".equals(status.getText())) status.setText(" ");
        });
    }
}
