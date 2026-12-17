package View;

import Model.Player;
import java.util.Random;
import java.awt.*;
import java.awt.event.KeyEvent;
import java.awt.geom.RoundRectangle2D;
import java.net.URL;
import java.util.List;
import java.util.Objects;
import javax.swing.*;

/**
 * Presents the already calculated final game results.
 */
public final class GameResultsDialog {

    private static final Color NAVY = new Color(26, 51, 93);
    private static final Color MUTED = new Color(87, 120, 158);
    private static final Color BLUE = new Color(35, 119, 211);
    private static final Color OUTLINE = new Color(186, 211, 235);
    private static final Color GOLD = new Color(177, 119, 18);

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
                Math.min(560, Math.max(1, screen.width - 24)),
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

        // Main background.

        JPanel root = new JPanel(new BorderLayout(0, 16)) {

            @Override
            protected void paintComponent(Graphics graphics) {

                super.paintComponent(graphics);

                Graphics2D g = (Graphics2D) graphics.create();

                g.setRenderingHint(
                        RenderingHints.KEY_ANTIALIASING,
                        RenderingHints.VALUE_ANTIALIAS_ON);

                g.setPaint(new GradientPaint(
                        0, 0, Color.WHITE,
                        0, getHeight(),
                        new Color(231, 244, 255)));

                g.fillRect(0, 0, getWidth(), getHeight());

                g.setColor(OUTLINE);
                g.setStroke(new BasicStroke(1.5f));

                g.drawRoundRect(
                        1, 1,
                        getWidth() - 3,
                        getHeight() - 3,
                        28, 28);

                g.dispose();
            }
        };

        root.setBackground(Color.WHITE);

        root.setBorder(BorderFactory.createEmptyBorder(
                20, 25, 22, 25));

        // Header.

        JPanel header = transparentPanel(new BorderLayout());

        JLabel title = label(
                "Game Finished!", 25, Font.BOLD, NAVY);

        header.add(title, BorderLayout.CENTER);

        JButton close = new JButton("\u00D7");

        close.setFont(new Font(
                Font.SANS_SERIF, Font.PLAIN, 25));

        close.setForeground(NAVY);
        close.setContentAreaFilled(false);

        close.setBorder(BorderFactory.createEmptyBorder(
                0, 8, 0, 2));

        close.setToolTipText("View final board");

        close.getAccessibleContext()
                .setAccessibleName("View final board");

        close.addActionListener(e -> viewBoard.run());

        header.add(close, BorderLayout.EAST);

        root.add(header, BorderLayout.NORTH);

        // Main content.

        JPanel body = new JPanel();

