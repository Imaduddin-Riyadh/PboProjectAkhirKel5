package pboprojectakhir.ui;

import javax.swing.*;
import java.awt.*;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

/**
 * Tombol pintasan ikon folder vektor sesuai tata letak dok dasbor.
 */
public class FolderIconButton extends JButton {
    private final String caption;

    public FolderIconButton(String caption) {
        super();
        this.caption = caption;
        setContentAreaFilled(false);
        setBorderPainted(false);
        setFocusPainted(false);
        setOpaque(false);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setMinimumSize(new Dimension(86, 70));
        setPreferredSize(new Dimension(104, 74));
        getAccessibleContext().setAccessibleName("Buka " + caption);
        setToolTipText("Buka " + caption);
        addMouseListener(new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent e) { repaint(); }
            @Override public void mouseExited(MouseEvent e) { repaint(); }
        });
        addFocusListener(new FocusAdapter() {
            @Override public void focusGained(FocusEvent e) { repaint(); }
            @Override public void focusLost(FocusEvent e) { repaint(); }
        });
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        boolean hover = getModel().isRollover();
        boolean pressed = getModel().isPressed();
        Color folderColor = pressed ? Theme.ESPRESSO_DARK : (hover ? Theme.MOCHA_HOVER : Theme.SIDEBAR_BROWN);

        int fw = 56;
        int fh = 40;
        int fx = (getWidth() - fw) / 2;
        int fy = Math.max(4, (getHeight() - 62) / 2);

        g2.setColor(folderColor);
        g2.fillRoundRect(fx, fy, 24, 14, 7, 7);
        g2.fillRoundRect(fx, fy + 6, fw, fh - 6, 11, 11);

        g2.setColor(Theme.TEXT_CREAM);
        g2.setStroke(new BasicStroke(1.2f));
        g2.drawLine(fx + 6, fy + 13, fx + fw - 6, fy + 13);

        g2.setFont(Theme.font(Font.BOLD, 12));
        g2.setColor(Theme.ESPRESSO_DARK);
        FontMetrics fm = g2.getFontMetrics();
        int tx = (getWidth() - fm.stringWidth(caption)) / 2;
        g2.drawString(caption, tx, fy + fh + 18);

        if (isFocusOwner()) {
            g2.setColor(Theme.FOCUS_DARK);
            g2.setStroke(new BasicStroke(2f));
            g2.drawRoundRect(2, 2, getWidth() - 5, getHeight() - 5, 14, 14);
        }

        g2.dispose();
    }
}
