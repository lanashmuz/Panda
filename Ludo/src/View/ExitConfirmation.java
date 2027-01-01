package View;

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
import java.awt.Rectangle;
import java.awt.Window;
import java.awt.event.KeyEvent;
import java.awt.geom.RoundRectangle2D;
import java.net.URL;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.KeyStroke;
import javax.swing.ScrollPaneConstants;
import javax.swing.SwingUtilities;

/** Shared themed exit confirmations, informational messages and gameplay feedback. */
public final class ExitConfirmation {

    private ExitConfirmation() { }

    public static boolean confirmExit(Component parent, boolean gameInProgress) {
        return showDialog(parent, "Exit Panda Ludo?",
                "Are you sure you want to exit Panda Ludo?",
                gameInProgress ? "Your current game progress will be lost." : null,
                GameTheme.RED, "Cancel", "Exit");
    }

    /** Confirms leaving an unfinished game and returning to Game Setup. */
    public static boolean confirmLeaveGame(Component parent) {
        return showDialog(parent, "Leave current game?",
                "Are you sure you want to return to Game Setup?",
                "Your progress will be lost.\nThis game will not be saved to Game History.",
                GameTheme.RED, "Continue Playing", "Leave Game");
    }

    public static void showWarning(Component parent, String title, String message) {
        showDialog(parent, title, message, null, GameTheme.GOLD, null, null);
    }

    public static void showMessage(Component parent, String title, String message) {
        showDialog(parent, title, message, null, GameTheme.BLUE, null, null);
    }

    public static void showAnswerFeedback(Component parent, boolean correct, String message) {
        String title = correct ? "\u2713  Correct Answer!" : "\u2717  Incorrect Answer";
        showDialog(parent, title, message, null,
                correct ? GameTheme.GREEN : GameTheme.RED, null, null);
    }

