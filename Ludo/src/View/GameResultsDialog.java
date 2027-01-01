package View;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dialog;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GraphicsConfiguration;
import java.awt.GraphicsEnvironment;
import java.awt.Insets;
import java.awt.RadialGradientPaint;
import java.awt.Rectangle;
import java.awt.Toolkit;
import java.awt.Window;
import java.awt.event.KeyEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.awt.geom.RoundRectangle2D;
import java.util.List;
import java.util.Objects;
import java.util.Random;

import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JToggleButton;
import javax.swing.KeyStroke;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

import Model.Player;

/** Presents the already calculated final ranking without modifying game state. */
public final class GameResultsDialog {

    private GameResultsDialog() {}

    /**
     * @return true if the player chooses Back to Game Setup,
     *         false if they choose to inspect the final board.
     */
    public static boolean showResults(Component parent, List<Player> rankedPlayers,
            String difficulty, String formattedDuration, boolean historySaved) {
        Window owner = parent instanceof Window w ? w
                : parent == null ? null : SwingUtilities.getWindowAncestor(parent);
        JDialog dialog = new JDialog(owner, "Game Finished!", Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setUndecorated(true);
        dialog.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);

        boolean[] backToSetup = {false};
        ResultsPanel content = (ResultsPanel) createContent(rankedPlayers, difficulty,
                formattedDuration, historySaved, dialog::dispose, () -> {
                    backToSetup[0] = true;
                    dialog.dispose();
                });
        dialog.setContentPane(TextSizeSupport.designContent(content));
        dialog.pack();

        Rectangle screen = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        if (owner != null && owner.getGraphicsConfiguration() != null) {
            GraphicsConfiguration config = owner.getGraphicsConfiguration();
            Rectangle bounds = config.getBounds();
            Insets insets = Toolkit.getDefaultToolkit().getScreenInsets(config);
            screen = new Rectangle(bounds.x + insets.left, bounds.y + insets.top,
                    bounds.width - insets.left - insets.right, bounds.height - insets.top - insets.bottom);
        }
        // Preserve the design aspect ratio, including on small screens.
        double scale = Math.min(1, Math.min(
                Math.max(1, screen.width - 24) / (double) ResultsPanel.W,
                Math.max(1, screen.height - 24) / (double) ResultsPanel.H));
        dialog.setSize(Math.max(1, (int) (ResultsPanel.W * scale)),
                Math.max(1, (int) (ResultsPanel.H * scale)));
        try {
            dialog.setShape(new RoundRectangle2D.Double(0, 0, dialog.getWidth(),
                    dialog.getHeight(), 28, 28));
        } catch (UnsupportedOperationException ignored) {
            // Rectangular fallback.
        }
        dialog.setLocationRelativeTo(parent);
        dialog.getRootPane().registerKeyboardAction(e -> dialog.dispose(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), JComponent.WHEN_IN_FOCUSED_WINDOW);
        dialog.addWindowListener(new WindowAdapter() {
            @Override public void windowOpened(WindowEvent event) {
                content.startAnimation();
                GameSoundEffects.play(GameSoundEffects.Effect.VICTORY);
            }
            @Override public void windowClosed(WindowEvent event) { content.stopAnimation(); }
        });
        try {
            dialog.setVisible(true);
        } finally {
            content.stopAnimation();
        }
        return backToSetup[0];
    }

    /** Package-private for rendering and smoke tests without a real window. */
    static JPanel createContent(List<Player> rankedPlayers, String difficulty,
            String formattedDuration, boolean historySaved, Runnable viewBoard, Runnable backToSetup) {
        List<Player> ranking = List.copyOf(rankedPlayers);
        if (ranking.size() < 2 || ranking.size() > 4) {
            throw new IllegalArgumentException("Expected 2 to 4 ranked players.");
        }
        return new ResultsPanel(ranking, difficulty, formattedDuration, historySaved,
                Objects.requireNonNull(viewBoard), Objects.requireNonNull(backToSetup));
    }

    static final class ResultsPanel extends JPanel {
        static final int W = 940, H = 650;
        static final long FIRST_REVEAL_MS = 800, REVEAL_GAP_MS = 1600, ENTER_MS = 650;        static final long CONFETTI_MS = 4500;
        private static final int FLOOR = 493;
        private static final Color INK = new Color(0x10263D);
        private static final Color CREAM = new Color(0xFFF3D0);
        private static final Color SOFT = new Color(0xDFEAF7);
        private static final Color[] METAL_TOP = {
                new Color(0xFFE5A0), new Color(0xE8F0F5), new Color(0xEABD91)
        };
        private static final Color[] METAL_BOTTOM = {
                new Color(0xB97D23), new Color(0x8196A6), new Color(0x965633)
        };

