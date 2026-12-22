package View;

import Model.Player;
import java.util.Random;
import java.awt.*;
import java.awt.event.KeyEvent;
import java.awt.geom.RoundRectangle2D;
import java.awt.geom.Ellipse2D;
import java.util.Locale;
import java.net.URL;
import java.util.List;
import java.util.Objects;
import javax.swing.*;

/**
 * Presents the already calculated final game results.
 */
public final class GameResultsDialog {

    private static final Color GOLD_TEXT = new Color(0x815916);
    private static final Color WINNER_FILL = new Color(0xFFF3D0);
    private static final Color WINNER_BORDER = new Color(0xE5C15F);

    private GameResultsDialog() {}

    /**
     * @return true if the player chooses Back to Game Setup,
     *         false if they choose to inspect the final board.
     */
    public static boolean showResults(
            Component parent,
            List<Player> rankedPlayers,
            String difficulty,
            String formattedDuration,
            boolean historySaved) {

        Window owner = parent instanceof Window
                ? (Window) parent
                : SwingUtilities.getWindowAncestor(parent);

        JDialog dialog = new JDialog(
                owner,
                "Game Finished!",
                Dialog.ModalityType.APPLICATION_MODAL);

        dialog.setUndecorated(true);
        dialog.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        dialog.setBackground(Color.WHITE);

        boolean[] backToSetup = {false};

        JPanel content = createContent(
                rankedPlayers,
                difficulty,
                formattedDuration,
                historySaved,
                dialog::dispose,
                () -> {
                    backToSetup[0] = true;
                    dialog.dispose();
                });

        dialog.setContentPane(content);
        dialog.pack();

        // Keep the dialog inside the available screen area.

        Rectangle screen = GraphicsEnvironment
                .getLocalGraphicsEnvironment()
                .getMaximumWindowBounds();

        if (owner != null
                && owner.getGraphicsConfiguration() != null) {

            GraphicsConfiguration config =
                    owner.getGraphicsConfiguration();

            Rectangle bounds = config.getBounds();

            Insets insets = Toolkit.getDefaultToolkit()
                    .getScreenInsets(config);

            screen = new Rectangle(
                    bounds.x + insets.left,
                    bounds.y + insets.top,
                    bounds.width - insets.left - insets.right,
                    bounds.height - insets.top - insets.bottom);
        }

        dialog.setSize(
                Math.min(640, Math.max(1, screen.width - 24)),
                Math.min(
                        dialog.getHeight(),
                        Math.max(1, screen.height - 24)));

        try {

            dialog.setShape(new RoundRectangle2D.Double(
                    0,
                    0,
                    dialog.getWidth(),
                    dialog.getHeight(),
                    30,
                    30));

        } catch (UnsupportedOperationException ignored) {

            // Use the standard rectangular window if unsupported.
        }

        dialog.getRootPane().registerKeyboardAction(
                e -> dialog.dispose(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                JComponent.WHEN_IN_FOCUSED_WINDOW);

        dialog.setLocationRelativeTo(parent);

        ConfettiOverlay confetti = new ConfettiOverlay();
        dialog.setGlassPane(confetti);

        dialog.addWindowListener(new java.awt.event.WindowAdapter() {

            @Override
            public void windowOpened(java.awt.event.WindowEvent event) {
                confetti.start();
            }

            @Override
            public void windowClosed(java.awt.event.WindowEvent event) {
                confetti.stop();
            }
        });

        try {
            dialog.setVisible(true);
        } finally {
            confetti.stop();
        }

        return backToSetup[0];
    }

    /**
     * Builds the visual content of the results dialog.
     */
    static JPanel createContent(
            List<Player> rankedPlayers,
            String difficulty,
            String formattedDuration,
            boolean historySaved,
            Runnable viewBoard,
            Runnable backToSetup) {

        List<Player> ranking = List.copyOf(rankedPlayers);

        if (ranking.size() < 2 || ranking.size() > 4) {
            throw new IllegalArgumentException(
                    "Expected 2 to 4 ranked players.");
        }

        Objects.requireNonNull(viewBoard);
        Objects.requireNonNull(backToSetup);

        JPanel root = new JPanel(new BorderLayout(0, 12)) {
            @Override protected void paintComponent(Graphics graphics) {
                super.paintComponent(graphics);
                Graphics2D g = (Graphics2D) graphics.create();
                GameTheme.configure(g);
                g.setPaint(new GradientPaint(0, 0, new Color(0xE9EFF6), getWidth(), getHeight(), GameTheme.BACKGROUND));
                g.fillRect(0, 0, getWidth(), getHeight());
                g.dispose();
            }
        };
        root.setBackground(GameTheme.BACKGROUND);
        root.setBorder(BorderFactory.createEmptyBorder(15, 19, 18, 19));

        // Same navy header and four-color stripe as the main game.
        JPanel header = new JPanel(new BorderLayout(10, 0)) {
            @Override protected void paintComponent(Graphics graphics) {
                Graphics2D g = (Graphics2D) graphics.create();
                GameTheme.configure(g);
                int w = getWidth(), h = getHeight();
                g.setColor(GameTheme.NAVY);
                g.fillRoundRect(0, 0, w, h, 16, 16);
                g.fillRect(0, h - 20, w, 20);
                for (int i = 0; i < 4; i++) {
                    g.setColor(GameTheme.PLAYER_COLORS.get(i));
                    int x = i * w / 4;
                    g.fillRect(x, h - 5, (i + 1) * w / 4 - x, 5);
                }
                g.dispose();
            }
        };
        header.setOpaque(false);
        header.setPreferredSize(new Dimension(602, 61));
        header.setBorder(BorderFactory.createEmptyBorder(7, 14, 12, 11));
        Image panda = loadPanda();
        if (panda != null) {
            header.add(new JLabel(new ImageIcon(panda.getScaledInstance(34, 34, Image.SCALE_SMOOTH))), BorderLayout.WEST);
        }
        header.add(label("GAME COMPLETE!", 23, Font.BOLD, Color.WHITE), BorderLayout.CENTER);
        JButton close = new JButton("×");
        close.setForeground(Color.WHITE);
        close.setFont(GameTheme.font(Font.PLAIN, 25));
        close.setContentAreaFilled(false);
        close.setFocusPainted(false);
        close.setBorderPainted(false);
        close.setOpaque(false);
        close.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        close.setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 10));
        close.setToolTipText("View final board");
        close.getAccessibleContext().setAccessibleName("View final board");
        close.addActionListener(e -> viewBoard.run());
        header.add(close, BorderLayout.EAST);
        root.add(header, BorderLayout.NORTH);