    private static boolean showDialog(Component parent, String titleText,
            String messageText, String warningText, Color accent,
            String cancelLabel, String confirmLabel) {

        Window owner = parent instanceof Window ? (Window) parent
                : parent == null ? null : SwingUtilities.getWindowAncestor(parent);
        JDialog dialog = new JDialog(owner, Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setUndecorated(true);
        dialog.setBackground(GameTheme.BACKGROUND);
        dialog.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);

        boolean[] confirmed = {false};
        DialogContent content = createContent(titleText, messageText, warningText,
                accent, cancelLabel, confirmLabel, dialog::dispose, () -> {
                    confirmed[0] = true;
                    dialog.dispose();
                });
        dialog.setContentPane(TextSizeSupport.content(content.root()));
        dialog.getRootPane().setDefaultButton(content.defaultButton());
        dialog.getRootPane().registerKeyboardAction(e -> dialog.dispose(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                JComponent.WHEN_IN_FOCUSED_WINDOW);

        dialog.pack();
        Rectangle usable = GraphicsEnvironment.getLocalGraphicsEnvironment()
                .getMaximumWindowBounds();
        dialog.setSize(Math.min(dialog.getWidth(), Math.max(1, usable.width - 24)),
                Math.min(dialog.getHeight(), Math.max(1, usable.height - 24)));
        try {
            dialog.setShape(new RoundRectangle2D.Double(0, 0,
                    dialog.getWidth(), dialog.getHeight(), 28, 28));
        } catch (UnsupportedOperationException ignored) {
            // Use the regular window shape if unsupported.
        }
        dialog.setLocationRelativeTo(parent);
        SwingUtilities.invokeLater(() -> content.defaultButton().requestFocusInWindow());
        dialog.setVisible(true);
        return confirmed[0];
    }

    /** Builds the same controls independently of the modal window. */
    record DialogContent(JPanel root, JButton defaultButton) { }

    static DialogContent createContent(String titleText, String messageText, String warningText,
            Color accent, String cancelLabel, String confirmLabel,
            Runnable dismiss, Runnable confirm) {

        JPanel root = new JPanel(new BorderLayout(0, 11)) {
            @Override public Dimension getPreferredSize() {
                Dimension preferred = super.getPreferredSize();
                return new Dimension(Math.max(550, preferred.width), preferred.height);
            }

            @Override protected void paintComponent(Graphics graphics) {
                Graphics2D g = (Graphics2D) graphics.create();
                GameTheme.configure(g);
                int w = getWidth(), h = getHeight();
                g.setColor(GameTheme.contrastColor(GameTheme.BACKGROUND));
                g.fillRect(0, 0, w, h);
                g.setColor(GameTheme.contrastColor(GameTheme.BORDER));
                g.drawRoundRect(0, 0, w - 1, h - 1, 26, 26);
                g.dispose();
            }
        };
        root.setBorder(BorderFactory.createEmptyBorder(14, 14, 17, 14));
        root.setBackground(GameTheme.BACKGROUND);
        root.add(header(titleText, accent, dismiss), BorderLayout.NORTH);

        JPanel card = new JPanel(new BorderLayout(0, 18)) {
            @Override protected void paintComponent(Graphics graphics) {
                Graphics2D g = (Graphics2D) graphics.create();
                GameTheme.configure(g);
                int w = getWidth(), h = getHeight();
                g.setColor(new Color(20, 44, 76, 26));
                g.fillRoundRect(2, 4, w - 4, h - 4, 18, 18);
                g.setColor(Color.WHITE);
                g.fillRoundRect(0, 0, w - 3, h - 4, 18, 18);
                g.setColor(GameTheme.contrastColor(GameTheme.BORDER));
                g.drawRoundRect(0, 0, w - 4, h - 5, 18, 18);
                g.dispose();
            }
        };
        card.setOpaque(false);
        card.setBorder(BorderFactory.createEmptyBorder(19, 20, 21, 20));

        JPanel messages = new JPanel();
        messages.setOpaque(false);
        messages.setLayout(new BoxLayout(messages, BoxLayout.Y_AXIS));
        addLines(messages, messageText, GameTheme.TEXT, Font.PLAIN, 15, 450);
        if (warningText != null) {
            messages.add(Box.createVerticalStrut(12));
            JPanel warning = new JPanel() {
                @Override protected void paintComponent(Graphics graphics) {
                    Graphics2D g = (Graphics2D) graphics.create();
                    GameTheme.configure(g);
                    g.setColor(GameTheme.displayColor(new Color(0xFDECEF)));
                    g.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
                    g.dispose();
                }
            };
            warning.setOpaque(false);
            warning.setLayout(new BoxLayout(warning, BoxLayout.Y_AXIS));
            warning.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
            warning.setAlignmentX(Component.LEFT_ALIGNMENT);
            addLines(warning, warningText, new Color(0xA72D3B), Font.BOLD, 14, 425);
            messages.add(warning);
        }

        // Long informational messages remain readable without requiring a wide window.
        JScrollPane messageScroll = new JScrollPane(messages,
                ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        messageScroll.setBorder(BorderFactory.createEmptyBorder());
        messageScroll.setOpaque(false);
        messageScroll.getViewport().setOpaque(false);
        messageScroll.getVerticalScrollBar().setUnitIncrement(16);
        Dimension preferred = messages.getPreferredSize();
        messageScroll.setPreferredSize(new Dimension(475, Math.min(250, preferred.height + 1)));
        card.add(messageScroll, BorderLayout.CENTER);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        actions.setOpaque(false);

        JButton defaultButton;
        if (confirmLabel != null) {
            JButton cancel = styledButton(cancelLabel, new Color(0xF4F7FB), GameTheme.BORDER);
            JButton exit = styledButton(confirmLabel, GameTheme.RED, new Color(0xA72D3B));
            cancel.addActionListener(e -> dismiss.run());
            exit.addActionListener(e -> confirm.run());
            actions.add(cancel);
            actions.add(exit);
            defaultButton = cancel;
        } else {
            JButton ok = styledButton("OK", GameTheme.BLUE, GameTheme.PRIMARY);
            ok.addActionListener(e -> dismiss.run());
            actions.add(ok);
            defaultButton = ok;
        }
        card.add(actions, BorderLayout.SOUTH);
        root.add(card, BorderLayout.CENTER);
        return new DialogContent(root, defaultButton);
    }

    private static JPanel header(String titleText, Color accent, Runnable dismiss) {
        JPanel header = new JPanel(new BorderLayout(11, 0)) {
            @Override protected void paintComponent(Graphics graphics) {
                Graphics2D g = (Graphics2D) graphics.create();
                GameTheme.configure(g);
                int w = getWidth(), h = getHeight();
                g.setPaint(new GradientPaint(0, 0, GameTheme.contrastColor(GameTheme.NAVY),
                        w, h, GameTheme.contrastColor(GameTheme.NAVY_LIGHT)));
                g.fillRoundRect(0, 0, w, h, 18, 18);
                g.clip(new RoundRectangle2D.Double(0, 0, w, h, 18, 18));
                g.setColor(GameTheme.displayColor(accent));
                g.fillRect(0, h - 5, w, 5);
                g.dispose();
            }
        };
        header.setOpaque(false);
        header.setBorder(BorderFactory.createEmptyBorder(12, 14, 16, 13));
        URL logo = ExitConfirmation.class.getResource("/View/Images/panda_app_icon.png");
        if (logo != null) {
            Image image = new ImageIcon(logo).getImage().getScaledInstance(39, 39, Image.SCALE_SMOOTH);
            header.add(new JLabel(new ImageIcon(image)), BorderLayout.WEST);
        }
        JLabel title = new JLabel(titleText);
        title.setForeground(Color.WHITE);
        title.setFont(GameTheme.font(Font.BOLD, 22));
        title.putClientProperty("html.disable", Boolean.TRUE);
        header.add(title, BorderLayout.CENTER);

        JButton close = new JButton("\u00D7");
        close.setFont(GameTheme.font(Font.PLAIN, 25));
        close.setForeground(Color.WHITE);
        close.setContentAreaFilled(false);
        close.setBorderPainted(false);
        close.setFocusPainted(false);
        close.setOpaque(false);
        close.setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 8));
        close.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        close.getAccessibleContext().setAccessibleName("Close");
        close.addActionListener(e -> dismiss.run());
        header.add(close, BorderLayout.EAST);
        return header;
    }

