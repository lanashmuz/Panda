package View;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.GridLayout;
import java.net.URL;
import java.util.Locale;
import javax.swing.BorderFactory;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingConstants;
import Model.SquareType;
import java.awt.FlowLayout;
import javax.swing.JComboBox;

/** Panda Ludo Club – Game Play V2. The original Controller API is unchanged. */
public class GameFrame extends JFrame {
    private static final long serialVersionUID = 1L;
    private Runnable onBackToMainMenu;
    private final GamePlayPanel content;

    public GameFrame(JPanel boardPanel, JPanel sidebarPanel) {
        setTitle("Panda Ludo - Game Play");
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        URL iconUrl = getClass().getResource("/View/Images/panda_app_icon.png");
        Image icon = iconUrl == null ? null : new ImageIcon(iconUrl).getImage();
        if (icon != null)
            setIconImage(icon);
        content = new GamePlayPanel(boardPanel, sidebarPanel, icon, () -> {
            if (onBackToMainMenu != null)
                onBackToMainMenu.run();
        });
        setContentPane(TextSizeSupport.frameContent(content));
        setMinimumSize(new Dimension(980, 650));
        WindowManager.prepare(this);
        GameSoundEffects.preload();
    }

    @Override
    public void dispose() {
        GameSoundEffects.stopAll();
        super.dispose();
    }

    public void setOnBackToMainMenu(Runnable callback) {
        onBackToMainMenu = callback;
    }

    public void updateElapsedTime(long elapsedSeconds) {
        content.header.setElapsedSeconds(Math.max(0, elapsedSeconds));
    }

    public void setDifficulty(String difficulty) {
        content.header.setDifficulty(difficulty);
    }

    public void setEnvironment(GameEnvironment environment) {
        content.environmentBox.setSelectedItem(
                java.util.Objects.requireNonNull(environment));
    }

    /** A real Swing board and sidebar, not an image of the game. */
    static final class GamePlayPanel extends JPanel {
        private static final long serialVersionUID = 1L;
        final Header header;
        private GameEnvironment environment = GameEnvironment.CLASSIC;
        private final JComboBox<GameEnvironment> environmentBox = new JComboBox<>(GameEnvironment.values());
        private final JPanel columns = new JPanel(new BorderLayout(14, 0));
        private final JPanel playArea = new JPanel(null);
        private final JScrollPane sidebarScroll;
        private final PandaCompanionPanel companion = new PandaCompanionPanel();

