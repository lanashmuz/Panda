package View;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.Window;
import java.awt.event.KeyEvent;
import java.util.prefs.BackingStoreException;
import javax.swing.AbstractButton;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JToggleButton;
import javax.swing.KeyStroke;

/** Edits saved accessibility preferences and previews text size. */
public final class AccessibilityDialog extends JDialog {
    private static final long serialVersionUID = 1L;
    private static final Color CARD = new Color(0x1F395B);
    private static final Color HOVER = new Color(0x2C496C);
    private static final Color OUTLINE = new Color(0x4B6583);
    private static final Color MUTED = new Color(0xCFDCEC);
    private final JToggleButton colorblind;
    private final JToggleButton contrast;
    private final JToggleButton motion;
    private AccessibilitySettings.TextSize selectedTextSize;
    private final JLabel preview = new JLabel("Your turn! Roll the dice.");

    private AccessibilityDialog(Window owner) {
        super(owner, "Accessibility Settings", ModalityType.APPLICATION_MODAL);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);

        AccessibilitySettings settings = AccessibilitySettings.load();
        selectedTextSize = settings.getTextSize();

        JPanel root = new JPanel(new BorderLayout(0, 16));
        root.setBackground(GameTheme.NAVY);
        root.setBorder(BorderFactory.createEmptyBorder(22, 24, 20, 24));

        JLabel title = new JLabel("Accessibility Settings");
        title.setFont(GameTheme.font(Font.BOLD, 24));
        title.setForeground(Color.WHITE);
        root.add(title, BorderLayout.NORTH);

        JPanel options = new JPanel();
        options.setOpaque(false);
        options.setLayout(new BoxLayout(options, BoxLayout.Y_AXIS));

        colorblind = addOption(options, "Colorblind-friendly mode",
                settings.isColorblindFriendly());
        contrast = addOption(options, "High contrast mode", settings.isHighContrast());
        motion = addOption(options, "Reduce animations", settings.isReducedMotion());
        options.add(Box.createVerticalStrut(8));

        JLabel sizeLabel = new JLabel("Text size");
        sizeLabel.setForeground(Color.WHITE);
        sizeLabel.setFont(GameTheme.font(Font.BOLD, 15));
        sizeLabel.setAlignmentX(LEFT_ALIGNMENT);
        options.add(sizeLabel);
        options.add(Box.createVerticalStrut(8));

        // The three choices are real, mutually exclusive Swing toggle buttons.
        JPanel sizes = new JPanel(new GridLayout(1, 3, 6, 0));
        sizes.setOpaque(false);
        sizes.setAlignmentX(LEFT_ALIGNMENT);
        sizes.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        sizes.setPreferredSize(new Dimension(450, 42));
        ButtonGroup sizeGroup = new ButtonGroup();
        for (AccessibilitySettings.TextSize size : AccessibilitySettings.TextSize.values()) {
            SizeButton choice = new SizeButton(size.toString());
            choice.setSelected(size == selectedTextSize);
            sizeGroup.add(choice);
            choice.addActionListener(e -> {
                selectedTextSize = size;
                updatePreview();
            });
            sizes.add(choice);
        }
        options.add(sizes);
        options.add(Box.createVerticalStrut(14));

        // Explicitly identify the sample as a live text-size preview.
        JPanel previewCard = new RoundedPanel();
        previewCard.setLayout(new BorderLayout(0, 5));
        previewCard.setBorder(BorderFactory.createEmptyBorder(12, 15, 10, 15));
        previewCard.setAlignmentX(LEFT_ALIGNMENT);
        previewCard.setPreferredSize(new Dimension(450, 78));
        previewCard.setMaximumSize(new Dimension(Integer.MAX_VALUE, 82));
        JLabel previewLabel = new JLabel("Text size preview");
        previewLabel.setForeground(MUTED);
        previewLabel.setFont(GameTheme.font(Font.BOLD, 12));
        previewCard.add(previewLabel, BorderLayout.NORTH);
        preview.setForeground(GameTheme.actionColor(GameTheme.GOLD));
        preview.setPreferredSize(new Dimension(400, 34));
        previewCard.add(preview, BorderLayout.CENTER);
        updatePreview();
        options.add(previewCard);

