package View;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;

import Model.PandaAppearance;
import Model.PandaAppearance.Outfit;

/** Small vector clothes drawn inside the existing panda silhouette. */
final class PandaWardrobeRenderer {
    private static final Color INK = new Color(0x18283A);
    private static final Color GOLD = new Color(0xF6C85C);
    private static final Color IVORY = new Color(0xFFF4D8);

    private PandaWardrobeRenderer() {}

    static void drawOutfit(Graphics2D canvas, Outfit outfit, Color playerColor) {
        if (outfit == Outfit.CLASSIC) return;
        Graphics2D g = (Graphics2D) canvas.create();
        try {
            // Clothing stays inside the torso; arms, feet and color outline remain visible.
            g.clip(new Ellipse2D.Double(25, 49, 50, 42));
            g.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            // A lighter accent remains readable against the original dark fur.
            int accent = mix(playerColor, Color.WHITE, .25).getRGB();
            int accentDark = mix(playerColor, INK, .28).getRGB();
            int accentLight = mix(playerColor, Color.WHITE, .55).getRGB();
            switch (outfit) {
                case DENIM -> {
                    fill(g, 0x4D83BE, 32, 71, 36, 18, 8);
                    fill(g, 0x4D83BE, 36, 60, 28, 20, 5);
                    fill(g, accent, 34, 55, 6, 19, 2);
                    fill(g, accent, 60, 55, 6, 19, 2);
                    dot(g, GOLD, 38, 70, 3); dot(g, GOLD, 62, 70, 3);
                    fill(g, 0x7CA9D0, 44, 74, 12, 8, 3);
                    line(g, new Color(accent), 45, 76, 55, 76);
                    line(g, new Color(0x315C94), 50, 83, 50, 89);
                }
                case HOODIE -> {
                    fill(g, accent, 26, 57, 48, 34, 13);
                    fill(g, accentDark, 31, 59, 38, 8, 8);
                    line(g, IVORY, 43, 65, 43, 75); line(g, IVORY, 57, 65, 57, 75);
                    fill(g, accentDark, 39, 79, 22, 8, 6);
                }
                case VARSITY -> {
                    fill(g, accent, 29, 57, 42, 34, 12);
                    fill(g, 0x304B68, 35, 58, 30, 33, 8);
                    fill(g, 0xF9E9CF, 47, 61, 6, 25, 1);
                    line(g, new Color(accentLight), 36, 85, 64, 85);
                    for (int y = 67; y <= 81; y += 7) dot(g, INK, 50, y, 1.8);
                    fill(g, accentLight, 57, 69, 5, 5, 1);
                }
                case PROFESSOR -> {
                    fill(g, 0xEDE3CC, 29, 56, 42, 34, 9);
                    poly(g, 0x8C684B, 30, 58, 43, 61, 50, 76, 50, 90, 29, 90);
                    poly(g, 0x8C684B, 70, 58, 57, 61, 50, 76, 50, 90, 71, 90);
                    line(g, INK, 50, 76, 50, 89);
                    dot(g, GOLD, 50, 79, 2.5); dot(g, GOLD, 50, 85, 2.5);
                    fill(g, accent, 57, 70, 7, 3, 2);
                }
                case ADVENTURE -> {
                    fill(g, 0xE1C69C, 29, 56, 42, 34, 10);
                    poly(g, 0x769363, 30, 59, 45, 64, 47, 90, 29, 90);
                    poly(g, 0x769363, 70, 59, 55, 64, 53, 90, 71, 90);
                    fill(g, 0xB1BF87, 33, 73, 10, 10, 2);
                    fill(g, 0xB1BF87, 57, 73, 10, 10, 2);
                    line(g, INK, 33, 77, 43, 77); line(g, INK, 57, 77, 67, 77);
                    fill(g, accent, 35, 73, 6, 4, 2); fill(g, accent, 59, 73, 6, 4, 2);
                }
                default -> {}
            }
        } finally { g.dispose(); }
    }

