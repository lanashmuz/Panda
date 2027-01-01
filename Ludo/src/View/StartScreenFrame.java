package View;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.Shape;
import java.awt.event.WindowEvent;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.net.URL;

import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JPanel;

/** Panda Ludo Club main menu. Controller callbacks retain their existing API. */
public class StartScreenFrame extends JFrame {
    private static final long serialVersionUID = 1L;
    private Runnable onStartNewGame;
    private Runnable onOpenGameHistory;
    private Runnable onQuestionManager;

    public StartScreenFrame() {
        setTitle("Panda Ludo");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        Image pandaIcon = loadPandaIcon();
        if (pandaIcon != null) {
            setIconImage(pandaIcon);
        }
        StartMenuPanel menu = new StartMenuPanel(pandaIcon,
                () -> runIfPresent(onStartNewGame),
                () -> runIfPresent(onOpenGameHistory),
                () -> runIfPresent(onQuestionManager),
                () -> HowToPlayDialog.showGuide(this),
                () -> dispatchEvent(new WindowEvent(this, WindowEvent.WINDOW_CLOSING)));
        setContentPane(TextSizeSupport.designContent(menu));
        pack();
        setMinimumSize(new Dimension(800, 520));
        WindowManager.prepare(this);
    }

    private static Image loadPandaIcon() {
        URL resource = StartScreenFrame.class.getResource("/View/Images/panda_app_icon.png");
        return resource == null ? null : new ImageIcon(resource).getImage();
    }

    private static void runIfPresent(Runnable callback) {
        if (callback != null) callback.run();
    }

    public void setOnStartNewGame(Runnable callback) { onStartNewGame = callback; }
    public void setOnOpenGameHistory(Runnable callback) { onOpenGameHistory = callback; }
    public void setOnQuestionManager(Runnable callback) { onQuestionManager = callback; }

    /** Package-private so the panel can be painted independently in UI checks. */
    static final class StartMenuPanel extends JPanel {
        private static final long serialVersionUID = 1L;
        private static final int DESIGN_W = 1080;
        private static final int DESIGN_H = 650;
        private static final int HERO_X = 36, HERO_Y = 88, HERO_W = 1008, HERO_H = 418;
        private final Image pandaIcon;
        private final MenuButton startButton = new MenuButton("START NEW GAME", ButtonType.START);
        private final MenuButton historyButton = new MenuButton("GAME HISTORY", ButtonType.HISTORY);
        private final MenuButton questionsButton = new MenuButton("QUESTION MANAGER", ButtonType.QUESTIONS);
        private final MenuButton guideButton = new MenuButton("HOW TO PLAY", ButtonType.GUIDE);
        private final MenuButton exitButton = new MenuButton("EXIT", ButtonType.EXIT);
        private final JButton accessibilityButton = new AccessibilityButton();
        private final JButton[] buttons = {startButton, historyButton, questionsButton, guideButton, exitButton, accessibilityButton};
        private final int[][] bounds = {
            {77, 365, 468, 100},
            {36, 529, 326, 79},
            {377, 529, 326, 79},
            {718, 529, 326, 79},
            {926, 28, 104, 36},
            {878, 28, 36, 36}
        };

        StartMenuPanel(Image pandaIcon, Runnable start, Runnable history, Runnable questions, Runnable exit) {
            this(pandaIcon, start, history, questions, null, exit);
        }

        StartMenuPanel(Image pandaIcon, Runnable start, Runnable history, Runnable questions, Runnable guide, Runnable exit) {
            this.pandaIcon = pandaIcon;
            setLayout(null);
            setBackground(GameTheme.BACKGROUND);
            setPreferredSize(new Dimension(DESIGN_W, DESIGN_H));
            setMinimumSize(new Dimension(780, 475));
            startButton.addActionListener(e -> runIfPresent(start));
            historyButton.addActionListener(e -> runIfPresent(history));
            questionsButton.addActionListener(e -> runIfPresent(questions));
            guideButton.addActionListener(e -> runIfPresent(guide));
            guideButton.setEnabled(guide != null);
            exitButton.addActionListener(e -> runIfPresent(exit));
            questionsButton.setToolTipText("Administrator question management");
            for (JButton button : buttons) add(button);
        }

        private double scale() {
            return Math.max(.01, Math.min(getWidth() / (double) DESIGN_W, getHeight() / (double) DESIGN_H));
        }

        @Override public void doLayout() {
            double s = scale();
            int offsetX = (int) Math.round((getWidth() - DESIGN_W * s) / 2);
            int offsetY = (int) Math.round((getHeight() - DESIGN_H * s) / 2);
            for (int i = 0; i < buttons.length; i++) {
                int[] r = bounds[i];
                buttons[i].setBounds(offsetX + (int) Math.round(r[0] * s), offsetY + (int) Math.round(r[1] * s),
                        Math.max(1, (int) Math.round(r[2] * s)), Math.max(1, (int) Math.round(r[3] * s)));
            }
        }

