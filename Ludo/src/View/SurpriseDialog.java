package View;
import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dialog;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GraphicsEnvironment;
import java.awt.Image;
import java.awt.Insets;
import java.awt.RadialGradientPaint;
import java.awt.Rectangle;
import java.awt.Window;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.awt.geom.RoundRectangle2D;
import java.net.URL;
import java.util.Locale;

import javax.swing.BorderFactory;
import javax.swing.Icon;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextPane;
import javax.swing.KeyStroke;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.text.SimpleAttributeSet;
import javax.swing.text.StyleConstants;
import javax.swing.text.StyledDocument;
/** Displays a surprise before its effect is applied. */
public final class SurpriseDialog extends JDialog {
    private static final long serialVersionUID = 1L;
    private static final Color MIDNIGHT = new Color(0x0B1832);
    private static final Color NAVY = new Color(0x142C4C);
    private static final Color TEAL = new Color(0x2ABCB6);
    private static final Color PAPER = new Color(0xFFFCF2);
    private static final Color PAPER_BORDER = new Color(0xD9B773);
    private static final Color GOLD = new Color(0xF2C75D);
    private static final Color INK = new Color(0x233E65);
    private static final Color[] GIFT_COLORS = {
            new Color(0x275B9C), new Color(0xBE8222), new Color(0x118B93)
    };
    private static final String[] GIFT_NAMES = {"Blue", "Gold", "Teal"};
    private final RevealPanel revealPanel;
    private SurpriseDialog(Window owner, String title, String message) {
        super(owner, "Panda Ludo - Surprise", Dialog.ModalityType.APPLICATION_MODAL);
        setUndecorated(true);
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        JPanel root = new JPanel(new BorderLayout(0, 10)) {
            @Override protected void paintComponent(Graphics graphics) {
                Graphics2D g = (Graphics2D) graphics.create();
                GameTheme.configure(g);
                g.setColor(MIDNIGHT);
                g.fillRoundRect(0, 0, getWidth(), getHeight(), 28, 28);
                g.setColor(PAPER_BORDER);
                g.drawRoundRect(0, 0, getWidth()-1, getHeight()-1, 28, 28);
                g.dispose();
            }
        };
        root.setOpaque(false);
        root.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        root.add(createHeader(), BorderLayout.NORTH);
        revealPanel = new RevealPanel(cleanTitle(title), message == null ? "" : message,
                this::dispose, () -> {
                    setDefaultCloseOperation(DISPOSE_ON_CLOSE);
                    getRootPane().setDefaultButton(revealPanelButton());
                });
        root.add(TextSizeSupport.designContent(revealPanel), BorderLayout.CENTER);
        JPanel soundControls = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        soundControls.setOpaque(false);
        soundControls.add(GameSoundEffects.createMuteButton());
        root.add(soundControls, BorderLayout.SOUTH);
        setContentPane(TextSizeSupport.content(root));
        getRootPane().registerKeyboardAction(e -> {
                    if (revealPanel.isRevealed()) dispose();
                }, KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                JComponent.WHEN_IN_FOCUSED_WINDOW);
        addWindowListener(new WindowAdapter() {
            @Override public void windowOpened(WindowEvent e) {
                revealPanel.focusGift();
            }
            @Override public void windowClosed(WindowEvent e) {
                revealPanel.stopAnimation();
            }
        });
        URL logo = SurpriseDialog.class.getResource("/View/Images/panda_app_icon.png");
        if (logo != null) setIconImage(new ImageIcon(logo).getImage());
        pack();
        Rectangle usable = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        setSize(Math.min(getWidth(), Math.max(1, usable.width - 24)),
                Math.min(getHeight(), Math.max(1, usable.height - 24)));
        try {
            setShape(new RoundRectangle2D.Double(0, 0, getWidth(), getHeight(), 28, 28));
        } catch (UnsupportedOperationException ignored) {
            // A rectangular window is sufficient on platforms without shaped windows.
        }
        setLocationRelativeTo(owner);
    }
    private JButton revealPanelButton() {
        return revealPanel.continueButton;
    }
    public static void showMessage(Component parent, String title, String message) {
        Window owner = parent instanceof Window ? (Window) parent
                : parent == null ? null : SwingUtilities.getWindowAncestor(parent);
        new SurpriseDialog(owner, title, message).setVisible(true);
    }
    private static String cleanTitle(String title) {
        if (title == null) return "Your Surprise";
        String clean = title.trim().replaceFirst("(?i)^surprise!?\\s*[:–-]?\\s*", "");
        return clean.isEmpty() ? "Your Surprise" : clean;
    }
    private static JPanel createHeader() {
        JPanel header = new JPanel(new BorderLayout()) {
            @Override protected void paintComponent(Graphics graphics) {
                Graphics2D g = (Graphics2D) graphics.create();
                GameTheme.configure(g);
                int w = getWidth(), h = getHeight();
                g.setPaint(new GradientPaint(0, 0, GameTheme.contrastColor(GameTheme.NAVY), w, h, GameTheme.contrastColor(GameTheme.NAVY_LIGHT)));
                g.fillRoundRect(0, 0, w, h, 16, 16);
                g.clip(new RoundRectangle2D.Double(0, 0, w, h, 16, 16));
                for (int i = 0; i < GameTheme.PLAYER_COLORS.size(); i++) {
                    g.setColor(GameTheme.displayColor(GameTheme.PLAYER_COLORS.get(i)));
                    int x = i * w / GameTheme.PLAYER_COLORS.size();
                    g.fillRect(x, h - 4, (i + 1) * w / GameTheme.PLAYER_COLORS.size() - x, 4);
                }
                g.dispose();
            }
        };
        header.setOpaque(false);
        header.setPreferredSize(new Dimension(620, 56));
        JLabel brand = new JLabel("PANDA LUDO", SwingConstants.CENTER);
        brand.setFont(GameTheme.font(Font.BOLD, 21));
        brand.setForeground(Color.WHITE);
        URL logo = SurpriseDialog.class.getResource("/View/Images/panda_app_icon.png");
        if (logo != null) {
            Image image = new ImageIcon(logo).getImage();
            // Draw the original image at the display's actual pixel scale,
            // instead of pre-shrinking it to a low-resolution bitmap.
            brand.setIcon(new Icon() {
                private static final int SIZE = 32;
                @Override public int getIconWidth() { return SIZE; }
                @Override public int getIconHeight() { return SIZE; }
                @Override public void paintIcon(Component component, Graphics graphics, int x, int y) {
                    Graphics2D g = (Graphics2D) graphics.create();
                    GameTheme.configure(g);
                    g.drawImage(image, x, y, SIZE, SIZE, component);
                    g.dispose();
                }
            });
            brand.setIconTextGap(10);
        }
        brand.setBorder(BorderFactory.createEmptyBorder(0, 0, 4, 0));
        header.add(brand, BorderLayout.CENTER);
        return header;
    }
    // Package-private for headless interaction tests.
    static final class RevealPanel extends JPanel {
        private static final long serialVersionUID = 1L;
        private static final int W = 620, H = 350;
        private static final double NOTE_X = 220, NOTE_Y = 62, NOTE_W = 380, NOTE_H = 216;
        private static final int[] GIFT_X = {64, 246, 428};
        private static final int GIFT_Y = 181;
        private final JLabel heading = new JLabel("Choose a gift", SwingConstants.CENTER);
        private final JLabel hint = new JLabel("Pick one mystery gift to reveal your surprise", SwingConstants.CENTER);
        private final JButton[] giftButtons = new JButton[GIFT_X.length];
        private final JButton continueButton = new ContinueButton("Continue Game");
        private final NotePanel note;
        private final Runnable onRevealed;
        private final int reaction;
        private Timer timer;
        private Timer hoverTimer;
        private double progress;
        private int selectedGift = -1;
        private long hoverStart;
        private boolean revealed;

