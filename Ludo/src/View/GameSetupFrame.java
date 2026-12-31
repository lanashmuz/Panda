package View;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.Insets;
import java.net.URL;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.ButtonGroup;
import javax.swing.DefaultListCellRenderer;
import javax.swing.Icon;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.JToggleButton;
import javax.swing.SwingConstants;
import javax.swing.plaf.basic.BasicComboBoxUI;
import Model.GameConfiguration;
import Model.Player;
import View.GameSetupFrame.SetupPanel;
import Model.PandaAppearance;

/** Panda Ludo Club game setup; existing Controller callbacks are unchanged. */
public class GameSetupFrame extends JFrame {
    private static final long serialVersionUID = 1L;
    private Consumer<GameConfiguration> onStartGame;
    private Runnable onBackToStart;
    private final SetupPanel content;

    public GameSetupFrame() {
        setTitle("Panda Ludo - Game Setup");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        URL icon = getClass().getResource("/View/Images/panda_app_icon.png");
        Image pandaIcon = icon == null ? null : new ImageIcon(icon).getImage();

        if (pandaIcon != null) {
            setIconImage(pandaIcon);
        }

        content = new SetupPanel(pandaIcon, configuration -> {
            if (onStartGame == null) {
                throw new IllegalStateException("Start Game handler is missing.");
            }

            onStartGame.accept(configuration);
        }, () -> {
            if (onBackToStart != null) {
                onBackToStart.run();
            }
        }, (title, message) -> ExitConfirmation.showWarning(this, title, message));

        setContentPane(TextSizeSupport.designContent(content));
        pack();
        setMinimumSize(new Dimension(800, 520));
        WindowManager.prepare(this);
    }

    public GameEnvironment getSelectedEnvironment() {
        return content.getSelectedEnvironment();
    }

    public void setOnStartGame(Consumer<GameConfiguration> action) {
        onStartGame = action;
    }

    public void setOnBackToStart(Runnable action) {
        onBackToStart = action;
    }

    /** All input and selection controls remain real Swing components. */
    static final class SetupPanel extends JPanel {
        private static final long serialVersionUID = 1L;
        private static final int DESIGN_W = 1080;
        private static final int DESIGN_H = 650;
        private final Image pandaIcon;
        private final Consumer<GameConfiguration> onStart;
        private final BiConsumer<String, String> showWarning;
        private final PlayerCard[] players = new PlayerCard[4];
        private final ChoiceButton[] counts = new ChoiceButton[3];
        private final ChoiceButton[] difficulties = new ChoiceButton[3];
        private final ButtonGroup difficultyGroup = new ButtonGroup();
        private final JLabel warning = new JLabel("", SwingConstants.LEFT);
        private final ActionButton backButton = new ActionButton("Back to Main Menu", false);
        private final ActionButton startButton = new ActionButton("START GAME", true);
        private final JButton accessibilityButton = new AccessibilityButton();
        private final JLabel environmentLabel = new JLabel("Environment:");
        private final EnvironmentSelector environmentBox = new EnvironmentSelector();
        private int numberOfPlayers = 2;

        SetupPanel(Image pandaIcon, Consumer<GameConfiguration> onStart,
                Runnable onBack, BiConsumer<String, String> showWarning) {
            this.pandaIcon = pandaIcon;
            this.onStart = onStart;
            this.showWarning = showWarning;
            setLayout(null);
            setBackground(GameTheme.BACKGROUND);
            setPreferredSize(new Dimension(DESIGN_W, DESIGN_H));
            setMinimumSize(new Dimension(780, 475));
            backButton.addActionListener(e -> onBack.run());
            startButton.addActionListener(e -> handleStartGame());
            add(backButton);
            add(startButton);
            add(accessibilityButton);
            ButtonGroup countGroup = new ButtonGroup();
            for (int i = 0; i < counts.length; i++) {
                final int count = i + 2;
                counts[i] = new ChoiceButton(Integer.toString(count), null, GameTheme.PRIMARY);
                counts[i].getAccessibleContext().setAccessibleName(count + " players");
                counts[i].addActionListener(e -> updatePlayerCount(count));
                countGroup.add(counts[i]);
                add(counts[i]);
            }
            for (int i = 0; i < players.length; i++) {
                players[i] = new PlayerCard(i, this::updatePlayerCount, this::removePlayer);
                add(players[i]);
            }
            // Attach listeners after every card has been constructed.
            for (PlayerCard player : players) {
                player.colorBox.addActionListener(e -> {
                    player.repaint();
                    validateUniqueColors();
                });
            }
            String[] levels = { "Easy", "Medium", "Hard" };
            Color[] colors = { GameTheme.GREEN, GameTheme.BLUE, GameTheme.RED };
            for (int i = 0; i < difficulties.length; i++) {
                difficulties[i] = new ChoiceButton(levels[i], levels[i], colors[i]);
                difficulties[i].setActionCommand(levels[i]);
                difficultyGroup.add(difficulties[i]);
                difficulties[i].addActionListener(e -> repaint());
                add(difficulties[i]);
            }
            difficulties[0].setSelected(true);
            GameTheme.applyDarkForeground(environmentLabel, GameTheme.TEXT);
            environmentLabel.setLabelFor(environmentBox);

            environmentBox.setName("setup.environment");
            environmentBox.getAccessibleContext()
                    .setAccessibleName("Environment");
            environmentBox.addActionListener(e -> repaint());

            add(environmentLabel);
            add(environmentBox);
            GameTheme.applyDarkForeground(warning, GameTheme.RED);
            add(warning);
            updatePlayerCount(2);
        }