        GamePlayPanel(JPanel boardPanel, JPanel sidebarPanel, Image icon, Runnable back) {
            super(new BorderLayout(0, 8));
            setBorder(BorderFactory.createEmptyBorder(6, 8, 6, 8));
            setPreferredSize(new Dimension(1200, 760));
            setBackground(GameTheme.BACKGROUND);
            header = new Header(icon, back);
            JPanel headerArea = new JPanel(new BorderLayout(0, 6));
            headerArea.setOpaque(false);
            headerArea.add(header, BorderLayout.NORTH);
            add(headerArea, BorderLayout.NORTH);
            columns.setOpaque(false);
            BoardCard boardCard = new BoardCard();
            headerArea.add(
                    createEnvironmentBar(boardCard, sidebarPanel),
                    BorderLayout.SOUTH);
            boardCard.setLayout(new BorderLayout(0, 6));
            boardCard.setBorder(BorderFactory.createEmptyBorder(4, 4, 6, 4));
            boardPanel.setOpaque(false);
            boardCard.add(boardPanel, BorderLayout.CENTER);
            columns.add(boardCard, BorderLayout.CENTER);
            JPanel sidebarContent = new JPanel(new BorderLayout(0, 8));
            sidebarContent.setOpaque(false);
            if (boardPanel instanceof BoardPanel board) {
                JPanel legend = createLegend(board);
                if (legend.getComponentCount() > 0) {
                    JPanel legendCard = new JPanel(new BorderLayout(0, 5));
                    legendCard.setBackground(Color.WHITE);
                    legendCard.setBorder(BorderFactory.createCompoundBorder(
                            GameTheme.lineBorder(GameTheme.BORDER),
                            BorderFactory.createEmptyBorder(7, 10, 7, 10)));
                    JLabel title = new JLabel("BOARD LEGEND");
                    title.setFont(GameTheme.font(Font.BOLD, 14));
                    title.setForeground(GameTheme.TEXT);
                    legendCard.add(title, BorderLayout.NORTH);
                    legendCard.add(legend, BorderLayout.CENTER);
                    sidebarContent.add(legendCard, BorderLayout.NORTH);
                }
            }
            sidebarContent.add(sidebarPanel, BorderLayout.CENTER);
            sidebarContent.add(companion, BorderLayout.SOUTH);
            sidebarScroll = new JScrollPane(sidebarContent,
                    JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                    JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
            sidebarScroll.setBorder(null);
            sidebarScroll.setOpaque(false);
            sidebarScroll.getViewport().setOpaque(false);
            sidebarScroll.getVerticalScrollBar().setUnitIncrement(16);
            sidebarScroll.setPreferredSize(new Dimension((330), (620)));
            columns.add(sidebarScroll, BorderLayout.EAST);
            playArea.setOpaque(false);
            playArea.add(columns);
            add(playArea, BorderLayout.CENTER);
        }

        private JPanel createEnvironmentBar(
            BoardCard boardCard, JPanel sidebarPanel) {
            JPanel bar = new JPanel(
                    new FlowLayout(FlowLayout.RIGHT, 8, 2));

            bar.setBackground(GameTheme.NAVY);

            JLabel label = new JLabel("Environment:") {
                @Override public Dimension getPreferredSize() {
                    Dimension size = super.getPreferredSize();
                    // The font is allowed to grow horizontally; the header and
                    // the board below it must not change height.
                    return new Dimension(size.width, Math.min(size.height, 30));
                }
            };
            label.setForeground(Color.WHITE);
            label.setFont(GameTheme.font(Font.BOLD, 13));
            label.setLabelFor(environmentBox);

            environmentBox.setPreferredSize(new Dimension(220, 30));
            environmentBox.setFont(GameTheme.font(Font.PLAIN, 13));
            environmentBox.setName("game.environment");
            environmentBox.setToolTipText("Choose your game environment");

            environmentBox.getAccessibleContext()
                    .setAccessibleName("Game environment");

            environmentBox.addActionListener(event -> {
                GameEnvironment selected = (GameEnvironment) environmentBox.getSelectedItem();

                if (selected == null)
                    return;

                environment = selected;
                boardCard.setEnvironment(selected);
                companion.setEnvironment(selected);
                if (sidebarPanel instanceof GameSidebarPanel sidebar) {
                    sidebar.setEnvironment(selected);
                }
                repaint();
            });

            bar.add(label);
            bar.add(environmentBox);
            bar.add(GameSoundEffects.createMuteButton());

            return bar;
        }

        @Override
        public void doLayout() {
            super.doLayout();
            int availableWidth = playArea.getWidth();
            int availableHeight = playArea.getHeight();
            int desired = Math.max((320),
                    Math.min((420),
                            (int)(availableWidth * .32)));
            if (sidebarScroll.getPreferredSize().width != desired) {
                sidebarScroll.setPreferredSize(new Dimension(desired, (620)));
            }
            int groupWidth = Math.min(availableWidth, availableHeight + desired + 14);
            columns.setBounds((availableWidth - groupWidth) / 2, 0, groupWidth, availableHeight);
            columns.doLayout();
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);

            Graphics2D g = (Graphics2D) graphics.create();
            GameTheme.configure(g);

            g.setPaint(new GradientPaint(
                    0, 0, GameTheme.darkSurface(environment.backgroundTop),
                    getWidth(), getHeight(), GameTheme.darkSurface(environment.backgroundBottom)));

            g.fillRect(0, 0, getWidth(), getHeight());

            if (!GameTheme.highContrast())
                EnvironmentBackground.draw(g, environment, getWidth(), getHeight());

            g.dispose();
        }
    }

