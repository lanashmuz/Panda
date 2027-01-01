package View;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.event.HierarchyEvent;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.beans.PropertyChangeListener;
import java.util.Objects;

import javax.swing.JPanel;
import javax.swing.JRootPane;
import javax.swing.JViewport;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.event.ChangeListener;

/** Decorative companion, independent of game state. */
public final class PandaCompanionPanel extends JPanel {
    private static final long serialVersionUID = 1L;

    private static final Color INK = new Color(0x25303B);
    private static final Color FUR = new Color(0xFFFDF6);

    private GameEnvironment environment = GameEnvironment.CLASSIC;
    private double seconds;
    private long lastTick;
    private JViewport viewport;
    private JRootPane motionRoot;
    private final PropertyChangeListener motionListener = event -> {
        updateAnimation();
        repaint();
    };

    private final Timer animation = new Timer(40, event -> tick());
    private final ChangeListener viewportListener =
            event -> updateAnimation();

    public PandaCompanionPanel() {
        setOpaque(false);
        setFocusable(false);
        setPreferredSize(new Dimension(220, 145));
        setName("game.pandaCompanion");

        getAccessibleContext()
                .setAccessibleName("Environment panda companion");

        setVisible(false);
        animation.setCoalesce(true);

        addComponentListener(new java.awt.event.ComponentAdapter() {
            @Override public void componentResized(java.awt.event.ComponentEvent event) {
                updateAnimation();
            }
        });
        addHierarchyListener(event -> {
            if ((event.getChangeFlags()
                    & HierarchyEvent.SHOWING_CHANGED) != 0) {
                updateAnimation();
            }
        });
    }

    public void setEnvironment(GameEnvironment selected) {
        Objects.requireNonNull(selected);

        if (environment == selected) return;

        environment = selected;
        seconds = 0;
        lastTick = System.nanoTime();

        setVisible(environment != GameEnvironment.CLASSIC);

        getAccessibleContext().setAccessibleDescription(
                switch (environment) {
                    case BAMBOO -> "A panda enjoying a bamboo snack";
                    case MOONLIGHT -> "A sleepy panda resting in the moonlight";
                    case SNOW -> "A panda warming its paws in a red scarf";
                    default -> "";
                });

        revalidate();
        repaint();
        updateAnimation();
    }

    @Override
    public void addNotify() {
        super.addNotify();

        motionRoot = SwingUtilities.getRootPane(this);
        if (motionRoot != null) {
            motionRoot.addPropertyChangeListener(AccessibilitySettings.MOTION_PROPERTY, motionListener);
        }
        viewport = (JViewport) SwingUtilities.getAncestorOfClass(
                JViewport.class, this);

        if (viewport != null) {
            viewport.addChangeListener(viewportListener);
        }

        updateAnimation();
    }

    @Override
    public void removeNotify() {
        animation.stop();

        if (motionRoot != null) {
            motionRoot.removePropertyChangeListener(AccessibilitySettings.MOTION_PROPERTY, motionListener);
            motionRoot = null;
        }
        if (viewport != null) {
            viewport.removeChangeListener(viewportListener);
        }

        viewport = null;
        super.removeNotify();
    }

    private boolean shouldAnimate() {
        return !AccessibilitySettings.isReducedMotionEnabled()
                && environment != GameEnvironment.CLASSIC
                && isShowing()
                && !getVisibleRect().isEmpty();
    }

    private void updateAnimation() {
        if (shouldAnimate()) {
            if (!animation.isRunning()) {
                lastTick = System.nanoTime();
                animation.start();
            }
        } else {
            animation.stop();
        }
    }

    private void tick() {
        if (!shouldAnimate()) {
            animation.stop();
            return;
        }

        long now = System.nanoTime();
        seconds += (now - lastTick) / 1_000_000_000.0;
        lastTick = now;

        repaint();
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);

        if (environment == GameEnvironment.CLASSIC || getWidth() <= 0 || getHeight() <= 0) return;

        Graphics2D g = (Graphics2D) graphics.create();