        RevealPanel(String title, String message, Runnable onContinue, Runnable onRevealed) {
            this.onRevealed = onRevealed;
            this.reaction = surpriseReaction(title);
            setOpaque(false);
            setLayout(null);
            setPreferredSize(new Dimension(W, H));
            heading.setForeground(GOLD);
            heading.setFont(GameTheme.designFont(Font.BOLD, 30));
            add(heading);
            hint.setForeground(new Color(0xC5D4E8));
            hint.setFont(GameTheme.designFont(Font.PLAIN, 15));
            add(hint);

            for (int i = 0; i < giftButtons.length; i++) {
                final int index = i;
                JButton button = new JButton();
                giftButtons[i] = button;
                button.setOpaque(false);
                button.setContentAreaFilled(false);
                button.setBorderPainted(false);
                button.setFocusPainted(false);
                button.setRolloverEnabled(true);
                button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
                String name = "Open " + GIFT_NAMES[i].toLowerCase(Locale.ROOT) + " surprise gift";
                button.setToolTipText(name);
                button.getAccessibleContext().setAccessibleName(name);
                button.addActionListener(e -> beginReveal(index));
                button.addMouseListener(new MouseAdapter() {
                    @Override public void mouseEntered(MouseEvent e) { startHoverAnimation(); }
                    @Override public void mouseExited(MouseEvent e) { repaint(); }
                });
                button.getModel().addChangeListener(e -> repaint());
                button.addFocusListener(new FocusAdapter() {
                    @Override public void focusGained(FocusEvent e) { repaint(); }
                    @Override public void focusLost(FocusEvent e) { repaint(); }
                });
                add(button);
            }

            note = new NotePanel(title, message);
            note.setVisible(false);
            add(note);
            continueButton.addActionListener(e -> onContinue.run());
            continueButton.setVisible(false);
            add(continueButton);
        }