    private static JPanel createLegend(BoardPanel board) {
        JPanel panel = new JPanel(new GridLayout(0, 3, 5, 4));
        panel.setOpaque(false);
        panel.setBorder(BorderFactory.createEmptyBorder(3, 0, 1, 0));
        SquareType[] types = { SquareType.SAFE, SquareType.QUESTION_EASY,
                SquareType.QUESTION_MEDIUM, SquareType.QUESTION_HARD, SquareType.SURPRISE };
        String[] symbols = { "★", "?", "?", "?", "!" };
        String[] labels = { "Safe", "Easy Q", "Medium Q", "Hard Q", "Surprise" };
        for (int i = 0; i < types.length; i++) {
            if (!board.hasSquareType(types[i]))
                continue;
            final Color tint = BoardPanel.squareBackground(types[i]);
            final SquareType squareType = types[i];
            final String normalSymbol = symbols[i];
            JLabel label = new JLabel(labels[i], SwingConstants.LEFT);
            label.setFont(GameTheme.font(Font.BOLD, 12));
            label.setForeground(GameTheme.TEXT);
            label.setIcon(new javax.swing.Icon() {
                @Override
                public int getIconWidth() {
                    return (21);
                }

                @Override
                public int getIconHeight() {
                    return (21);
                }

                @Override
                public void paintIcon(java.awt.Component c, Graphics graphics, int x, int y) {
                    Graphics2D g = (Graphics2D) graphics.create();
                    GameTheme.configure(g);
                    g.setColor(GameTheme.displayColor(tint));
                    int size = getIconWidth();
                    g.fillRoundRect(x, y, size, size, 5, 5);
                    g.setColor(GameTheme.contrastColor(GameTheme.BORDER));
                    g.drawRoundRect(x, y, size - 1, size - 1, 5, 5);
                    String symbol = squareType.isQuestionSquare()
                            ? BoardPanel.questionSymbol(squareType) : normalSymbol;
                    g.setFont(GameTheme.font(Font.BOLD, symbol.length() > 1 ? 10 : 13));
                    g.setColor(GameTheme.contrastColor(GameTheme.TEXT));
                    FontMetrics fm = g.getFontMetrics();
                    g.drawString(symbol, x + (size - fm.stringWidth(symbol)) / 2,
                            y + (size + fm.getAscent() - fm.getDescent()) / 2);
                    g.dispose();
                }
            });
            label.setIconTextGap(4);
            label.setToolTipText(switch (types[i]) {
                case QUESTION_EASY -> "Easy question";
                case QUESTION_MEDIUM -> "Medium question";
                case QUESTION_HARD -> "Hard question";
                case SAFE -> "Safe square";
                default -> "Surprise square";
            });
            panel.add(label);
        }
        return panel;
    }

    private static final class BoardCard extends JPanel {
        private static final long serialVersionUID = 1L;

        private GameEnvironment environment = GameEnvironment.CLASSIC;

        BoardCard() {
            setOpaque(false);
        }

        void setEnvironment(GameEnvironment selected) {
            environment = java.util.Objects.requireNonNull(selected);
        
            if (getComponentCount() > 0
                    && getComponent(0) instanceof BoardPanel boardPanel) {
                boardPanel.setEnvironment(selected);
            }
        
            revalidate();
            repaint();
        }

        @Override
        public void doLayout() {
            if (environment == GameEnvironment.CLASSIC
                    || getComponentCount() == 0) {
                super.doLayout();
                return;
            }

            getComponent(0).setBounds(
                    EnvironmentBoardFrame.boardBounds(
                            environment, getWidth(), getHeight()));
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);

            Graphics2D g = (Graphics2D) graphics.create();
            GameTheme.configure(g);

            if (environment != GameEnvironment.CLASSIC) {
                EnvironmentBoardFrame.draw(
                        g, environment, getWidth(), getHeight());

                g.dispose();
                return;
            }

            int w = getWidth();
            int h = getHeight();

            g.setColor(new Color(20, 44, 76, 21));
            g.fillRoundRect(1, 3, w - 2, h - 3, 20, 20);

            g.setPaint(new GradientPaint(
                    0, 0, environment.boardTop,
                    w, h, environment.boardBottom));

            g.fillRoundRect(0, 0, w - 1, h - 4, 20, 20);

            g.setColor(environment.boardBorder);
            g.drawRoundRect(0, 0, w - 1, h - 4, 20, 20);

