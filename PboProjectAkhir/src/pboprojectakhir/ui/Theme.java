package pboprojectakhir.ui;

import java.awt.*;
import java.text.NumberFormat;
import java.util.Locale;

/**
 * Palet warna dan tipografi terpusat mengikuti desain Canva dengan rasio kontras WCAG AA.
 */
public final class Theme {
    private Theme() {}

    public static final Color CANVAS_TAUPE   = new Color(0xA6, 0x8E, 0x76);
    public static final Color SIDEBAR_BROWN  = new Color(0x8F, 0x64, 0x4C);
    public static final Color ESPRESSO_DARK  = new Color(0x5E, 0x39, 0x24);
    public static final Color CARD_BEIGE     = new Color(0xD6, 0xCF, 0xC9);
    public static final Color CARD_BEIGE_HOV = new Color(0xE8, 0xE2, 0xDC);
    public static final Color SEARCH_TAUPE   = new Color(0x73, 0x5E, 0x4E);
    public static final Color SURFACE_WHITE  = Color.WHITE;
    public static final Color TEXT_LIGHT     = Color.WHITE;
    public static final Color TEXT_MUTED     = new Color(0xF7, 0xF2, 0xEC);
    public static final Color SUNDAY_RED     = new Color(0xA8, 0x1E, 0x1E);
    public static final Color FOCUS_RING     = new Color(0x3B, 0x22, 0x14);

    public static final Color GREEN_EMPTY    = new Color(0x2D, 0x73, 0x4F);
    public static final Color GREEN_HOVER    = new Color(0x23, 0x5B, 0x3E);
    public static final Color RED_OCCUPIED   = new Color(0xB5, 0x38, 0x2F);
    public static final Color RED_HOVER      = new Color(0x94, 0x2B, 0x24);

    public static final String FONT_FAMILY = "Segoe UI";

    public static Font font(int style, int size) {
        return new Font(FONT_FAMILY, style, size);
    }

    public static String spacedUpper(String text) {
        StringBuilder sb = new StringBuilder();
        String upper = text.toUpperCase();
        for (int i = 0; i < upper.length(); i++) {
            sb.append(upper.charAt(i));
            if (i < upper.length() - 1) {
                sb.append(' ');
            }
        }
        return sb.toString();
    }

    public static String formatRupiah(long nilai) {
        NumberFormat nf = NumberFormat.getCurrencyInstance(new Locale("id", "ID"));
        nf.setMaximumFractionDigits(0);
        return nf.format(nilai);
    }
}