        @Override protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D g = (Graphics2D) graphics.create();
            GameTheme.configure(g);
            g.setPaint(new GradientPaint(0, 0, GameTheme.darkSurface(new Color(0xE9EFF6)), getWidth(), getHeight(), GameTheme.darkSurface(GameTheme.BACKGROUND)));
            g.fillRect(0, 0, getWidth(), getHeight());
            double scale = scale();
            double offsetX = (getWidth() - DESIGN_W * scale) / 2;
            double offsetY = (getHeight() - DESIGN_H * scale) / 2;
            g.translate(offsetX, offsetY);
            g.scale(scale, scale);
            paintHeader(g);
            paintHero(g);
            g.dispose();
        }

        private void paintHeader(Graphics2D g) {
            g.setColor(GameTheme.contrastColor(GameTheme.NAVY));
            g.fillRoundRect(36, 19, 1008, 56, 16, 16);
            g.fillRect(36, 48, 1008, 27);
            if (pandaIcon != null) g.drawImage(pandaIcon, 52, 30, 33, 33, this);
            g.setFont(GameTheme.designFont(Font.BOLD, 23));
            g.setColor(Color.WHITE);
            g.drawString("PANDA LUDO", pandaIcon == null ? 52 : 96, 55);
            Color[] stripe = {GameTheme.RED, GameTheme.BLUE, GameTheme.GREEN, GameTheme.YELLOW};
            for (int i = 0; i < stripe.length; i++) {
                g.setColor(GameTheme.displayColor(stripe[i]));
                g.fillRect(36 + i * 252, 70, 252, 5);
            }
        }

        private void paintHero(Graphics2D g) {
            g.setColor(new Color(20, 44, 76, 28));
            g.fillRoundRect(HERO_X + 2, HERO_Y + 7, HERO_W, HERO_H, 28, 28);
            Shape hero = new RoundRectangle2D.Double(HERO_X, HERO_Y, HERO_W, HERO_H, 28, 28);
            Graphics2D h = (Graphics2D) g.create();
            h.clip(hero);
            h.setPaint(new GradientPaint(HERO_X, HERO_Y, GameTheme.contrastColor(new Color(0x10294F)), HERO_X + HERO_W, HERO_Y + HERO_H, GameTheme.contrastColor(GameTheme.NAVY_LIGHT)));
            h.fill(hero);
            // Subtle concentric lines add depth without depending on a background asset.
            h.setStroke(new BasicStroke(2f));
            h.setColor(new Color(255, 255, 255, 19));
            for (int i = 0; i < 7; i++) {
                int diameter = 160 + i * 72;
                h.drawOval(856 - diameter / 2, 288 - diameter / 2, diameter, diameter);
            }
            Graphics2D art = (Graphics2D) h.create();
            art.translate(835, 288);
            art.scale(1.24, 1.24);
            art.translate(-835, -210);
            paintBoardEmblem(art, 827, 210);
            paintArtDie(art, 929, 275, 66, -19, 5);
            paintArtDie(art, 849, 291, 56, 14, 3);
            art.dispose();
            if (pandaIcon != null) h.drawImage(pandaIcon, HERO_X + 39, HERO_Y + 19, 66, 66, this);
            // Only glyph sizes and their baselines change; the artwork and
            // button rectangles retain the original responsive coordinates.
            int extra = Math.max(0, TextSizeSupport.textPixels(40) - 40);
            h.setFont(GameTheme.designFont(Font.BOLD, 63));
            h.setColor(Color.WHITE);
            h.drawString("PANDA", HERO_X + 38, HERO_Y + 146 + extra);
            h.setFont(GameTheme.designFont(Font.BOLD, 47));
            h.setColor(GameTheme.actionColor(GameTheme.GOLD));
            h.drawString("LUDO", HERO_X + 39, HERO_Y + 196 + extra);
            h.setFont(GameTheme.designFont(Font.PLAIN, 16));
            h.setColor(new Color(0xE6EDF8));
            h.drawString("Roll the dice. Challenge your mind.", HERO_X + 41, HERO_Y + 236 + extra / 2);
            h.dispose();
            if (GameTheme.highContrast()) {
                g.setColor(GameTheme.darkBorder(GameTheme.BORDER));
                g.setStroke(new BasicStroke(2f));
                g.draw(hero);
            }
        }

