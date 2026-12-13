package pboprojectakhir.ui;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.*;
import java.awt.event.ActionListener;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

/**
 * Kolom pencarian berbentuk pil dengan tombol kaca pembesar interaktif dan tombol hapus cepat.
 */
public class SearchPillField extends RoundedPanel {
    private final JTextField textField;
    private final JButton btnClear;
    private final JButton btnSearch;
    private final Color idleBorder;
    private final Color focusBorder;
    private boolean syncingText;

    public SearchPillField(String placeholder) {
        this(placeholder, Theme.SEARCH_TAUPE, Theme.TEXT_CREAM, Theme.TEXT_LIGHT);
    }

    public SearchPillField(String placeholder, Color fill, Color idleBorder, Color focusBorder) {
        super(32, fill, idleBorder);
        this.idleBorder = idleBorder;
        this.focusBorder = focusBorder;
        setLayout(new BorderLayout(8, 0));
        setBorder(new EmptyBorder(5, 14, 5, 10));

        textField = new JTextField(16) {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                if (getText().isEmpty()) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                    g2.setColor(Theme.CARD_BEIGE_HOV);
                    g2.setFont(Theme.font(Font.PLAIN, 12));
                    FontMetrics fm = g2.getFontMetrics();
                    int y = (getHeight() - fm.getHeight()) / 2 + fm.getAscent();
                    g2.drawString(placeholder, 2, y);
                    g2.dispose();
                }
            }
        };
        textField.setOpaque(false);
        textField.setBorder(BorderFactory.createEmptyBorder(2, 2, 2, 2));
        textField.setForeground(Theme.TEXT_LIGHT);
        textField.setCaretColor(Theme.TEXT_LIGHT);
        textField.setFont(Theme.font(Font.PLAIN, 12));
        textField.getAccessibleContext().setAccessibleName(placeholder);
        textField.setToolTipText(placeholder + " (Esc untuk hapus)");

        textField.addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent e) {
                setBorderColor(SearchPillField.this.focusBorder);
            }

            @Override
            public void focusLost(FocusEvent e) {
                setBorderColor(SearchPillField.this.idleBorder);
            }
        });

        textField.addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ESCAPE && !textField.getText().isEmpty()) {
                    textField.setText("");
                    e.consume();
                }
            }
        });

        btnClear = new JButton("x");
        btnClear.setContentAreaFilled(false);
        btnClear.setBorderPainted(false);
        btnClear.setFocusPainted(true);
        btnClear.setOpaque(false);
        btnClear.setFont(Theme.font(Font.BOLD, 12));
        btnClear.setForeground(Theme.TEXT_CREAM);
        btnClear.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btnClear.setMargin(new Insets(0, 4, 0, 4));
        btnClear.setVisible(false);
        btnClear.getAccessibleContext().setAccessibleName("Hapus kata kunci pencarian");
        btnClear.setToolTipText("Hapus pencarian");
        btnClear.addActionListener(e -> {
            textField.setText("");
            textField.requestFocusInWindow();
        });

        btnSearch = new JButton() {
            @Override
            public Dimension getPreferredSize() {
                return new Dimension(24, 22);
            }

            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                int w = getWidth();
                int h = getHeight();
                if (getModel().isPressed() || getModel().isRollover()) {
                    g2.setColor(new Color(255, 255, 255, getModel().isPressed() ? 55 : 35));
                    g2.fillRoundRect(1, 1, w - 2, h - 2, 10, 10);
                }
                if (isFocusOwner()) {
                    g2.setColor(Theme.FOCUS_LIGHT);
                    g2.setStroke(new BasicStroke(1.6f));
                    g2.drawRoundRect(1, 1, w - 3, h - 3, 10, 10);
                }

                int ox = (w - 14) / 2;
                int oy = (h - 14) / 2;
                g2.setColor(getModel().isRollover() || isFocusOwner() ? Theme.TEXT_LIGHT : Theme.TEXT_CREAM);
                g2.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.drawOval(ox, oy, 9, 9);
                g2.drawLine(ox + 8, oy + 8, ox + 13, oy + 13);
                g2.dispose();
            }
        };
        btnSearch.setContentAreaFilled(false);
        btnSearch.setBorderPainted(false);
        btnSearch.setFocusPainted(true);
        btnSearch.setOpaque(false);
        btnSearch.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btnSearch.setMargin(new Insets(0, 2, 0, 2));
        btnSearch.getAccessibleContext().setAccessibleName("Jalankan pencarian");
        btnSearch.setToolTipText("Cari sekarang");
        btnSearch.addMouseListener(new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent e) { btnSearch.repaint(); }
            @Override public void mouseExited(MouseEvent e) { btnSearch.repaint(); }
        });
        btnSearch.addFocusListener(new FocusAdapter() {
            @Override public void focusGained(FocusEvent e) { btnSearch.repaint(); }
            @Override public void focusLost(FocusEvent e) { btnSearch.repaint(); }
        });
        btnSearch.addActionListener(e -> triggerSearchAction());

        JPanel rightControls = new JPanel(new FlowLayout(FlowLayout.RIGHT, 4, 0));
        rightControls.setOpaque(false);
        rightControls.add(btnClear);
        rightControls.add(btnSearch);

        add(textField, BorderLayout.CENTER);
        add(rightControls, BorderLayout.EAST);

        textField.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { updateClearVisibility(); }
            @Override public void removeUpdate(DocumentEvent e) { updateClearVisibility(); }
            @Override public void changedUpdate(DocumentEvent e) { updateClearVisibility(); }
        });
    }

    private void triggerSearchAction() {
        // Trigger the exact same listeners registered on textField for Enter presses.
        if (textField.getActionListeners().length > 0) {
            textField.postActionEvent();
        } else {
            textField.requestFocusInWindow();
        }
    }

    private void updateClearVisibility() {
        btnClear.setVisible(!textField.getText().isEmpty());
    }

    public String getText() {
        return textField.getText();
    }

    public void setText(String text) {
        String value = text == null ? "" : text;
        if (value.equals(textField.getText())) {
            return;
        }
        syncingText = true;
        try {
            textField.setText(value);
        } finally {
            syncingText = false;
        }
        updateClearVisibility();
    }

    public void focusInput() {
        textField.requestFocusInWindow();
        textField.selectAll();
    }

    public JTextField getTextField() {
        return textField;
    }

    public JButton getSearchButton() {
        return btnSearch;
    }

    public void addSearchListener(Runnable onChange) {
        textField.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { if (!syncingText) onChange.run(); }
            @Override public void removeUpdate(DocumentEvent e) { if (!syncingText) onChange.run(); }
            @Override public void changedUpdate(DocumentEvent e) { if (!syncingText) onChange.run(); }
        });
    }

    public void addActionListener(ActionListener listener) {
        if (listener != null) {
            textField.addActionListener(listener);
        }
    }
}
