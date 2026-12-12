package pboprojectakhir.ui;

import javax.swing.*;
import java.awt.*;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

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
        setPreferredSize(new Dimension(110, 74));
        getAccessibleContext().setAccessibleName(caption);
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
        Color folderColor = hover ? Theme.ESPRESSO_DARK : Theme.SIDEBAR_BROWN;

        int fw = 52;
        int fh = 38;
        int fx = (getWidth() - fw) / 2;
        int fy = 8;

        g2.setColor(folderColor);
        g2.fillRoundRect(fx, fy, 22, 12, 6, 6);
        g2.fillRoundRect(fx, fy + 6, fw, fh - 6, 10, 10);

        g2.setFont(Theme.font(Font.BOLD, 11));
        g2.setColor(Theme.ESPRESSO_DARK);
        FontMetrics fm = g2.getFontMetrics();
        int tx = (getWidth() - fm.stringWidth(caption)) / 2;
        g2.drawString(caption, tx, fy + fh + 16);

        if (isFocusOwner()) {
            g2.setColor(Theme.FOCUS_RING);
            g2.setStroke(new BasicStroke(2f));
            g2.drawRoundRect(2, 2, getWidth() - 5, getHeight() - 5, 14, 14);
        }

        g2.dispose();
    }
}
