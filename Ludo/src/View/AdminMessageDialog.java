package View;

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
import java.awt.GridLayout;
import java.awt.Window;
import java.awt.event.KeyEvent;
import java.awt.geom.RoundRectangle2D;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.KeyStroke;
import javax.swing.ScrollPaneConstants;
import javax.swing.SwingUtilities;

/** Consistent administrator feedback and safe deletion confirmation. */
public final class AdminMessageDialog {

    private static final Color RED = GameTheme.RED;
    private static final Color GOLD = new Color(0xE0A11A);
    private static final Color SUCCESS = GameTheme.GREEN;
    private static final Color BLUE = GameTheme.BLUE;
    private static final Color FIELD = new Color(0xF4F7FB);

    private AdminMessageDialog() { }

    public static boolean confirmDelete(Component parent, String questionId,
            String questionText) {
        JDialog dialog = createDialog(parent, "Confirm Deletion");
        boolean[] confirmed = {false};
        DialogContent content = createDeleteContent(questionId, questionText,
                dialog::dispose, () -> {
                    confirmed[0] = true;
                    dialog.dispose();
                });
        // Cancellation remains the default and Escape never confirms deletion.
        display(dialog, parent, content);
        return confirmed[0];
    }

    public static void showMessageDialog(Component parent, String message,
            String title, int messageType) {
        JDialog dialog = createDialog(parent, title);
        DialogContent content = createMessageContent(message, title, messageType,
                dialog::dispose);
        display(dialog, parent, content);
    }

    private static JDialog createDialog(Component parent, String title) {
        Window owner = parent instanceof Window ? (Window) parent
                : parent == null ? null : SwingUtilities.getWindowAncestor(parent);
        JDialog dialog = new JDialog(owner, title, Dialog.ModalityType.APPLICATION_MODAL);
        AdminTheme.applyWindowIcon(dialog);
        dialog.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        dialog.setResizable(false);
        return dialog;
    }