        ResultsBody body = new ResultsBody();
        Player winner = ranking.get(0);

        // Celebratory hero card. Displays the actual first-ranked player only.
        JPanel winnerCard = new WinnerCard();
        winnerCard.setLayout(new BorderLayout(13, 0));
        winnerCard.setBorder(BorderFactory.createEmptyBorder(10, 16, 10, 18));
        winnerCard.add(new WinnerMedal(panda, playerColor(winner.getColor())), BorderLayout.WEST);
        JPanel winnerText = transparentPanel(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.gridy = 0;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.anchor = GridBagConstraints.WEST;
        c.insets = new Insets(0, 0, 5, 0);
        winnerText.add(label("CHAMPION", 15, Font.BOLD, GameTheme.GOLD), c);
        c.gridy++;
        JLabel winnerName = label(winner.getName(), 32, Font.BOLD, Color.WHITE);
        winnerName.setToolTipText(winner.getName());
        winnerName.setMinimumSize(new Dimension(0, 35));
        winnerText.add(winnerName, c);
        c.gridy++;
        c.insets = new Insets(0, 0, 0, 0);
        JPanel winnerColor = transparentPanel(new FlowLayout(FlowLayout.LEFT, 5, 0));
        winnerColor.add(new ColorDot(playerColor(winner.getColor()), 15));
        winnerColor.add(label(winner.getColor(), 14, Font.PLAIN, new Color(0xE3EBF5)));
        winnerText.add(winnerColor, c);
        winnerCard.add(winnerText, BorderLayout.CENTER);
        addBlock(body, winnerCard, 154);
        body.add(Box.createVerticalStrut(11));

        JPanel stats = transparentPanel(new GridLayout(1, 2, 10, 0));
        stats.add(statCard("Difficulty: " + difficulty, difficultyColor(difficulty)));
        stats.add(statCard("Game Duration: " + formattedDuration, GameTheme.NAVY));
        addBlock(body, stats, 52);
        body.add(Box.createVerticalStrut(16));

        // Preserve the exact ranking order supplied by GameController.
        JLabel rankingTitle = label("Final Rankings:", 18, Font.BOLD, GameTheme.TEXT);
        rankingTitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        body.add(rankingTitle);
        body.add(Box.createVerticalStrut(8));
        for (int i = 0; i < ranking.size(); i++) {
            Player player = ranking.get(i);
            boolean first = i == 0;
            JPanel row = card(first ? WINNER_FILL : Color.WHITE,
                    first ? WINNER_BORDER : GameTheme.BORDER,
                    new BorderLayout(12, 0), 7, 13);
            row.add(new ColorDot(playerColor(player.getColor()), 21), BorderLayout.WEST);
            JLabel name = label((i + 1) + ". " + player.getName(),
                    16, first ? Font.BOLD : Font.PLAIN, GameTheme.TEXT);
            name.setToolTipText(player.getName() + " (" + player.getColor() + ")");
            row.add(name, BorderLayout.CENTER);
            if (first) {
                JLabel winnerBadge = label("WINNER", 12, Font.BOLD, GOLD_TEXT);
                row.add(winnerBadge, BorderLayout.EAST);
            }
            addBlock(body, row, 45);
            if (i + 1 < ranking.size()) body.add(Box.createVerticalStrut(6));
        }

        if (!historySaved) {
            body.add(Box.createVerticalStrut(10));
            JPanel warning = card(new Color(0xFFF2D7), new Color(0xE9BE70),
                    new BorderLayout(), 9, 12);
            JLabel message = label("Warning: Game results could not be saved to game history.",
                    13, Font.PLAIN, new Color(0x80500C));
            message.setToolTipText(message.getText());
            warning.add(message, BorderLayout.CENTER);
            addBlock(body, warning, 44);
        }

        JScrollPane scroll = new JScrollPane(body,
                JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED, JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setBorder(null);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        scroll.setPreferredSize(new Dimension(602, body.getPreferredSize().height));
        root.add(scroll, BorderLayout.CENTER);

        JPanel actions = transparentPanel(new GridLayout(1, 2, 10, 0));
        JButton boardButton = actionButton("View Final Board", false);
        boardButton.addActionListener(e -> viewBoard.run());
        JButton setupButton = actionButton("Back to Game Setup", true);
        setupButton.addActionListener(e -> backToSetup.run());
        actions.add(boardButton);
        actions.add(setupButton);
        root.add(actions, BorderLayout.SOUTH);
        return root;
    }

    private static Image loadPanda() {
        URL url = GameResultsDialog.class.getResource("/View/Images/panda_app_icon.png");
        return url == null ? null : new ImageIcon(url).getImage();
    }

    private static JPanel transparentPanel(LayoutManager layout) {
        JPanel panel = new JPanel(layout);
        panel.setOpaque(false);
        return panel;
    }

    private static void addBlock(JPanel body, JPanel block, int height) {
        block.setAlignmentX(Component.LEFT_ALIGNMENT);
        block.setPreferredSize(new Dimension(0, height));
        block.setMinimumSize(new Dimension(0, height));
        block.setMaximumSize(new Dimension(Integer.MAX_VALUE, height));
        body.add(block);
    }

    private static JPanel statCard(String text, Color accent) {
        JPanel panel = card(Color.WHITE, GameTheme.BORDER, new BorderLayout(7, 0), 8, 11);
        JLabel value = label(text, 14, Font.BOLD, GameTheme.TEXT);
        value.setHorizontalAlignment(SwingConstants.CENTER);
        value.setToolTipText(text);
        panel.add(new ColorDot(accent, 12), BorderLayout.WEST);
        panel.add(value, BorderLayout.CENTER);
        return panel;
    }

    private static Color difficultyColor(String difficulty) {
        return switch (difficulty.toLowerCase(Locale.ROOT)) {
            case "easy" -> GameTheme.GREEN;
            case "medium" -> GameTheme.YELLOW;
            case "hard" -> GameTheme.RED;
            default -> GameTheme.BLUE;
        };
    }

    private static JPanel card(Color background, Color border, LayoutManager layout,
                               int vertical, int horizontal) {
        JPanel panel = new JPanel(layout) {
            @Override protected void paintComponent(Graphics graphics) {
                Graphics2D g = (Graphics2D) graphics.create();
                GameTheme.configure(g);
                int w = getWidth(), h = getHeight();
                g.setColor(new Color(20, 44, 76, 14));
                g.fillRoundRect(1, 3, w - 2, h - 3, 13, 13);
                g.setColor(background);
                g.fillRoundRect(0, 0, w - 1, h - 3, 13, 13);
                g.setColor(border);
                g.drawRoundRect(0, 0, w - 1, h - 3, 13, 13);
                g.dispose();
            }
        };
        panel.setOpaque(false);
        panel.setBorder(BorderFactory.createEmptyBorder(vertical, horizontal, vertical, horizontal));
        return panel;
    }

    private static JLabel label(String text, int size, int style, Color color) {
        JLabel label = new JLabel();
        // Player names must be treated as plain text, not Swing HTML.
        label.putClientProperty("html.disable", Boolean.TRUE);
        label.setText(text);
        label.setFont(GameTheme.font(style, size));
        label.setForeground(color);
        return label;
    }

    private static Color playerColor(String color) {
        return switch (color) {
            case "Red" -> GameTheme.RED;
            case "Green" -> GameTheme.GREEN;
            case "Yellow" -> GameTheme.YELLOW;
            case "Blue" -> GameTheme.BLUE;
            default -> GameTheme.NAVY;
        };
    }

    private static final class ResultsBody extends JPanel implements Scrollable {
        ResultsBody() {
            setOpaque(false);
            setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        }
        @Override public Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }
        @Override public int getScrollableUnitIncrement(Rectangle r, int orientation, int direction) { return 16; }
        @Override public int getScrollableBlockIncrement(Rectangle r, int orientation, int direction) {
            return Math.max(16, r.height - 16);
        }
        @Override public boolean getScrollableTracksViewportWidth() { return true; }
        @Override public boolean getScrollableTracksViewportHeight() { return false; }
    }

