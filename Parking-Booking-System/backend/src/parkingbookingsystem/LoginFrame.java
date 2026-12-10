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
    private final JButton login = new JButton("\u0110\u0103ng nh\u1eadp");
    private final JButton register = new JButton("T\u1ea1o t\u00e0i kho\u1ea3n");
    private final JLabel status = new JLabel(" ");

    public LoginFrame() {
        super("Parking Booking \u2014 \u0110\u0103ng nh\u1eadp");
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);

        var fields = new JPanel(new GridLayout(0, 2, 8, 8));
        fields.add(new JLabel("Email"));
        fields.add(email);
        fields.add(new JLabel("M\u1eadt kh\u1ea9u"));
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
        register.addActionListener(event ->
            new RegisterFrame(this, auth, email::setText).setVisible(true)
        );

        pack();
        setLocationByPlatform(true);
    }

    private void login() {
        String address = email.getText();
        char[] secret = password.getPassword();

        password.setText("");
        login.setEnabled(false);
        register.setEnabled(false);
        status.setText("\u0110ang \u0111\u0103ng nh\u1eadp\u2026");

        SwingRequest.run(this, () -> {
            try {
                return auth.loginAccount(address, secret);
            } finally {
                Arrays.fill(secret, '\0');
            }
        }, session -> {
            if (session.isEmpty()) {
                status.setText(
                    "Th\u00f4ng tin \u0111\u0103ng nh\u1eadp kh\u00f4ng h\u1ee3p l\u1ec7."
                );
                return;
            }

            AuthService.Session account = session.orElseThrow();

            if (account instanceof AuthService.Admin admin) {
                new AdminDashboardFrame(admin).setVisible(true);
            } else if (account instanceof AuthService.Customer customer) {
                new UserDashboardFrame(customer).setVisible(true);
            }

            dispose();
        }, () -> {
            login.setEnabled(true);
            register.setEnabled(true);

            if ("\u0110ang \u0111\u0103ng nh\u1eadp\u2026".equals(status.getText())) {
                status.setText(" ");
            }
        });
    }
}