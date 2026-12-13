package pboprojectakhir.ui;

import javax.swing.*;
import java.awt.*;

/**
 * Panel dengan sudut membulat dan opsional lubang gantung bergaya kartu catatan.
 */
public class RoundedPanel extends JPanel {
    private final int radius;
    private Color bgColor;
    private Color borderColor;
    private boolean punchHole;

    public RoundedPanel(int radius, Color bgColor) {
        this(radius, bgColor, null);
    }

    public RoundedPanel(int radius, Color bgColor, Color borderColor) {
        this.radius = radius;
        this.bgColor = bgColor;
        this.borderColor = borderColor;
        setOpaque(false);
    }

    public void setBgColor(Color bgColor) {
        this.bgColor = bgColor;
        repaint();
    }

    public void setBorderColor(Color borderColor) {
        this.borderColor = borderColor;
        repaint();
    }

    public void setPunchHole(boolean punchHole) {
        this.punchHole = punchHole;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(bgColor);
        g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, radius, radius);
        if (borderColor != null) {
            g2.setColor(borderColor);
            g2.setStroke(new BasicStroke(1.5f));
            g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, radius, radius);
        }
        if (punchHole && getWidth() > 48 && getHeight() > 48) {
            g2.setColor(Theme.CANVAS_TAUPE);
            g2.fillOval(18, 16, 18, 18);
            g2.setColor(Theme.BORDER_SOFT);
            g2.setStroke(new BasicStroke(1f));
            g2.drawOval(18, 16, 18, 18);
        }
        g2.dispose();
        super.paintComponent(g);
    }
}
