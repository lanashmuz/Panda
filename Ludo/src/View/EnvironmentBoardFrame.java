package View;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.geom.AffineTransform;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;

/** Responsive decorative borders outside the playable board. */
public final class EnvironmentBoardFrame {

    private record Geometry(Rectangle outer, Rectangle board, int rim) {
    }

    private EnvironmentBoardFrame() {
    }

    private static Geometry geometry(
            GameEnvironment environment, int width, int height) {

        int rim = Math.max(12,
                Math.min(24, Math.min(width, height) / 28));

        int top = environment == GameEnvironment.SNOW
                ? rim * 2 : rim;

        int size = Math.max(0,
                Math.min(width - 2 * rim - 8,
                        height - top - rim - 8));

        int frameWidth = size + 2 * rim;
        int frameHeight = size + top + rim;

        int x = (width - frameWidth) / 2;
        int y = (height - frameHeight) / 2;

        return new Geometry(
                new Rectangle(x, y, frameWidth, frameHeight),
                new Rectangle(x + rim, y + top, size, size),
                rim);
    }

    public static Rectangle boardBounds(
            GameEnvironment environment, int width, int height) {

        return geometry(environment, width, height).board();
    }

    public static void draw(Graphics2D graphics,
                            GameEnvironment environment,
                            int width, int height) {

        Geometry geometry = geometry(environment, width, height);
        Rectangle outer = geometry.outer();
        Rectangle board = geometry.board();

        if (board.width <= 0) return;

        Graphics2D g = (Graphics2D) graphics.create();

        try {
            GameTheme.configure(g);

            g.setColor(new Color(0, 0, 0, 65));
            g.fillRoundRect(
                    outer.x + 2, outer.y + 4,
                    outer.width, outer.height, 24, 24);

            g.setPaint(new GradientPaint(
                    outer.x, outer.y, environment.boardTop,
                    outer.x + outer.width,
                    outer.y + outer.height,
                    environment.boardBottom));

            g.fillRoundRect(
                    outer.x, outer.y,
                    outer.width, outer.height, 22, 22);

            g.setColor(new Color(0x10263F));
            g.fillRoundRect(
                    board.x, board.y,
                    board.width, board.height, 8, 8);

            // Prevent decorations from covering the playing area.
            Area decorationArea =
                    new Area(new Rectangle(0, 0, width, height));

            decorationArea.subtract(new Area(board));
            g.clip(decorationArea);

            g.setColor(environment.boardBorder);
            g.setStroke(new BasicStroke(1.5f));

            g.drawRoundRect(
                    outer.x, outer.y,
                    outer.width - 1, outer.height - 1, 22, 22);

            switch (environment) {
                case BAMBOO -> bamboo(g, geometry);
                case SNOW -> snow(g, geometry);
                case MOONLIGHT -> moonlight(g, geometry);
                default -> {
                }
            }

            g.setColor(new Color(0, 0, 0, 105));
            g.setStroke(new BasicStroke(2f));

            g.drawRoundRect(
                    board.x - 1, board.y - 1,
                    board.width + 1, board.height + 1, 8, 8);

        } finally {
            g.dispose();
        }
    }

    private static void bamboo(Graphics2D g, Geometry geometry) {
        Rectangle f = geometry.outer();
        double r = geometry.rim();

        bambooRail(g, f.x + r * .35, f.y + r * .12,
                f.width - r * .7, r * .82, false);

        bambooRail(g, f.x + r * .35,
                f.y + f.height - r * .94,
                f.width - r * .7, r * .82, false);

        bambooRail(g, f.x + r * .12, f.y + r * .4,
                f.height - r * .8, r * .82, true);

        bambooRail(g, f.x + f.width - r * .94,
                f.y + r * .4,
                f.height - r * .8, r * .82, true);

        leaf(g, f.x + r * .5, f.y + r * .6, -.25, r * 1.1);
        leaf(g, f.x + r * .5, f.y + r * .6, 1.5, r);

        leaf(g, f.x + f.width - r * .5,
                f.y + f.height - r * .5, 3.0, r * 1.1);
    }

    private static void bambooRail(
            Graphics2D graphics, double x, double y,
            double length, double thickness, boolean vertical) {

        Graphics2D g = (Graphics2D) graphics.create();

        if (vertical) {
            g.translate(x + thickness, y);
            g.rotate(Math.PI / 2);
        } else {
            g.translate(x, y);
        }

        g.setPaint(new GradientPaint(
                0, 0, new Color(0xF2D995),
                0, (float) thickness, new Color(0x9C682D)));

        var rail = new RoundRectangle2D.Double(
                0, 0, length, thickness, thickness, thickness);

        g.fill(rail);

        g.setColor(new Color(0x795027));
        g.setStroke(new BasicStroke(1f));
        g.draw(rail);

        g.setColor(new Color(255, 242, 191, 180));
        g.drawLine((int) thickness, 3,
                (int) (length - thickness), 3);

        for (int i = 1; i <= 3; i++) {
            double gy = thickness * (.2 + i * .16);

            Path2D grain = new Path2D.Double();
            grain.moveTo(thickness * .5, gy);

            grain.curveTo(
                    length * .3, gy - 2,
                    length * .6, gy + 2,
                    length - thickness * .5, gy);

            g.setColor(new Color(114, 76, 31, 70));
            g.draw(grain);
        }

        for (double fraction : new double[]{.18, .44, .71, .91}) {
            int node = (int) (length * fraction);

            g.setColor(new Color(0x90602C));
            g.fillRoundRect(
                    node - 2, 1, 4,
                    Math.max(1, (int) thickness - 2), 3, 3);

            g.setColor(new Color(255, 236, 168, 190));
            g.drawLine(node + 2, 3,
                    node + 2, (int) thickness - 3);
        }

        g.dispose();
    }

