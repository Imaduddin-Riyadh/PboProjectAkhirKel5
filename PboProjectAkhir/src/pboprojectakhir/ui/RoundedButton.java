package pboprojectakhir.ui;

import javax.swing.*;
import java.awt.*;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

/**
 * Tombol membulat kustom dengan indikator aktif, status nonaktif, dan cincin fokus keyboard.
 */
public class RoundedButton extends JButton {
    private Color bg;
    private Color hover;
    private final int radius;
    private boolean active;

    public RoundedButton(String text, Color bg, Color hover, Color fg, int radius) {
        super(text);
        this.bg = bg;
        this.hover = hover;
        this.radius = radius;
        setForeground(fg);
        setFont(Theme.font(Font.BOLD, 12));
        setContentAreaFilled(false);
        setBorderPainted(false);
        setFocusPainted(false);
        setOpaque(false);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        addMouseListener(new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent e) { repaint(); }
            @Override public void mouseExited(MouseEvent e) { repaint(); }
        });
        addFocusListener(new FocusAdapter() {
            @Override public void focusGained(FocusEvent e) { repaint(); }
            @Override public void focusLost(FocusEvent e) { repaint(); }
        });
    }

    public void setColors(Color bg, Color hover, Color fg) {
        this.bg = bg;
        this.hover = hover;
        setForeground(fg);
        repaint();
    }

    public void setActive(boolean active) {
        this.active = active;
        repaint();
    }

    public boolean isActive() {
        return active;
    }

    @Override
    public void setEnabled(boolean enabled) {
        super.setEnabled(enabled);
        setCursor(Cursor.getPredefinedCursor(enabled ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        Color fill;
        if (!isEnabled()) {
            fill = Theme.CARD_BEIGE;
        } else if (getModel().isPressed()) {
            fill = hover.darker();
        } else if (getModel().isRollover()) {
            fill = hover;
        } else {
            fill = bg;
        }

        g2.setColor(fill);
        g2.fillRoundRect(1, 1, getWidth() - 2, getHeight() - 2, radius, radius);

        if (!isEnabled()) {
            g2.setColor(Theme.BORDER_SOFT);
            g2.setStroke(new BasicStroke(1.2f));
            g2.drawRoundRect(1, 1, getWidth() - 3, getHeight() - 3, radius, radius);
        } else if (active) {
            g2.setColor(Theme.ESPRESSO_DARK);
            g2.setStroke(new BasicStroke(2f));
            g2.drawRoundRect(1, 1, getWidth() - 3, getHeight() - 3, radius, radius);
        }

        if (isFocusOwner() && isEnabled()) {
            g2.setColor(Theme.contrastFocusColor(fill));
            g2.setStroke(new BasicStroke(2f));
            g2.drawRoundRect(3, 3, getWidth() - 7, getHeight() - 7, Math.max(4, radius - 4), Math.max(4, radius - 4));
        }

        g2.dispose();
        super.paintComponent(g);
    }
}