        GameEnvironment getSelectedEnvironment() {
            GameEnvironment selected =
                    (GameEnvironment) environmentBox.getSelectedItem();
        
            return selected == null ? GameEnvironment.CLASSIC : selected;
        }

        private void updatePlayerCount(int count) {
            numberOfPlayers = count;
            for (int i = 0; i < players.length; i++) {
                players[i].setActive(i < count);
                players[i].removeButton.setVisible(i < count);
                players[i].removeButton.putClientProperty("minimumPlayers", count == 2);
                players[i].removeButton
                        .setToolTipText(count == 2 ? "At least two players are required" : "Remove Player " + (i + 1));
                players[i].removeButton.repaint();
            }
            for (int i = 0; i < counts.length; i++)
                counts[i].setSelected(i + 2 == count);
            validateUniqueColors();
            repaint();
        }

        private void removePlayer(int index) {
            if (index < 0 || index >= numberOfPlayers)
                return;
            if (numberOfPlayers <= 2) {
                showWarning.accept("Minimum players required", "At least two players are required to start a game.");
                return;
            }
            for (int i = index; i < numberOfPlayers - 1; i++) {
                players[i].nameField.setText(players[i + 1].nameField.getText());
                players[i].selectColor(players[i + 1].colorBox.getSelectedIndex());
                players[i].setAppearance(players[i + 1].appearance);
            }
            PlayerCard removed = players[numberOfPlayers - 1];
            removed.nameField.setText("");
            removed.setAppearance(PandaAppearance.DEFAULT);
            Set<Integer> used = new HashSet<>();
            for (int i = 0; i < numberOfPlayers - 1; i++)
                used.add(players[i].colorBox.getSelectedIndex());
            for (int i = 0; i < 4; i++) {
                if (!used.contains(i)) {
                    removed.selectColor(i);
                    break;
                }
            }
            updatePlayerCount(numberOfPlayers - 1);
        }

        private boolean validateUniqueColors() {
            Set<String> used = new HashSet<>();
            for (int i = 0; i < numberOfPlayers; i++) {
                String color = (String) players[i].colorBox.getSelectedItem();
                if (!used.add(color)) {
                    warning.setText("Each player must have a unique color.");
                    return false;
                }
            }
            warning.setText("");
            return true;
        }

        private void handleStartGame() {
            for (int i = 0; i < numberOfPlayers; i++) {
                if (players[i].nameField.getText().trim().isEmpty()) {
                    showWarning.accept("Missing player name", "Please enter a name for every player.");
                    players[i].nameField.requestFocusInWindow();
                    return;
                }
            }
            if (!validateUniqueColors()) {
                showWarning.accept("Duplicate player colors", "Each player must have a unique color.");
                return;
            }
            List<Player> selected = new ArrayList<>();
            for (int i = 0; i < numberOfPlayers; i++) {
                selected.add(new Player(players[i].nameField.getText().trim(),
                        (String) players[i].colorBox.getSelectedItem(), players[i].appearance));
            }
            onStart.accept(new GameConfiguration(selected, difficultyGroup.getSelection().getActionCommand()));
        }

        private double scaleX() {
            return Math.max(.01, (getWidth() - 24.0) / (DESIGN_W - 72.0));
        }

        private double scaleY() {
            return Math.max(.01, getHeight() / (double) DESIGN_H);
        }

        private void place(JComponent c, int x, int y, int w, int h, int fontSize) {
            double sx = scaleX(), sy = scaleY();
            c.setBounds((int) Math.round(12 + (x - 36) * sx), (int) Math.round(y * sy),
                    Math.max(1, (int) Math.round(w * sx)), Math.max(1, (int) Math.round(h * sy)));
            if (fontSize > 0)
                c.setFont(GameTheme.designFont(Font.BOLD, Math.max(12, fontSize * (float) Math.min(sx, sy))));
        }

