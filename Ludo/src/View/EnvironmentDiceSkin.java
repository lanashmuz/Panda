package View;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.PathIterator;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;

/** Cosmetic materials only; values and pip colors remain unchanged. */
public final class EnvironmentDiceSkin {

    private record Palette(
            Color top, Color bottom, Color edge, Color border) {
    }

    private interface Surface {
        Point2D point(double u, double v);
    }

    private static final Palette CLASSIC =
            palette(0xFFFFFF, 0xE1EBF8, 0xAEC1D7, 0xA4B8D2);

    private static final Palette BAMBOO =
            palette(0xF9E6AE, 0xE0BD7A, 0xAE854D, 0xA47B43);

    private static final Palette MOONLIGHT =
            palette(0xF5F4FF, 0xDBE2F6, 0xA3B2D4, 0x7B90B9);

    private static final Palette SNOW =
            palette(0xFCFFFF, 0xCDE9F8, 0x8AB7D1, 0x87B6CF);

    private EnvironmentDiceSkin() {
    }

    private static Palette palette(
            int top, int bottom, int edge, int border) {

        return new Palette(
                new Color(top), new Color(bottom),
                new Color(edge), new Color(border));
    }

    private static Palette palette(GameEnvironment environment) {
        return switch (environment) {
            case BAMBOO -> BAMBOO;
            case MOONLIGHT -> MOONLIGHT;
            case SNOW -> SNOW;
            default -> CLASSIC;
        };
    }

    public static void paintResting(
            Graphics2D graphics, GameEnvironment environment, int size) {

        Graphics2D g = (Graphics2D) graphics.create();

        try {
            Palette p = palette(environment);

            g.setColor(p.edge());
            g.fillRoundRect(0, 3, size - 1, size - 1, 17, 17);

            g.setPaint(new GradientPaint(
                    0, 0, p.top(),
                    size, size, p.bottom()));

            var face = new RoundRectangle2D.Double(
                    0, 0, size - 1, size - 1, 17, 17);

            g.fill(face);

            Graphics2D detail = (Graphics2D) g.create();
            detail.clip(face);

            decorate(detail, environment,
                    (u, v) -> new Point2D.Double(size * u, size * v));

            detail.dispose();

            g.setColor(p.border());
            g.setStroke(new BasicStroke(1.2f));
            g.drawRoundRect(0, 0, size - 1, size - 1, 17, 17);

        } finally {
            g.dispose();
        }
    }

    public static void paintRolling(
            Graphics2D graphics, GameEnvironment environment,
            Path2D polygon, double light) {

        Graphics2D g = (Graphics2D) graphics.create();

        try {
            Palette p = palette(environment);

            if (environment == GameEnvironment.CLASSIC) {
                int shade = (int) (200 + 52 * Math.min(1, light));

                g.setColor(new Color(
                        shade,
                        Math.min(255, shade + 5),
                        Math.min(255, shade + 12)));
            } else {
                Rectangle2D bounds = polygon.getBounds2D();
                double amount = .68 + .32 * Math.min(1, light);

                g.setPaint(new GradientPaint(
                        (float) bounds.getMinX(),
                        (float) bounds.getMinY(),
                        shade(p.top(), amount),
                        (float) bounds.getMaxX(),
                        (float) bounds.getMaxY(),
                        shade(p.bottom(), amount)));
            }

            g.fill(polygon);
            g.clip(polygon);

            decorate(g, environment, surface(polygon));

        } finally {
            g.dispose();
        }

        graphics.setColor(
                environment == GameEnvironment.CLASSIC
                        ? new Color(143, 163, 187)
                        : palette(environment).border());

        graphics.setStroke(new BasicStroke(1.1f));
        graphics.draw(polygon);
    }

    private static Color shade(Color color, double amount) {
        return new Color(
                (int) (color.getRed() * amount),
                (int) (color.getGreen() * amount),
                (int) (color.getBlue() * amount));
    }