        private final List<Player> ranking;
        private final JLabel title = label("GAME COMPLETE!", 30, Font.BOLD, Color.WHITE);
        private final JLabel heading = label("Final Rankings:", 19, Font.BOLD, CREAM);
        private final JLabel difficulty;
        private final JLabel duration;
        private final JLabel champion = label("CHAMPION", 16, Font.BOLD, CREAM);
        private final JLabel warning;
        private final JLabel[] names;
        private final JButton boardButton, setupButton, closeButton;
        private final JToggleButton soundButton = GameSoundEffects.createMuteButton();
        private final Timer timer;
        private final ConfettiParticle[] particles = createParticles();
        private long startedAt;
        private long elapsedMs;

        ResultsPanel(List<Player> ranking, String difficultyText, String formattedDuration,
                boolean historySaved, Runnable viewBoard, Runnable backToSetup) {
            this.ranking = ranking;
            setLayout(null);
            setOpaque(true);
            setBackground(INK);
            setPreferredSize(new Dimension(W, H));
            difficulty = label("Difficulty: " + difficultyText, 15, Font.BOLD, SOFT);
            duration = label("Game Duration: " + formattedDuration, 15, Font.BOLD, SOFT);
            warning = label("Warning: Game results could not be saved to game history.",
                    13, Font.PLAIN, new Color(0xFFD9A2));
            warning.setVisible(!historySaved);
            warning.setToolTipText(warning.getText());
            names = new JLabel[ranking.size()];
            for (int i = 0; i < names.length; i++) {
                Player player = ranking.get(i);
                names[i] = label((i + 1) + ". " + player.getName(), 17, Font.BOLD,
                        i == 3 ? Color.WHITE : INK);
                names[i].setToolTipText(player.getName() + " (" + player.getColor() + ")");
                // Keep the rank and name; add the same color-independent player marker.
                names[i].setIcon(PlayerColorMarker.activePlayerIcon(player::getColor));
                names[i].setIconTextGap(0);
                names[i].getAccessibleContext().setAccessibleDescription(
                        "Rank " + (i + 1) + ", " + player.getName() + ", " + player.getColor() + " player");
                add(names[i]);
            }
            boardButton = button("View Final Board", false);
            setupButton = button("Back to Game Setup", true);
            closeButton = button("×", false);
            closeButton.setToolTipText("View final board");
            closeButton.getAccessibleContext().setAccessibleName("View final board");
            boardButton.addActionListener(e -> viewBoard.run());
            setupButton.addActionListener(e -> backToSetup.run());
            closeButton.addActionListener(e -> viewBoard.run());
            for (JComponent component : new JComponent[] {title, heading, difficulty,
                    duration, champion, warning, boardButton, setupButton, closeButton}) {
                add(component);
            }
            add(soundButton);
            timer = new Timer(16, e -> {
                if (AccessibilitySettings.isReducedMotionEnabled()) {
                    showAllResults();
                    return;
                }
                setElapsedMillis((System.nanoTime() - startedAt) / 1_000_000);
                if (elapsedMs >= revealTime(0) + CONFETTI_MS) stopAnimation();
            });
            timer.setCoalesce(true);
            if (AccessibilitySettings.isReducedMotionEnabled()) {
                showAllResults();
            } else {
                setElapsedMillis(0);
            }
        }

        long revealTime(int rankIndex) {
            return FIRST_REVEAL_MS + (ranking.size() - 1L - rankIndex) * REVEAL_GAP_MS;
        }

        boolean isRevealed(int rankIndex) {
            return elapsedMs >= revealTime(rankIndex);
        }

        boolean isCelebrating() {
            return !AccessibilitySettings.isReducedMotionEnabled()
                    && elapsedMs >= revealTime(0) && elapsedMs < revealTime(0) + CONFETTI_MS;
        }

        void startAnimation() {
            if (AccessibilitySettings.isReducedMotionEnabled()) {
                showAllResults();
                return;
            }
            startedAt = System.nanoTime();
            setElapsedMillis(0);
            timer.restart();
        }

        private void showAllResults() {
            stopAnimation();
            setElapsedMillis(revealTime(0) + Math.max(ENTER_MS, CONFETTI_MS));
        }

        void stopAnimation() { timer.stop(); }

        @Override public void removeNotify() {
            stopAnimation();
            super.removeNotify();
        }