    private static void leaf(
            Graphics2D graphics, double x, double y,
            double angle, double length) {

        Graphics2D g = (Graphics2D) graphics.create();
        g.translate(x, y);
        g.rotate(angle);

        Path2D leaf = new Path2D.Double();
        leaf.moveTo(0, 0);

        leaf.quadTo(
                length * .25, -length * .65,
                length, -length * .1);

        leaf.quadTo(
                length * .5, length * .2, 0, 0);

        g.setPaint(new GradientPaint(
                0, 0, new Color(0x3F7635),
                (float) length, 0, new Color(0x95BA4B)));

        g.fill(leaf);

        g.setColor(new Color(0x476C2B));
        g.drawLine(0, 0,
                (int) (length * .88),
                (int) (-length * .1));

        g.dispose();
    }

    private static void snow(Graphics2D g, Geometry geometry) {
        Rectangle f = geometry.outer();
        double r = geometry.rim();

        g.setColor(new Color(235, 250, 255, 175));
        g.setStroke(new BasicStroke(2f));
        g.drawRoundRect(
                f.x + 3, f.y + 3,
                f.width - 6, f.height - 6, 20, 20);

        Area bank = new Area(new RoundRectangle2D.Double(
                f.x + 1, f.y + r * .72,
                f.width - 2, r * .62, r, r));

        int drifts = Math.max(5, f.width / 90);
        double step = f.width / (double) drifts;

        for (int i = 0; i < drifts; i++) {
            double x = f.x + (i + .5) * step;

            double y = f.y + r *
                    (.08 + .3 * (.5 + .5 * Math.sin(i * 1.8)));

            bank.add(new Area(new Ellipse2D.Double(
                    x - step * .7, y,
                    step * 1.4,
                    r * (1.0 + .22 * Math.cos(i)))));
        }

        g.setColor(new Color(46, 87, 124, 85));
        g.fill(bank.createTransformedArea(
                AffineTransform.getTranslateInstance(0, 3)));

        g.setPaint(new GradientPaint(
                0, f.y, Color.WHITE,
                0, (float) (f.y + r * 1.6),
                new Color(0xD6EAF8)));

        g.fill(bank);

        for (double fraction : new double[]{.14, .36, .68, .87}) {
            double x = f.x + f.width * fraction;
            double y = f.y + r * 1.15;

            Path2D icicle = new Path2D.Double();
            icicle.moveTo(x - r * .15, y);

            icicle.quadTo(
                    x - r * .04, y + r * .45,
                    x, y + r * .65);

            icicle.quadTo(
                    x + r * .1, y + r * .4,
                    x + r * .15, y);

            icicle.closePath();

            g.setPaint(new GradientPaint(
                    (float) (x - r * .15), 0,
                    new Color(0xD2E9FA),
                    (float) (x + r * .15), 0,
                    Color.WHITE));

            g.fill(icicle);
        }

        g.setColor(new Color(0xF4FCFF));

        g.fill(new Ellipse2D.Double(
                f.x + r * .1,
                f.y + f.height - r * .85,
                r * 1.5, r * .7));

        g.fill(new Ellipse2D.Double(
                f.x + f.width - r * 1.7,
                f.y + f.height - r * .85,
                r * 1.5, r * .7));

        sparkle(g, f.x + r * .5,
                f.y + f.height * .36,
                r * .19, Color.WHITE);

        sparkle(g, f.x + f.width - r * .5,
                f.y + f.height * .66,
                r * .19, Color.WHITE);
    }

    private static void moonlight(Graphics2D g, Geometry geometry) {
        Rectangle f = geometry.outer();
        double r = geometry.rim();

        for (int glow = 3; glow >= 1; glow--) {
            g.setColor(new Color(128, 184, 241, 28));
            g.setStroke(new BasicStroke(glow * 2f));

            g.drawRoundRect(
                    f.x + 4, f.y + 4,
                    f.width - 8, f.height - 8, 20, 20);
        }

        g.setColor(new Color(0xB8D4F0));
        g.setStroke(new BasicStroke(1.2f));

        g.drawRoundRect(
                f.x + 4, f.y + 4,
                f.width - 8, f.height - 8, 20, 20);

        sparkle(g, f.x + f.width * .23,
                f.y + r * .5, r * .19, new Color(0xFFE6AE));

        sparkle(g, f.x + f.width * .72,
                f.y + r * .5, r * .15, Color.WHITE);

        sparkle(g, f.x + r * .5,
                f.y + f.height * .44, r * .16, Color.WHITE);

        sparkle(g, f.x + f.width - r * .5,
                f.y + f.height * .7,
                r * .19, new Color(0xFFE6AE));

        sparkle(g, f.x + f.width * .35,
                f.y + f.height - r * .5,
                r * .18, Color.WHITE);
    }

    private static void sparkle(
            Graphics2D g, double x, double y,
            double radius, Color color) {

        Path2D star = new Path2D.Double();

        star.moveTo(x, y - radius);
        star.lineTo(x + radius * .24, y - radius * .24);
        star.lineTo(x + radius, y);
        star.lineTo(x + radius * .24, y + radius * .24);
        star.lineTo(x, y + radius);
        star.lineTo(x - radius * .24, y + radius * .24);
        star.lineTo(x - radius, y);
        star.lineTo(x - radius * .24, y - radius * .24);
        star.closePath();

        g.setColor(color);
        g.fill(star);
    }
}