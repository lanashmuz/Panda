package View;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.RoundRectangle2D;

/** Draws the book-carrying question mascot in the style of the board pandas. */
final class QuestionPandaRenderer {
    private static final Color INK = new Color(0x18283A);
    private static final Color FUR = new Color(0xFFFEFC);
    private static final Color INNER_EAR = new Color(0x34465C);
    private static final Color PINK = new Color(0xF3B0BB);
    private static final Color GOLD = new Color(0xF5D27D);
    private static final Color OUTLINE = new Color(0x9BB6D0);

    private QuestionPandaRenderer() { }

    static void draw(Graphics2D graphics, double x, double y, double size) {
        if (size <= 0) return;
        Graphics2D g = (Graphics2D) graphics.create();
        try {
            GameTheme.configure(g);
            g.translate(x, y);
            double scale = size / 160.0;
            g.scale(scale, scale);

            // Feet, rounded body and the oversized friendly panda head.
            ellipse(g, new Color(0, 0, 0, 55), 20, 147, 120, 10);
            outlinedOval(g, 40, 124, 34, 24, INK, OUTLINE, 1.6f);
            outlinedOval(g, 83, 124, 34, 24, INK, OUTLINE, 1.6f);
            outlinedOval(g, 31, 71, 98, 69, INK, OUTLINE, 2f);
            ellipse(g, FUR, 50, 89, 60, 44);

            outlinedOval(g, 23, 6, 39, 38, INK, OUTLINE, 1.7f);
            outlinedOval(g, 100, 6, 39, 38, INK, OUTLINE, 1.7f);
            ellipse(g, INNER_EAR, 30, 13, 25, 25);
            ellipse(g, INNER_EAR, 107, 13, 25, 25);
            outlinedOval(g, 20, 16, 123, 78, FUR, INK, 3f);

            // Eye patches, upward glance and blush match the token palette.
            ellipse(g, INK, 40, 35, 31, 34);
            ellipse(g, INK, 93, 34, 31, 34);
            ellipse(g, Color.WHITE, 48, 39, 17, 23);
            ellipse(g, Color.WHITE, 101, 38, 17, 23);
            ellipse(g, INK, 55, 39, 11, 17);
            ellipse(g, INK, 108, 38, 11, 17);
            ellipse(g, Color.WHITE, 59, 40, 4, 5);
            ellipse(g, Color.WHITE, 112, 39, 4, 5);
            ellipse(g, PINK, 31, 66, 17, 7);
            ellipse(g, PINK, 118, 66, 15, 7);
            ellipse(g, INK, 73, 63, 17, 9);

            // Round spectacles with a light metallic rim and bridge.
            g.setStroke(new BasicStroke(2.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.setColor(GOLD);
            g.draw(new Ellipse2D.Double(34, 29, 43, 43));
            g.draw(new Ellipse2D.Double(87, 28, 43, 43));
            g.draw(new Line2D.Double(77, 47, 87, 46));
            g.draw(new Line2D.Double(28, 42, 34, 43));
            g.draw(new Line2D.Double(130, 42, 136, 39));
            ellipse(g, INK, 76, 76, 10, 7);

            // Two books against the belly, and one paw supporting the stack.
            book(g, 40, 85, 34, 51, -12, new Color(0xC89635));
            book(g, 58, 90, 38, 51, 8, new Color(0x265A91));
            outlinedOval(g, 24, 97, 42, 24, INK, OUTLINE, 1.2f);
            // Other paw rests under the chin in a thinking pose.
            Graphics2D paw = (Graphics2D) g.create();
            try {
                paw.rotate(Math.toRadians(-35), 116, 94);
                outlinedOval(paw, 103, 70, 26, 51, INK, OUTLINE, 1.3f);
            } finally {
                paw.dispose();
            }
        } finally {
            g.dispose();
        }
    }

    private static void book(Graphics2D graphics, double x, double y,
            double w, double h, double angle, Color cover) {
        Graphics2D g = (Graphics2D) graphics.create();
        try {
            g.rotate(Math.toRadians(angle), x + w / 2, y + h / 2);
            g.setColor(INK);
            g.fill(new RoundRectangle2D.Double(x, y, w, h, 6, 6));
            g.setColor(FUR);
            g.fill(new RoundRectangle2D.Double(x + 4, y + 2, w - 6, h - 3, 4, 4));
            g.setColor(cover);
            g.fill(new RoundRectangle2D.Double(x, y + 5, w - 1, h - 5, 5, 5));
            g.setColor(GOLD);
            g.setStroke(new BasicStroke(1.4f));
            g.draw(new RoundRectangle2D.Double(x + 7, y + 11, w - 13, h - 19, 3, 3));
            g.draw(new Line2D.Double(x + 5, y + 8, x + 5, y + h - 4));
        } finally {
            g.dispose();
        }
    }

    private static void ellipse(Graphics2D g, Color color, double x, double y, double w, double h) {
        g.setColor(color);
        g.fill(new Ellipse2D.Double(x, y, w, h));
    }

    private static void outlinedOval(Graphics2D g, double x, double y, double w, double h,
            Color fill, Color outline, float stroke) {
        Ellipse2D shape = new Ellipse2D.Double(x, y, w, h);
        g.setColor(fill);
        g.fill(shape);
        g.setColor(outline);
        g.setStroke(new BasicStroke(stroke));
        g.draw(shape);
    }
}