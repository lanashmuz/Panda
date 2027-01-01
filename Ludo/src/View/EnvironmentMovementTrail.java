package View;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;

/** A short cosmetic trail driven by the existing hop progress. */
public final class EnvironmentMovementTrail {

    private EnvironmentMovementTrail() { }

    public static void draw(
            Graphics2D graphics,
            GameEnvironment environment,
            Rectangle from,
            Rectangle to,
            double progress) {

        if (environment == GameEnvironment.CLASSIC
                || progress <= 0 || progress >= 1) {
            return;
        }

        double t = Math.max(0, Math.min(1, progress));
        double dx = to.getCenterX() - from.getCenterX();
        double dy = to.getCenterY() - from.getCenterY();
        double distance = Math.hypot(dx, dy);

        if (distance < .01) {
            return;
        }

        double directionX = dx / distance;
        double directionY = dy / distance;
        double normalX = -directionY;
        double normalY = directionX;

        double fadeOut = Math.min(1, (1 - t) / .18);

        for (int i = 0; i < 6; i++) {
            int pair = i / 2;

            double delay = .03 + pair * .20 + (i % 2) * .05;
            double sample = t - delay;

            if (sample <= 0) {
                continue;
            }

            double size = from.width
                    + (to.width - from.width) * sample;

            double offset = (i % 2 == 0 ? 1 : -1)
                    * size * (.58 + pair * .04);

            double x = from.getCenterX()
                    + dx * sample
                    - directionX * size * .32
                    + normalX * offset;

            double y = from.getCenterY()
                    + dy * sample
                    - directionY * size * .32
                    + normalY * offset;

            double radius = Math.max(3, size * .22)
                    * (1 - pair * .12);

            float alpha = (float) (.95 * (1 - pair * .12)
                    * Math.min(1, sample / .10)
                    * fadeOut);

            Graphics2D g = (Graphics2D) graphics.create();

            try {
                GameTheme.configure(g);

                g.setComposite(
                        AlphaComposite.SrcOver.derive(alpha));

                g.translate(x, y);

                g.rotate(
                        Math.atan2(dy, dx)
                                + Math.sin(t * 3 * Math.PI + i) * .4);

                switch (environment) {
                    case BAMBOO -> leaf(g, radius);
                    case MOONLIGHT -> star(g, radius);
                    case SNOW -> snowflake(g, radius);
                    default -> {
                    }
                }
            } finally {
                g.dispose();
            }
        }
    }

    private static void leaf(Graphics2D g, double radius) {
        Path2D leaf = new Path2D.Double();

        leaf.moveTo(-radius, 0);

        leaf.curveTo(
                -radius * .25, -radius * .9,
                radius * .65, -radius * .5,
                radius, 0);

        leaf.curveTo(
                radius * .5, radius * .55,
                -radius * .2, radius * .8,
                -radius, 0);

        g.setPaint(new GradientPaint(
                (float) -radius, 0, new Color(0x87B94B),
                (float) radius, 0, new Color(0x387537)));

        g.fill(leaf);

        g.setColor(new Color(0x306833));
        g.setStroke(new BasicStroke(.7f));
        g.draw(leaf);

        g.setColor(new Color(0xC6DEA0));

        g.draw(new Line2D.Double(
                -radius * .7, 0,
                radius * .7, 0));
    }

    private static void star(Graphics2D g, double radius) {
        Path2D star = new Path2D.Double();

        star.moveTo(0, -radius);
        star.lineTo(radius * .25, -radius * .25);
        star.lineTo(radius, 0);
        star.lineTo(radius * .25, radius * .25);
        star.lineTo(0, radius);
        star.lineTo(-radius * .25, radius * .25);
        star.lineTo(-radius, 0);
        star.lineTo(-radius * .25, -radius * .25);
        star.closePath();

        g.setColor(new Color(0xF0C867));
        g.fill(star);

        g.setColor(new Color(0xB58B38));
        g.setStroke(new BasicStroke(.6f));
        g.draw(star);
    }

    private static void snowflake(Graphics2D g, double radius) {
        g.setColor(new Color(0x69A9CF));

        g.setStroke(new BasicStroke(
                1f,
                BasicStroke.CAP_ROUND,
                BasicStroke.JOIN_ROUND));

        for (int i = 0; i < 6; i++) {
            double angle = Math.PI * i / 3;

            double x = Math.cos(angle);
            double y = Math.sin(angle);

            g.draw(new Line2D.Double(
                    0, 0,
                    x * radius, y * radius));

            for (int side : new int[] { -1, 1 }) {
                double branch = angle + side * Math.PI / 3;

                double bx = x * radius * .58
                        + Math.cos(branch) * radius * .28;

                double by = y * radius * .58
                        + Math.sin(branch) * radius * .28;

                g.draw(new Line2D.Double(
                        x * radius * .58,
                        y * radius * .58,
                        bx, by));
            }
        }
    }
}