    private static final class ColorDot extends JComponent {
        private final Color color;
        private final int diameter;
        ColorDot(Color color, int diameter) {
            this.color = color;
            this.diameter = diameter;
            setOpaque(false);
            setPreferredSize(new Dimension(diameter + 3, diameter + 3));
        }
        @Override protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            GameTheme.configure(g);
            int d = Math.min(diameter, Math.min(getWidth(), getHeight()));
            int x = (getWidth() - d) / 2, y = (getHeight() - d) / 2;
            g.setColor(color);
            g.fillOval(x, y, d, d);
            g.setColor(GameTheme.shade(color, .78));
            g.drawOval(x, y, Math.max(0, d - 1), Math.max(0, d - 1));
            g.dispose();
        }
    }

    private static final class WinnerCard extends JPanel {
        WinnerCard() { setOpaque(false); }
        @Override protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            GameTheme.configure(g);
            int w = getWidth(), h = getHeight();
            g.setColor(new Color(20, 44, 76, 35));
            g.fillRoundRect(1, 4, w - 2, h - 4, 20, 20);
            Shape shape = new RoundRectangle2D.Double(0, 0, w - 1, h - 4, 20, 20);
            g.setPaint(new GradientPaint(0, 0, GameTheme.NAVY, w, h, GameTheme.NAVY_LIGHT));
            g.fill(shape);
            Shape clip = g.getClip();
            g.clip(shape);
            g.setColor(new Color(255, 255, 255, 20));
            g.setStroke(new BasicStroke(1.4f));
            for (int i = 0; i < 6; i++) {
                int radius = 74 + i * 35;
                g.drawOval(w - 35 - radius, h / 2 - radius, radius * 2, radius * 2);
            }
            g.setClip(clip);
            g.dispose();
        }
    }

    /** Original medal illustration using the project's existing panda icon. */
    private static final class WinnerMedal extends JComponent {
        private final Image panda;
        private final Color playerColor;
        WinnerMedal(Image panda, Color playerColor) {
            this.panda = panda;
            this.playerColor = playerColor;
            setOpaque(false);
            setPreferredSize(new Dimension(158, 130));
        }
        @Override protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            GameTheme.configure(g);
            double scale = Math.min(getWidth() / 158.0, getHeight() / 130.0);
            g.translate((getWidth() - 158 * scale) / 2, (getHeight() - 130 * scale) / 2);
            g.scale(scale, scale);
            // Laurel branches and gold medal.
            g.setColor(new Color(0xEDC34C));
            for (int side : new int[]{-1, 1}) {
                for (int i = 0; i < 5; i++) {
                    double x = 79 + side * (48 - i * 3);
                    double y = 44 + i * 14;
                    Graphics2D leaf = (Graphics2D) g.create();
                    leaf.translate(x, y);
                    leaf.rotate(side * Math.toRadians(40 + i * 6));
                    leaf.fill(new Ellipse2D.Double(-5, -9, 10, 18));
                    leaf.dispose();
                }
            }
            g.setColor(new Color(0, 0, 0, 45));
            g.fillOval(31, 17, 96, 99);
            g.setPaint(new GradientPaint(31, 11, new Color(0xFFF0A5), 127, 112, new Color(0xD69A23)));
            g.fillOval(31, 10, 96, 96);
            g.setColor(new Color(0xB67A14));
            g.setStroke(new BasicStroke(2.2f));
            g.drawOval(35, 14, 88, 88);
            g.setColor(Color.WHITE);
            g.fillOval(43, 22, 72, 72);
            if (panda != null) g.drawImage(panda, 48, 27, 62, 62, this);
            else {
                g.setColor(GameTheme.NAVY);
                g.setFont(GameTheme.font(Font.BOLD, 38));
                g.drawString("1", 69, 72);
            }
            g.setColor(playerColor);
            g.fillRoundRect(62, 93, 34, 24, 9, 9);
            g.setColor(GameTheme.YELLOW.equals(playerColor) ? GameTheme.NAVY : Color.WHITE);
            g.setFont(GameTheme.font(Font.BOLD, 15));
            FontMetrics fm = g.getFontMetrics();
            String rank = "1";
            g.drawString(rank, 79 - fm.stringWidth(rank) / 2, 93 + (24 + fm.getAscent() - fm.getDescent()) / 2);
            g.dispose();
        }

    }

    private static JButton actionButton(String text, boolean primary) {
        JButton button = new JButton(text) {
            @Override protected void paintComponent(Graphics graphics) {
                Graphics2D g = (Graphics2D) graphics.create();
                GameTheme.configure(g);
                int w = getWidth(), h = getHeight();
                Color base = primary ? GameTheme.GREEN : Color.WHITE;
                if (getModel().isPressed()) base = primary ? GameTheme.shade(base, .84) : new Color(0xE0E9F5);
                else if (getModel().isRollover()) base = primary ? GameTheme.shade(base, 1.10) : new Color(0xEAF0F8);
                g.setColor(primary ? GameTheme.shade(base, .74) : GameTheme.BORDER);
                g.fillRoundRect(0, 3, w - 1, h - 3, 12, 12);
                g.setColor(base);
                g.fillRoundRect(0, 0, w - 1, h - 4, 12, 12);
                g.setColor(primary ? Color.WHITE : GameTheme.PRIMARY);
                Font font = getFont();
                g.setFont(font);
                FontMetrics fm = g.getFontMetrics();
                g.drawString(getText(), (w - fm.stringWidth(getText())) / 2,
                        (h - 4 + fm.getAscent() - fm.getDescent()) / 2);
                if (hasFocus()) g.drawRoundRect(4, 4, w - 9, h - 12, 9, 9);
                g.dispose();
            }
        };
        button.setPreferredSize(new Dimension(260, 46));
        button.setFont(GameTheme.font(Font.BOLD, 15));
        button.setOpaque(false);
        button.setContentAreaFilled(false);
        button.setBorderPainted(false);
        button.setFocusPainted(false);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return button;
    }

    /**
     * Short, non-interactive celebration over the finished-game dialog.
     */
    private static final class ConfettiOverlay extends JComponent {

        private static final long DURATION_NS = 4_000_000_000L;

        private static final double DURATION_SECONDS =
                DURATION_NS / 1_000_000_000.0;

        private static final Color[] COLORS = {
                GameTheme.RED, GameTheme.GREEN, GameTheme.YELLOW, GameTheme.BLUE, GameTheme.GOLD
        };

        private final Particle[] particles = new Particle[120];
        private final Timer timer;
        private long startedAt;

        private record Particle(
                double horizontal,
                double delay,
                double speed,
                double drift,
                double size,
                double angle,
                double spin,
                Color color) {}

        ConfettiOverlay() {

            setOpaque(false);
            setVisible(false);

            Random random = new Random();

            for (int i = 0; i < particles.length; i++) {

                particles[i] = new Particle(
                        (i + random.nextDouble()) / particles.length,
                        random.nextDouble() * 2.15,
                        100 + random.nextDouble() * 85,
                        -20 + random.nextDouble() * 40,
                        5 + random.nextDouble() * 5,
                        random.nextDouble() * Math.PI * 2,
                        1.5 + random.nextDouble() * 3.5,
                        COLORS[random.nextInt(COLORS.length)]);
            }

            timer = new Timer(16, e -> {

                if (System.nanoTime() - startedAt >= DURATION_NS) {
                    stop();
                } else {
                    repaint();
                }
            });

            timer.setCoalesce(true);
        }

        void start() {

            startedAt = System.nanoTime();

            setVisible(true);
            timer.restart();
            repaint();
        }

        void stop() {

            timer.stop();
            setVisible(false);
        }

        @Override
        public boolean contains(int x, int y) {
            return false;
        }

        @Override
        protected void paintComponent(Graphics graphics) {

            super.paintComponent(graphics);

            double elapsed =
                    (System.nanoTime() - startedAt) / 1_000_000_000.0;

            if (elapsed >= DURATION_SECONDS) {
                return;
            }

            float alpha = (float) (
                    0.75 * Math.max(
                            0,
                            Math.min(
                                    1,
                                    (DURATION_SECONDS - elapsed) / 0.8)));

            Graphics2D g = (Graphics2D) graphics.create();

            g.setRenderingHint(
                    RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);

            g.setComposite(
                    AlphaComposite.SrcOver.derive(alpha));

            for (Particle particle : particles) {

                double t = elapsed - particle.delay();

                if (t < 0) {
                    continue;
                }

                double x = particle.horizontal() * getWidth()
                        + Math.sin(t * 2.3 + particle.angle())
                        * particle.drift();

                double y = -particle.size()
                        + particle.speed() * t
                        + 30 * t * t;

                if (y > getHeight()) {
                    continue;
                }

                Graphics2D piece = (Graphics2D) g.create();

                piece.translate(x, y);

                piece.rotate(
                        particle.angle() + t * particle.spin());

                piece.setColor(particle.color());

                piece.fill(new RoundRectangle2D.Double(
                        -particle.size() / 2,
                        -particle.size() / 3,
                        particle.size(),
                        particle.size() * 0.65,
                        2, 2));

                piece.dispose();
            }

            g.dispose();
        }
    }
}