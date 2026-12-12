package pboprojectakhir;

import pboprojectakhir.db.DatabaseConnection;
import pboprojectakhir.service.HotelService;
import pboprojectakhir.ui.RoundedButton;
import pboprojectakhir.ui.RoundedPanel;
import pboprojectakhir.ui.Theme;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

public class LoginFrame extends JFrame {
    private final JTextField txtUsername = new JTextField(18);
    private final JPasswordField txtPassword = new JPasswordField(18);

    public LoginFrame() {
        super("Login | Hotel Nusantara");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setResizable(false);

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(Theme.CANVAS_TAUPE);
        root.setBorder(new EmptyBorder(26, 30, 26, 30));

        RoundedPanel card = new RoundedPanel(24, Theme.CARD_BEIGE);
        card.setLayout(new BorderLayout());

        RoundedPanel header = new RoundedPanel(24, Theme.SIDEBAR_BROWN);
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
        header.setBorder(new EmptyBorder(20, 28, 18, 28));

        JLabel lblTitle = new JLabel(Theme.spacedUpper("HOTEL NUSANTARA"));
        lblTitle.setFont(Theme.font(Font.BOLD, 15));
        lblTitle.setForeground(Theme.TEXT_LIGHT);
        lblTitle.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel lblSub = new JLabel("Sistem Manajemen Hotel");
        lblSub.setFont(Theme.font(Font.PLAIN, 12));
        lblSub.setForeground(Theme.TEXT_MUTED);
        lblSub.setAlignmentX(Component.CENTER_ALIGNMENT);

        header.add(lblTitle);
        header.add(Box.createVerticalStrut(4));
        header.add(lblSub);

        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        form.setBorder(new EmptyBorder(22, 28, 10, 28));

        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(7, 6, 7, 6);
        c.anchor = GridBagConstraints.WEST;

        JLabel lblUser = new JLabel("Username");
        lblUser.setForeground(Theme.ESPRESSO_DARK);
        lblUser.setFont(Theme.font(Font.BOLD, 12));
        lblUser.setLabelFor(txtUsername);

        JLabel lblPass = new JLabel("Password");
        lblPass.setForeground(Theme.ESPRESSO_DARK);
        lblPass.setFont(Theme.font(Font.BOLD, 12));
        lblPass.setLabelFor(txtPassword);

        styleField(txtUsername);
        styleField(txtPassword);

        c.gridx = 0; c.gridy = 0; c.weightx = 0; c.fill = GridBagConstraints.NONE;
        form.add(lblUser, c);

        c.gridx = 1; c.weightx = 1; c.fill = GridBagConstraints.HORIZONTAL;
        form.add(txtUsername, c);

        c.gridx = 0; c.gridy = 1; c.weightx = 0; c.fill = GridBagConstraints.NONE;
        form.add(lblPass, c);

        c.gridx = 1; c.weightx = 1; c.fill = GridBagConstraints.HORIZONTAL;
        form.add(txtPassword, c);

        boolean dbOk = DatabaseConnection.testConnection();
        JLabel lblHint = new JLabel(dbOk ? "DB: MySQL Terhubung (admin / admin123)" : "Mode Offline (Demo: admin / admin123)");
        lblHint.setFont(Theme.font(Font.ITALIC, 11));
        lblHint.setForeground(dbOk ? Theme.GREEN_EMPTY : Theme.ESPRESSO_DARK);
        c.gridx = 1; c.gridy = 2;
        form.add(lblHint, c);

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 24, 14));
        footer.setOpaque(false);

        RoundedButton btnLogin = new RoundedButton("Login", Theme.SIDEBAR_BROWN, Theme.ESPRESSO_DARK, Theme.TEXT_LIGHT, 18);
        btnLogin.setPreferredSize(new Dimension(115, 36));
        btnLogin.addActionListener(e -> prosesLogin());
        footer.add(btnLogin);

        getRootPane().setDefaultButton(btnLogin);

        card.add(header, BorderLayout.NORTH);
        card.add(form, BorderLayout.CENTER);
        card.add(footer, BorderLayout.SOUTH);

        root.add(card, BorderLayout.CENTER);
        setContentPane(root);
        pack();
        setLocationRelativeTo(null);
    }

    private void styleField(JTextField field) {
        field.setFont(Theme.font(Font.PLAIN, 13));
        field.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(Theme.SEARCH_TAUPE, 1, true),
            new EmptyBorder(6, 10, 6, 10)
        ));
        field.setBackground(Theme.SURFACE_WHITE);
        field.setForeground(Theme.ESPRESSO_DARK);
    }

    private void prosesLogin() {
        String user = txtUsername.getText().trim();
        String pass = new String(txtPassword.getPassword());

        if (HotelService.autentikasi(user, pass)) {
            dispose();
            SwingUtilities.invokeLater(() -> new MainFrame(user).setVisible(true));
        } else {
            JOptionPane.showMessageDialog(
                this,
                "Username atau password salah. Periksa kembali akun Anda.",
                "Login Gagal",
                JOptionPane.ERROR_MESSAGE
            );
            txtPassword.setText("");
            txtPassword.requestFocus();
        }
    }

    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {}
        SwingUtilities.invokeLater(() -> new LoginFrame().setVisible(true));
    }
}