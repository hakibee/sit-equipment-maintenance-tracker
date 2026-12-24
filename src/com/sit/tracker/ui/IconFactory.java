package com.sit.tracker.ui;

import javax.swing.Icon;
import javax.swing.ImageIcon;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.util.List;

/**
 * Programmatic application icon: a rounded teal tile with a white "SIT"
 * monogram and a small service bar. Everything is painted with Graphics2D
 * so the repository stays free of binary assets, and the same drawing is
 * rendered at 64/32/16 px for crisp window and taskbar display.
 */
public final class IconFactory {

    private IconFactory() {
    }

    /** Multi-resolution icon set for windows and the taskbar. */
    public static List<java.awt.Image> appIcons() {
        return List.of(render(64), render(32), render(16));
    }

    /** Icon image at the requested pixel size. */
    public static java.awt.Image render(int size) {
        return paintTile(size, Math.max(4, size / 5));
    }

    /** Swing icon of the brand tile (sidebar). */
    public static ImageIcon tile(int size, int arc) {
        return new ImageIcon(paintTile(size, arc));
    }

    private static BufferedImage paintTile(int size, int arc) {
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        double d = size / 64.0; // designed at 64 px, everything scales by d
        g.setPaint(new GradientPaint(0f, 0f, new Color(0x00E2AE), size, size, new Color(0x00A87E)));
        g.fill(new RoundRectangle2D.Double(0, 0, size - 1, size - 1, arc, arc));
        // service bar under the monogram
        g.setColor(Color.WHITE);
        g.setStroke(new BasicStroke((float) (5 * d), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        int barY = (int) Math.round(48 * d);
        g.drawLine((int) Math.round(20 * d), barY, (int) Math.round(44 * d), barY);
        if (size >= 32) {
            g.setFont(Theme.FONT_BOLD.deriveFont((float) (22 * d)));
            FontMetrics m = g.getFontMetrics();
            String text = "SIT";
            g.drawString(text, (size - m.stringWidth(text)) / 2, (int) Math.round(38 * d));
        } else {
            g.fillOval((int) Math.round(22 * d), (int) Math.round(20 * d),
                    (int) Math.round(20 * d), (int) Math.round(20 * d));
        }
        g.dispose();
        return img;
    }
}