        /** Decorative, original board-game emblem; not the actual game board. */
        private void paintBoardEmblem(Graphics2D g, int centerX, int centerY) {
            Graphics2D b = (Graphics2D) g.create();
            b.translate(centerX, centerY);
            b.rotate(Math.toRadians(13));
            int size = 190, half = size / 2;
            b.setColor(new Color(0, 0, 0, 40));
            b.fillRoundRect(-half + 10, -half + 13, size, size, 26, 26);
            b.setColor(new Color(0xF9FAFA));
            b.fillRoundRect(-half, -half, size, size, 26, 26);
            int tile = 71, gap = 18;
            Color[] colors = {GameTheme.RED, GameTheme.BLUE, GameTheme.GREEN, GameTheme.YELLOW};
            String[] players = {"Red", "Blue", "Green", "Yellow"};
            for (int i = 0; i < 4; i++) {
                int x = -half + 15 + (i % 2) * (tile + gap);
                int y = -half + 15 + (i / 2) * (tile + gap);
                b.setColor(GameTheme.displayColor(colors[i]));
                b.fillRoundRect(x, y, tile, tile, 12, 12);
                for (int j = 0; j < 4; j++) {
                    int px = x + 14 + (j % 2) * 26;
                    int py = y + 14 + (j / 2) * 26;
                    if (PlayerColorMarker.enabled()) {
                        PlayerColorMarker.drawBadge(b, players[i], px, py, 17);
                    } else {
                        b.setColor(new Color(255, 255, 255, 218));
                        b.fillOval(px, py, 17, 17);
                    }
                }
            }
            b.dispose();
        }