        try {
            GameTheme.configure(g);

            double scale = Math.min(
                    getWidth() / 220.0,
                    getHeight() / 165.0);

            g.translate(
                    (getWidth() - 220 * scale) / 2,
                    (getHeight() - 165 * scale) / 2);

            g.scale(scale, scale);
            g.translate(10, 0);

            drawPanda(g, environment, AccessibilitySettings.isReducedMotionEnabled() ? 0 : seconds);
        } finally {
            g.dispose();
        }
    }

    private static void drawPanda(
            Graphics2D g, GameEnvironment environment, double time) {

        g.setColor(new Color(13, 29, 38, 45));
        g.fill(new Ellipse2D.Double(48, 146, 110, 11));

        if (environment == GameEnvironment.SNOW) {
            g.setColor(new Color(0xDAECF7));
            g.fill(new Ellipse2D.Double(44, 140, 121, 17));

            g.setColor(new Color(0xF8FDFF));
            g.fill(new Ellipse2D.Double(48, 138, 113, 15));

        } else if (environment == GameEnvironment.MOONLIGHT) {
            g.setColor(new Color(161, 184, 222, 115));
            g.fill(new Ellipse2D.Double(43, 137, 115, 20));
            g.fill(new Ellipse2D.Double(56, 132, 40, 22));
            g.fill(new Ellipse2D.Double(111, 134, 38, 19));
        }

        // Gentle breathing.
        g.translate(0, Math.sin(time * 1.7) * 1.1);

        g.setPaint(new GradientPaint(
                0, 82, new Color(0x34414C),
                0, 147, new Color(0x19232C)));

        g.fill(new Ellipse2D.Double(64, 82, 76, 65));

        ellipse(g, FUR, 78, 99, 48, 36, 0);
        ellipse(g, INK, 53, 96, 29, 37, -20);
        ellipse(g, INK, 122, 96, 29, 37, 20);

        ellipse(g, INK, 51, 127, 43, 25, -17);
        ellipse(g, INK, 110, 127, 43, 25, 17);

        ellipse(g, new Color(0xA78B88), 64, 136, 17, 10, -17);
        ellipse(g, new Color(0xA78B88), 122, 136, 17, 10, 17);

        for (int i = 0; i < 3; i++) {
            ellipse(g, new Color(0xB79D98),
                    61 + i * 6, 131, 4, 4, 0);

            ellipse(g, new Color(0xB79D98),
                    122 + i * 6, 131, 4, 4, 0);
        }

        Graphics2D head = (Graphics2D) g.create();

        if (environment == GameEnvironment.MOONLIGHT) {
            head.rotate(
                    Math.sin(time * .6) * .035 + .07,
                    101, 96);
        }

        ellipse(head, INK, 44, 20, 32, 32, -8);
        ellipse(head, INK, 126, 20, 32, 32, 8);

        ellipse(head, new Color(0x43505B), 52, 27, 16, 16, 0);
        ellipse(head, new Color(0x43505B), 134, 27, 16, 16, 0);

        head.setPaint(new GradientPaint(
                0, 30, Color.WHITE,
                0, 107, new Color(0xEFE9DB)));

        var face = new Ellipse2D.Double(49, 29, 106, 76);
        head.fill(face);

        head.setColor(INK);
        head.setStroke(new BasicStroke(1.8f));
        head.draw(face);

        ellipse(head, INK, 66, 51, 24, 29, 23);
        ellipse(head, INK, 113, 51, 24, 29, -23);

        boolean blink = time % 5.8 > 5.57;
        boolean sleepy = environment == GameEnvironment.MOONLIGHT;

        head.setColor(FUR);
        head.setStroke(new BasicStroke(
                2.3f, BasicStroke.CAP_ROUND,
                BasicStroke.JOIN_ROUND));

        if (blink || sleepy) {
            head.drawArc(72, 61, 12, 8, 185, 170);
            head.drawArc(119, 61, 12, 8, 185, 170);
        } else {
            ellipse(head, Color.WHITE, 74, 60, 9, 11, 0);
            ellipse(head, Color.WHITE, 119, 60, 9, 11, 0);
            ellipse(head, INK, 78, 64, 4, 5, 0);
            ellipse(head, INK, 120, 64, 4, 5, 0);
        }

        ellipse(head, new Color(236, 157, 165, 120),
                57, 77, 15, 8, 0);

        ellipse(head, new Color(236, 157, 165, 120),
                132, 77, 15, 8, 0);

        Path2D nose = new Path2D.Double();
        nose.moveTo(93, 74);
        nose.quadTo(101, 70, 109, 74);
        nose.quadTo(109, 80, 101, 82);
        nose.quadTo(92, 80, 93, 74);

        head.setColor(INK);
        head.fill(nose);

        double yawn = Math.max(
                0, 1 - Math.abs((time % 11 - 8.8) / .65));

        if (sleepy && yawn > .05) {
            ellipse(head, INK, 97, 84, 8, 3 + 10 * yawn, 0);

        } else if (environment == GameEnvironment.BAMBOO) {
            ellipse(head, INK, 98, 85, 7,
                    2.5 + Math.max(0, Math.sin(time * 5)) * 2, 0);

        } else {
            head.setStroke(new BasicStroke(
                    1.8f, BasicStroke.CAP_ROUND,
                    BasicStroke.JOIN_ROUND));

            head.drawArc(95, 80, 12, 10, 190, 160);
        }

        head.dispose();

        if (environment == GameEnvironment.BAMBOO) snack(g, time);
        if (environment == GameEnvironment.SNOW) scarf(g, time);
        if (environment == GameEnvironment.MOONLIGHT) sleepyLetters(g, time);
    }

    private static void snack(Graphics2D g, double time) {
        Graphics2D food = (Graphics2D) g.create();

        food.rotate(Math.sin(time * 5) * .025, 103, 86);

        food.setStroke(new BasicStroke(
                3f, BasicStroke.CAP_ROUND,
                BasicStroke.JOIN_ROUND));

        food.setColor(new Color(0x63833A));
        food.drawLine(80, 124, 107, 83);

        leaf(food, 88, 111, -1.3, 20);
        leaf(food, 94, 102, .15, 19);
        leaf(food, 101, 91, -1.6, 15);

        food.dispose();

        ellipse(g, INK, 77, 108, 26, 20, -25);
    }

    private static void scarf(Graphics2D g, double time) {
        g.setPaint(new GradientPaint(
                62, 99, new Color(0xE35B56),
                140, 115, new Color(0xA52D3E)));

        g.fill(new RoundRectangle2D.Double(128, 108, 16, 29, 7, 7));
        g.fill(new RoundRectangle2D.Double(60, 99, 85, 16, 13, 13));

        g.setColor(new Color(0xF28E78));
        g.setStroke(new BasicStroke(1.5f));
        g.drawLine(68, 103, 134, 103);

        for (int i = 0; i < 4; i++) {
            g.drawLine(130 + i * 4, 133, 130 + i * 4, 140);
        }

        double rub = Math.sin(time * 5) * 2;

        ellipse(g, INK, 82 + rub, 115, 24, 23, -15);
        ellipse(g, INK, 103 - rub, 115, 24, 23, 15);

        g.setColor(new Color(58, 85, 108, 110));
        g.setStroke(new BasicStroke(1.2f));

        g.drawArc(76, 116, 9, 16, 110, 110);
        g.drawArc(124, 116, 9, 16, -40, 110);

        double breath = time % 6;

        if (breath < 1.2) {
            Graphics2D puff = (Graphics2D) g.create();

            puff.setComposite(AlphaComposite.SrcOver.derive(
                    (float) ((1 - breath / 1.2) * .55)));

            puff.setColor(Color.WHITE);

            double x = 147 + breath * 14;
            double y = 86 - breath * 5;

            puff.fill(new Ellipse2D.Double(x, y, 13, 10));
            puff.fill(new Ellipse2D.Double(x + 7, y - 3, 13, 13));
            puff.fill(new Ellipse2D.Double(x + 16, y + 1, 9, 8));

            puff.dispose();
        }
    }

    private static void sleepyLetters(Graphics2D graphics, double time) {
        Graphics2D g = (Graphics2D) graphics.create();
        double phase = time % 3 / 3;

        g.setColor(new Color(0xF0E9D2));

        for (int i = 0; i < 3; i++) {
            double progress = (phase + i * .25) % 1;

            g.setComposite(AlphaComposite.SrcOver.derive(
                    (float) (1 - progress)));

            g.setFont(GameTheme.font(Font.BOLD, 14 - i * 2));

            g.drawString("z",
                    (float) (151 + i * 12),
                    (float) (45 - i * 12 - progress * 8));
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
        leaf.quadTo(length * .25, -length * .55,
                length, -length * .1);
        leaf.quadTo(length * .5, length * .25, 0, 0);

        g.setPaint(new GradientPaint(
                0, 0, new Color(0x426E31),
                (float) length, 0, new Color(0x95B84F)));

        g.fill(leaf);
        g.dispose();
    }

    private static void ellipse(
            Graphics2D g, Color color, double x, double y,
            double width, double height, double angle) {

        AffineTransform previous = g.getTransform();

        g.rotate(Math.toRadians(angle),
                x + width / 2, y + height / 2);

        g.setColor(color);
        g.fill(new Ellipse2D.Double(x, y, width, height));

        g.setTransform(previous);
    }
}
