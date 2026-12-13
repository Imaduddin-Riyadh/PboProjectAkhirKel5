package pboprojectakhir.ui;

import javax.swing.*;
import javax.swing.border.Border;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.font.TextAttribute;
import java.text.NumberFormat;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Palet warna dan tipografi terpusat mengikuti desain referensi dengan rasio kontras WCAG AA.
 */
public final class Theme {
    private Theme() {}

    public static final Color CANVAS_TAUPE   = new Color(0xA5, 0x8D, 0x78);
    public static final Color SIDEBAR_BROWN  = new Color(0x7E, 0x56, 0x3F);
    public static final Color MOCHA_HOVER    = new Color(0x68, 0x45, 0x31);
    public static final Color ESPRESSO_DARK  = new Color(0x3E, 0x24, 0x16);
    public static final Color MUTED_BROWN    = new Color(0x5A, 0x3F, 0x2E);
    public static final Color CLOCK_MOCHA    = new Color(0x6E, 0x49, 0x34);

    public static final Color CARD_BEIGE     = new Color(0xDB, 0xD5, 0xD0);
    public static final Color CARD_BEIGE_HOV = new Color(0xEA, 0xE4, 0xDF);
    public static final Color BORDER_SOFT    = new Color(0xBF, 0xAE, 0xA0);
    public static final Color SEARCH_TAUPE   = new Color(0x6B, 0x54, 0x44);
    public static final Color SURFACE_WHITE  = new Color(0xFA, 0xF7, 0xF4);

    public static final Color TEXT_LIGHT     = Color.WHITE;
    public static final Color TEXT_CREAM     = new Color(0xFA, 0xF5, 0xF0);
    public static final Color FOCUS_DARK     = new Color(0x3B, 0x22, 0x14);
    public static final Color FOCUS_LIGHT    = new Color(0xFA, 0xF5, 0xF0);

    public static final Color GREEN_EMPTY    = new Color(0x28, 0x66, 0x46);
    public static final Color GREEN_HOVER    = new Color(0x1E, 0x50, 0x36);
    public static final Color GREEN_INK      = new Color(0x1F, 0x56, 0x3A);
    public static final Color RED_OCCUPIED   = new Color(0xA8, 0x32, 0x2A);
    public static final Color RED_HOVER      = new Color(0x8A, 0x26, 0x1F);
    public static final Color RED_INK        = new Color(0x9B, 0x25, 0x20);
    public static final Color AMBER_CLEAN    = new Color(0x9A, 0x5B, 0x13);
    public static final Color AMBER_HOVER    = new Color(0x7D, 0x48, 0x0C);
    public static final Color AMBER_INK      = new Color(0x85, 0x4D, 0x0E);
    public static final Color SLATE_MAINT    = new Color(0x54, 0x58, 0x61);
    public static final Color SLATE_HOVER    = new Color(0x41, 0x45, 0x4D);
    public static final Color SLATE_INK      = new Color(0x45, 0x49, 0x52);

    public static final String FONT_FAMILY = "Segoe UI";

    public static Font font(int style, int size) {
        return new Font(FONT_FAMILY, style, size);
    }

    public static Font trackedFont(int style, int size, float tracking) {
        Map<TextAttribute, Object> attrs = new HashMap<>();
        attrs.put(TextAttribute.TRACKING, tracking);
        return font(style, size).deriveFont(attrs);
    }

    public static String formatRupiah(long nilai) {
        NumberFormat nf = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("id-ID"));
        nf.setMaximumFractionDigits(0);
        return nf.format(nilai);
    }

    public static String escapeHtml(String text) {
        if (text == null) return "";
        return text
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }

    public static Color contrastFocusColor(Color bg) {
        if (bg == null) return FOCUS_DARK;
        double lum = (0.2126 * bg.getRed() + 0.7152 * bg.getGreen() + 0.0722 * bg.getBlue()) / 255.0;
        return lum < 0.45 ? FOCUS_LIGHT : FOCUS_DARK;
    }

    public static void applyFocusBorder(JTextField field, Color normalColor, Insets padding) {
        Border normal = BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(normalColor, 1, true),
                new EmptyBorder(padding)
        );
        Border focused = BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(FOCUS_DARK, 2, true),
                new EmptyBorder(
                        Math.max(0, padding.top - 1),
                        Math.max(0, padding.left - 1),
                        Math.max(0, padding.bottom - 1),
                        Math.max(0, padding.right - 1)
                )
        );
        field.setBorder(normal);
        field.addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent e) {
                field.setBorder(focused);
            }

            @Override
            public void focusLost(FocusEvent e) {
                field.setBorder(normal);
            }
        });
    }
}