        private void paintArtDie(Graphics2D g, int x, int y, int size, int angle, int value) {
            Graphics2D d = (Graphics2D) g.create();
            d.translate(x, y);
            d.rotate(Math.toRadians(angle));
            int half = size / 2;
            d.setColor(new Color(0, 0, 0, 42));
            d.fillRoundRect(-half + 3, -half + 7, size, size, 13, 13);
            d.setColor(new Color(0xC3CDDB));
            d.fillRoundRect(-half, -half + 4, size, size, 13, 13);
            d.setColor(Color.WHITE);
            d.fillRoundRect(-half, -half, size, size, 13, 13);
            int p = Math.max(6, size / 7);
            int step = size / 4;
            d.setColor(GameTheme.contrastColor(GameTheme.NAVY));
            if (value == 5) {
                d.fillOval(-step - p / 2, step - p / 2, p, p);
                d.fillOval(step - p / 2, -step - p / 2, p, p);
            }
            d.fillOval(-step - p / 2, -step - p / 2, p, p);
            d.fillOval(-p / 2, -p / 2, p, p);
            d.fillOval(step - p / 2, step - p / 2, p, p);
            d.dispose();
        }
    }

    private enum ButtonType {
        START(GameTheme.GREEN, Color.WHITE),
        HISTORY(GameTheme.BLUE, Color.WHITE),
        QUESTIONS(GameTheme.RED, Color.WHITE),
        GUIDE(new Color(0xA77513), Color.WHITE),
        EXIT(GameTheme.NAVY_LIGHT, Color.WHITE);
        final Color background, foreground;
        ButtonType(Color background, Color foreground) {
            this.background = background;
            this.foreground = foreground;
        }
    }

    private static final class MenuButton extends JButton {
        private static final long serialVersionUID = 1L;
        private final ButtonType type;
        MenuButton(String text, ButtonType type) {
            super(text);
            this.type = type;
            setOpaque(false);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setRolloverEnabled(true);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            getAccessibleContext().setAccessibleName(text);
        }
        @Override protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            GameTheme.configure(g);
            int w = getWidth(), h = getHeight();
            boolean primary = type == ButtonType.START;
            boolean exit = type == ButtonType.EXIT;
            boolean secondary = !primary && !exit;
            int radius = Math.max(8, (int) Math.round(h * .16));
            int shadow = exit ? 2 : Math.max(3, Math.round(h * .055f));
            int pressOffset = getModel().isPressed() ? shadow : 0;

            Color accent = primary ? GameTheme.actionColor(GameTheme.displayColor(type.background))
                    : GameTheme.displayColor(type.background);
            Color fill = secondary || exit ? GameTheme.darkSurface(secondary ? Color.WHITE : accent) : accent;
            if (!isEnabled()) fill = GameTheme.shade(fill, .74);
            else if (getModel().isPressed()) fill = GameTheme.shade(fill, .93);
            else if (getModel().isRollover() || hasFocus())
                fill = secondary ? GameTheme.darkSurface(new Color(0xEAF0F8)) : GameTheme.shade(fill, 1.08);
            g.setColor(secondary ? new Color(0xCCD7E5) : GameTheme.shade(accent, .73));
            g.fillRoundRect(2, 2 + shadow, w - 4, h - shadow - 4, radius, radius);
            g.setColor(GameTheme.contrastColor(fill));
            g.fillRoundRect(2, 2 + pressOffset, w - 4, h - shadow - 4, radius, radius);
            if (secondary || GameTheme.highContrast()) {
                g.setColor(GameTheme.highContrast() && (hasFocus() || getModel().isRollover())
                        ? GameTheme.focusColor(GameTheme.BORDER)
                        : GameTheme.darkBorder(GameTheme.BORDER));
                g.drawRoundRect(2, 2 + pressOffset, w - 5, h - shadow - 5, radius, radius);
            }
            g.translate(0, pressOffset);

            int iconSize = Math.max(12, Math.round(h * (primary ? .43f : exit ? .52f : .43f)));
            int gap = Math.max(5, Math.round(h * (primary ? .15f : .12f)));
            int fontSize = Math.max(10, Math.round(h * (primary ? .28f : exit ? .34f : .23f)));
            g.setFont(GameTheme.designFont(Font.BOLD, fontSize));
            FontMetrics fm = g.getFontMetrics();
            String label = getText();
            int horizontalPadding = Math.max(8, Math.round(h * .13f));
            FontMetrics baseMetrics = g.getFontMetrics(new Font(Font.SANS_SERIF, Font.BOLD, fontSize));
            int baseGroupWidth = iconSize + gap + baseMetrics.stringWidth(label);
            int left = Math.max(horizontalPadding, (w - baseGroupWidth) / 2);
            int maxText = Math.max(20, w - left - iconSize - gap - horizontalPadding);
            g.setFont(TextSizeSupport.fitFont(g, g.getFont(), label, maxText, h - shadow - 4));
            fm = g.getFontMetrics();
            int top = (h - shadow - iconSize) / 2;
            if (secondary) {
                g.setColor(switch (type) {
                    case QUESTIONS -> GameTheme.displayColor(new Color(0xFBE6E8));
                    case GUIDE -> new Color(0xFFF0C7);
                    default -> GameTheme.displayColor(new Color(0xE4EEFD));
                });
                g.fillRoundRect(left, top, iconSize, iconSize, 8, 8);
            } else if (primary) {
                g.setColor(new Color(255, 255, 255, 48));
                g.fillRoundRect(left, top, iconSize, iconSize, 9, 9);
            }
            drawIcon(g, left, top, iconSize, secondary ? GameTheme.accentText(type.background) : GameTheme.foregroundOn(fill, Color.WHITE));

            int baseline = (h - shadow - fm.getHeight()) / 2 + fm.getAscent();
            g.setColor(GameTheme.contrastColor(secondary ? GameTheme.darkText(GameTheme.NAVY) : GameTheme.foregroundOn(fill, Color.WHITE)));
            g.drawString(label, left + iconSize + gap, baseline);
            g.dispose();
        }
        private void drawIcon(Graphics2D graphics, int x, int y, int size, Color color) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.translate(x, y);
            g.scale(size / 36.0, size / 36.0);
            g.setColor(GameTheme.contrastColor(color));
            g.setStroke(new BasicStroke(2.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            switch (type) {
                case START -> {
                    Path2D triangle = new Path2D.Double();
                    triangle.moveTo(13, 9); triangle.lineTo(27, 18); triangle.lineTo(13, 27); triangle.closePath();
                    g.fill(triangle);
                }
                case HISTORY -> {
                    g.drawArc(8, 8, 20, 20, 35, 305);
                    g.drawLine(8, 13, 8, 6); g.drawLine(8, 13, 15, 13);
                    g.drawLine(18, 12, 18, 18); g.drawLine(18, 18, 23, 21);
                }
                case QUESTIONS -> {
                    g.drawRoundRect(8, 7, 20, 22, 4, 4);
                    for (int yLine : new int[] {13, 18, 23}) {
                        g.fillOval(12, yLine - 1, 3, 3);
                        g.drawLine(18, yLine, 24, yLine);
                    }
                }
                case GUIDE -> {
                    // Open guide: curved pages instead of a rectangular list.
                    Path2D book = new Path2D.Double();
                    book.moveTo(18, 10);
                    book.curveTo(15, 7, 9, 7, 5, 8);
                    book.lineTo(5, 26);
                    book.curveTo(10, 24, 15, 25, 18, 28);
                    book.curveTo(21, 25, 26, 24, 31, 26);
                    book.lineTo(31, 8);
                    book.curveTo(27, 7, 21, 7, 18, 10);
                    book.closePath();
                    g.draw(book);
                    g.drawLine(18, 10, 18, 28);
                    for (int yLine : new int[] {14, 19}) {
                        g.drawLine(9, yLine, 14, yLine + 1);
                        g.drawLine(22, yLine + 1, 27, yLine);
                    }
                }
                case EXIT -> {
                    g.drawRect(9, 8, 12, 20);
                    g.drawLine(15, 18, 29, 18);
                    g.drawLine(24, 13, 29, 18); g.drawLine(24, 23, 29, 18);
                }
            }
            g.dispose();
        }
    }
}
