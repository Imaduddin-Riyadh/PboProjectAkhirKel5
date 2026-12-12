package pboprojectakhir.ui;

import javax.swing.*;
import java.awt.*;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

/**
 * Custom rounded button that bypasses Windows LookAndFeel background overrides
 * and renders a visible focus ring for keyboard navigation.
 */
public class RoundedButton extends JButton {
    private Color bg;
    private Color hover;
    private final int radius;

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

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        Color fill = getModel().isPressed() ? hover.darker()
                : (getModel().isRollover() ? hover : bg);
        g2.setColor(fill);
        g2.fillRoundRect(1, 1, getWidth() - 2, getHeight() - 2, radius, radius);

        if (isFocusOwner()) {
            g2.setColor(Theme.FOCUS_RING);
            g2.setStroke(new BasicStroke(2f));
            g2.drawRoundRect(2, 2, getWidth() - 5, getHeight() - 5, radius, radius);
        }

        g2.dispose();
        super.paintComponent(g);
    }
}