        /** Shared by the timer and deterministic tests. No changes to the ranking list. */
        void setElapsedMillis(long millis) {
            elapsedMs = Math.max(0, millis);
            for (int i = 0; i < names.length; i++) names[i].setVisible(isRevealed(i));
            champion.setVisible(isRevealed(0));
            boolean allRevealed = elapsedMs >= revealTime(0) + ENTER_MS;
            boardButton.setVisible(allRevealed);
            setupButton.setVisible(allRevealed);
            repaint();
        }

        private double scale() {
            return Math.max(.01, Math.min(getWidth() / (double) W, getHeight() / (double) H));
        }

        private int center(int index) {
            if (ranking.size() == 2) return index == 0 ? 550 : 360;
            int[] centers = {365, 175, 555, 759};
            return centers[index] + (ranking.size() == 3 ? 100 : 0);
        }
        private int top(int index) {
            return switch (index) { case 0 -> 305; case 1 -> 356; case 2 -> 395; default -> FLOOR; };
        }

        @Override public void doLayout() {
            place(title, 140, 24, 660, 44, 30);
            place(heading, 260, 99, 420, 30, 19);
            place(difficulty, 155, 71, 280, 25, 15);
            place(duration, 455, 71, 330, 25, 15);
            place(closeButton, 880, 23, 38, 37, 23);
            place(soundButton, 20, 28, 135, 30, 12);
            place(champion, center(0) - 95, 145, 190, 25, 16);
            for (int i = 0; i < names.length; i++) {
                place(names[i], center(i) - 85, i == 3 ? FLOOR + 12 : top(i) + 19,
                        170, 27, 17);
            }
            place(warning, 68, 555, 804, 23, 13);
            place(boardButton, 68, 591, 388, 43, 15);
            place(setupButton, 484, 591, 388, 43, 15);
        }

        private void place(JComponent component, int x, int y, int w, int h, int fontSize) {
            double s = scale();
            int ox = (int) ((getWidth() - W * s) / 2), oy = (int) ((getHeight() - H * s) / 2);
            component.setBounds(ox + (int) Math.round(x * s), oy + (int) Math.round(y * s),
                    Math.max(1, (int) Math.round(w * s)), Math.max(1, (int) Math.round(h * s)));
            component.setFont(GameTheme.designFont(component.getFont().getStyle(), (float) (fontSize * s)));
        }

        @Override protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D g = (Graphics2D) graphics.create();
            try {
                GameTheme.configure(g);
                applyDesignTransform(g);
                g.setPaint(new GradientPaint(0, 0, GameTheme.contrastColor(GameTheme.NAVY), 600, H, GameTheme.contrastColor(GameTheme.shade(GameTheme.NAVY, .83))));
                g.fillRect(0, 0, W, H);
                g.setPaint(new RadialGradientPaint(new Point2D.Double(center(0), 260), 430,
                        new float[] {0f, 1f}, new Color[] {new Color(0x38577B), new Color(0x0038577B, true)}));
                g.fillRect(0, 0, W, H);

                // Subtle warm stage lighting, with a stronger glow when the winner arrives.
                g.setPaint(new RadialGradientPaint(new Point2D.Double(center(0), 265), 180,
                        new float[] {0f, 1f}, new Color[] {
                                isRevealed(0) ? new Color(255, 220, 133, 80) : new Color(255, 220, 133, 18),
                                new Color(255, 220, 133, 0)}));
                g.fillRect(0, 120, W, 375);
                g.setColor(new Color(255, 255, 255, 32));
                g.drawLine(68, 103, 872, 103);
                for (int i = 0; i < 4; i++) {
                    g.setColor(GameTheme.displayColor(GameTheme.PLAYER_COLORS.get(i)));
                    g.fillRoundRect(W / 2 - 46 + i * 24, 18, 20, 4, 4, 4);
                }

                // Ground and shadow ground the metal podium and the fourth-place panda.
                g.setColor(new Color(0, 0, 0, 45));
                g.fill(new Ellipse2D.Double(65, FLOOR - 24, 810, 76));
                g.setColor(new Color(255, 255, 255, 42));
                g.drawLine(68, FLOOR, 872, FLOOR);
                // Draw side platforms first so the winner's tall platform is visually in front.
                for (int i = Math.min(2, ranking.size() - 1); i >= 0; i--) drawPodium(g, i);
                if (ranking.size() == 4) drawFourthPlace(g);
                for (int i = ranking.size() - 1; i >= 0; i--) {
                    if (isRevealed(i)) drawPanda(g, i);
                }
                if (isRevealed(0)) drawTrophy(g, center(0) + 76, top(0) - 84);
                g.setColor(new Color(255, 255, 255, 30));
                g.drawLine(68, 580, 872, 580);
            } finally {
                g.dispose();
            }
        }

