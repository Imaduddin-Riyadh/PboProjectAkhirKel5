package pboprojectakhir.ui;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.TextStyle;
import java.util.Locale;

public class CalendarWidget extends JPanel {
    public CalendarWidget() {
        setOpaque(false);
        setLayout(new BorderLayout(0, 8));

        LocalDate today = LocalDate.now();
        YearMonth ym = YearMonth.from(today);

        String monthName = ym.getMonth().getDisplayName(TextStyle.FULL, Locale.ENGLISH);
        JLabel lblMonth = new JLabel(Theme.spacedUpper(monthName), SwingConstants.CENTER);
        lblMonth.setFont(Theme.font(Font.BOLD, 16));
        lblMonth.setForeground(Color.BLACK);
        lblMonth.setBorder(new EmptyBorder(4, 0, 6, 0));
        add(lblMonth, BorderLayout.NORTH);

        JPanel grid = new JPanel(new GridLayout(0, 7, 2, 4));
        grid.setOpaque(false);

        String[] days = {"SUN", "MON", "TUE", "WED", "THU", "FRI", "SAT"};
        for (int i = 0; i < days.length; i++) {
            JLabel lbl = new JLabel(days[i], SwingConstants.CENTER);
            lbl.setFont(Theme.font(Font.BOLD, 10));
            lbl.setForeground(i == 0 ? Theme.SUNDAY_RED : Theme.ESPRESSO_DARK);
            grid.add(lbl);
        }

        LocalDate firstDay = ym.atDay(1);
        int startOffset = firstDay.getDayOfWeek() == DayOfWeek.SUNDAY ? 0 : firstDay.getDayOfWeek().getValue();

        for (int i = 0; i < startOffset; i++) {
            grid.add(new JLabel(""));
        }

        int daysInMonth = ym.lengthOfMonth();
        for (int day = 1; day <= daysInMonth; day++) {
            LocalDate date = ym.atDay(day);
            boolean isSunday = date.getDayOfWeek() == DayOfWeek.SUNDAY;
            boolean isToday = date.equals(today);

            JLabel lblDay = new JLabel(String.valueOf(day), SwingConstants.CENTER) {
                @Override
                protected void paintComponent(Graphics g) {
                    if (isToday) {
                        Graphics2D g2 = (Graphics2D) g.create();
                        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                        int d = Math.min(getWidth(), getHeight()) - 2;
                        int x = (getWidth() - d) / 2;
                        int y = (getHeight() - d) / 2;
                        g2.setColor(Theme.SIDEBAR_BROWN);
                        g2.fillOval(x, y, d, d);
                        g2.dispose();
                    }
                    super.paintComponent(g);
                }
            };
            lblDay.setFont(Theme.font(isToday ? Font.BOLD : Font.PLAIN, 12));
            if (isToday) {
                lblDay.setForeground(Theme.TEXT_LIGHT);
            } else if (isSunday) {
                lblDay.setForeground(Theme.SUNDAY_RED);
            } else {
                lblDay.setForeground(Theme.ESPRESSO_DARK);
            }
            lblDay.setPreferredSize(new Dimension(28, 24));
            grid.add(lblDay);
        }

        add(grid, BorderLayout.CENTER);
    }
}
