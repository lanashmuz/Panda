package View;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;

import Model.PandaAppearance;

/** Single drawing implementation shared by the board and the results podium. */
final class PandaTokenRenderer {
    private PandaTokenRenderer() {}

    static void draw(Graphics2D g2, Color playerColorOutline,
            double x, double y, double size, double lift, double stride, boolean sad) {
        draw(g2, playerColorOutline, x, y, size, lift, stride, sad, PandaAppearance.DEFAULT);
    }

    static void draw(Graphics2D g2, Color playerColorOutline,
            double x, double y, double size, double lift, double stride, boolean sad,
            PandaAppearance appearance) {
        if (size <= 0) return;
        String playerIdentity = GameTheme.colorIdentity(playerColorOutline);
        Color displayColor = GameTheme.displayColor(playerColorOutline);
        Graphics2D panda = (Graphics2D) g2.create();
        try {
            GameTheme.configure(panda);
            panda.translate(x, y);
            panda.scale(size / 100.0, size / 100.0);
            double hop = Math.max(0, Math.min(1, lift));
            double shadowWidth = 72 - 24 * hop;
            panda.setColor(new Color(10, 23, 40, (int) (76 - 36 * hop)));
            panda.fill(new Ellipse2D.Double(50 - shadowWidth / 2, 89, shadowWidth, 9 - 3 * hop));
            panda.translate(0, -31 * hop);
            // A gentle stretch at the top of a jump; feet move in opposite directions.
            panda.translate(50, 91);
            panda.scale(1 - .055 * hop, 1 + .055 * hop);
            panda.translate(-50, -91);
            Color dark = new Color(0x18283A);
            Color fur = new Color(0xFFFEFC);
            // Leave room for the colored border while keeping the token inside its hit area.
            panda.translate(50, 50);
            double outlineScale = GameTheme.highContrast() ? .90 : .95;
            panda.scale(outlineScale, outlineScale);
            panda.translate(-50, -50);
            // A single connected silhouette follows the moving limbs and ears.
            Area outline = new Area();
            addPandaOutline(outline, 12, 53, 23, 28, 25 - stride * 2);
            addPandaOutline(outline, 65, 53, 23, 28, -25 + stride * 2);
            addPandaOutline(outline, 25, 49, 50, 42, 0);
            addPandaOutline(outline, 27, 80 + stride * 1.3, 22, 14, -8);
            addPandaOutline(outline, 51, 80 - stride * 1.3, 22, 14, 8);
            addPandaOutline(outline, 12, 4, 25, 25, sad ? -25 : 0);
            addPandaOutline(outline, 63, 4, 25, 25, sad ? 25 : 0);
            addPandaOutline(outline, 10, 10, 80, 53, 0);
            if (GameTheme.highContrast()) {
                // White outer edge for dark surfaces, black inner edge for light ones.
                panda.setColor(Color.WHITE);
                panda.setStroke(new BasicStroke(19.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                panda.draw(outline);
                panda.setColor(Color.BLACK);
                panda.setStroke(new BasicStroke(15.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                panda.draw(outline);
            }
            panda.setColor(displayColor);
            panda.setStroke(new BasicStroke(11.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            panda.fill(outline);
            panda.draw(outline);
            // Arms, body, belly and little feet.
            pandaOval(panda, 12, 53, 23, 28, dark, 25 - stride * 2);
            pandaOval(panda, 65, 53, 23, 28, dark, -25 + stride * 2);
            pandaOval(panda, 25, 49, 50, 42, dark, 0);
            pandaOval(panda, 32, 62, 36, 24, fur, 0);
            PandaWardrobeRenderer.drawOutfit(panda, appearance.outfit(), displayColor);
            pandaOval(panda, 27, 80 + stride * 1.3, 22, 14, dark, -8);
            pandaOval(panda, 51, 80 - stride * 1.3, 22, 14, dark, 8);
            // Friendly oversized head and black ears.
            pandaOval(panda, 12, 4, 25, 25, dark, sad ? -25 : 0);
            pandaOval(panda, 63, 4, 25, 25, dark, sad ? 25 : 0);
            pandaOval(panda, 17, 8, 15, 14, new Color(0x34465C), 0);
            pandaOval(panda, 68, 8, 15, 14, new Color(0x34465C), 0);
            pandaOval(panda, 10, 10, 80, 53, dark, 0);
            pandaOval(panda, 13, 12, 74, 49, fur, 0);
            pandaOval(panda, 23, 26, 22, 23, dark, 26);
            pandaOval(panda, 55, 26, 22, 23, dark, -26);
            pandaOval(panda, 31, 29, 8, 8, Color.WHITE, 0);
            pandaOval(panda, 62, 29, 8, 8, Color.WHITE, 0);
            pandaOval(panda, 43, 40, 14, 7, dark, 0);
            pandaOval(panda, 19, 45, 10, 5, new Color(0xF3B0BB), 0);
            pandaOval(panda, 71, 45, 10, 5, new Color(0xF3B0BB), 0);
            panda.setColor(dark);
            panda.setStroke(new BasicStroke(2.7f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            if (sad) {
                panda.drawArc(43, 48, 14, 10, 0, 180);
            } else {
                pandaOval(panda, 43, 47, 14, 10, dark, 0);
                pandaOval(panda, 46, 52, 8, 4, new Color(0xF17F96), 0);
            }
            PandaWardrobeRenderer.drawAccessories(panda, appearance, displayColor);
            // Draw exactly one badge after the accessories, using the same hop transform.
            if (size >= 15) {
                PlayerColorMarker.drawBadge(panda, playerIdentity, 62, 63, 35);
            }
        } finally {
            panda.dispose();
        }
    }
    private static void addPandaOutline(Area outline, double x, double y,
            double w, double h, double angle) {
        Ellipse2D ellipse = new Ellipse2D.Double(x, y, w, h);
        AffineTransform rotation = AffineTransform.getRotateInstance(
                Math.toRadians(angle), x + w / 2, y + h / 2);
        outline.add(new Area(rotation.createTransformedShape(ellipse)));
    }
    private static void pandaOval(Graphics2D g, double x, double y, double w,
            double h, Color color, double angle) {
        AffineTransform old = g.getTransform();
        g.rotate(Math.toRadians(angle), x + w / 2, y + h / 2);
        g.setColor(color);
        g.fill(new Ellipse2D.Double(x, y, w, h));
        g.setTransform(old);
    }
}