        // Explain which settings currently affect gameplay.
        options.add(Box.createVerticalStrut(9));
        JLabel note = new JLabel("Colorblind and high contrast apply after Done. Text size and motion effects are pending.");
        note.setFont(GameTheme.font(Font.PLAIN, 11));
        note.setForeground(MUTED);
        note.setAlignmentX(LEFT_ALIGNMENT);
        options.add(note);
        root.add(options, BorderLayout.CENTER);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        JButton cancel = new ActionButton("Cancel", false);
        JButton done = new ActionButton("Done", true);
        cancel.addActionListener(e -> dispose());
        done.addActionListener(e -> saveAndClose());
        actions.add(cancel);
        actions.add(done);
        root.add(actions, BorderLayout.SOUTH);
        setContentPane(root);

        getRootPane().setDefaultButton(done);
        getRootPane().registerKeyboardAction(e -> dispose(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                JComponent.WHEN_IN_FOCUSED_WINDOW);
        pack();
        Dimension packed = getSize();
        setMinimumSize(packed);
        setLocationRelativeTo(owner);
    }

    private JToggleButton addOption(JPanel panel, String title, boolean selected) {
        SwitchRow row = new SwitchRow(title, selected);
        row.setAlignmentX(LEFT_ALIGNMENT);
        panel.add(row);
        panel.add(Box.createVerticalStrut(8));
        return row;
    }

    private void updatePreview() {
        int fontSize = switch (selectedTextSize) {
            case STANDARD -> 15;
            case LARGE -> 19;
            case EXTRA_LARGE -> 23;
        };
        preview.setFont(GameTheme.font(Font.BOLD, fontSize));
        preview.revalidate();
        preview.repaint();
    }

    private void saveAndClose() {
        AccessibilitySettings settings = new AccessibilitySettings(
                colorblind.isSelected(), contrast.isSelected(), motion.isSelected(),
                selectedTextSize);
        try {
            settings.save();
            dispose();
        } catch (BackingStoreException | SecurityException ex) {
            JOptionPane.showMessageDialog(this, "Could not save preferences.",
                    "Accessibility Settings", JOptionPane.ERROR_MESSAGE);
        }
    }

    private static void configureButton(AbstractButton button) {
        button.setOpaque(false);
        button.setContentAreaFilled(false);
        button.setBorderPainted(false);
        button.setFocusPainted(false);
        button.setRolloverEnabled(true);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.getAccessibleContext().setAccessibleName(button.getText());
    }

    private static void drawButtonBorder(Graphics2D g, AbstractButton button, int w, int h) {
        g.setColor(button.hasFocus() ? GameTheme.focusColor(GameTheme.GOLD) : GameTheme.darkBorder(OUTLINE));
        g.setStroke(new BasicStroke(button.hasFocus() ? 2f : 1f));
        g.drawRoundRect(1, 1, w - 3, h - 3, 12, 12);
    }

    /** The entire row is clickable and operable with Space or keyboard focus. */
    private static final class SwitchRow extends JToggleButton {
        private static final long serialVersionUID = 1L;

        SwitchRow(String text, boolean selected) {
            super(text, selected);
            configureButton(this);
            setFont(GameTheme.font(Font.BOLD, 14));
            setPreferredSize(new Dimension(450, 46));
            setMinimumSize(new Dimension(340, 46));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            GameTheme.configure(g);
            int w = getWidth();
            int h = getHeight();

            g.setColor(GameTheme.darkSurface(getModel().isPressed() || getModel().isRollover() ? HOVER : CARD));
            g.fillRoundRect(1, 1, w - 2, h - 2, 12, 12);
            drawButtonBorder(g, this, w, h);
            g.setFont(getFont());
            FontMetrics fm = g.getFontMetrics();
            g.setColor(Color.WHITE);
            g.drawString(getText(), 14, (h + fm.getAscent() - fm.getDescent()) / 2);

            int pillW = 76;
            int pillH = 28;
            int x = w - pillW - 13;
            int y = (h - pillH) / 2;
            boolean on = isSelected();
            Color pill = on ? GameTheme.focusColor(new Color(0x1871D1)) : GameTheme.darkSurface(new Color(0x344A64));
            g.setColor(pill);
            g.fillRoundRect(x, y, pillW, pillH, pillH, pillH);
            g.setColor(on ? GameTheme.focusColor(new Color(0x65B1FF)) : GameTheme.darkBorder(OUTLINE));
            g.drawRoundRect(x, y, pillW - 1, pillH - 1, pillH, pillH);
            g.setColor(GameTheme.highContrast() ? GameTheme.foregroundOn(pill, Color.WHITE) : Color.WHITE);
            g.fillOval(on ? x + pillW - 24 : x + 4, y + 4, 20, 20);
            g.setFont(GameTheme.font(Font.BOLD, 11));
            FontMetrics labelMetrics = g.getFontMetrics();
            String state = on ? "ON" : "OFF";
            int textCenter = on ? x + 24 : x + 51;
            g.drawString(state, textCenter - labelMetrics.stringWidth(state) / 2,
                    y + (pillH + labelMetrics.getAscent() - labelMetrics.getDescent()) / 2);
            g.dispose();
        }
    }

