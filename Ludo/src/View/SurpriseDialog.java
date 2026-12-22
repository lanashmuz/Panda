package View;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.net.URL;
import javax.swing.*;
/** A visual reveal for a surprise that the game has already resolved. */
public final class SurpriseDialog extends JDialog {
    private static final long serialVersionUID = 1L;
    private static final Color PURPLE = new Color(0x7245AE);
    private static final Color LAVENDER = new Color(0xF5EFFE);
    private static final Color GIFT = new Color(0x9865D5);
    private static final Color GIFT_LIGHT = new Color(0xC1A0EB);
    private static final Color GOLD = new Color(0xF2C75D);
    private final RevealPanel revealPanel;
    private SurpriseDialog(Window owner, String title, String message) {
        super(owner, "Panda Ludo - Surprise", Dialog.ModalityType.APPLICATION_MODAL);
        setUndecorated(true);
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        JPanel root = new JPanel(new BorderLayout(0, 10)) {
            @Override protected void paintComponent(Graphics graphics) {
                Graphics2D g = (Graphics2D) graphics.create();
                GameTheme.configure(g);
                g.setColor(GameTheme.BACKGROUND);
                g.fillRoundRect(0, 0, getWidth(), getHeight(), 28, 28);
                g.setColor(GameTheme.BORDER);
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
        root.add(revealPanel, BorderLayout.CENTER);
        setContentPane(root);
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
                g.setPaint(new GradientPaint(0, 0, GameTheme.NAVY, w, h, GameTheme.NAVY_LIGHT));
                g.fillRoundRect(0, 0, w, h, 16, 16);
                g.clip(new RoundRectangle2D.Double(0, 0, w, h, 16, 16));
                for (int i = 0; i < GameTheme.PLAYER_COLORS.size(); i++) {
                    g.setColor(GameTheme.PLAYER_COLORS.get(i));
                    int x = i * w / GameTheme.PLAYER_COLORS.size();
                    g.fillRect(x, h - 4, (i + 1) * w / GameTheme.PLAYER_COLORS.size() - x, 4);
                }
                g.dispose();
            }
        };
        header.setOpaque(false);
        header.setPreferredSize(new Dimension(590, 56));
        JLabel brand = new JLabel("PANDA LUDO", SwingConstants.CENTER);
        brand.setFont(GameTheme.font(Font.BOLD, 21));
        brand.setForeground(Color.WHITE);
        URL logo = SurpriseDialog.class.getResource("/View/Images/panda_app_icon.png");
        if (logo != null) {
            Image img = new ImageIcon(logo).getImage().getScaledInstance(32, 32, Image.SCALE_SMOOTH);
            brand.setIcon(new ImageIcon(img));
            brand.setIconTextGap(10);
        }
        brand.setBorder(BorderFactory.createEmptyBorder(0, 0, 4, 0));
        header.add(brand, BorderLayout.CENTER);
        return header;
    }
    private static final class RevealPanel extends JPanel {
        private static final long serialVersionUID = 1L;
        private static final int W = 590, H = 370;
        private static final double NOTE_X = 231, NOTE_Y = 70, NOTE_W = 337, NOTE_H = 270;
        private final JLabel heading = new JLabel("Surprise!", SwingConstants.CENTER);
        private final JLabel hint = new JLabel("Click the gift to reveal your surprise", SwingConstants.CENTER);
        private final JButton giftButton = new JButton();
        private final JButton continueButton = new PurpleButton("Continue Game");
        private final JPanel note;
        private final Runnable onRevealed;
        private Timer timer;
        private double progress;
        private boolean revealed;
        RevealPanel(String title, String message, Runnable onContinue, Runnable onRevealed) {
            this.onRevealed = onRevealed;
            setOpaque(false);
            setLayout(null);
            setPreferredSize(new Dimension(W, H));
            heading.setForeground(PURPLE);
            heading.setFont(GameTheme.font(Font.BOLD, 30));
            add(heading);
            hint.setForeground(GameTheme.MUTED);
            hint.setFont(GameTheme.font(Font.BOLD, 15));
            add(hint);
            giftButton.setOpaque(false);
            giftButton.setContentAreaFilled(false);
            giftButton.setBorderPainted(false);
            giftButton.setFocusPainted(false);
            giftButton.setRolloverEnabled(true);
            giftButton.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            giftButton.setToolTipText("Open surprise gift");
            giftButton.getAccessibleContext().setAccessibleName("Open surprise gift");
            giftButton.addActionListener(e -> beginReveal());
            giftButton.getModel().addChangeListener(e -> repaint());
            giftButton.addFocusListener(new FocusAdapter() {
                @Override public void focusGained(FocusEvent e) { repaint(); }
                @Override public void focusLost(FocusEvent e) { repaint(); }
            });
            add(giftButton);
            continueButton.addActionListener(e -> onContinue.run());
            note = createNote(title, message, continueButton);
            note.setVisible(false);
            add(note);
        }
        boolean isRevealed() { return revealed; }
        void focusGift() { giftButton.requestFocusInWindow(); }
        void stopAnimation() { if (timer != null) timer.stop(); }
        private void beginReveal() {
            if (timer != null || revealed) return;
            giftButton.setVisible(false);
            hint.setVisible(false);
            long begin = System.nanoTime();
            timer = new Timer(16, e -> {
                double elapsed = (System.nanoTime() - begin) / 1_000_000.0;
                progress = Math.min(1.0, elapsed / 720.0);
                if (progress >= 1.0) {
                    timer.stop();
                    timer = null;
                    revealed = true;
                    note.setVisible(true);
                    doLayout();
                    onRevealed.run();
                    SwingUtilities.invokeLater(() -> continueButton.requestFocusInWindow());
                }
                repaint();
            });
            timer.start();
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
            heading.setBounds(bounds(0, 11, W, 42));
            hint.setBounds(bounds(10, 326, W-20, 31));
            giftButton.setBounds(bounds(238, 211, 114, 89));
            note.setBounds(bounds(NOTE_X, NOTE_Y, NOTE_W, NOTE_H));
            heading.setFont(GameTheme.font(Font.BOLD, (float)(30 * Math.min(1.2, scale()))));
            hint.setFont(GameTheme.font(Font.BOLD, (float)(15 * Math.min(1.2, scale()))));
        }
        @Override protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D g = (Graphics2D) graphics.create();
            GameTheme.configure(g);
            g.translate(offsetX(), offsetY());
            g.scale(scale(), scale());
            g.setPaint(new GradientPaint(0, 0, new Color(0xFCF9FF), W, H, LAVENDER));
            g.fillRoundRect(0, 0, W, H, 24, 24);
            g.setColor(new Color(0xE5D6F8));
            g.drawRoundRect(0, 0, W-1, H-1, 24, 24);
            double p = progress * progress * (3 - 2 * progress);
            double pandaScale = lerp(1.18, .90, p);
            double pandaX = lerp(177, 21, p);
            double pandaY = lerp(61, 97, p);
            drawSparkle(g, lerp(168, 30, p), 116, 8, GOLD);
            drawSparkle(g, lerp(430, 211, p), 85, 10, GIFT_LIGHT);
            drawSparkle(g, lerp(143, 21, p), 241, 5, GIFT_LIGHT);
            drawSparkle(g, lerp(448, 204, p), 261, 7, GOLD);
            Graphics2D art = (Graphics2D) g.create();
            art.translate(pandaX, pandaY);
            art.scale(pandaScale, pandaScale);
            drawPandaWithGift(art, p, giftButton.getModel().isRollover(), giftButton.hasFocus());
            art.dispose();
            if (progress > 0 && !revealed) {
                // The small folded note emerges from the gift and expands into a card.
                double x = lerp(pandaX + 78 * pandaScale, NOTE_X, p);
                double y = lerp(pandaY + 140 * pandaScale, NOTE_Y, p);
                double w = lerp(42, NOTE_W, p);
                double h = lerp(48, NOTE_H, p);
                g.setColor(new Color(42, 20, 73, 22));
                g.fill(new RoundRectangle2D.Double(x+3, y+6, w, h, 16, 16));
                g.setColor(Color.WHITE);
                g.fill(new RoundRectangle2D.Double(x, y, w, h, 16, 16));
                g.setColor(new Color(0xD8BFEF));
                g.draw(new RoundRectangle2D.Double(x, y, w, h, 16, 16));
                g.setColor(new Color(0xD9C9EB));
                for (int i = 0; i < 3; i++) {
                    double lineY = y + h * (.32 + .13 * i);
                    g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    g.draw(new Line2D.Double(x+w*.2, lineY, x+w*(i==2?.60:.8), lineY));
                }
            }
            g.dispose();
        }
    }
    private static JPanel createNote(String title, String message, JButton continueButton) {
        JPanel card = new JPanel(new BorderLayout(0, 10)) {
            @Override protected void paintComponent(Graphics graphics) {
                Graphics2D g = (Graphics2D) graphics.create();
                GameTheme.configure(g);
                int w = getWidth(), h = getHeight();
                g.setColor(new Color(42, 20, 73, 22));
                g.fillRoundRect(2, 4, w-3, h-4, 18, 18);
                g.setColor(Color.WHITE);
                g.fillRoundRect(0, 0, w-3, h-5, 18, 18);
                g.setColor(new Color(0xD8BFEF));
                g.drawRoundRect(0, 0, w-4, h-6, 18, 18);
                g.dispose();
            }
        };
        card.setOpaque(false);
        card.setBorder(BorderFactory.createEmptyBorder(17, 15, 18, 17));
        JPanel text = new NoteTextPanel();
        text.setOpaque(false);
        text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
        JTextArea titleArea = noteText(title, GameTheme.font(Font.BOLD, 21), PURPLE);
        JTextArea messageArea = noteText(message, GameTheme.font(Font.PLAIN, 15), GameTheme.TEXT);
        titleArea.setAlignmentX(Component.LEFT_ALIGNMENT);
        messageArea.setAlignmentX(Component.LEFT_ALIGNMENT);
        text.add(titleArea);
        text.add(Box.createVerticalStrut(12));
        text.add(messageArea);
        text.add(Box.createVerticalGlue());
        JScrollPane scroll = new JScrollPane(text, JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setBorder(null);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.getVerticalScrollBar().setUnitIncrement(14);
        // Fit the wrapping text to the actual card width, including on smaller displays.
        scroll.getViewport().addComponentListener(new ComponentAdapter() {
            @Override public void componentResized(ComponentEvent e) {
                int width = Math.max(1, scroll.getViewport().getWidth());
                fitText(titleArea, width);
                fitText(messageArea, width);
                text.revalidate();
            }
        });
        card.add(scroll, BorderLayout.CENTER);
        card.add(continueButton, BorderLayout.SOUTH);
        return card;
    }
    private static final class NoteTextPanel extends JPanel implements Scrollable {
        private static final long serialVersionUID = 1L;
        @Override public Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }
        @Override public int getScrollableUnitIncrement(Rectangle r, int orientation, int direction) { return 14; }
        @Override public int getScrollableBlockIncrement(Rectangle r, int orientation, int direction) {
            return Math.max(14, (orientation == SwingConstants.VERTICAL ? r.height : r.width) - 14);
        }
        @Override public boolean getScrollableTracksViewportWidth() { return true; }
        @Override public boolean getScrollableTracksViewportHeight() { return false; }
    }
    private static void fitText(JTextArea area, int width) {
        area.setPreferredSize(null);
        area.setSize(width, Short.MAX_VALUE);
        Dimension preferred = area.getPreferredSize();
        Dimension target = new Dimension(width, preferred.height);
        if (!target.equals(area.getMaximumSize())) area.setMaximumSize(target);
        if (!target.equals(area.getPreferredSize())) area.setPreferredSize(target);
    }
    private static JTextArea noteText(String value, Font font, Color color) {
        JTextArea area = new JTextArea(value);
        area.setEditable(false);
        area.setFocusable(false);
        area.setOpaque(false);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setFont(font);
        area.setForeground(color);
        area.setBorder(null);
        return area;
    }
    private static final class PurpleButton extends JButton {
        private static final long serialVersionUID = 1L;
        PurpleButton(String text) {
            super(text);
            setFont(GameTheme.font(Font.BOLD, 15));
            setForeground(Color.WHITE);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setOpaque(false);
            setRolloverEnabled(true);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setPreferredSize(new Dimension(220, 46));
        }
        @Override protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            GameTheme.configure(g);
            int w = getWidth(), h = getHeight();
            g.setColor(GameTheme.shade(PURPLE, .72));
            g.fillRoundRect(0, 3, w, h-3, 12, 12);
            g.setColor(getModel().isPressed() ? GameTheme.shade(PURPLE, .85)
                    : getModel().isRollover() ? new Color(0x8556BF) : PURPLE);
            g.fillRoundRect(0, 0, w, h-4, 12, 12);
            g.setColor(Color.WHITE);
            g.setFont(getFont());
            FontMetrics fm = g.getFontMetrics();
            int x = (w-fm.stringWidth(getText()))/2;
            int y = (h-4+fm.getAscent()-fm.getDescent())/2;
            g.drawString(getText(), x, y);
            if (hasFocus()) {
                g.setStroke(new BasicStroke(1.3f));
                g.drawRoundRect(4, 4, w-9, h-12, 9, 9);
            }
            g.dispose();
        }
    }
    private static void drawPandaWithGift(Graphics2D g, double p, boolean hover, boolean focus) {
        Color dark = new Color(0x18283A);
        oval(g, 45, 204, 110, 11, new Color(100, 74, 135, 22));
        oval(g, 55, 102, 90, 101, dark);
        oval(g, 66, 112, 68, 72, Color.WHITE);
        oval(g, 42, 11, 41, 41, dark);
        oval(g, 117, 11, 41, 41, dark);
        oval(g, 51, 19, 22, 22, new Color(0x3B4C60));
        oval(g, 127, 19, 22, 22, new Color(0x3B4C60));
        oval(g, 37, 25, 126, 104, Color.WHITE);
        g.setColor(new Color(0xE2E5EA));
        g.setStroke(new BasicStroke(1.5f));
        g.drawOval(37, 25, 126, 104);
        eyePatch(g, 73, 73, 23);
        eyePatch(g, 127, 73, -23);
        oval(g, 68, 65, 10, 12, Color.WHITE);
        oval(g, 122, 65, 10, 12, Color.WHITE);
        oval(g, 71, 68, 5, 6, dark);
        oval(g, 124, 68, 5, 6, dark);
        oval(g, 50, 93, 18, 9, new Color(0xF3B0BB));
        oval(g, 132, 93, 18, 9, new Color(0xF3B0BB));
        oval(g, 93, 92, 14, 9, dark);
        g.setColor(dark);
        g.setStroke(new BasicStroke(2.1f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.drawLine(100, 100, 100, 103);
        g.drawArc(87, 98, 13, 11, 180, 180);
        g.drawArc(100, 98, 13, 11, 180, 180);
        if ((hover || focus) && p == 0) {
            g.setColor(new Color(152, 101, 213, 46));
            g.fillOval(49, 123, 102, 86);
        }
        g.setColor(GameTheme.shade(GIFT, .75));
        g.fillRoundRect(64, 143, 72, 57, 9, 9);
        g.setPaint(new GradientPaint(64, 143, GIFT_LIGHT, 136, 200, GIFT));
        g.fillRoundRect(64, 143, 72, 52, 8, 8);
        g.setColor(GOLD);
        g.fillRect(94, 143, 12, 52);
        if (p > 0) {
            g.setColor(GameTheme.shade(GIFT, .72));
            g.fillRoundRect(64, 142, 72, 10, 5, 5);
        }
        Graphics2D lid = (Graphics2D) g.create();
        lid.translate(17*p, -26*p);
        lid.rotate(-.30*p, 100, 139);
        lid.setColor(GameTheme.shade(GIFT, .87));
        lid.fillRoundRect(58, 134, 84, 17, 6, 6);
        lid.setColor(GIFT_LIGHT);
        lid.fillRoundRect(58, 132, 84, 15, 6, 6);
        lid.setColor(GOLD);
        lid.fillRect(94, 132, 12, 15);
        lid.setStroke(new BasicStroke(5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        Path2D ribbon = new Path2D.Double();
        ribbon.moveTo(100, 132);
        ribbon.curveTo(58, 125, 76, 106, 100, 132);
        ribbon.curveTo(124, 106, 142, 125, 100, 132);
        lid.draw(ribbon);
        lid.dispose();
        oval(g, 49, 157, 23, 32, dark);
        oval(g, 128, 157, 23, 32, dark);
        oval(g, 55, 166, 10, 13, new Color(0x3B4C60));
        oval(g, 135, 166, 10, 13, new Color(0x3B4C60));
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
    private static double lerp(double from, double to, double t) {
        return from + (to-from)*t;
    }
}