    /** Preserve exact labels for short messages, and wrap longer lines as plain text. */
    private static void addLines(JPanel panel, String text, Color foreground,
            int style, int fontSize, int width) {
        Font font = GameTheme.font(style, fontSize);
        for (String line : (text == null ? "" : text).split("\\R", -1)) {
            JLabel label = new JLabel(line);
            label.setFont(font);
            GameTheme.applyForeground(label, foreground);
            label.setAlignmentX(Component.LEFT_ALIGNMENT);
            label.putClientProperty("html.disable", Boolean.TRUE);
            if (label.getFontMetrics(font).stringWidth(line) <= width) {
                panel.add(label);
            } else {
                panel.add(new WrappedMessageLabel(line, font, foreground, width));
            }
        }
    }

    /** Keeps the original plain JLabel text while laying out multiple visual lines. */
    private static final class WrappedMessageLabel extends JLabel {
        private final int wrapWidth;

        WrappedMessageLabel(String text, Font font, Color foreground, int wrapWidth) {
            super(text);
            this.wrapWidth = wrapWidth;
            putClientProperty("html.disable", Boolean.TRUE);
            setFont(font);
            setForeground(foreground);
            setAlignmentX(Component.LEFT_ALIGNMENT);
            setOpaque(false);
        }

        private java.util.List<java.awt.font.TextLayout> lines(
                java.awt.font.FontRenderContext context, int width) {
            java.text.AttributedString text = new java.text.AttributedString(getText());
            text.addAttribute(java.awt.font.TextAttribute.FONT, getFont());
            java.text.AttributedCharacterIterator iterator = text.getIterator();
            java.awt.font.LineBreakMeasurer breaker =
                    new java.awt.font.LineBreakMeasurer(iterator, context);
            java.util.List<java.awt.font.TextLayout> result = new java.util.ArrayList<>();
            while (breaker.getPosition() < iterator.getEndIndex()) {
                result.add(breaker.nextLayout(Math.max(1, width)));
            }
            return result;
        }

        @Override public Dimension getPreferredSize() {
            float height = 0;
            for (java.awt.font.TextLayout line : lines(
                    getFontMetrics(getFont()).getFontRenderContext(), wrapWidth)) {
                height += line.getAscent() + line.getDescent() + line.getLeading();
            }
            return new Dimension(wrapWidth, (int) Math.ceil(height) + 2);
        }

        @Override public Dimension getMaximumSize() {
            return getPreferredSize();
        }

        @Override protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            GameTheme.configure(g);
            g.setColor(GameTheme.contrastColor(getForeground()));
            float y = 0;
            for (java.awt.font.TextLayout line : lines(
                    getFontMetrics(getFont()).getFontRenderContext(), Math.min(wrapWidth, getWidth()))) {
                y += line.getAscent();
                line.draw(g, 0, y);
                y += line.getDescent() + line.getLeading();
            }
            g.dispose();
        }
    }

    /** The existing signature is retained for the button sizing regression check. */
    private static JButton styledButton(String label, Color top, Color bottom) {
        boolean secondary = new Color(0xF4F7FB).equals(top);
        JButton button = new JButton(label) {
            @Override protected void paintComponent(Graphics graphics) {
                Graphics2D g = (Graphics2D) graphics.create();
                GameTheme.configure(g);
                int w = getWidth(), h = getHeight();
                Color fill = GameTheme.displayColor(top);
                if (getModel().isPressed()) fill = GameTheme.shade(fill, .85);
                else if (getModel().isRollover() || isFocusOwner())
                    fill = GameTheme.shade(fill, .95);
                g.setColor(GameTheme.displayColor(bottom));
                g.fillRoundRect(1, 4, w - 2, h - 4, 12, 12);
                g.setColor(GameTheme.contrastColor(fill));
                g.fillRoundRect(1, 1, w - 2, h - 5, 12, 12);
                if (secondary) {
                    g.setColor(GameTheme.contrastColor(GameTheme.BORDER));
                    g.drawRoundRect(1, 1, w - 3, h - 6, 12, 12);
                }
                g.setFont(getFont());
                g.setColor(secondary ? getForeground() : GameTheme.foregroundOn(fill, Color.WHITE));
                FontMetrics fm = g.getFontMetrics();
                g.drawString(getText(), (w - fm.stringWidth(getText())) / 2,
                        (h - 4 - fm.getHeight()) / 2 + fm.getAscent());
                g.dispose();
            }
        };
        button.setOpaque(false);
        button.setContentAreaFilled(false);
        button.setBorderPainted(false);
        button.setFocusPainted(false);
        button.setRolloverEnabled(true);
        button.setBorder(BorderFactory.createEmptyBorder(8, 16, 8, 16));
        button.setForeground(secondary ? GameTheme.NAVY : Color.WHITE);
        button.setFont(GameTheme.font(Font.BOLD, 15));
        int labelWidth = button.getFontMetrics(button.getFont()).stringWidth(label);
        button.setPreferredSize(new Dimension(Math.max(115, labelWidth + 42), 44));
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return button;
    }
}