    static void drawAccessories(Graphics2D canvas, PandaAppearance appearance, Color playerColor) {
        Graphics2D g = (Graphics2D) canvas.create();
        try {
            int accent = mix(playerColor, Color.WHITE, .25).getRGB();
            int accentDark = mix(playerColor, INK, .28).getRGB();
            int accentLight = mix(playerColor, Color.WHITE, .55).getRGB();
            g.setStroke(new BasicStroke(2.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            switch (appearance.headwear()) {
                case CROWN -> {
                    poly(g, 0xC0882E, 31, 4, 39, 11, 50, 0, 61, 11, 69, 4, 65, 22, 35, 22);
                    poly(g, 0xF9CF6C, 34, 7, 40, 14, 50, 3, 60, 14, 66, 7, 63, 19, 37, 19);
                    dot(g, new Color(accentDark), 50, 15, 5);
                }
                case CAP -> {
                    g.setColor(new Color(accent));
                    g.fill(new Arc2D.Double(29, 3, 42, 26, 0, 180, Arc2D.PIE));
                    fill(g, accentDark, 33, 15, 48, 7, 7);
                    dot(g, IVORY, 50, 9, 5);
                }
                case HEADPHONES -> {
                    g.setColor(new Color(accentLight));
                    g.setStroke(new BasicStroke(5, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    g.draw(new Arc2D.Double(12, 4, 76, 54, 0, 180, Arc2D.OPEN));
                    fill(g, accentDark, 9, 29, 12, 22, 8);
                    fill(g, accentDark, 79, 29, 12, 22, 8);
                    fill(g, accentLight, 10, 33, 6, 14, 4);
                    fill(g, accentLight, 84, 33, 6, 14, 4);
                }
                case NONE -> {}
            }
            // Glasses are separate from headwear; keep the face and eyes visible.
            if (appearance.glasses()) {
                g.setStroke(new BasicStroke(2.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.setColor(new Color(0xBA863B));
                g.draw(new Ellipse2D.Double(22, 24, 26, 25));
                g.draw(new Ellipse2D.Double(52, 24, 26, 25));
                g.drawLine(48, 35, 52, 35);
            }
            if (appearance.bowTie()) {
                poly(g, 0xFFF4D8, 34, 59, 50, 64, 66, 59, 66, 75, 50, 70, 34, 75);
                poly(g, accentDark, 36, 62, 49, 66, 49, 69, 36, 72);
                poly(g, accentDark, 64, 62, 51, 66, 51, 69, 64, 72);
                fill(g, accentLight, 46, 64, 8, 7, 3);
            }
        } finally { g.dispose(); }
    }

    private static Color mix(Color a, Color b, double fraction) {
        return new Color(
                (int) Math.round(a.getRed() * (1-fraction) + b.getRed() * fraction),
                (int) Math.round(a.getGreen() * (1-fraction) + b.getGreen() * fraction),
                (int) Math.round(a.getBlue() * (1-fraction) + b.getBlue() * fraction));
    }
    private static void fill(Graphics2D g, int color, double x, double y, double w, double h, double r) {
        g.setColor(new Color(color)); g.fill(new RoundRectangle2D.Double(x,y,w,h,r,r));
    }
    private static void poly(Graphics2D g, int color, double... xy) {
        Path2D p = new Path2D.Double(); p.moveTo(xy[0], xy[1]);
        for (int i = 2; i < xy.length; i += 2) p.lineTo(xy[i], xy[i+1]);
        p.closePath(); g.setColor(new Color(color)); g.fill(p);
    }
    private static void dot(Graphics2D g, Color c, double x, double y, double d) {
        g.setColor(c); g.fill(new Ellipse2D.Double(x-d/2,y-d/2,d,d));
    }
    private static void line(Graphics2D g, Color c, int x, int y, int x2, int y2) {
        g.setColor(c); g.drawLine(x,y,x2,y2);
    }
}
