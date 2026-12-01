package parkingbookingsystem;

import java.awt.GridLayout;
import java.util.Arrays;
import java.util.function.Consumer;
import javax.swing.*;
import service.AuthService;

public final class RegisterFrame extends JDialog {
    public RegisterFrame(JFrame owner, AuthService auth, Consumer<String> onRegistered) {
        super(owner, "Tạo tài khoản khách hàng", true);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        var name = new JTextField(24);
        var email = new JTextField(24);
        var password = new JPasswordField(24);
        var submit = new JButton("Đăng ký");
        var fields = new JPanel(new GridLayout(0, 2, 8, 8));
        fields.setBorder(BorderFactory.createEmptyBorder(18, 18, 18, 18));
        fields.add(new JLabel("Họ tên"));
        fields.add(name);
        fields.add(new JLabel("Email"));
        fields.add(email);
        fields.add(new JLabel("Mật khẩu (12–128 ký tự)"));
        fields.add(password);
        fields.add(new JLabel());
        fields.add(submit);
        add(fields);
        getRootPane().setDefaultButton(submit);
        submit.addActionListener(event -> {
            String fullName = name.getText();
            String address = email.getText();
            char[] secret = password.getPassword();
            password.setText("");
            submit.setEnabled(false);
            setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
            SwingRequest.run(this, () -> {
                try {
                    auth.register(fullName, address, secret);
                    return address;
                } finally {
                    Arrays.fill(secret, '\0');
                }
            }, created -> {
                onRegistered.accept(created);
                JOptionPane.showMessageDialog(this, "Đã tạo tài khoản. Hãy đăng nhập.");
                dispose();
            }, () -> {
                submit.setEnabled(true);
                setDefaultCloseOperation(DISPOSE_ON_CLOSE);
            });
        });
        pack();
        setLocationRelativeTo(owner);
    }
}