        boolean isRevealed() { return revealed; }
        void focusGift() { giftButtons[0].requestFocusInWindow(); }

        void stopAnimation() {
            if (timer != null) timer.stop();
            if (hoverTimer != null) hoverTimer.stop();
        }

        private void startHoverAnimation() {
            if (selectedGift >= 0 || AccessibilitySettings.isReducedMotionEnabled()) return;
            hoverStart = System.nanoTime();
            if (hoverTimer == null) {
                hoverTimer = new Timer(16, e -> {
                    boolean hovering = false;
                    for (JButton button : giftButtons) {
                        hovering |= button.getModel().isRollover();
                    }
                    if (!hovering || selectedGift >= 0 || AccessibilitySettings.isReducedMotionEnabled()) hoverTimer.stop();
                    repaint();
                });
            }
            hoverTimer.restart();
        }

        private void beginReveal(int index) {
            // The controller has already selected the outcome. The gift is only its reveal.
            if (selectedGift >= 0 || index < 0 || index >= giftButtons.length) return;
            selectedGift = index;
            GameSoundEffects.play(GameSoundEffects.Effect.SURPRISE);
            if (hoverTimer != null) hoverTimer.stop();
            for (JButton button : giftButtons) {
                button.setEnabled(false);
                button.setVisible(false);
            }
            hint.setVisible(false);
            heading.setText("Surprise!");
            if (AccessibilitySettings.isReducedMotionEnabled()) {
                finishReveal();
                return;
            }
            long begin = System.nanoTime();
            timer = new Timer(16, e -> {
                if (timer != e.getSource()) return;
                double elapsed = (System.nanoTime() - begin) / 1_000_000.0;
                progress = AccessibilitySettings.isReducedMotionEnabled()
                        ? 1.0 : Math.min(1.0, elapsed / 1050.0);
                if (progress >= 1.0) {
                    finishReveal();
                } else {
                    repaint();
                }
            });
            timer.start();
            repaint();
        }

        private void finishReveal() {
            if (revealed) return;
            if (timer != null) {
                timer.stop();
                timer = null;
            }
            progress = 1.0;
            revealed = true;
            heading.setText("Your Surprise");
            note.setVisible(true);
            continueButton.setVisible(true);
            doLayout();
            note.doLayout();
            onRevealed.run();
            SwingUtilities.invokeLater(() -> continueButton.requestFocusInWindow());
            repaint();
        }

        private double scale() {
            return Math.max(0.01, Math.min(getWidth() / (double) W, getHeight() / (double) H));
        }
        private double offsetX() { return (getWidth() - W * scale()) / 2.0; }
        private double offsetY() { return (getHeight() - H * scale()) / 2.0; }
        private Rectangle bounds(double x, double y, double w, double h) {
            double s = scale();
            return new Rectangle((int) Math.round(offsetX() + x * s), (int) Math.round(offsetY() + y * s),
                    Math.max(1, (int) Math.round(w * s)), Math.max(1, (int) Math.round(h * s)));
        }

