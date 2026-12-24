package parkingbookingsystem;

import java.awt.Color;
import java.awt.Font;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JTable;
import javax.swing.JTextField;

final class UITheme {
    private static final Color PRIMARY = new Color(37, 99, 235);
    private static final Color TEXT_PRIMARY = new Color(31, 41, 55);
    private static final Color BORDER = new Color(229, 231, 235);
    private static final Color SELECTION = new Color(219, 234, 254);
    private static final Font BODY_FONT = new Font("Segoe UI", Font.PLAIN, 14);
    private static final Font BUTTON_FONT = BODY_FONT.deriveFont(Font.BOLD);

    private UITheme() {}

    static void stylePrimaryButton(JButton button) {
        button.setBackground(PRIMARY);
        button.setForeground(Color.WHITE);
        button.setFont(BUTTON_FONT);
        button.setFocusPainted(false);
        button.setBorder(BorderFactory.createEmptyBorder(10, 18, 10, 18));
        button.setOpaque(true);
    }

    static void styleTextField(JTextField textField) {
        textField.setFont(BODY_FONT);
        textField.setForeground(TEXT_PRIMARY);
        textField.setBackground(Color.WHITE);
        textField.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER),
                BorderFactory.createEmptyBorder(8, 10, 8, 10)));
    }

    static void styleTable(JTable table) {
        table.setFont(BODY_FONT);
        table.setForeground(TEXT_PRIMARY);
        table.setSelectionBackground(SELECTION);
        table.setRowHeight(26);
        table.getTableHeader().setFont(BUTTON_FONT);
    }
}