        body.setOpaque(false);
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));

        // Winner card.

        Player winner = ranking.get(0);

        JPanel winnerCard = card(
                new Color(255, 248, 226),
                new Color(242, 220, 164),
                new BorderLayout(14, 0),
                12,
                15);

        URL iconUrl = GameResultsDialog.class.getResource(
                "/View/Images/panda_app_icon.png");

        if (iconUrl != null) {

            Image image = new ImageIcon(iconUrl)
                    .getImage()
                    .getScaledInstance(
                            76, 76, Image.SCALE_SMOOTH);

            winnerCard.add(
                    new JLabel(new ImageIcon(image)),
                    BorderLayout.WEST);
        }

        JPanel winnerText = transparentPanel(
                new GridLayout(0, 1, 0, 3));

        winnerText.add(
                label("CHAMPION", 12, Font.BOLD, GOLD));

        JLabel winnerName = label(
                winner.getName(),
                28,
                Font.BOLD,
                playerColor(winner.getColor()).darker());

        winnerName.setToolTipText(winner.getName());

        winnerText.add(winnerName);

        winnerCard.add(winnerText, BorderLayout.CENTER);

        addBlock(body, winnerCard, 0, 101);

        body.add(Box.createVerticalStrut(12));

        // Game statistics.

        JPanel stats = transparentPanel(
                new GridLayout(1, 2, 10, 0));

        stats.add(statCard(
                "Difficulty: " + difficulty, BLUE));

        stats.add(statCard(
                "Game Duration: " + formattedDuration, NAVY));

        addBlock(body, stats, 0, 53);

        body.add(Box.createVerticalStrut(16));

        // Final rankings.

        JLabel rankingTitle = label(
                "Final Rankings:", 16, Font.BOLD, NAVY);

        rankingTitle.setAlignmentX(Component.LEFT_ALIGNMENT);

        body.add(rankingTitle);
        body.add(Box.createVerticalStrut(7));

        for (int i = 0; i < ranking.size(); i++) {

            Player player = ranking.get(i);
            boolean first = i == 0;

            JPanel row = card(
                    first
                            ? new Color(255, 248, 228)
                            : Color.WHITE,
                    first
                            ? new Color(238, 216, 158)
                            : new Color(216, 230, 244),
                    new BorderLayout(10, 0),
                    10,
                    12);

            // Player color indicator.

            JPanel dot = new JPanel() {

                @Override
                protected void paintComponent(Graphics graphics) {

                    super.paintComponent(graphics);

                    Graphics2D g =
                            (Graphics2D) graphics.create();

                    g.setRenderingHint(
                            RenderingHints.KEY_ANTIALIASING,
                            RenderingHints.VALUE_ANTIALIAS_ON);

                    g.setColor(playerColor(player.getColor()));

                    int size = Math.min(
                            getWidth(), getHeight()) - 4;

                    g.fillOval(
                            (getWidth() - size) / 2,
                            (getHeight() - size) / 2,
                            size,
                            size);

                    g.dispose();
                }
            };

            dot.setOpaque(false);
            dot.setPreferredSize(new Dimension(22, 22));

            row.add(dot, BorderLayout.WEST);

            JLabel name = label(
                    (i + 1) + ". " + player.getName(),
                    16,
                    first ? Font.BOLD : Font.PLAIN,
                    NAVY);

            name.setToolTipText(
                    player.getName()
                            + " (" + player.getColor() + ")");

            row.add(name, BorderLayout.CENTER);

            if (first) {

                row.add(
                        label("WINNER", 11, Font.BOLD, GOLD),
                        BorderLayout.EAST);
            }

            addBlock(body, row, 0, 43);

            if (i + 1 < ranking.size()) {

                body.add(Box.createVerticalStrut(6));
            }
        }

        // History save warning.

        if (!historySaved) {

            body.add(Box.createVerticalStrut(10));

            JPanel warning = card(
                    new Color(255, 241, 222),
                    new Color(240, 207, 153),
                    new BorderLayout(),
                    8,
                    10);

            JLabel message = label(
                    "Warning: Game results could not be saved to game history.",
                    12,
                    Font.PLAIN,
                    new Color(130, 73, 22));

            message.setToolTipText(message.getText());

            warning.add(message, BorderLayout.CENTER);

            addBlock(body, warning, 0, 34);
        }

        // Scrollable content for smaller screens.

        JScrollPane scroll = new JScrollPane(
                body,
                JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);

        scroll.setBorder(null);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);

        scroll.getVerticalScrollBar()
                .setUnitIncrement(12);

        scroll.setPreferredSize(new Dimension(
                510,
                body.getPreferredSize().height));

        root.add(scroll, BorderLayout.CENTER);

        // Navigation buttons.

        JPanel actions = transparentPanel(
                new GridLayout(1, 2, 10, 0));

        JButton boardButton =
                actionButton("View Final Board", false);

        boardButton.addActionListener(
                e -> viewBoard.run());

        JButton setupButton =
                actionButton("Back to Game Setup", true);

        setupButton.addActionListener(
                e -> backToSetup.run());

        actions.add(boardButton);
        actions.add(setupButton);

        root.add(actions, BorderLayout.SOUTH);

        return root;
    }

    private static void addBlock(
            JPanel body,
            JPanel block,
            int width,
            int height) {

        block.setAlignmentX(Component.LEFT_ALIGNMENT);

        block.setPreferredSize(
                new Dimension(width, height));

        block.setMinimumSize(
                new Dimension(0, height));

        block.setMaximumSize(
                new Dimension(Integer.MAX_VALUE, height));

        body.add(block);
    }

    private static JPanel statCard(
            String text, Color textColor) {

        JPanel card = card(
                Color.WHITE,
                new Color(216, 230, 244),
                new BorderLayout(),
                8,
                10);

        JLabel value = label(
                text, 14, Font.BOLD, textColor);

        value.setHorizontalAlignment(
                SwingConstants.CENTER);

        card.add(value, BorderLayout.CENTER);

        return card;
    }

    private static JPanel transparentPanel(
            LayoutManager layout) {

        JPanel panel = new JPanel(layout);

        panel.setOpaque(false);

        return panel;
    }

    private static JPanel card(
            Color background,
            Color border,
            LayoutManager layout,
            int vertical,
            int horizontal) {

        JPanel panel = new JPanel(layout) {

            @Override
            protected void paintComponent(Graphics graphics) {

                super.paintComponent(graphics);

                Graphics2D g =
                        (Graphics2D) graphics.create();

                g.setRenderingHint(
                        RenderingHints.KEY_ANTIALIASING,
                        RenderingHints.VALUE_ANTIALIAS_ON);

                g.setColor(background);

                g.fillRoundRect(
                        0, 0,
                        getWidth() - 1,
                        getHeight() - 1,
                        17, 17);

                g.setColor(border);

                g.drawRoundRect(
                        0, 0,
                        getWidth() - 1,
                        getHeight() - 1,
                        17, 17);

                g.dispose();
            }
        };

        panel.setOpaque(false);

        panel.setBorder(BorderFactory.createEmptyBorder(
                vertical,
                horizontal,
                vertical,
                horizontal));

        return panel;
    }

    private static JLabel label(
            String text,
            int size,
            int style,
            Color color) {

        JLabel label = new JLabel();

        // Treat player names as plain text, not Swing HTML.
        label.putClientProperty("html.disable", Boolean.TRUE);

        label.setText(text);

        label.setFont(new Font(
                Font.SANS_SERIF, style, size));

        label.setForeground(color);

        return label;
    }

    private static Color playerColor(String color) {

        return switch (color) {

            case "Red" -> new Color(220, 58, 62);

            case "Green" -> new Color(0, 153, 90);

            case "Yellow" -> new Color(245, 196, 40);

            case "Blue" -> new Color(45, 91, 171);

            default -> NAVY;
        };
    }

    private static JButton actionButton(
            String text, boolean primary) {

        JButton button = new JButton(text) {

            @Override
            protected void paintComponent(Graphics graphics) {

                Graphics2D g =
                        (Graphics2D) graphics.create();

                g.setRenderingHint(
                        RenderingHints.KEY_ANTIALIASING,
                        RenderingHints.VALUE_ANTIALIAS_ON);

                Color top = primary
                        ? new Color(67, 157, 246)
                        : Color.WHITE;

                Color bottom = primary
                        ? new Color(17, 104, 208)
                        : new Color(226, 242, 255);

                if (getModel().isPressed()
                        || getModel().isRollover()) {

                    top = top.darker();
                    bottom = bottom.darker();
                }

                g.setPaint(new GradientPaint(
                        0, 0, top,
                        0, getHeight(), bottom));

                g.fillRoundRect(
                        0, 0,
                        getWidth() - 1,
                        getHeight() - 1,
                        18, 18);

                g.setColor(primary
                        ? new Color(45, 125, 207)
                        : OUTLINE);

                g.drawRoundRect(
                        0, 0,
                        getWidth() - 1,
                        getHeight() - 1,
                        18, 18);

                if (isFocusOwner()) {

                    g.setColor(primary ? Color.WHITE : NAVY);

                    g.drawRoundRect(
                            3, 3,
                            getWidth() - 7,
                            getHeight() - 7,
                            14, 14);
                }

                g.dispose();

                super.paintComponent(graphics);
            }
        };

        button.setPreferredSize(
                new Dimension(230, 45));

        button.setFont(new Font(
                Font.SANS_SERIF, Font.BOLD, 14));

        button.setForeground(
                primary ? Color.WHITE : NAVY);

        button.setOpaque(false);
        button.setContentAreaFilled(false);
        button.setBorderPainted(false);
        button.setFocusPainted(false);

        button.setCursor(Cursor.getPredefinedCursor(
                Cursor.HAND_CURSOR));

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
                new Color(220, 58, 62),
                new Color(0, 153, 90),
                new Color(245, 196, 40),
                new Color(45, 91, 171),
                new Color(218, 165, 32)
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