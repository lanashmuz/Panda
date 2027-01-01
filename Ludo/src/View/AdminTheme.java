package View;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.LayoutManager;
import java.awt.RenderingHints;
import java.awt.Window;
import java.awt.geom.Ellipse2D;
import java.net.URL;

import javax.swing.BorderFactory;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.border.Border;
import javax.swing.plaf.basic.BasicButtonUI;
import javax.swing.text.JTextComponent;

public final class AdminTheme {

    // Match the sky-blue Panda Ludo game history and gameplay palette.
    public static final Color BACKGROUND = new Color(152, 216, 252);
    public static final Color PANEL = Color.WHITE;
    public static final Color PRIMARY = new Color(31, 111, 204);
    public static final Color ACCENT = new Color(67, 157, 246);
    public static final Color TEXT = new Color(25, 57, 112);
    public static final Color MUTED = new Color(70, 96, 130);
    public static final Color FIELD = new Color(244, 249, 255);
    public static final Color BORDER = new Color(168, 203, 235);
    public static final Color SELECTED = new Color(214, 234, 255);
    public static final Color CORRECT_BACKGROUND = new Color(229, 246, 235);

    // Difficulty colors
    public static final Color EASY = new Color(30, 119, 72);
    public static final Color MEDIUM = new Color(145, 101, 21);
    public static final Color HARD = new Color(167, 56, 66);

    // Action colors
    public static final Color SUCCESS = EASY;
    public static final Color DANGER = new Color(209, 55, 68);
    public static final Color WHITE = Color.WHITE;

    // Typography
    public static final Font TITLE_FONT =
            new Font("SansSerif", Font.BOLD, 28);

    public static final Font HEADING_FONT =
            new Font("SansSerif", Font.BOLD, 20);

    public static final Font BODY_FONT =
            new Font("SansSerif", Font.PLAIN, 14);

    public static final Font LABEL_FONT =
            new Font("SansSerif", Font.BOLD, 13);

    public static final Font SMALL_FONT =
            new Font("SansSerif", Font.PLAIN, 12);

    public static final Font BUTTON_FONT =
            new Font("SansSerif", Font.BOLD, 14);

    private AdminTheme() {
        // Utility class: prevents instantiation
    }

    public static void stylePrimaryButton(JButton button) {
        styleButton(button, PRIMARY, WHITE);
    }

    public static void styleSecondaryButton(JButton button) {
        styleButton(button, FIELD, TEXT);
    }

    public static void styleDangerButton(JButton button) {
        styleButton(button, DANGER, WHITE);
    }

    private static void styleButton(JButton button,
            Color background, Color foreground) {

        // Keep the same JButton, model, keyboard bindings and listeners.
        button.setUI(new PandaButtonUI(background));
        button.setBackground(background);
        button.setForeground(foreground);
        button.setFont(BUTTON_FONT);
        button.setOpaque(false);
        button.setContentAreaFilled(false);
        button.setBorderPainted(false);
        button.setFocusPainted(true);
        button.setRolloverEnabled(true);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setBorder(BorderFactory.createEmptyBorder(9, 18, 9, 18));
    }

    /** Uses the same panda icon as the rest of the application. */
    public static void applyWindowIcon(Window window) {
        URL icon = AdminTheme.class.getResource("/View/Images/panda_app_icon.png");
        if (icon != null) {
            window.setIconImage(new ImageIcon(icon).getImage());
        }
    }

    /** Shared sky background, matching the Game History screen. */
    public static final class SkyPanel extends JPanel {
        private static final long serialVersionUID = 1L;

