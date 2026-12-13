package pboprojectakhir.ui;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.Collections;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.function.Consumer;

/**
 * Widget kalender bulanan interaktif dengan navigasi bulan, indikator transaksi, dan pemilihan tanggal.
 */
public class CalendarWidget extends JPanel {
    private static final Locale LOCALE_ID = Locale.forLanguageTag("id-ID");
    private static final DateTimeFormatter DATE_LABEL_FMT = DateTimeFormatter.ofPattern("d MMMM yyyy", LOCALE_ID);

    private YearMonth displayedMonth;
    private final JButton btnMonthTitle = new JButton();
    private final JPanel grid = new JPanel(new GridLayout(0, 7, 2, 4));
    private Set<LocalDate> activeDates = Collections.emptySet();
    private Consumer<LocalDate> onDateSelected;

    public CalendarWidget() {
        this.displayedMonth = YearMonth.from(LocalDate.now());
        setOpaque(false);
        setLayout(new BorderLayout(0, 8));

        JPanel header = new JPanel(new BorderLayout(4, 0));
        header.setOpaque(false);
        header.setBorder(new EmptyBorder(2, 2, 4, 2));

        RoundedButton btnPrev = new RoundedButton("<", Theme.CARD_BEIGE, Theme.CARD_BEIGE_HOV, Theme.ESPRESSO_DARK, 12);
        btnPrev.setPreferredSize(new Dimension(32, 26));
        btnPrev.setMargin(new Insets(0, 0, 0, 0));
        btnPrev.getAccessibleContext().setAccessibleName("Bulan sebelumnya");
        btnPrev.setToolTipText("Bulan sebelumnya");
        btnPrev.addActionListener(e -> {
            displayedMonth = displayedMonth.minusMonths(1);
            renderCalendar();
        });

        RoundedButton btnNext = new RoundedButton(">", Theme.CARD_BEIGE, Theme.CARD_BEIGE_HOV, Theme.ESPRESSO_DARK, 12);
        btnNext.setPreferredSize(new Dimension(32, 26));
        btnNext.setMargin(new Insets(0, 0, 0, 0));
        btnNext.getAccessibleContext().setAccessibleName("Bulan berikutnya");
        btnNext.setToolTipText("Bulan berikutnya");
        btnNext.addActionListener(e -> {
            displayedMonth = displayedMonth.plusMonths(1);
            renderCalendar();
        });

        btnMonthTitle.setContentAreaFilled(false);
        btnMonthTitle.setBorderPainted(false);
        btnMonthTitle.setFocusPainted(true);
        btnMonthTitle.setOpaque(false);
        btnMonthTitle.setFont(Theme.trackedFont(Font.BOLD, 14, 0.14f));
        btnMonthTitle.setForeground(Theme.ESPRESSO_DARK);
        btnMonthTitle.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btnMonthTitle.getAccessibleContext().setAccessibleName("Kembali ke bulan ini");
        btnMonthTitle.setToolTipText("Klik untuk kembali ke bulan ini");
        btnMonthTitle.addActionListener(e -> {
            displayedMonth = YearMonth.from(LocalDate.now());
            renderCalendar();
        });

        header.add(btnPrev, BorderLayout.WEST);
        header.add(btnMonthTitle, BorderLayout.CENTER);
        header.add(btnNext, BorderLayout.EAST);
        add(header, BorderLayout.NORTH);

        grid.setOpaque(false);
        add(grid, BorderLayout.CENTER);
        renderCalendar();
    }

    public void setActiveDates(Set<LocalDate> dates) {
        this.activeDates = dates == null ? Collections.emptySet() : new HashSet<>(dates);
        renderCalendar();
    }

    public void setOnDateSelected(Consumer<LocalDate> listener) {
        this.onDateSelected = listener;
    }