        @Override
        public void doLayout() {
            place(backButton, 54, 28, 202, 34, 14);
            place(accessibilityButton, 992, 28, 36, 36, 0);

            for (int i = 0; i < counts.length; i++)
                place(counts[i], 480 + i * 64, 166, 56, 37, 17);

            for (int i = 0; i < players.length; i++)
                place(players[i], 53 + (i % 2) * 314,
                        220 + (i / 2) * 158, 302, 145, 0);

            for (int i = 0; i < difficulties.length; i++)
                place(difficulties[i], 726, 215 + i * 88, 298, 79, 22);

            // Full-width environment selection with room for its thumbnail.
            place(environmentLabel, 726, 477, 298, 23, 13);
            place(environmentBox, 726, 504, 298, 35, 13);

            place(warning, 36, 552, 1008, 25, 15);
            place(startButton, 540, 584, 486, 45, 19);
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D g = (Graphics2D) graphics.create();
            GameTheme.configure(g);
            GameEnvironment selected = getSelectedEnvironment();
            g.setPaint(new GradientPaint(0, 0, GameTheme.darkSurface(selected.backgroundTop),
                    getWidth(), getHeight(), GameTheme.darkSurface(selected.backgroundBottom)));
            g.fillRect(0, 0, getWidth(), getHeight());
            boolean scenic = selected != GameEnvironment.CLASSIC && !GameTheme.highContrast();
            if (scenic) {
                EnvironmentBackground.draw(g, selected, getWidth(), getHeight());
            }
            g.translate(12 - 36 * scaleX(), 0);
            g.scale(scaleX(), scaleY());
            g.setColor(GameTheme.contrastColor(GameTheme.NAVY));
            g.fillRoundRect(36, 19, 1008, 56, 16, 16);
            g.fillRect(36, 48, 1008, 27);
            String brand = "PANDA LUDO";
            g.setFont(GameTheme.designFont(Font.BOLD, 23));
            int textWidth = (int) Math.round(g.getFontMetrics().stringWidth(brand) * textScaleX(g));
            int iconSpace = pandaIcon == null ? 0 : 44;
            int brandX = (DESIGN_W - textWidth - iconSpace) / 2;
            if (pandaIcon != null)
                g.drawImage(pandaIcon, brandX, 28, 33, 33, this);
            draw(g, brand, brandX + iconSpace, 53, 23, Font.BOLD, Color.WHITE);
            for (int i = 0; i < 4; i++) {
                g.setColor(GameTheme.displayColor(GameTheme.PLAYER_COLORS.get(i)));
                g.fillRect(36 + i * 252, 70, 252, 5);
            }
            if (scenic) {
                // Preserve readable text over every environment, including Moonlight Garden.
                g.setColor(new Color(255, 255, 255, 235));
                g.fillRoundRect(36, 83, 1008, 58, 15, 15);
                if (!warning.getText().isEmpty()) {
                    g.fillRoundRect(36, 549, 1008, 27, 11, 11);
                }
            }
            draw(g, "Game Setup", 46, 109, 26, Font.BOLD, GameTheme.TEXT);
            draw(g, "Customize your players and choose a difficulty.", 46, 133, 15, Font.PLAIN, GameTheme.MUTED);
            surface(g, 36, 576, 1008, 62);
            draw(g, "Ready to play?", 54, 600, 17, Font.BOLD, GameTheme.TEXT);
            draw(g, numberOfPlayers + " Players  ·  " + difficultyGroup.getSelection().getActionCommand(), 54, 622, 14,
                    Font.PLAIN, GameTheme.MUTED);
            surface(g, 36, 151, 650, 397);
            surface(g, 706, 151, 338, 397);
            draw(g, "Players", 54, 191, 23, Font.BOLD, GameTheme.TEXT);
            draw(g, "Number of players", 323, 190, 14, Font.PLAIN, GameTheme.MUTED);
            draw(g, "Difficulty", 726, 191, 23, Font.BOLD, GameTheme.TEXT);
            g.dispose();
        }
    }

    private static void surface(Graphics2D g, int x, int y, int w, int h) {
        g.setColor(new Color(20, 44, 76, 14));
        g.fillRoundRect(x + 1, y + 3, w, h, 24, 24);
        g.setColor(GameTheme.darkSurface(GameTheme.SURFACE));
        g.fillRoundRect(x, y, w, h, 24, 24);
        g.setColor(GameTheme.darkBorder(GameTheme.BORDER));
        g.drawRoundRect(x, y, w, h, 24, 24);
    }

    // Keep glyph proportions independent of the responsive panel geometry.
    private static double textScaleX(Graphics2D g) {
        double sx = Math.abs(g.getTransform().getScaleX());
        double sy = Math.abs(g.getTransform().getScaleY());
        return Math.min(sx, sy) / Math.max(.0001, sx);
    }