    private static final class SizeButton extends JToggleButton {
        private static final long serialVersionUID = 1L;

        SizeButton(String text) {
            super(text);
            configureButton(this);
            setFont(GameTheme.font(Font.BOLD, 13));
            getAccessibleContext().setAccessibleName("Text size: " + text);
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            GameTheme.configure(g);
            int w = getWidth();
            int h = getHeight();
            g.setColor(isSelected() ? GameTheme.actionColor(GameTheme.GOLD)
                    : GameTheme.darkSurface(getModel().isRollover() ? HOVER : CARD));
            g.fillRoundRect(1, 1, w - 2, h - 2, 12, 12);
            g.setColor(isSelected() ? GameTheme.actionColor(GameTheme.GOLD) : GameTheme.darkBorder(OUTLINE));
            g.drawRoundRect(1, 1, w - 3, h - 3, 12, 12);
            if (hasFocus()) {
                g.setColor(GameTheme.contrastColor(isSelected() ? GameTheme.NAVY : Color.WHITE));
                g.setStroke(new BasicStroke(2f));
                g.drawRoundRect(4, 4, w - 9, h - 9, 8, 8);
            }
            g.setFont(getFont());
            g.setColor(GameTheme.contrastColor(isSelected() ? GameTheme.NAVY : Color.WHITE));
            FontMetrics fm = g.getFontMetrics();
            g.drawString(getText(), (w - fm.stringWidth(getText())) / 2,
                    (h + fm.getAscent() - fm.getDescent()) / 2);
            g.dispose();
        }
    }

    private static final class ActionButton extends JButton {
        private static final long serialVersionUID = 1L;
        private final boolean primary;

        ActionButton(String text, boolean primary) {
            super(text);
            this.primary = primary;
            configureButton(this);
            setFont(GameTheme.font(Font.BOLD, 14));
            setPreferredSize(new Dimension(104, 40));
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            GameTheme.configure(g);
            int w = getWidth();
            int h = getHeight();
            Color background = primary ? GameTheme.actionColor(new Color(0x206BC4)) : GameTheme.darkSurface(CARD);
            if (getModel().isPressed()) {
                background = background.darker();
            } else if (getModel().isRollover()) {
                background = background.brighter();
            }
            g.setColor(GameTheme.contrastColor(background));
            g.fillRoundRect(1, 1, w - 2, h - 2, 12, 12);
            drawButtonBorder(g, this, w, h);
            g.setColor(GameTheme.highContrast() ? GameTheme.foregroundOn(background, Color.WHITE) : Color.WHITE);
            g.setFont(getFont());
            FontMetrics fm = g.getFontMetrics();
            g.drawString(getText(), (w - fm.stringWidth(getText())) / 2,
                    (h + fm.getAscent() - fm.getDescent()) / 2);
            g.dispose();
        }
    }

    private static final class RoundedPanel extends JPanel {
        private static final long serialVersionUID = 1L;

        RoundedPanel() {
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D g = (Graphics2D) graphics.create();
            GameTheme.configure(g);
            g.setColor(GameTheme.darkSurface(new Color(0x10243E)));
            g.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);
            g.setColor(GameTheme.darkBorder(OUTLINE));
            g.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12);
            g.dispose();
        }
    }

    public static void showDialog(Window owner) {
        new AccessibilityDialog(owner).setVisible(true);
    }
}