        public SkyPanel(LayoutManager layout) {
            super(layout);
            setBackground(BACKGROUND);
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D g = (Graphics2D) graphics.create();
            try {
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                        RenderingHints.VALUE_ANTIALIAS_ON);
                int w = getWidth();
                int h = Math.max(1, getHeight());
                g.setPaint(new GradientPaint(0, 0, BACKGROUND,
                        0, h, new Color(193, 235, 255)));
                g.fillRect(0, 0, w, h);
                g.setColor(new Color(255, 255, 255, 52));
                g.fill(new Ellipse2D.Double(-120, h * .18, 360, 275));
                g.fill(new Ellipse2D.Double(w - 230, h * .60, 460, 290));
            } finally {
                g.dispose();
            }
        }
    }

    /** Rounded gradient button painting without replacing Swing button behavior. */
    private static final class PandaButtonUI extends BasicButtonUI {
        private final Color base;

        PandaButtonUI(Color base) {
            this.base = base;
        }

        @Override
        public void paint(Graphics graphics, JComponent component) {
            JButton button = (JButton) component;
            Graphics2D g = (Graphics2D) graphics.create();
            try {
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                        RenderingHints.VALUE_ANTIALIAS_ON);
                int w = button.getWidth();
                int h = button.getHeight();
                boolean secondary = FIELD.equals(base);
                Color top = secondary ? Color.WHITE
                        : DANGER.equals(base) ? new Color(241, 105, 111)
                        : ACCENT;
                Color bottom = secondary ? new Color(233, 246, 255)
                        : DANGER.equals(base) ? DANGER : new Color(17, 104, 208);
                Color outline = secondary ? new Color(141, 187, 229)
                        : DANGER.equals(base) ? HARD : new Color(24, 100, 189);

                if (!button.isEnabled()) {
                    top = new Color(239, 243, 247);
                    bottom = new Color(218, 226, 235);
                    outline = new Color(185, 199, 215);
                } else if (button.getModel().isPressed() && button.getModel().isArmed()) {
                    top = top.darker();
                    bottom = bottom.darker();
                } else if (button.getModel().isRollover()) {
                    top = top.brighter();
                }

                if (w > 3 && h > 3) {
                    g.setPaint(new GradientPaint(0, 0, top, 0, h, bottom));
                    g.fillRoundRect(1, 1, w - 2, h - 2, 22, 22);
                    g.setColor(outline);
                    g.setStroke(new BasicStroke(1.2f));
                    g.drawRoundRect(1, 1, w - 3, h - 3, 22, 22);
                    if (button.isEnabled() && button.isFocusOwner()) {
                        g.setColor(secondary ? TEXT : Color.WHITE);
                        g.drawRoundRect(4, 4, w - 9, h - 9, 16, 16);
                    }
                    if (button.isEnabled() && button.isDefaultButton()) {
                        g.setColor(secondary ? TEXT : Color.WHITE);
                        g.drawRoundRect(3, 3, w - 7, h - 7, 18, 18);
                    }
                }
            } finally {
                g.dispose();
            }
            // Standard Swing paints the text, icons and mnemonics.
            super.paint(graphics, component);
        }
    }

    public static void styleField(JTextComponent field) {
        field.setBackground(FIELD);
        field.setForeground(TEXT);
        field.setCaretColor(TEXT);
        field.setFont(BODY_FONT);

        field.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER),
                BorderFactory.createEmptyBorder(9, 12, 9, 12)
        ));
    }

    public static Border panelBorder(int padding) {
        return BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER),
                BorderFactory.createEmptyBorder(
                        padding, padding, padding, padding)
        );
    }
	
	public static void styleQuestionManager(Container root) {
	
	    applyManagerStyle(root);
	    root.setBackground(BACKGROUND);
	}
	
	private static void applyManagerStyle(Component component) {
	
	    if (component instanceof JButton button) {
	
	        String text = button.getText() == null
	                ? ""
	                : button.getText().toLowerCase(
	                        java.util.Locale.ROOT);
	
	        if (text.contains("delete")) {
	            styleDangerButton(button);
	
	        } else if (text.contains("add")
	                || text.contains("edit")
	                || text.contains("save")) {
	
	            stylePrimaryButton(button);
	
	        } else {
	            styleSecondaryButton(button);
	        }
	
	    } else if (component instanceof JList<?> list) {
	
	        list.setBackground(PANEL);
	        list.setForeground(TEXT);
	        list.setSelectionBackground(SELECTED);
	        list.setSelectionForeground(TEXT);
	        list.setFont(BODY_FONT);
	
	        list.setBorder(
	                BorderFactory.createEmptyBorder(8, 8, 8, 8));
	
	    } else if (component instanceof JTextArea area) {
	
	        area.setBackground(PANEL);
	        area.setForeground(TEXT);
	        area.setFont(BODY_FONT);
	        area.setCaretColor(TEXT);
	
	        area.setBorder(
	                BorderFactory.createEmptyBorder(16, 16, 16, 16));
	
	    } else if (component instanceof JTextField field) {
	
	        styleField(field);
	
	    } else if (component instanceof JLabel label) {
	
	        label.setForeground(TEXT);
	        label.setFont(LABEL_FONT);
	
	    } else if (component instanceof JScrollPane scroll) {
	
	        scroll.setBackground(PANEL);
	        scroll.getViewport().setBackground(PANEL);
	
	        scroll.setBorder(
	                BorderFactory.createLineBorder(BORDER));
	
	    } else if (component instanceof JSplitPane split) {
	
	        split.setBackground(BACKGROUND);
	        split.setDividerSize(8);
	        split.setBorder(
	                BorderFactory.createEmptyBorder());
	
	    } else if (component instanceof JPanel panel) {
	
	        panel.setBackground(PANEL);
	
	    } else if (component instanceof JComboBox<?> combo) {
	
	        combo.setBackground(FIELD);
	        combo.setForeground(TEXT);
	        combo.setFont(BODY_FONT);
	    }
	
	    if (component instanceof Container container) {
	
	        for (Component child : container.getComponents()) {
	            applyManagerStyle(child);
	        }
	    }
	}

}