    public final void renderCalendar() {
        grid.removeAll();
        LocalDate today = LocalDate.now();
        String monthName = displayedMonth.getMonth().getDisplayName(TextStyle.FULL, LOCALE_ID).toUpperCase(LOCALE_ID);
        btnMonthTitle.setText(monthName + " " + displayedMonth.getYear());

        String[] days = {"MIN", "SEN", "SEL", "RAB", "KAM", "JUM", "SAB"};
        for (int i = 0; i < days.length; i++) {
            JLabel lbl = new JLabel(days[i], SwingConstants.CENTER);
            lbl.setFont(Theme.font(Font.BOLD, 10));
            lbl.setForeground(i == 0 ? Theme.RED_INK : Theme.ESPRESSO_DARK);
            grid.add(lbl);
        }

        LocalDate firstDay = displayedMonth.atDay(1);
        int startOffset = firstDay.getDayOfWeek() == DayOfWeek.SUNDAY ? 0 : firstDay.getDayOfWeek().getValue();

        for (int i = 0; i < startOffset; i++) {
            grid.add(new JLabel(""));
        }

        int daysInMonth = displayedMonth.lengthOfMonth();
        for (int day = 1; day <= daysInMonth; day++) {
            LocalDate date = displayedMonth.atDay(day);
            boolean isSunday = date.getDayOfWeek() == DayOfWeek.SUNDAY;
            boolean isToday = date.equals(today);
            boolean hasActivity = activeDates.contains(date);
            String formattedDate = date.format(DATE_LABEL_FMT);

            JButton btnDay = createDayButton(day, date, isSunday, isToday, hasActivity, formattedDate);
            grid.add(btnDay);
        }

        grid.revalidate();
        grid.repaint();
    }

    private JButton createDayButton(int day, LocalDate date, boolean isSunday,
                                    boolean isToday, boolean hasActivity, String formattedDate) {
        String dayText = String.valueOf(day);
        JButton btnDay = new JButton(dayText) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

                int w = getWidth();
                int h = getHeight();
                int d = Math.max(20, Math.min(w, h) - 2);
                int cx = (w - d) / 2;
                int cy = (h - d) / 2;

                if (isToday) {
                    Color circleColor = getModel().isPressed()
                            ? Theme.ESPRESSO_DARK
                            : (getModel().isRollover() ? Theme.MOCHA_HOVER : Theme.SIDEBAR_BROWN);
                    g2.setColor(circleColor);
                    g2.fillOval(cx, cy, d, d);
                } else if (getModel().isPressed() || getModel().isRollover()) {
                    g2.setColor(getModel().isPressed() ? Theme.BORDER_SOFT : Theme.CARD_BEIGE_HOV);
                    g2.fillOval(cx, cy, d, d);
                }

                if (isFocusOwner()) {
                    g2.setColor(isToday ? Theme.FOCUS_LIGHT : Theme.FOCUS_DARK);
                    g2.setStroke(new BasicStroke(1.8f));
                    if (isToday) {
                        g2.drawOval(cx + 2, cy + 2, d - 5, d - 5);
                    } else {
                        g2.drawRoundRect(1, 1, w - 3, h - 3, 10, 10);
                    }
                }

                g2.setFont(getFont());
                g2.setColor(getForeground());
                FontMetrics fm = g2.getFontMetrics();
                int textX = (w - fm.stringWidth(dayText)) / 2;
                int baseY = (h - fm.getHeight()) / 2 + fm.getAscent();
                int textY = hasActivity ? baseY - 2 : baseY;
                g2.drawString(dayText, textX, textY);

                if (hasActivity) {
                    int dotSize = 4;
                    int dotX = (w - dotSize) / 2;
                    int dotY = Math.min(h - dotSize - 2, textY + 3);
                    g2.setColor(isToday ? Theme.TEXT_CREAM : Theme.SIDEBAR_BROWN);
                    g2.fillOval(dotX, dotY, dotSize, dotSize);
                }

                g2.dispose();
            }
        };

        btnDay.setContentAreaFilled(false);
        btnDay.setBorderPainted(false);
        btnDay.setFocusPainted(false);
        btnDay.setOpaque(false);
        btnDay.setMargin(new Insets(0, 0, 0, 0));
        btnDay.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btnDay.setFont(Theme.font(isToday ? Font.BOLD : Font.PLAIN, 12));
        if (isToday) {
            btnDay.setForeground(Theme.TEXT_LIGHT);
        } else if (isSunday) {
            btnDay.setForeground(Theme.RED_INK);
        } else {
            btnDay.setForeground(Theme.ESPRESSO_DARK);
        }
        btnDay.setPreferredSize(new Dimension(30, 28));
        btnDay.getAccessibleContext().setAccessibleName(formattedDate);
        btnDay.setToolTipText("Lihat transaksi tanggal " + formattedDate + (hasActivity ? " (ada transaksi)" : ""));

        btnDay.addMouseListener(new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent e) { btnDay.repaint(); }
            @Override public void mouseExited(MouseEvent e) { btnDay.repaint(); }
        });
        btnDay.addFocusListener(new FocusAdapter() {
            @Override public void focusGained(FocusEvent e) { btnDay.repaint(); }
            @Override public void focusLost(FocusEvent e) { btnDay.repaint(); }
        });
        btnDay.addActionListener(e -> {
            if (onDateSelected != null) {
                onDateSelected.accept(date);
            }
        });

        return btnDay;
    }
}