    private static void draw(Graphics2D g, String text, int x, int baseline, int size, int style, Color color) {
        Graphics2D textGraphics = (Graphics2D) g.create();
        double sx = Math.abs(g.getTransform().getScaleX());
        double sy = Math.abs(g.getTransform().getScaleY());
        double uniform = Math.min(sx, sy);
        textGraphics.translate(x, baseline);
        textGraphics.scale(uniform / Math.max(.0001, sx), uniform / Math.max(.0001, sy));
        textGraphics.setRenderingHint(java.awt.RenderingHints.KEY_TEXT_ANTIALIASING,
                java.awt.RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        textGraphics.setRenderingHint(java.awt.RenderingHints.KEY_FRACTIONALMETRICS,
                java.awt.RenderingHints.VALUE_FRACTIONALMETRICS_ON);
        textGraphics.setFont(GameTheme.designFont(style, size));
        textGraphics.setColor(GameTheme.darkText(color));
        textGraphics.drawString(text, 0, 0);
        textGraphics.dispose();
    }



    private static Color tint(Color c) {
        return new Color((c.getRed() + 255 * 9) / 10, (c.getGreen() + 255 * 9) / 10, (c.getBlue() + 255 * 9) / 10);
    }

    private static final class PlayerCard extends JPanel {
        private final int index;
        private final PromptField nameField = new PromptField("Enter name");
        private final String[] colors = { "Red", "Blue", "Green", "Yellow" };
        private final JComboBox<String> colorBox = new JComboBox<>(colors);
        private final JToggleButton[] dots = new JToggleButton[4];
        private final JButton addPlayer = new JButton();
        private PandaAppearance appearance = PandaAppearance.DEFAULT;
        private final JButton customizeButton = new JButton("Customize") {
            @Override
            protected void paintComponent(Graphics graphics) {
                Graphics2D g = (Graphics2D) graphics.create();
                GameTheme.configure(g);
                g.setColor(GameTheme.contrastColor(getModel().isRollover() ? GameTheme.NAVY_LIGHT : GameTheme.PRIMARY));
                g.fillRoundRect(0, 0, getWidth(), getHeight(), 9, 9);
                if (hasFocus() || GameTheme.highContrast()) {
                    g.setColor(GameTheme.focusColor(GameTheme.GOLD));
                    g.drawRoundRect(1, 1, getWidth() - 3, getHeight() - 3, 9, 9);
                }
                g.setFont(TextSizeSupport.fitFont(g,
                        GameTheme.designFont(Font.BOLD, Math.max(10, Math.min(12, getHeight() * .43f))),
                        getText(), getWidth() - 10, getHeight() - 4));
                g.setColor(Color.WHITE);
                FontMetrics fm = g.getFontMetrics();
                g.drawString(getText(), (getWidth() - fm.stringWidth(getText())) / 2,
                        (getHeight() + fm.getAscent() - fm.getDescent()) / 2);
                g.dispose();
            }
        };
        private final JButton removeButton = new JButton() {
            @Override
            protected void paintComponent(Graphics graphics) {
                Graphics2D g = (Graphics2D) graphics.create();
                GameTheme.configure(g);
                double scale = Math.min(getWidth(), getHeight()) / 28.0;
                g.translate(getWidth() / 2.0, getHeight() / 2.0);
                g.scale(scale, scale);
                g.setColor(GameTheme.highContrast()
                        ? GameTheme.darkText(GameTheme.MUTED)
                        : Boolean.TRUE.equals(getClientProperty("minimumPlayers")) ? new Color(0xA0AAB8)
                        : getModel().isRollover() ? GameTheme.displayColor(GameTheme.RED) : GameTheme.MUTED);
                g.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.drawLine(-8, -6, 8, -6);
                g.drawRoundRect(-6, -4, 12, 13, 3, 3);
                g.drawLine(-3, -9, 3, -9);
                g.drawLine(-2, -1, -2, 6);
                g.drawLine(2, -1, 2, 6);
                if (hasFocus())
                    g.drawRoundRect(-12, -12, 24, 24, 5, 5);
                g.dispose();
            }
        };
        private boolean active;

        PlayerCard(int index, Consumer<Integer> onAdd, Consumer<Integer> onRemove) {
            this.index = index;
            setLayout(null);
            setOpaque(false);
            nameField.getAccessibleContext().setAccessibleName("Player " + (index + 1) + " name");
            colorBox.setSelectedIndex(index);
            add(nameField);
            customizeButton.setOpaque(false);
            customizeButton.setContentAreaFilled(false);
            customizeButton.setBorderPainted(false);
            customizeButton.setFocusPainted(false);
            customizeButton.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            customizeButton.setToolTipText("Customize all four pandas");
            customizeButton.getAccessibleContext().setAccessibleName("Customize Panda for Player " + (index + 1));
            customizeButton.addActionListener(e -> {
                String name = nameField.getText().trim();
                if (name.isEmpty())
                    name = "Player " + (index + 1);
                setAppearance(PandaCustomizationDialog.showDialog(this, name,
                        GameTheme.playerColor((String) colorBox.getSelectedItem(), GameTheme.YELLOW), appearance));
            });
            add(customizeButton);
            ButtonGroup group = new ButtonGroup();
            for (int i = 0; i < 4; i++) {
                final int choice = i;
                JToggleButton dot = new JToggleButton() {
                    @Override
                    protected void paintComponent(Graphics graphics) {
                        Graphics2D g = (Graphics2D) graphics.create();
                        GameTheme.configure(g);
                        int d = Math.max(1, Math.min(getWidth(), getHeight()) - 6);
                        int x = (getWidth() - d) / 2, y = (getHeight() - d) / 2;
                        Color fill = GameTheme.displayColor(GameTheme.playerColor(colors[choice], GameTheme.YELLOW));
                        g.setColor(fill);
                        g.fillOval(x, y, d, d);
                        if (PlayerColorMarker.enabled()) {
                            PlayerColorMarker.drawBadge(g, colors[choice],
                                    x + d * .16, y + d * .16, d * .68);
                            if (isSelected()) {
                                g.setColor(GameTheme.focusColor(GameTheme.NAVY));
                                g.setStroke(new BasicStroke(2.2f));
                                g.drawOval(x - 2, y - 2, d + 4, d + 4);
                            }
                        } else if (isSelected()) {
                            g.setColor(GameTheme.foregroundOn(fill,
                                    GameTheme.contrastColor(choice == 3 ? GameTheme.NAVY : Color.WHITE)));
                            g.setStroke(new BasicStroke(2f));
                            g.drawLine(x + d / 4, y + d / 2, x + d * 2 / 5, y + d * 2 / 3);
                            g.drawLine(x + d * 2 / 5, y + d * 2 / 3, x + d * 3 / 4, y + d / 3);
                            if (GameTheme.highContrast()) {
                                g.setColor(GameTheme.focusColor(GameTheme.NAVY));
                                g.drawOval(x - 2, y - 2, d + 4, d + 4);
                            }
                        }
                        if (hasFocus()) {
                            g.setColor(GameTheme.focusColor(GameTheme.NAVY));
                            int focusPad = (PlayerColorMarker.enabled() || GameTheme.highContrast()) && isSelected() ? 4 : 2;
                            g.drawOval(x - focusPad, y - focusPad, d + focusPad * 2, d + focusPad * 2);
                        }
                        g.dispose();
                    }
                };
                dot.setOpaque(false);
                dot.setContentAreaFilled(false);
                dot.setBorderPainted(false);
                dot.setFocusPainted(false);
                dot.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
                dot.setToolTipText(colors[i]);
                dot.getAccessibleContext().setAccessibleName(colors[i]);
                dot.addActionListener(e -> {
                    colorBox.setSelectedIndex(choice);
                    repaint();
                });
                dots[i] = dot;
                group.add(dot);
                add(dot);
            }
            dots[index].setSelected(true);
            addPlayer.setOpaque(false);
            addPlayer.setContentAreaFilled(false);
            addPlayer.setBorderPainted(false);
            addPlayer.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addPlayer.getAccessibleContext().setAccessibleName("Add Player " + (index + 1));
            addPlayer.addActionListener(e -> onAdd.accept(index + 1));
            add(addPlayer);
            removeButton.setOpaque(false);
            removeButton.setContentAreaFilled(false);
            removeButton.setBorderPainted(false);
            removeButton.setFocusPainted(false);
            removeButton.setRolloverEnabled(true);
            removeButton.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            removeButton.setToolTipText("Remove Player " + (index + 1));
            removeButton.getAccessibleContext().setAccessibleName("Remove Player " + (index + 1));
            removeButton.addActionListener(e -> onRemove.accept(index));
            add(removeButton);
            removeButton.setVisible(false);
            setActive(index < 2);
        }

        void setAppearance(PandaAppearance next) {
            appearance = next;
            repaint();
        }

        void selectColor(int color) {
            dots[color].setSelected(true);
            colorBox.setSelectedIndex(color);
            repaint();
        }

        void setActive(boolean enabled) {
            active = enabled;
            nameField.setVisible(enabled);
            customizeButton.setVisible(enabled);
            for (JToggleButton dot : dots)
                dot.setVisible(enabled);
            addPlayer.setVisible(!enabled);
            repaint();
        }

        @Override
        public void doLayout() {
            double sx = getWidth() / 302.0, sy = getHeight() / 145.0;
            nameField.setBounds((int) (15 * sx), (int) (55 * sy), (int) (272 * sx), (int) (36 * sy));
            nameField.setFont(GameTheme.designFont(Font.PLAIN, Math.max(11, 14 * (float) Math.min(sx, sy))));
            for (int i = 0; i < 4; i++)
                dots[i].setBounds((int) ((24 + i * 72) * sx), (int) (99 * sy), (int) (38 * sx), (int) (38 * sy));
            customizeButton.setBounds((int) (160 * sx), (int) (17 * sy), (int) (91 * sx), (int) (30 * sy));
            addPlayer.setBounds(0, 0, getWidth(), getHeight());
            removeButton.setBounds((int) (257 * sx), (int) (13 * sy), (int) (30 * sx), (int) (34 * sy));
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D g = (Graphics2D) graphics.create();
            GameTheme.configure(g);
            g.scale(getWidth() / 302.0, getHeight() / 145.0);
            Color c = GameTheme.displayColor(GameTheme.playerColor((String) colorBox.getSelectedItem(), GameTheme.YELLOW));
            g.setColor(GameTheme.darkSurface(active ? tint(c) : new Color(0xF7F9FC)));
            g.fillRoundRect(1, 1, 300, 143, 18, 18);
            if (active) {
                Graphics2D stripe = (Graphics2D) g.create();
                stripe.clip(new java.awt.geom.RoundRectangle2D.Double(1, 1, 300, 143, 18, 18));
                stripe.setColor(c);
                stripe.fillRect(1, 1, 300, 6);
                stripe.dispose();
                if (GameTheme.highContrast()) {
                    g.setColor(GameTheme.darkBorder(GameTheme.BORDER));
                    g.drawRoundRect(1, 1, 300, 143, 18, 18);
                }
                PandaTokenRenderer.draw(g, c, 12, 11, 42, 0, 0, false, appearance);
                String playerLabel = "Player " + (index + 1);
                Graphics2D titleGraphics = (Graphics2D) g.create();
                titleGraphics.setFont(TextSizeSupport.fitFont(titleGraphics,
                        GameTheme.designFont(Font.BOLD, 18), playerLabel, 97, 39));
                titleGraphics.setColor(GameTheme.darkText(GameTheme.TEXT));
                titleGraphics.drawString(playerLabel, 59, 37);
                titleGraphics.dispose();
            } else {
                g.setColor(GameTheme.darkBorder(GameTheme.BORDER));
                g.setStroke(new BasicStroke(1.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 1,
                        new float[] { 5, 5 }, 0));
                g.drawRoundRect(1, 1, 300, 143, 18, 18);
                g.setStroke(new BasicStroke(2f));
                g.setColor(GameTheme.darkText(GameTheme.MUTED));
                g.drawOval(140, 38, 22, 22);
                g.drawLine(145, 49, 157, 49);
                g.drawLine(151, 43, 151, 55);
                centered(g, "Add Player " + (index + 1), 151, 86, 17, Font.BOLD, GameTheme.MUTED);
            }
            g.dispose();
        }
    }

    private static void pawn(Graphics2D g, int x, int y, Color color) {
        g.setColor(GameTheme.contrastColor(color));
        g.fillOval(x - 5, y - 11, 10, 10);
        g.fillRoundRect(x - 6, y - 1, 12, 10, 5, 5);
        g.fillRoundRect(x - 10, y + 7, 20, 4, 3, 3);
    }

    private static void centered(Graphics2D g, String text, int x, int baseline, int size, int style, Color color) {
        g.setFont(GameTheme.designFont(style, size));
        g.setColor(GameTheme.contrastColor(color));
        draw(g, text, x - (int) Math.round(g.getFontMetrics().stringWidth(text) * textScaleX(g) / 2), baseline, size,
                style, color);
    }

    private static final class PromptField extends JTextField {
        private static final long serialVersionUID = 1L;
        private final String prompt;

        PromptField(String prompt) {
            this.prompt = prompt;
            setOpaque(true);
            setBackground(Color.WHITE);
            setForeground(GameTheme.TEXT);
            setCaretColor(GameTheme.PRIMARY);
            updateBorder();
            addFocusListener(new java.awt.event.FocusAdapter() {
                @Override
                public void focusGained(java.awt.event.FocusEvent e) {
                    updateBorder();
                    repaint();
                }

                @Override
                public void focusLost(java.awt.event.FocusEvent e) {
                    updateBorder();
                    repaint();
                }
            });
        }

        private void updateBorder() {
            setBorder(BorderFactory.createCompoundBorder(
                    GameTheme.lineBorder(hasFocus() ? GameTheme.displayColor(GameTheme.BLUE) : GameTheme.BORDER, 1, true),
                    BorderFactory.createEmptyBorder(2, 8, 2, 7)));
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            if (getText().isEmpty() && !hasFocus()) {
                Graphics2D g = (Graphics2D) graphics.create();
                GameTheme.configure(g);
                g.setColor(GameTheme.contrastColor(GameTheme.MUTED));
                g.setFont(getFont());
                FontMetrics fm = g.getFontMetrics();
                Insets insets = getInsets();
                g.drawString(prompt, insets.left, (getHeight() + fm.getAscent() - fm.getDescent()) / 2);
                g.dispose();
            }
        }
    }

    private static final class ColorDot implements Icon {
        private final Color color;

        ColorDot(Color color) {
            this.color = color;
        }

        @Override
        public int getIconWidth() {
            return 12;
        }

        @Override
        public int getIconHeight() {
            return 12;
        }

        @Override
        public void paintIcon(Component c, Graphics graphics, int x, int y) {
            Graphics2D g = (Graphics2D) graphics.create();
            GameTheme.configure(g);
            g.setColor(GameTheme.contrastColor(color));
            g.fillOval(x, y, 12, 12);
            g.dispose();
        }
    }

    /** Shared selection appearance for player count and difficulty. */
    private static final class ChoiceButton extends JToggleButton {
        private static final long serialVersionUID = 1L;
        private final String level;
        private final Color accent;

        ChoiceButton(String text, String level, Color accent) {
            super(text);
            this.level = level;
            this.accent = accent;
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            GameTheme.configure(g);
            int w = getWidth(), h = getHeight();
            boolean selected = isSelected();
            Color accent = GameTheme.displayColor(this.accent);
            if (level != null) {
                g.setColor(GameTheme.darkSurface(selected ? tint(accent) : new Color(0xF7F9FC)));
                g.fillRoundRect(2, 2, w - 5, h - 5, 18, 18);
                g.setColor(selected ? GameTheme.focusColor(accent) : GameTheme.darkBorder(GameTheme.BORDER));
                g.setStroke(new BasicStroke(selected ? 2.5f : 1f));
                g.drawRoundRect(2, 2, w - 5, h - 5, 18, 18);
                int x = Math.max(12, h / 5), cy = h / 2;
                int bars = level.equals("Easy") ? 1 : level.equals("Medium") ? 2 : 3;
                g.setColor(GameTheme.focusColor(accent));
                for (int i = 0; i < bars; i++)
                    g.fillRoundRect(x + i * 6, cy + 8 - (i + 1) * 7, 4, (i + 1) * 7, 3, 3);
                g.setFont(getFont());
                g.setColor(GameTheme.darkText(GameTheme.accentText(this.accent)));
                g.drawString(level, x + 30, cy - 3);
                g.setFont(getFont().deriveFont(Font.PLAIN, Math.max(10f, getFont().getSize2D() * .65f)));
                g.setColor(GameTheme.darkText(GameTheme.MUTED));
                g.drawString(level.equals("Easy") ? "Classic Ludo"
                        : level.equals("Medium") ? "More challenges" : "Ultimate challenge", x + 30, cy + 18);
                int r = Math.max(13, h / 5), rx = w - r - 16, ry = cy - r / 2;
                g.setColor(selected ? GameTheme.focusColor(accent) : GameTheme.darkText(GameTheme.MUTED));
                g.drawOval(rx, ry, r, r);
                if (selected) {
                    g.drawLine(rx + r / 4, ry + r / 2, rx + r * 2 / 5, ry + r * 3 / 4);
                    g.drawLine(rx + r * 2 / 5, ry + r * 3 / 4, rx + r * 3 / 4, ry + r / 4);
                }
                if (hasFocus() && !selected) {
                    g.setColor(GameTheme.focusColor(accent));
                    g.drawRoundRect(6, 6, w - 13, h - 13, 14, 14);
                }
                g.dispose();
                return;
            }
            Color choiceFill = selected ? GameTheme.focusColor(accent)
                    : GameTheme.darkSurface(getModel().isRollover() ? new Color(0xEAF0F8) : new Color(0xF7F9FC));
            g.setColor(choiceFill);
            g.fillRoundRect(1, 1, w - 3, h - 3, 12, 12);
            g.setColor(GameTheme.darkBorder(selected ? GameTheme.shade(accent, .80) : GameTheme.BORDER));
            g.drawRoundRect(1, 1, w - 3, h - 3, 12, 12);
            g.setFont(getFont());
            Color textColor = selected ? GameTheme.foregroundOn(choiceFill, Color.WHITE) : GameTheme.darkText(GameTheme.TEXT);
            g.setColor(GameTheme.contrastColor(textColor));
            FontMetrics fm = g.getFontMetrics();
            int baseline = (h + fm.getAscent() - fm.getDescent()) / 2;
            if (level == null) {
                g.drawString(getText(), (w - fm.stringWidth(getText())) / 2, baseline);
            } else {
                int iconSize = Math.max(16, h / 3);
                int x = Math.max(10, h / 5), y = (h - iconSize) / 2;
                g.setColor(selected ? new Color(255, 255, 255, 55) : accent);
                g.fillRoundRect(x, y, iconSize, iconSize, 8, 8);
                g.setColor(Color.WHITE);
                int bars = "Easy".equals(level) ? 1 : "Medium".equals(level) ? 2 : 3;
                int barW = Math.max(2, iconSize / 8);
                for (int i = 0; i < bars; i++) {
                    int barH = (i + 2) * iconSize / 6;
                    g.fillRoundRect(x + iconSize / 5 + i * (barW + 2), y + iconSize - iconSize / 6 - barH,
                            barW, barH, 2, 2);
                }
                g.setColor(GameTheme.contrastColor(textColor));
                g.drawString(getText(), x + iconSize + Math.max(10, h / 6), baseline);
                int r = Math.max(13, h / 4);
                int rx = w - Math.max(12, h / 5) - r, ry = (h - r) / 2;
                g.setStroke(new BasicStroke(1.7f));
                g.setColor(GameTheme.contrastColor(selected ? Color.WHITE : GameTheme.MUTED));
                g.drawOval(rx, ry, r, r);
                if (selected)
                    g.fillOval(rx + 4, ry + 4, Math.max(4, r - 7), Math.max(4, r - 7));
            }
            if (hasFocus()) {
                g.setColor(selected ? GameTheme.foregroundOn(choiceFill, Color.WHITE) : GameTheme.focusColor(GameTheme.displayColor(GameTheme.BLUE)));
                g.setStroke(new BasicStroke(1.7f));
                g.drawRoundRect(4, 4, w - 9, h - 9, 9, 9);
            }
            g.dispose();
        }
    }

    private static final class ActionButton extends JButton {
        private static final long serialVersionUID = 1L;
        private final boolean primary;

        ActionButton(String text, boolean primary) {
            super(text);
            this.primary = primary;
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            GameTheme.configure(g);
            int w = getWidth(), h = getHeight();
            Color base = GameTheme.actionColor(GameTheme.displayColor(GameTheme.GREEN));
            Color fill = getModel().isPressed() ? GameTheme.shade(base, .84)
                    : getModel().isRollover() ? GameTheme.shade(base, 1.12) : base;
            if (primary) {
                g.setColor(GameTheme.shade(base, .68));
                g.fillRoundRect(0, 3, w, h - 3, 12, 12);
                g.setColor(GameTheme.contrastColor(fill));
                g.fillRoundRect(0, 0, w, h - 4, 12, 12);
            } else if (getModel().isRollover()) {
                g.setColor(new Color(0x315780));
                g.fillRoundRect(0, 0, w - 1, h - 1, 10, 10);
            }
            g.setColor(primary ? GameTheme.foregroundOn(fill, Color.WHITE) : Color.WHITE);
            String text = getText();
            g.setFont(TextSizeSupport.fitFont(g, getFont(), text, w - 35, h - 6));
            FontMetrics fm = g.getFontMetrics();
            int baseline = (h + fm.getAscent() - fm.getDescent()) / 2 - (primary ? 2 : 0);
            int x = (w - fm.stringWidth(text)) / 2 + 9;
            g.drawString(text, x, baseline);
            if (!primary) {
                g.setStroke(new BasicStroke(1.2f));
                g.drawLine(x, baseline + 2, x + fm.stringWidth(text), baseline + 2);
            }
            int cy = h / 2 - (primary ? 2 : 0);
            int ax = x - 18;
            if (primary) {
                g.fillPolygon(new int[] { ax - 4, ax - 4, ax + 6 },
                        new int[] { cy - 7, cy + 7, cy }, 3);
            } else {
                g.setStroke(new BasicStroke(1.7f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.drawLine(ax - 5, cy, ax + 5, cy);
                g.drawLine(ax - 5, cy, ax, cy - 5);
                g.drawLine(ax - 5, cy, ax, cy + 5);
            }
            if (primary && hasFocus()) {
                g.setColor(GameTheme.foregroundOn(fill, Color.WHITE));
                g.setStroke(new BasicStroke(1.5f));
                g.drawRoundRect(3, 3, w - 7, h - (primary ? 11 : 7), 8, 8);
            }
            g.dispose();
        }
    }
}