        @Override public void doLayout() {
            heading.setBounds(bounds(0, 5, W, 48));
            hint.setBounds(bounds(10, 314, W-20, 27));
            for (int i = 0; i < giftButtons.length; i++) {
                giftButtons[i].setBounds(bounds(GIFT_X[i]-8, GIFT_Y-14, 144, 143));
            }
            note.setBounds(bounds(NOTE_X, NOTE_Y, NOTE_W, NOTE_H));
            continueButton.setBounds(bounds(NOTE_X + 49, 292, NOTE_W - 98, 43));
            continueButton.setFont(GameTheme.designFont(Font.BOLD, (float)(16 * Math.min(1.2, scale()))));
            heading.setFont(GameTheme.designFont(Font.BOLD, (float)(30 * Math.min(1.2, scale()))));
            hint.setFont(GameTheme.designFont(Font.PLAIN, (float)(15 * Math.min(1.2, scale()))));
        }

        @Override protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D g = (Graphics2D) graphics.create();
            GameTheme.configure(g);
            g.translate(offsetX(), offsetY());
            g.scale(scale(), scale());
            g.setPaint(new GradientPaint(0, 0, GameTheme.contrastColor(NAVY), W, H, MIDNIGHT));
            g.fillRoundRect(0, 0, W, H, 24, 24);
            g.setColor(new Color(0x506786));
            g.drawRoundRect(0, 0, W-1, H-1, 24, 24);

            double slide = smooth(progress / .38);
            double open = smooth((progress - .35) / .40);
            double noteProgress = smooth((progress - .60) / .40);
            double pandaX = lerp(210, 9, slide);
            double pandaY = lerp(52, 62, slide);
            drawSparkle(g, lerp(188, 26, slide), 113, 8, GOLD);
            drawSparkle(g, lerp(433, 185, slide), 94, 9, TEAL);
            drawSparkle(g, lerp(165, 24, slide), 158, 5, TEAL);
            drawSparkle(g, lerp(455, 186, slide), 146, 5, GOLD);

            Graphics2D panda = (Graphics2D) g.create();
            panda.translate(pandaX, pandaY);
            drawPanda(panda, open > .55 ? reaction : 0);
            panda.dispose();

            for (int i = 0; i < giftButtons.length; i++) {
                if (i == selectedGift) continue;
                double alpha = selectedGift == -1 ? 1 : 1 - smooth(progress / .25);
                if (alpha <= 0) continue;
                Graphics2D gift = (Graphics2D) g.create();
                gift.setComposite(AlphaComposite.SrcOver.derive((float) alpha));
                gift.translate(GIFT_X[i], GIFT_Y);
                boolean hover = selectedGift == -1 && giftButtons[i].getModel().isRollover();
                boolean focus = selectedGift == -1 && giftButtons[i].hasFocus();
                if (hover && !AccessibilitySettings.isReducedMotionEnabled()) {
                    double wave = (System.nanoTime() - hoverStart) / 1_000_000.0 / 160;
                    gift.translate(0, -5);
                    gift.rotate(Math.sin(wave) * .035, 64, 92);
                }
                drawGift(gift, GIFT_COLORS[i], 0, hover || focus);
                gift.dispose();
            }

