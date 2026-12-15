package View;

import java.awt.Color;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.Component;
import java.awt.Container;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.border.Border;
import javax.swing.text.JTextComponent;
import javax.swing.*;

public final class AdminTheme {

    // Bamboo Zen color palette
    public static final Color BACKGROUND = Color.decode("#E7EBDF");
    public static final Color PANEL = Color.decode("#FCFAF3");
    public static final Color PRIMARY = Color.decode("#52745C");
    public static final Color ACCENT = Color.decode("#789378");
    public static final Color TEXT = Color.decode("#344B40");
    public static final Color MUTED = Color.decode("#7A877A");
    public static final Color FIELD = Color.decode("#F1F2E9");
    public static final Color BORDER = Color.decode("#D5DED1");
    public static final Color SELECTED = Color.decode("#E0E9DB");

    // Difficulty colors
    public static final Color EASY = Color.decode("#41865C");
    public static final Color MEDIUM = Color.decode("#BA892D");
    public static final Color HARD = Color.decode("#B65A5A");

    // Action colors
    public static final Color SUCCESS = Color.decode("#416B46");
    public static final Color DANGER = Color.decode("#B65A5A");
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

        button.setBackground(background);
        button.setForeground(foreground);
        button.setFont(BUTTON_FONT);
        button.setOpaque(true);
        button.setCursor(
                Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        button.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER),
                BorderFactory.createEmptyBorder(10, 20, 10, 20)
        ));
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