            g.dispose();
        }
    }

    static final class Header extends JPanel {
        private static final long serialVersionUID = 1L;
        private final Image icon;
        private final JButton backButton = new BackButton();
        private final JButton accessibilityButton = new AccessibilityButton();
        private String modeText = "EASY MODE";
        private Color modeColor = GameTheme.GREEN;
        private long elapsedSeconds;

        Header(Image icon, Runnable back) {
            this.icon = icon;
            setOpaque(false);
            setLayout(null);
            setPreferredSize(new Dimension(200, 56));
            backButton.addActionListener(e -> back.run());
            add(backButton);
            add(accessibilityButton);
        }

        void setDifficulty(String difficulty) {
            modeText = difficulty.toUpperCase(Locale.ROOT) + " MODE";
            modeColor = switch (difficulty.toUpperCase(Locale.ROOT)) {
                case "HARD" -> GameTheme.RED;
                case "MEDIUM" -> GameTheme.BLUE;
                default -> GameTheme.GREEN;
            };
            repaint();
        }

        void setElapsedSeconds(long seconds) {
            elapsedSeconds = seconds;
            repaint();
        }

        @Override
        public void doLayout() {
            backButton.setBounds((13), (8),
                    (204), (36));
            accessibilityButton.setBounds(Math.max(0, getWidth() - (49)),
                    (8), (36), (36));
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D g = (Graphics2D) graphics.create();
            GameTheme.configure(g);
            int w = getWidth();
            g.setColor(GameTheme.contrastColor(GameTheme.NAVY));
            g.fillRoundRect(0, 0, w, 56, 16, 16);
            g.fillRect(0, 30, w, 26);
            g.setColor(Color.WHITE);
            g.setFont(GameTheme.designFont(Font.BOLD, 23));
            String brand = "PANDA LUDO";
            int iconSpace = icon == null ? 0 : 43;
            int brandX = (w - g.getFontMetrics().stringWidth(brand) - iconSpace) / 2;
            if (icon != null)
                g.drawImage(icon, brandX, 10, 34, 34, this);
            g.drawString(brand, brandX + iconSpace, 35);
            for (int i = 0; i < 4; i++) {
                g.setColor(GameTheme.displayColor(GameTheme.PLAYER_COLORS.get(i)));
                int start = w * i / 4, end = w * (i + 1) / 4;
                g.fillRect(start, 51, end - start, 5);
            }
            long hours = elapsedSeconds / 3600;
            long minutes = elapsedSeconds % 3600 / 60;
            long seconds = elapsedSeconds % 60;
            String duration = hours > 0
                    ? String.format(Locale.ROOT, "%02d:%02d:%02d", hours, minutes, seconds)
                    : String.format(Locale.ROOT, "%02d:%02d", minutes, seconds);
            String timerText = "TIME  " + duration;
            FontMetrics baseMetrics = g.getFontMetrics(new Font(Font.SANS_SERIF, Font.BOLD, 13));
            int modeW = baseMetrics.stringWidth(modeText) + 26;
            int timerW = baseMetrics.stringWidth(timerText) + 24;
            int groupW = modeW + 8 + timerW;
            int left = w - groupW - 59;
            g.setColor(GameTheme.displayColor(modeColor));
            g.fillRoundRect(left, 12, modeW, 28, 9, 9);
            g.setColor(GameTheme.foregroundOn(GameTheme.displayColor(modeColor), Color.WHITE));
            g.setFont(TextSizeSupport.fitFont(g, GameTheme.designFont(Font.BOLD, 13), modeText, modeW - 8, 25));
            FontMetrics fm = g.getFontMetrics();
            g.drawString(modeText, left + (modeW - fm.stringWidth(modeText))/2, 12 + (28 + fm.getAscent() - fm.getDescent()) / 2);
            int tx = left + modeW + 8;
            g.setColor(new Color(0x294867));
            g.fillRoundRect(tx, 12, timerW, 28, 9, 9);
            g.setColor(new Color(0x52718F));
            g.drawRoundRect(tx, 12, timerW, 28, 9, 9);
            g.setColor(Color.WHITE);
            g.setFont(TextSizeSupport.fitFont(g, GameTheme.designFont(Font.BOLD, 13), timerText, timerW - 8, 25));
            fm = g.getFontMetrics();
            g.drawString(timerText, tx + (timerW - fm.stringWidth(timerText))/2, 12 + (28 + fm.getAscent() - fm.getDescent()) / 2);
            g.dispose();
        }
    }

    private static final class BackButton extends JButton {
        private static final long serialVersionUID = 1L;

        BackButton() {
            super("Back to Game Setup");
            setOpaque(false);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setFont(GameTheme.font(Font.BOLD, 14));
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            GameTheme.configure(g);
            int w = getWidth(), h = getHeight();
            if (getModel().isRollover() || getModel().isPressed()) {
                g.setColor(new Color(0x294867));
                g.fillRoundRect(0, 0, w - 1, h - 1, 9, 9);
            }
            g.setFont(getFont());
            g.setColor(Color.WHITE);
            FontMetrics fm = g.getFontMetrics();
            int x = (w - fm.stringWidth(getText())) / 2 + 8;
            int y = h / 2;
            g.drawString(getText(), x, (h + fm.getAscent() - fm.getDescent()) / 2);
            g.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.drawLine(x - 19, y, x - 9, y);
            g.drawLine(x - 19, y, x - 14, y - 5);
            g.drawLine(x - 19, y, x - 14, y + 5);
            if (hasFocus())
                g.drawLine(x, y + fm.getDescent() + 4, x + fm.stringWidth(getText()), y + fm.getDescent() + 4);
            g.dispose();
        }
    }
}