            if (selectedGift >= 0) {
                double giftX = lerp(GIFT_X[selectedGift], 45, slide);
                double giftY = lerp(GIFT_Y, 207, slide);
                Graphics2D gift = (Graphics2D) g.create();
                gift.translate(giftX, giftY);
                drawGift(gift, GIFT_COLORS[selectedGift], open, true);
                gift.dispose();
                if (open > 0) {
                    Color effectColor = reaction < 0 ? GameTheme.displayColor(new Color(0xFF989C)) : GOLD;
                    for (int i = 0; i < 8; i++) {
                        double angle = Math.PI * (1.05 + .9 * i / 7.0);
                        double distance = 14 + open * (35 + 12 * (i % 3));
                        drawSparkle(g, giftX + 64 + Math.cos(angle) * distance,
                                giftY + 27 + Math.sin(angle) * distance,
                                3 + i % 3, effectColor);
                    }
                }
                if (noteProgress > 0 && !revealed) {
                    double x = lerp(giftX + 40, NOTE_X, noteProgress);
                    double y = lerp(giftY + 10, NOTE_Y, noteProgress);
                    double w = lerp(48, NOTE_W, noteProgress);
                    double h = lerp(52, NOTE_H, noteProgress);
                    Graphics2D paper = (Graphics2D) g.create();
                    paper.translate(x, y);
                    paintPaper(paper, w, h);
                    paper.dispose();
                }
            }
            g.dispose();
        }
    }

    /** The reaction describes the preview, not the eventual success of the move. */
    private static int surpriseReaction(String title) {
        String key = title.toLowerCase(Locale.ROOT);
        if (key.contains("opponent") || key.contains("finish") || key.contains("boost")) return 1;
        if (key.contains("back") || key.contains("castle") || key.contains("lose") || key.contains("skip")) return -1;
        return 0;
    }

    /** The revealed note is independent of the Continue button. */
    private static final class NotePanel extends JPanel {
        private static final long serialVersionUID = 1L;
        private final String title;
        private final JTextPane text = new JTextPane();
        private final JScrollPane scroll;
        private final int titleLength;
        private final int messageLength;
        private int lastFontSize = -1;
        NotePanel(String title, String message) {
            this.title = title;
            titleLength = title.length();
            messageLength = message.length();
            setOpaque(false);
            setLayout(null);
            text.setEditable(false);
            text.setFocusable(false);
            text.setOpaque(false);
            text.setBorder(null);
            text.setMargin(new Insets(0, 0, 0, 0));
            text.setText(title + "\n" + message);
            text.getAccessibleContext().setAccessibleName("Surprise details");
            scroll = new JScrollPane(text, JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                    JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
            scroll.setBorder(null);
            scroll.setOpaque(false);
            scroll.getViewport().setOpaque(false);
            scroll.getVerticalScrollBar().setUnitIncrement(14);
            add(scroll);
        }
        @Override public void doLayout() {
            double scale = Math.min(getWidth() / 380.0, getHeight() / 216.0);
            int side = Math.max(1, (int) Math.round(16 * scale));
            int top = (int) Math.round(65 * scale);
            int bottom = (int) Math.round(16 * scale);
            scroll.setBounds(side, top, Math.max(1, getWidth() - side * 2),
                    Math.max(1, getHeight() - top - bottom));
            int titleSize = Math.max(1, (int) Math.round(23 * scale * TextSizeSupport.factor()));
            if (lastFontSize != titleSize) {
                lastFontSize = titleSize;
                applyTextStyles(titleSize, Math.max(1, (int) Math.round(17 * scale * TextSizeSupport.factor())));
            }
        }
        private void applyTextStyles(int titleSize, int messageSize) {
            StyledDocument doc = text.getStyledDocument();
            SimpleAttributeSet titleStyle = new SimpleAttributeSet();
            StyleConstants.setFontFamily(titleStyle, Font.SANS_SERIF);
            StyleConstants.setFontSize(titleStyle, titleSize);
            StyleConstants.setBold(titleStyle, true);
            StyleConstants.setForeground(titleStyle, INK);
            StyleConstants.setAlignment(titleStyle, StyleConstants.ALIGN_CENTER);
            StyleConstants.setSpaceBelow(titleStyle, Math.max(2, titleSize * .33f));
            doc.setCharacterAttributes(0, titleLength, titleStyle, true);
            doc.setParagraphAttributes(0, titleLength, titleStyle, true);
            SimpleAttributeSet messageStyle = new SimpleAttributeSet();
            StyleConstants.setFontFamily(messageStyle, Font.SANS_SERIF);
            StyleConstants.setFontSize(messageStyle, messageSize);
            StyleConstants.setForeground(messageStyle, GameTheme.TEXT);
            StyleConstants.setAlignment(messageStyle, StyleConstants.ALIGN_CENTER);
            doc.setCharacterAttributes(titleLength + 1, messageLength, messageStyle, true);
            doc.setParagraphAttributes(titleLength + 1, messageLength, messageStyle, true);
            text.setCaretPosition(0);
        }
        @Override protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            GameTheme.configure(g);
            paintPaper(g, getWidth(), getHeight());
            double scale = Math.min(getWidth() / 380.0, getHeight() / 216.0);
            g.translate(getWidth() / 2.0, 38 * scale);
            g.scale(scale, scale);
            drawSurpriseIcon(g, title);
            g.dispose();
        }
    }
    private static void paintPaper(Graphics2D g, double w, double h) {
        double width = Math.max(1, w - 5), height = Math.max(1, h - 6);
        double corner = Math.min(12, Math.min(width, height) * .14);
        double fold = Math.min(23, Math.min(width, height) * .25);
        Path2D paper = new Path2D.Double();
        paper.moveTo(corner, 1);
        paper.lineTo(width - fold, 1);
        paper.lineTo(width, fold);
        paper.lineTo(width, height - corner);
        paper.quadTo(width, height, width - corner, height);
        paper.lineTo(corner, height);
        paper.quadTo(1, height, 1, height - corner);
        paper.lineTo(1, corner);
        paper.quadTo(1, 1, corner, 1);
        paper.closePath();
        Graphics2D shadow = (Graphics2D) g.create();
        shadow.translate(2, 4);
        shadow.setColor(new Color(50, 25, 81, 21));
        shadow.fill(paper);
        shadow.dispose();
        g.setColor(PAPER);
        g.fill(paper);
        g.setStroke(new BasicStroke(1.1f));
        g.setColor(PAPER_BORDER);
        g.draw(paper);
        Path2D flap = new Path2D.Double();
        flap.moveTo(width - fold, 1);
        flap.lineTo(width - fold + 4, fold - 5);
        flap.quadTo(width - fold + 5, fold, width - fold + 10, fold);
        flap.lineTo(width, fold);
        flap.closePath();
        g.setColor(new Color(0xF5E5BC));
        g.fill(flap);
        g.setColor(PAPER_BORDER);
        g.draw(flap);
    }
    /** Icons are drawn in Java2D, so no emoji fonts or new assets are needed. */
    private static void drawSurpriseIcon(Graphics2D g, String title) {
        String key = title.toLowerCase(Locale.ROOT);
        g.setColor(GameTheme.displayColor(surpriseReaction(title) < 0 ? new Color(0xB94E59) : new Color(0x147F83)));
        g.setStroke(new BasicStroke(3.9f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        if (key.contains("back")) {
            Path2D arrow = new Path2D.Double();
            arrow.moveTo(-12, -4);
            arrow.lineTo(2, -4);
            arrow.curveTo(17, -4, 17, 13, 5, 13);
            g.draw(arrow);
            g.draw(new Line2D.Double(-12, -4, -4, -12));
            g.draw(new Line2D.Double(-12, -4, -4, 4));
        } else if (key.contains("lose") || key.contains("skip")) {
            g.fill(new RoundRectangle2D.Double(-10, -13, 7, 26, 4, 4));
            g.fill(new RoundRectangle2D.Double(3, -13, 7, 26, 4, 4));
        } else if (key.contains("finish")) {
            g.draw(new Line2D.Double(-10, -13, -10, 15));
            Path2D flag = new Path2D.Double();
            flag.moveTo(-10, -13);
            flag.lineTo(12, -13);
            flag.lineTo(5, -5);
            flag.lineTo(12, 3);
            flag.lineTo(-10, 3);
            flag.closePath();
            g.fill(flag);
        } else if (key.contains("castle")) {
            Path2D roof = new Path2D.Double();
            roof.moveTo(-15, -2);
            roof.lineTo(0, -14);
            roof.lineTo(15, -2);
            g.draw(roof);
            g.draw(new RoundRectangle2D.Double(-11, -3, 22, 17, 3, 3));
            g.fill(new RoundRectangle2D.Double(-3, 4, 6, 10, 2, 2));
        } else if (key.contains("boost")) {
            Path2D bolt = new Path2D.Double();
            bolt.moveTo(3, -16);
            bolt.lineTo(-12, 2);
            bolt.lineTo(-1, 2);
            bolt.lineTo(-4, 16);
            bolt.lineTo(12, -4);
            bolt.lineTo(1, -4);
            bolt.closePath();
            g.fill(bolt);
        } else {
            drawSparkle(g, 0, 0, 14, INK);
        }
    }
    private static final class ContinueButton extends JButton {
        private static final long serialVersionUID = 1L;
        ContinueButton(String text) {
            super(text);
            setFont(GameTheme.designFont(Font.BOLD, 15));
            setForeground(MIDNIGHT);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setOpaque(false);
            setRolloverEnabled(true);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setPreferredSize(new Dimension(220, 43));
            addFocusListener(new FocusAdapter() {
                @Override public void focusGained(FocusEvent e) { repaint(); }
                @Override public void focusLost(FocusEvent e) { repaint(); }
            });
        }
        @Override protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            GameTheme.configure(g);
            int w = getWidth(), h = getHeight();
            g.setColor(new Color(0x9E6D1D));
            g.fillRoundRect(0, 3, w, h-3, 12, 12);
            g.setColor(getModel().isPressed() ? new Color(0xD7A941)
                    : getModel().isRollover() || hasFocus() ? new Color(0xFFE195) : GOLD);
            g.fillRoundRect(0, 0, w, h-4, 12, 12);
            g.setColor(MIDNIGHT);
            g.setFont(getFont());
            FontMetrics fm = g.getFontMetrics();
            int x = (w-fm.stringWidth(getText()))/2;
            int y = (h-4+fm.getAscent()-fm.getDescent())/2;
            g.drawString(getText(), x, y);
            g.dispose();
        }
    }
    private static void drawPanda(Graphics2D g, int reaction) {
        Color dark = new Color(0x111B2A);
        oval(g, 40, 204, 120, 12, new Color(0, 0, 0, 55));
        oval(g, 48, 100, 104, 109, dark);
        oval(g, 62, 113, 76, 83, Color.WHITE);
        oval(g, 41, 9, 44, 44, dark);
        oval(g, 115, 9, 44, 44, dark);
        oval(g, 49, 17, 26, 26, new Color(0x3B4C60));
        oval(g, 124, 17, 26, 26, new Color(0x3B4C60));
        g.setPaint(new GradientPaint(65, 32, Color.WHITE, 115, 133, new Color(0xE9EAF2)));
        g.fillOval(33, 25, 134, 112);
        g.setColor(new Color(0xE2E5EA));
        g.setStroke(new BasicStroke(1.5f));
        g.drawOval(33, 25, 134, 112);
        eyePatch(g, 73, 76, 23);
        eyePatch(g, 127, 76, -23);
        g.setStroke(new BasicStroke(2.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        if (reaction > 0) {
            g.setColor(Color.WHITE);
            g.drawArc(65, 70, 15, 10, 0, 180);
            g.drawArc(120, 70, 15, 10, 0, 180);
        } else {
            oval(g, 67, 68, 12, 14, Color.WHITE);
            oval(g, 121, 68, 12, 14, Color.WHITE);
            oval(g, 70, 71, 6, 7, dark);
            oval(g, 124, 71, 6, 7, dark);
        }
        oval(g, 47, 98, 19, 10, new Color(0xF3B0BB));
        oval(g, 134, 98, 19, 10, new Color(0xF3B0BB));
        oval(g, 93, 96, 14, 9, dark);
        g.setColor(dark);
        if (reaction < 0) {
            g.drawArc(90, 113, 20, 13, 0, 180);
            g.drawLine(100, 104, 100, 108);
            g.setColor(new Color(0x75CDEB));
            Path2D tear = new Path2D.Double();
            tear.moveTo(137, 85);
            tear.quadTo(125, 103, 137, 105);
            tear.quadTo(148, 103, 137, 85);
            tear.closePath();
            g.fill(tear);
        } else if (reaction > 0) {
            oval(g, 87, 106, 26, 21, dark);
            oval(g, 92, 116, 16, 8, new Color(0xE66D85));
        } else {
            g.drawLine(100, 104, 100, 107);
            g.drawArc(87, 102, 13, 13, 180, 180);
            g.drawArc(100, 102, 13, 13, 180, 180);
        }
        oval(g, 30, 139, 42, 50, dark);
        oval(g, 128, 139, 42, 50, dark);
        oval(g, 38, 151, 17, 23, new Color(0x34475C));
        oval(g, 145, 151, 17, 23, new Color(0x34475C));
        oval(g, 48, 186, 40, 26, dark);
        oval(g, 112, 186, 40, 26, dark);
    }

    /** Draws one gift, with its lid independently animated. */
    private static void drawGift(Graphics2D g, Color color, double open, boolean glow) {
        if (glow) {
            g.setPaint(new RadialGradientPaint(new Point2D.Double(64, 66), 78,
                    new float[]{0f, 1f}, new Color[]{new Color(242, 199, 93, 70), new Color(242, 199, 93, 0)}));
            g.fillOval(-15, -11, 158, 158);
        }
        g.setColor(new Color(0, 0, 0, 70));
        g.fillOval(5, 109, 118, 13);
        g.setColor(GameTheme.shade(color, .57));
        g.fillRoundRect(6, 43, 116, 72, 12, 12);
        g.setPaint(new GradientPaint(11, 45, color.brighter(), 115, 112, color));
        g.fillRoundRect(8, 41, 112, 68, 11, 11);
        g.setColor(GameTheme.shade(color, .8));
        g.drawRoundRect(8, 41, 112, 68, 11, 11);
        g.setPaint(new GradientPaint(55, 38, new Color(0xFFE5A0), 73, 109, new Color(0xC58A27)));
        g.fillRoundRect(55, 40, 18, 69, 5, 5);
        if (open > 0) {
            g.setColor(GameTheme.shade(color, .5));
            g.fillRoundRect(9, 38, 110, 14, 6, 6);
            g.setColor(GOLD);
            g.drawRoundRect(10, 38, 108, 13, 6, 6);
        }

        Graphics2D lid = (Graphics2D) g.create();
        lid.translate(19 * open, -38 * open);
        lid.rotate(-.34 * open, 64, 40);
        lid.setColor(GameTheme.shade(color, .65));
        lid.fillRoundRect(1, 31, 126, 24, 8, 8);
        lid.setPaint(new GradientPaint(2, 28, color.brighter(), 125, 52, color));
        lid.fillRoundRect(1, 27, 126, 23, 8, 8);
        lid.setColor(new Color(255, 255, 255, 120));
        lid.drawLine(11, 29, 117, 29);
        lid.setPaint(new GradientPaint(55, 26, new Color(0xFFE6A5), 73, 51, new Color(0xD69A39)));
        lid.fillRoundRect(54, 27, 20, 24, 4, 4);
        lid.setStroke(new BasicStroke(6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        Path2D bow = new Path2D.Double();
        bow.moveTo(64, 27);
        bow.curveTo(12, 24, 31, -10, 64, 27);
        bow.curveTo(97, -10, 116, 24, 64, 27);
        lid.setColor(new Color(0xB77B22));
        lid.draw(bow);
        lid.translate(0, -2);
        lid.setColor(new Color(0xFFE197));
        lid.draw(bow);
        oval(lid, 58, 21, 12, 12, GOLD);
        lid.dispose();

        if (open < .9) {
            g.setFont(GameTheme.designFont(Font.BOLD, 39));
            FontMetrics fm = g.getFontMetrics();
            int x = 64 - fm.stringWidth("?") / 2;
            g.setColor(new Color(0x81561B));
            g.drawString("?", x+1, 95);
            g.setColor(new Color(0xFFF0BD));
            g.drawString("?", x, 94);
        }
    }

    private static void eyePatch(Graphics2D g, int x, int y, int angle) {
        Graphics2D eye = (Graphics2D) g.create();
        eye.rotate(Math.toRadians(angle), x, y);
        oval(eye, x-16, y-20, 32, 40, new Color(0x18283A));
        eye.dispose();
    }
    private static void oval(Graphics2D g, int x, int y, int w, int h, Color c) {
        g.setColor(c);
        g.fillOval(x, y, w, h);
    }
    private static void drawSparkle(Graphics2D g, double x, double y, double r, Color c) {
        Path2D shape = new Path2D.Double();
        shape.moveTo(x, y-r);
        shape.lineTo(x+r*.27, y-r*.27);
        shape.lineTo(x+r, y);
        shape.lineTo(x+r*.27, y+r*.27);
        shape.lineTo(x, y+r);
        shape.lineTo(x-r*.27, y+r*.27);
        shape.lineTo(x-r, y);
        shape.lineTo(x-r*.27, y-r*.27);
        shape.closePath();
        g.setColor(c);
        g.fill(shape);
    }
    private static double smooth(double t) {
        t = Math.max(0, Math.min(1, t));
        return t * t * (3 - 2 * t);
    }

    private static double lerp(double from, double to, double t) {
        return from + (to-from)*t;
    }
}
