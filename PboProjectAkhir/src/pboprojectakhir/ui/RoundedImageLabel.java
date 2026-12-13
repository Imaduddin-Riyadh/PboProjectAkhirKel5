package pboprojectakhir.ui;

import javax.imageio.ImageIO;
import javax.swing.*;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.util.Locale;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Komponen JLabel untuk menampilkan foto hotel terpotong proporsional dengan sudut membulat.
 */
public class RoundedImageLabel extends JLabel {
    private static final String RESOURCE_PREFIX = "/pboprojectakhir/assets/";
    private static final String[] FALLBACK_DIRS = {
            "src/pboprojectakhir/assets/",
            "PboProjectAkhir/src/pboprojectakhir/assets/"
    };
    private static final ConcurrentHashMap<String, BufferedImage> IMAGE_CACHE = new ConcurrentHashMap<>();

    private final BufferedImage image;
    private final int radius;

    public RoundedImageLabel(String assetFileName, int width, int height, int radius, String accessibleName) {
        this.radius = Math.max(0, radius);
        this.image = loadCachedImage(assetFileName);
        setOpaque(false);
        setPreferredSize(new Dimension(width, height));
        String label = (accessibleName == null || accessibleName.isBlank()) ? "Foto Hotel Nusantara" : accessibleName.trim();
        getAccessibleContext().setAccessibleName(label);
    }

    public static RoundedImageLabel forRoomType(String tipe, int width, int height, int radius) {
        String normalized = tipe == null ? "" : tipe.trim().toLowerCase(Locale.ROOT);
        String asset;
        String desc;
        switch (normalized) {
            case "standard":
                asset = "room_standard.jpg";
                desc = "Foto Kamar Standard Hotel Nusantara";
                break;
            case "deluxe":
                asset = "room_deluxe.jpg";
                desc = "Foto Kamar Deluxe Hotel Nusantara";
                break;
            case "suite":
                asset = "room_suite.jpg";
                desc = "Foto Kamar Suite Hotel Nusantara";
                break;
            default:
                asset = "hotel_lounge.jpg";
                desc = "Lobi Hotel Nusantara";
                break;
        }
        return new RoundedImageLabel(asset, width, height, radius, desc);
    }

    public boolean hasLoadedImage() {
        return image != null;
    }

    private static BufferedImage loadCachedImage(String fileName) {
        if (fileName == null || fileName.isBlank()) {
            return null;
        }
        String key = fileName.trim();
        BufferedImage cached = IMAGE_CACHE.get(key);
        if (cached != null) {
            return cached;
        }
        BufferedImage loaded = readFromClasspath(key);
        if (loaded == null) {
            loaded = readFromFilesystem(key);
        }
        if (loaded != null) {
            BufferedImage existing = IMAGE_CACHE.putIfAbsent(key, loaded);
            return existing != null ? existing : loaded;
        }
        return null;
    }

    private static BufferedImage readFromClasspath(String fileName) {
        try (InputStream in = RoundedImageLabel.class.getResourceAsStream(RESOURCE_PREFIX + fileName)) {
            if (in != null) {
                return ImageIO.read(in);
            }
        } catch (IOException ignored) {
            // Fall through to filesystem lookup.
        }
        return null;
    }

    private static BufferedImage readFromFilesystem(String fileName) {
        for (String dir : FALLBACK_DIRS) {
            File candidate = new File(dir, fileName);
            if (candidate.isFile()) {
                try {
                    BufferedImage img = ImageIO.read(candidate);
                    if (img != null) {
                        return img;
                    }
                } catch (IOException ignored) {
                    // Try next fallback location.
                }
            }
        }
        return null;
    }

    @Override
    protected void paintComponent(Graphics g) {
        int w = getWidth();
        int h = getHeight();
        if (w <= 1 || h <= 1) {
            return;
        }

        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);

        Shape clip = new RoundRectangle2D.Float(0.5f, 0.5f, w - 1f, h - 1f, radius, radius);
        g2.setClip(clip);

        if (image != null) {
            int imgW = image.getWidth();
            int imgH = image.getHeight();
            double imgRatio = (double) imgW / imgH;
            double boxRatio = (double) w / h;

            int sx = 0;
            int sy = 0;
            int sw = imgW;
            int sh = imgH;
            if (imgRatio > boxRatio) {
                sw = Math.max(1, (int) Math.round(imgH * boxRatio));
                sx = (imgW - sw) / 2;
            } else {
                sh = Math.max(1, (int) Math.round(imgW / boxRatio));
                sy = (imgH - sh) / 2;
            }
            g2.drawImage(image, 0, 0, w, h, sx, sy, sx + sw, sy + sh, null);
        } else {
            g2.setColor(Theme.SIDEBAR_BROWN);
            g2.fill(clip);
        }

        g2.setClip(null);
        g2.setColor(Theme.BORDER_SOFT);
        g2.setStroke(new BasicStroke(1f));
        g2.draw(clip);
        g2.dispose();
    }
}