        private void drawPodium(Graphics2D g, int index) {
            int x = center(index) - 89, y = top(index), h = FLOOR - y;
            g.setColor(new Color(0, 0, 0, 44));
            g.fillRoundRect(x + 7, y + 5, 178, h + 5, 12, 12);
            g.setPaint(new GradientPaint(x, y, METAL_TOP[index], x + 90, FLOOR, METAL_BOTTOM[index]));
            g.fillRoundRect(x, y, 178, h + 5, 12, 12);
            g.setColor(METAL_TOP[index]);
            g.fillRoundRect(x, y - 6, 178, 18, 11, 11);
            g.setColor(new Color(255, 255, 255, 115));
            g.drawRoundRect(x + 2, y - 4, 174, h + 6, 11, 11);
            // An inset rank medallion, readable before the player is revealed.
            int cy = Math.min(FLOOR - 27, y + (index == 0 ? 89 : 75));
            int radius = index == 0 ? 30 : 23;
            g.setColor(new Color(0, 0, 0, 34));
            g.fillOval(center(index) - radius, cy - radius, radius * 2, radius * 2);
            centered(g, Integer.toString(index + 1), center(index), cy + 1,
                    index == 0 ? 37 : 29, Font.BOLD, INK);
        }

        private void drawFourthPlace(Graphics2D g) {
            int x = center(3) - 89;
            // A name plaque on the floor, not a fourth podium step.
            g.setColor(new Color(255, 255, 255, 19));
            g.fillRoundRect(x, FLOOR + 7, 178, 36, 14, 14);
            g.setColor(new Color(255, 255, 255, 45));
            g.drawRoundRect(x, FLOOR + 7, 178, 36, 14, 14);
        }

        private void drawPanda(Graphics2D g, int index) {
            double progress = Math.min(1.0, (elapsedMs - revealTime(index)) / (double) ENTER_MS);
            double ease = 1 - Math.pow(1 - progress, 3);
            double size = index == 0 ? 126 : 113;
            double x = center(index) - size / 2 + (index == 3 ? 65 : 0) * (1 - ease);
            double y = top(index) - size - 3;
            // Same panda renderer as the board; a little hop on arrival only.
            Graphics2D panda = (Graphics2D) g.create();
            try {
                panda.setComposite(AlphaComposite.SrcOver.derive((float) Math.min(1, progress * 3)));
                PandaTokenRenderer.draw(panda, GameTheme.playerColor(ranking.get(index).getColor(), Color.GRAY),
                        x, y, size, Math.sin(progress * Math.PI) * .65,
                        Math.sin(progress * Math.PI * 2) * 1.2, false, ranking.get(index).getAppearance());
            } finally {
                panda.dispose();
            }
        }

        private void drawTrophy(Graphics2D g, int x, int y) {
            Graphics2D trophy = (Graphics2D) g.create();
            try {
                trophy.translate(x - 21, y);
                trophy.setColor(new Color(0xBD7B1A));
                trophy.setStroke(new BasicStroke(3.5f));
                trophy.drawOval(1, 5, 16, 20);
                trophy.drawOval(27, 5, 16, 20);
                trophy.setPaint(new GradientPaint(9, 0, new Color(0xFFF2A7), 35, 40, new Color(0xC68A1E)));
                Path2D cup = new Path2D.Double();
                cup.moveTo(8, 3); cup.lineTo(36, 3); cup.quadTo(34, 27, 22, 30);
                cup.quadTo(10, 27, 8, 3); cup.closePath();
                trophy.fill(cup);
                trophy.fillRoundRect(19, 28, 6, 10, 3, 3);
                trophy.fillRoundRect(11, 38, 22, 6, 3, 3);
                trophy.setColor(new Color(0xFFF6CE));
                trophy.drawLine(12, 6, 32, 6);
            } finally {
                trophy.dispose();
            }
        }

