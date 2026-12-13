package pboprojectakhir;

import pboprojectakhir.db.DatabaseConnection;
import pboprojectakhir.model.Pengguna;
import pboprojectakhir.service.HotelService;
import pboprojectakhir.ui.RoundedButton;
import pboprojectakhir.ui.RoundedImageLabel;
import pboprojectakhir.ui.RoundedPanel;
import pboprojectakhir.ui.Theme;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

/**
 * Jendela autentikasi staf Hotel Nusantara dengan pemeriksaan koneksi MySQL asinkron.
 */
public class LoginFrame extends JFrame {
    private final JTextField txtUsername = new JTextField(22);
    private final JPasswordField txtPassword = new JPasswordField(22);
    private final JLabel lblStatusDb = new JLabel("Memeriksa koneksi MySQL...");
    private final RoundedButton btnLogin = new RoundedButton(
            "Masuk", Theme.SIDEBAR_BROWN, Theme.MOCHA_HOVER, Theme.TEXT_LIGHT, 18
    );

    public LoginFrame() {
        super("Login | Hotel Nusantara");
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setResizable(false);

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(Theme.CANVAS_TAUPE);
        root.setBorder(new EmptyBorder(26, 30, 26, 30));

        RoundedPanel card = new RoundedPanel(24, Theme.CARD_BEIGE, Theme.BORDER_SOFT);
        card.setLayout(new BorderLayout());

        RoundedPanel header = new RoundedPanel(24, Theme.SIDEBAR_BROWN);
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
        header.setBorder(new EmptyBorder(20, 28, 18, 28));

        JLabel lblTitle = new JLabel("HOTEL NUSANTARA");
        lblTitle.setFont(Theme.trackedFont(Font.BOLD, 16, 0.22f));
        lblTitle.setForeground(Theme.TEXT_LIGHT);
        lblTitle.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel lblSub = new JLabel("Sistem Manajemen Hotel");
        lblSub.setFont(Theme.font(Font.PLAIN, 12));
        lblSub.setForeground(Theme.TEXT_CREAM);
        lblSub.setAlignmentX(Component.CENTER_ALIGNMENT);

        header.add(lblTitle);
        header.add(Box.createVerticalStrut(4));
        header.add(lblSub);

        JPanel photoWrap = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 0));
        photoWrap.setOpaque(false);
        photoWrap.setBorder(new EmptyBorder(16, 24, 0, 24));
        photoWrap.add(new RoundedImageLabel("hotel_lounge.jpg", 340, 124, 16, "Lobi Hotel Nusantara"));

        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        form.setBorder(new EmptyBorder(12, 28, 8, 28));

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

        styleField(txtUsername, "Masukkan username staf");
        styleField(txtPassword, "Masukkan password staf");

        c.gridx = 0; c.gridy = 0; c.weightx = 0; c.fill = GridBagConstraints.NONE;
        form.add(lblUser, c);

        c.gridx = 1; c.weightx = 1; c.fill = GridBagConstraints.HORIZONTAL;
        form.add(txtUsername, c);

        c.gridx = 0; c.gridy = 1; c.weightx = 0; c.fill = GridBagConstraints.NONE;
        form.add(lblPass, c);

        c.gridx = 1; c.weightx = 1; c.fill = GridBagConstraints.HORIZONTAL;
        form.add(txtPassword, c);

        lblStatusDb.setFont(Theme.font(Font.PLAIN, 11));
        lblStatusDb.setForeground(Theme.MUTED_BROWN);
        lblStatusDb.setPreferredSize(new Dimension(390, 18));
        c.gridx = 0; c.gridy = 2; c.gridwidth = 2; c.weightx = 1; c.fill = GridBagConstraints.HORIZONTAL;
        form.add(lblStatusDb, c);

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 24, 14));
        footer.setOpaque(false);

        btnLogin.setPreferredSize(new Dimension(118, 36));
        btnLogin.getAccessibleContext().setAccessibleName("Masuk ke sistem hotel");
        btnLogin.addActionListener(e -> prosesLogin());
        footer.add(btnLogin);

        getRootPane().setDefaultButton(btnLogin);

        JPanel body = new JPanel(new BorderLayout(0, 6));
        body.setOpaque(false);
        body.add(photoWrap, BorderLayout.NORTH);
        body.add(form, BorderLayout.CENTER);

        card.add(header, BorderLayout.NORTH);
        card.add(body, BorderLayout.CENTER);
        card.add(footer, BorderLayout.SOUTH);

        root.add(card, BorderLayout.CENTER);
        setContentPane(root);
        pack();
        setLocationRelativeTo(null);

        periksaKoneksiAsync();
    }

    private void styleField(JTextField field, String accessibleName) {
        field.setFont(Theme.font(Font.PLAIN, 13));
        field.setBackground(Theme.SURFACE_WHITE);
        field.setForeground(Theme.ESPRESSO_DARK);
        field.setCaretColor(Theme.ESPRESSO_DARK);
        field.getAccessibleContext().setAccessibleName(accessibleName);
        Theme.applyFocusBorder(field, Theme.SEARCH_TAUPE, new Insets(6, 10, 6, 10));
    }

    private void periksaKoneksiAsync() {
        SwingWorker<Boolean, Void> worker = new SwingWorker<>() {
            @Override
            protected Boolean doInBackground() {
                return DatabaseConnection.testConnection();
            }

            @Override
            protected void done() {
                if (!isDisplayable()) return;
                try {
                    boolean dbOk = get();
                    if (dbOk) {
                        lblStatusDb.setText("Status DB: MySQL Terhubung");
                        lblStatusDb.setForeground(Theme.GREEN_INK);
                    } else {
                        lblStatusDb.setText("Mode Offline (admin/admin123 atau resepsionis/resepsionis123)");
                        lblStatusDb.setForeground(Theme.MUTED_BROWN);
                    }
                } catch (Exception ex) {
                    lblStatusDb.setText("Mode Offline (admin/admin123 atau resepsionis/resepsionis123)");
                    lblStatusDb.setForeground(Theme.MUTED_BROWN);
                }
            }
        };
        worker.execute();
    }

    private void prosesLogin() {
        String user = txtUsername.getText().trim();
        String pass = new String(txtPassword.getPassword());

        if (user.isEmpty() || pass.isEmpty()) {
            JOptionPane.showMessageDialog(
                    this,
                    "Username dan password wajib diisi.",
                    "Validasi Login",
                    JOptionPane.WARNING_MESSAGE
            );
            if (user.isEmpty()) {
                txtUsername.requestFocusInWindow();
            } else {
                txtPassword.requestFocusInWindow();
            }
            return;
        }

        btnLogin.setEnabled(false);
        btnLogin.setText("Memeriksa...");
        SwingWorker<Pengguna, Void> worker = new SwingWorker<>() {
            @Override
            protected Pengguna doInBackground() {
                return HotelService.autentikasiPengguna(user, pass);
            }

            @Override
            protected void done() {
                if (!isDisplayable()) return;
                btnLogin.setEnabled(true);
                btnLogin.setText("Masuk");
                try {
                    Pengguna pengguna = get();
                    if (pengguna != null) {
                        dispose();
                        new MainFrame(pengguna).setVisible(true);
                    } else {
                        JOptionPane.showMessageDialog(
                                LoginFrame.this,
                                "Username atau password salah. Periksa kembali akun Anda.",
                                "Login Gagal",
                                JOptionPane.ERROR_MESSAGE
                        );
                        txtPassword.setText("");
                        txtPassword.requestFocusInWindow();
                    }
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(
                            LoginFrame.this,
                            "Terjadi kesalahan saat memverifikasi akun: " + ex.getMessage(),
                            "Error Login",
                            JOptionPane.ERROR_MESSAGE
                    );
                }
            }
        };
        worker.execute();
    }

    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {}
        UIManager.put("Button.disabledText", Theme.MUTED_BROWN);
        SwingUtilities.invokeLater(() -> new LoginFrame().setVisible(true));
    }
}
