package View;

import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.util.function.Supplier;

import javax.swing.Icon;

/** Shared color-independent player symbols for board and player controls. */
final class PlayerColorMarker {

    private PlayerColorMarker() { }

    static boolean enabled() {
        return AccessibilitySettings.isColorblindModeEnabled()
                || AccessibilitySettings.isHighContrastModeEnabled();
    }

    static String shapeName(String color) {
        if (color == null) return "";

        return switch (color) {
            case "Red" -> "circle";
            case "Blue" -> "triangle";
            case "Green" -> "diamond";
            case "Yellow" -> "square";
            default -> "";
        };
    }

    /** Dark badge with a high-contrast white geometric symbol. */
    static void drawBadge(Graphics2D graphics, String color,
            double x, double y, double size) {

        if (!enabled() || shapeName(color).isEmpty() || size < 5) {
            return;
        }

        Graphics2D g = (Graphics2D) graphics.create();

        try {
            GameTheme.configure(g);

            g.translate(x, y);
            g.scale(size / 20.0, size / 20.0);

            g.setColor(Color.WHITE);
            g.fill(new Ellipse2D.Double(0, 0, 20, 20));

            g.setColor(new Color(0x17263A));
            g.fill(new Ellipse2D.Double(1.3, 1.3, 17.4, 17.4));

            g.setColor(Color.WHITE);

            switch (color) {
                case "Red" ->
                    g.fill(new Ellipse2D.Double(5.5, 5.5, 9, 9));

                case "Blue" -> {
                    Path2D triangle = new Path2D.Double();
                    triangle.moveTo(10, 4.6);
                    triangle.lineTo(15.5, 14.8);
                    triangle.lineTo(4.5, 14.8);
                    triangle.closePath();
                    g.fill(triangle);
                }

                case "Green" -> {
                    Path2D diamond = new Path2D.Double();
                    diamond.moveTo(10, 4.4);
                    diamond.lineTo(15.6, 10);
                    diamond.lineTo(10, 15.6);
                    diamond.lineTo(4.4, 10);
                    diamond.closePath();
                    g.fill(diamond);
                }

                case "Yellow" ->
                    g.fill(new Rectangle2D.Double(5.5, 5.5, 9, 9));

                default -> { }
            }

        } finally {
            g.dispose();
        }
    }

    /** Retains the existing label layout when accessibility is disabled. */
    static Icon activePlayerIcon(Supplier<String> color) {

        return new Icon() {

            private boolean visible() {
                return enabled()
                        && !shapeName(color.get()).isEmpty();
            }

            @Override
            public int getIconWidth() {
                return visible() ? 21 : 0;
            }

            @Override
            public int getIconHeight() {
                return visible() ? 17 : 0;
            }

            @Override
            public void paintIcon(Component c, Graphics graphics,
                    int x, int y) {

                if (visible()) {
                    drawBadge((Graphics2D) graphics,
                            color.get(), x, y, 17);
                }
            }
        };
    }
}