        @Override protected void paintChildren(Graphics graphics) {
            super.paintChildren(graphics);
            if (!isCelebrating()) return;
            Graphics2D g = (Graphics2D) graphics.create();
            try {
                GameTheme.configure(g);
                applyDesignTransform(g);
                double elapsed = (elapsedMs - revealTime(0)) / 1000.0;
                // Celebration stays above the action row and fades out on its own.
                g.clipRect(0, 0, W, 580);
                for (ConfettiParticle p : particles) {
                    double t = elapsed - p.delay;
                    if (t < 0) continue;
                    double y = -20 + p.speed * t + 29 * t * t;
                    if (y > 590) continue;
                    double x = p.x + Math.sin(t * 2.5 + p.angle) * p.drift;
                    Graphics2D piece = (Graphics2D) g.create();
                    try {
                        piece.setComposite(AlphaComposite.SrcOver.derive((float)
                                (.9 * Math.min(1, (CONFETTI_MS / 1000.0 - elapsed) / .7))));
                        piece.translate(x, y);
                        piece.rotate(p.angle + t * p.spin);
                        piece.setColor(GameTheme.displayColor(p.color));
                        piece.fill(new RoundRectangle2D.Double(-p.size / 2, -p.size / 3,
                                p.size, p.size * .62, 2, 2));
                    } finally { piece.dispose(); }
                }
            } finally { g.dispose(); }
        }

        private void applyDesignTransform(Graphics2D g) {
            double s = scale();
            g.translate((getWidth() - W * s) / 2, (getHeight() - H * s) / 2);
            g.scale(s, s);
        }

        private record ConfettiParticle(double x, double delay, double speed, double drift,
                double size, double angle, double spin, Color color) {}
        private static ConfettiParticle[] createParticles() {
            Random random = new Random();
            Color[] colors = {GameTheme.RED, GameTheme.GREEN, GameTheme.YELLOW, GameTheme.BLUE,
                    new Color(0xFFF2BB), new Color(0xE6F3FC), new Color(0xCB8BEF)};
            ConfettiParticle[] result = new ConfettiParticle[300];
            for (int i = 0; i < result.length; i++) {
                double delay = i < 110 ? -.35 - random.nextDouble() * .95 : random.nextDouble() * 2.65;
                result[i] = new ConfettiParticle(random.nextDouble() * W, delay,
                        115 + random.nextDouble() * 120, 12 + random.nextDouble() * 45,
                        5 + random.nextDouble() * 8, random.nextDouble() * Math.PI * 2,
                        1.5 + random.nextDouble() * 4, colors[random.nextInt(colors.length)]);
            }
            return result;
        }

        private static void centered(Graphics2D g, String text, int x, int y,
                int size, int style, Color color) {
            g.setFont(GameTheme.designFont(style, size));
            g.setColor(GameTheme.contrastColor(color));
            FontMetrics fm = g.getFontMetrics();
            g.drawString(text, x - fm.stringWidth(text) / 2, y + (fm.getAscent() - fm.getDescent()) / 2);
        }



        private static JLabel label(String text, int size, int style, Color color) {
            JLabel label = new JLabel() {
                @Override protected void paintComponent(Graphics graphics) {
                    Graphics2D g = (Graphics2D) graphics.create();
                    try {
                        GameTheme.configure(g);
                        super.paintComponent(g);
                    } finally {
                        g.dispose();
                    }
                }
            };
            label.putClientProperty("html.disable", Boolean.TRUE);
            label.setText(text);
            label.setHorizontalAlignment(SwingConstants.CENTER);
            label.setFont(GameTheme.designFont(style, size));
            label.setForeground(color);
            return label;
        }

        private static JButton button(String text, boolean primary) {
            JButton button = new JButton(text) {
                @Override protected void paintComponent(Graphics graphics) {
                    Graphics2D g = (Graphics2D) graphics.create();
                    GameTheme.configure(g);
                    int w = getWidth(), h = getHeight();
                    Color base = primary ? GameTheme.actionColor(new Color(0xF3CE78)) : GameTheme.darkSurface(new Color(0x234365));
                    if (getModel().isPressed()) base = GameTheme.shade(base, .84);
                    else if (getModel().isRollover()) base = GameTheme.shade(base, 1.12);
                    g.setColor(GameTheme.contrastColor(base));
                    g.fillRoundRect(0, 0, w - 1, h - 1, 12, 12);
                    g.setColor(GameTheme.contrastColor(primary ? GameTheme.NAVY : Color.WHITE));
                    g.setFont(getFont());
                    FontMetrics fm = g.getFontMetrics();
                    g.drawString(getText(), (w - fm.stringWidth(getText())) / 2,
                            (h + fm.getAscent() - fm.getDescent()) / 2);
                    if (hasFocus()) {
                        g.setColor(GameTheme.contrastColor(primary ? INK : Color.WHITE));
                        g.drawRoundRect(3, 3, w - 7, h - 7, 9, 9);
                    }
                    g.dispose();
                }
            };
            button.setFont(GameTheme.designFont(Font.BOLD, 15));
            button.setContentAreaFilled(false);
            button.setBorderPainted(false);
            button.setFocusPainted(false);
            button.setOpaque(false);
            button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            return button;
        }
    }
}