    private static Surface surface(Path2D polygon) {
        Point2D[] corners = new Point2D[4];
        PathIterator iterator = polygon.getPathIterator(null);

        double[] coordinates = new double[6];
        int count = 0;

        while (!iterator.isDone() && count < 4) {
            int type = iterator.currentSegment(coordinates);

            if (type == PathIterator.SEG_MOVETO
                    || type == PathIterator.SEG_LINETO) {

                corners[count++] = new Point2D.Double(
                        coordinates[0], coordinates[1]);
            }

            iterator.next();
        }

        if (count != 4) {
            throw new IllegalArgumentException(
                    "A dice face needs four corners.");
        }

        return (u, v) -> new Point2D.Double(
                (1-u)*(1-v)*corners[0].getX()
                        + u*(1-v)*corners[1].getX()
                        + u*v*corners[2].getX()
                        + (1-u)*v*corners[3].getX(),

                (1-u)*(1-v)*corners[0].getY()
                        + u*(1-v)*corners[1].getY()
                        + u*v*corners[2].getY()
                        + (1-u)*v*corners[3].getY());
    }

    private static void decorate(
            Graphics2D g, GameEnvironment environment, Surface surface) {

        g.setStroke(new BasicStroke(.65f));

        if (environment == GameEnvironment.BAMBOO) {
            g.setColor(new Color(142, 101, 46, 55));

            for (double row : new double[]{.17, .35, .54, .73, .9}) {
                Path2D grain = new Path2D.Double();

                for (int i = 0; i <= 20; i++) {
                    double u = .03 + i * .047;

                    Point2D point = surface.point(
                            u, row + .018 * Math.sin(u * 8 + row * 5));

                    if (i == 0) {
                        grain.moveTo(point.getX(), point.getY());
                    } else {
                        grain.lineTo(point.getX(), point.getY());
                    }
                }

                g.draw(grain);
            }

            g.setColor(new Color(151, 110, 51, 105));
            line(g, surface, .1, .12, .1, .88);

            g.setColor(new Color(255, 244, 200, 160));
            line(g, surface, .13, .12, .13, .88);

        } else if (environment == GameEnvironment.MOONLIGHT) {
            star(g, surface, .12, .12, .04, new Color(0xC9A75B));
            star(g, surface, .88, .12, .03, new Color(0x9BAFD4));
            star(g, surface, .88, .88, .04, new Color(0xC9A75B));

        } else if (environment == GameEnvironment.SNOW) {
            g.setColor(new Color(255, 255, 255, 155));

            g.fill(path(surface,
                    .04, .12, .24, .04,
                    .72, .04, .18, .2));

            g.setColor(new Color(93, 164, 200, 75));
            line(g, surface, .88, .4, .94, .65);
            line(g, surface, .94, .65, .82, .91);

            g.setColor(new Color(255, 255, 255, 200));
            line(g, surface, .1, .86, .42, .94);
        }
    }

    private static void star(
            Graphics2D g, Surface surface,
            double x, double y, double radius, Color color) {

        g.setColor(color);

        g.fill(path(surface,
                x, y-radius,
                x+radius*.25, y-radius*.25,
                x+radius, y,
                x+radius*.25, y+radius*.25,
                x, y+radius,
                x-radius*.25, y+radius*.25,
                x-radius, y,
                x-radius*.25, y-radius*.25));
    }

    private static Path2D path(Surface surface, double... points) {
        Path2D result = new Path2D.Double();

        for (int i = 0; i < points.length; i += 2) {
            Point2D point = surface.point(points[i], points[i + 1]);

            if (i == 0) {
                result.moveTo(point.getX(), point.getY());
            } else {
                result.lineTo(point.getX(), point.getY());
            }
        }

        result.closePath();
        return result;
    }

    private static void line(
            Graphics2D g, Surface surface,
            double u1, double v1, double u2, double v2) {

        g.draw(new Line2D.Double(
                surface.point(u1, v1),
                surface.point(u2, v2)));
    }
}