    private static void display(JDialog dialog, Component parent, DialogContent content) {
        dialog.setContentPane(TextSizeSupport.content(content.root()));
        dialog.getRootPane().setDefaultButton(content.defaultButton());
        dialog.getRootPane().registerKeyboardAction(e -> dialog.dispose(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                JComponent.WHEN_IN_FOCUSED_WINDOW);
        dialog.pack();
        TextSizeSupport.limitToScreen(dialog);
        dialog.setLocationRelativeTo(parent);
        SwingUtilities.invokeLater(() -> content.defaultButton().requestFocusInWindow());
        dialog.setVisible(true);
    }

    /** Separates paint/layout from the window while preserving the existing callbacks. */
    record DialogContent(JPanel root, JButton defaultButton) { }

    static DialogContent createDeleteContent(String questionId, String questionText,
            Runnable cancel, Runnable confirm) {
        JPanel root = root();
        root.add(header("Delete Question?", RED, Mark.WARNING), BorderLayout.NORTH);

        JPanel body = new RoundedCard();
        body.setLayout(new BorderLayout(0, 13));
        body.setBorder(BorderFactory.createEmptyBorder(18, 19, 18, 19));

        body.add(label("Are you sure you want to delete this question?",
                15, Font.PLAIN, GameTheme.TEXT), BorderLayout.NORTH);

        JPanel questionPanel = new JPanel(new BorderLayout(0, 7));
        questionPanel.setBackground(FIELD);
        questionPanel.setBorder(BorderFactory.createCompoundBorder(
                GameTheme.lineBorder(GameTheme.BORDER, 1, true),
                BorderFactory.createEmptyBorder(12, 13, 11, 13)));
        questionPanel.add(label("QUESTION " + questionId, 12, Font.BOLD, GameTheme.NAVY),
                BorderLayout.NORTH);
        questionPanel.add(textScroll(questionText, FIELD, 365, 54, 145), BorderLayout.CENTER);
        body.add(questionPanel, BorderLayout.CENTER);

        JPanel footer = new JPanel(new BorderLayout(0, 13));
        footer.setOpaque(false);
        JLabel warning = label("This action cannot be undone.", 13, Font.BOLD,
                new Color(0xA72D3B));
        warning.setOpaque(true);
        GameTheme.applyBackground(warning, new Color(0xFDECEF));
        warning.setBorder(BorderFactory.createEmptyBorder(9, 10, 9, 10));
        footer.add(warning, BorderLayout.NORTH);

        JButton cancelButton = new MessageButton("Cancel", null);
        JButton deleteButton = new MessageButton("Delete Question", RED);
        cancelButton.addActionListener(e -> cancel.run());
        deleteButton.addActionListener(e -> confirm.run());
        JPanel buttons = new JPanel(new GridLayout(1, 2, 10, 0));
        buttons.setOpaque(false);
        buttons.add(cancelButton);
        buttons.add(deleteButton);
        footer.add(buttons, BorderLayout.SOUTH);
        body.add(footer, BorderLayout.SOUTH);

        root.add(body, BorderLayout.CENTER);
        return new DialogContent(root, cancelButton);
    }

    static DialogContent createMessageContent(String message, String title,
            int messageType, Runnable close) {
        Color accent;
        Mark mark;
        if (messageType == JOptionPane.ERROR_MESSAGE) {
            accent = RED;
            mark = Mark.ERROR;
        } else if (messageType == JOptionPane.WARNING_MESSAGE) {
            accent = GOLD;
            mark = Mark.WARNING;
        } else if ("Success".equals(title)) {
            accent = SUCCESS;
            mark = Mark.SUCCESS;
        } else {
            accent = BLUE;
            mark = Mark.INFO;
        }

        JPanel root = root();
        root.add(header(title, accent, mark), BorderLayout.NORTH);
        JPanel body = new RoundedCard();
        body.setLayout(new BorderLayout(0, 17));
        body.setBorder(BorderFactory.createEmptyBorder(19, 19, 19, 19));
        body.add(textScroll(message, Color.WHITE, 390, 54, 190), BorderLayout.CENTER);

        JButton ok = new MessageButton("OK", BLUE);
        ok.setPreferredSize(new Dimension(111, 43));
        ok.addActionListener(e -> close.run());
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        buttons.setOpaque(false);
        buttons.add(ok);
        body.add(buttons, BorderLayout.SOUTH);

        root.add(body, BorderLayout.CENTER);
        return new DialogContent(root, ok);
    }

    private static JPanel root() {
        JPanel root = new JPanel(new BorderLayout(0, 11)) {
            @Override public Dimension getPreferredSize() {
                Dimension preferred = super.getPreferredSize();
                return new Dimension(Math.max(470, preferred.width), preferred.height);
            }
        };
        root.setBackground(GameTheme.BACKGROUND);
        root.setBorder(BorderFactory.createEmptyBorder(14, 14, 16, 14));
        return root;
    }

    private static JPanel header(String title, Color accent, Mark mark) {
        JPanel panel = new JPanel(new BorderLayout(13, 0)) {
            @Override protected void paintComponent(Graphics graphics) {
                Graphics2D g = (Graphics2D) graphics.create();
                GameTheme.configure(g);
                int w = getWidth(), h = getHeight();
                g.setPaint(new GradientPaint(0, 0, GameTheme.contrastColor(GameTheme.NAVY), w, h, GameTheme.contrastColor(GameTheme.NAVY_LIGHT)));
                g.fillRoundRect(0, 0, w, h, 18, 18);
                g.clip(new RoundRectangle2D.Double(0, 0, w, h, 18, 18));
                g.setColor(GameTheme.displayColor(accent));
                g.fillRect(0, h - 5, w, 5);
                g.dispose();
            }
        };
        panel.setOpaque(false);
        panel.setBorder(BorderFactory.createEmptyBorder(12, 14, 16, 15));
        panel.add(new StatusIcon(accent, mark), BorderLayout.WEST);
        panel.add(label(title, 22, Font.BOLD, Color.WHITE), BorderLayout.CENTER);
        return panel;
    }

    private static JLabel label(String text, int size, int style, Color color) {
        JLabel result = new JLabel(text);
        result.setFont(GameTheme.font(style, size));
        GameTheme.applyForeground(result, color);
        result.putClientProperty("html.disable", Boolean.TRUE);
        return result;
    }

    private static JScrollPane textScroll(String message, Color background,
            int width, int minHeight, int maxHeight) {
        JTextArea area = new JTextArea(message == null ? "" : message);
        area.setEditable(false);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setFont(GameTheme.font(Font.PLAIN, 15));
        area.setForeground(GameTheme.TEXT);
        area.setBackground(background);
        area.setBorder(BorderFactory.createEmptyBorder(2, 1, 2, 1));
        area.setCaretPosition(0);
        // Use actual Swing line wrapping and limit tall content to a scrollable area.
        area.setSize(width - 18, Short.MAX_VALUE);
        int height = Math.max(minHeight, Math.min(maxHeight, area.getPreferredSize().height + 4));
        JScrollPane pane = new JScrollPane(area,
                ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        pane.setBorder(BorderFactory.createEmptyBorder());
        pane.setBackground(background);
        pane.getViewport().setBackground(background);
        pane.setPreferredSize(new Dimension(width, height));
        pane.getVerticalScrollBar().setUnitIncrement(16);
        return pane;
    }

    private enum Mark { SUCCESS, WARNING, ERROR, INFO }

    private static final class StatusIcon extends JComponent {
        private final Color accent;
        private final Mark mark;

        StatusIcon(Color accent, Mark mark) {
            this.accent = accent;
            this.mark = mark;
            setPreferredSize(new Dimension(43, 43));
            setOpaque(false);
        }

        @Override protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            GameTheme.configure(g);
            int d = 39;
            int x = (getWidth() - d) / 2, y = (getHeight() - d) / 2;
            g.setColor(GameTheme.displayColor(accent));
            g.fillOval(x, y, d, d);
            g.setStroke(new BasicStroke(3.0f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.setColor(GameTheme.foregroundOn(GameTheme.displayColor(accent), Color.WHITE));
            int cx = x + d / 2, cy = y + d / 2;
            switch (mark) {
                case SUCCESS -> {
                    g.drawLine(cx - 9, cy, cx - 3, cy + 6);
                    g.drawLine(cx - 3, cy + 6, cx + 9, cy - 7);
                }
                case WARNING -> {
                    g.drawLine(cx, cy - 9, cx, cy + 3);
                    g.fillOval(cx - 2, cy + 8, 4, 4);
                }
                case ERROR -> {
                    g.drawLine(cx - 7, cy - 7, cx + 7, cy + 7);
                    g.drawLine(cx + 7, cy - 7, cx - 7, cy + 7);
                }
                case INFO -> {
                    g.fillOval(cx - 2, cy - 10, 4, 4);
                    g.drawLine(cx, cy - 2, cx, cy + 10);
                }
            }
            g.dispose();
        }
    }

    private static final class RoundedCard extends JPanel {
        RoundedCard() { setOpaque(false); }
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
    }

    private static final class MessageButton extends JButton {
        private final Color base;

        MessageButton(String text, Color base) {
            super(text);
            this.base = base;
            setFont(GameTheme.font(Font.BOLD, 14));
            setForeground(base == null ? GameTheme.NAVY : Color.WHITE);
            setPreferredSize(new Dimension(180, 43));
            setOpaque(false);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setRolloverEnabled(true);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        }

        @Override protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            GameTheme.configure(g);
            int w = getWidth(), h = getHeight();
            Color fill = base == null ? FIELD : GameTheme.displayColor(base);
            if (getModel().isPressed()) fill = GameTheme.shade(fill, .85);
            else if (getModel().isRollover()) fill = GameTheme.shade(fill, .95);
            g.setColor(GameTheme.contrastColor(base == null ? GameTheme.BORDER : GameTheme.shade(GameTheme.displayColor(base), .75)));
            g.fillRoundRect(1, 4, w - 2, h - 4, 12, 12);
            g.setColor(GameTheme.contrastColor(fill));
            g.fillRoundRect(1, 1, w - 2, h - 5, 12, 12);
            if (base == null) {
                g.setColor(GameTheme.contrastColor(GameTheme.BORDER));
                g.drawRoundRect(1, 1, w - 3, h - 6, 12, 12);
            }
            g.setFont(getFont());
            g.setColor(base == null ? getForeground() : GameTheme.foregroundOn(fill, Color.WHITE));
            FontMetrics fm = g.getFontMetrics();
            g.drawString(getText(), (w - fm.stringWidth(getText())) / 2,
                    (h - 4 - fm.getHeight()) / 2 + fm.getAscent());
            g.dispose();
        }
    }
}
