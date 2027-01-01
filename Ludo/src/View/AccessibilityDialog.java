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
import java.awt.Window;
import java.awt.event.KeyEvent;
import java.util.prefs.BackingStoreException;

import javax.swing.AbstractButton;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JSlider;
import javax.swing.JToggleButton;
import javax.swing.KeyStroke;
import javax.swing.plaf.basic.BasicSliderUI;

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
    private final JLabel sizeValue = new JLabel();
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

        JPanel sizeHeader = new JPanel(new BorderLayout());
        sizeHeader.setOpaque(false);
        sizeHeader.setAlignmentX(LEFT_ALIGNMENT);
        JLabel sizeLabel = new JLabel("Text size");
        sizeLabel.setForeground(Color.WHITE);
        sizeLabel.setFont(GameTheme.font(Font.BOLD, 15));
        sizeHeader.add(sizeLabel, BorderLayout.WEST);
        sizeValue.setFont(GameTheme.font(Font.BOLD, 15));
        sizeValue.setForeground(GameTheme.actionColor(GameTheme.GOLD));
        sizeHeader.add(sizeValue, BorderLayout.EAST);
        options.add(sizeHeader);

        AccessibilitySettings.TextSize[] sizes = AccessibilitySettings.TextSize.values();
        JSlider slider = createTextSizeSlider(selectedTextSize);
        sizeLabel.setLabelFor(slider);
        slider.addChangeListener(e -> {
            selectedTextSize = sizes[slider.getValue()];
            updatePreview();
        });
        JPanel sizeControls = new JPanel(new BorderLayout(12, 0));
        sizeControls.setOpaque(false);
        sizeControls.setAlignmentX(LEFT_ALIGNMENT);
        sizeControls.setPreferredSize(new Dimension(450, 44));
        sizeControls.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        JLabel smaller = new JLabel("A−");
        smaller.setFont(GameTheme.font(Font.BOLD, 13));
        smaller.setForeground(Color.WHITE);
        JLabel larger = new JLabel("A+");
        larger.setFont(GameTheme.font(Font.BOLD, 21));
        larger.setForeground(Color.WHITE);
        sizeControls.add(smaller, BorderLayout.WEST);
        sizeControls.add(slider, BorderLayout.CENTER);
        sizeControls.add(larger, BorderLayout.EAST);
        options.add(sizeControls);

        JPanel resetRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        resetRow.setOpaque(false);
        resetRow.setAlignmentX(LEFT_ALIGNMENT);
        resetRow.add(createResetTextSizeButton(slider));
        options.add(resetRow);
        options.add(Box.createVerticalStrut(14));

        // Explicitly identify the sample as a live text-size preview.
        JPanel previewCard = new RoundedPanel();
        previewCard.setLayout(new BorderLayout(0, 5));
        previewCard.setBorder(BorderFactory.createEmptyBorder(12, 15, 10, 15));
        previewCard.setAlignmentX(LEFT_ALIGNMENT);
        // Reserve enough space to preview 150% even if the saved size is 85%.
        int previewHeight = 86;
        previewCard.setPreferredSize(new Dimension(450, previewHeight));
        previewCard.setMaximumSize(new Dimension(Integer.MAX_VALUE, previewHeight));
        JLabel previewLabel = new JLabel("Text size preview");
        previewLabel.setForeground(MUTED);
        previewLabel.setFont(GameTheme.font(Font.BOLD, 12));
        previewCard.add(previewLabel, BorderLayout.NORTH);
        preview.setForeground(GameTheme.actionColor(GameTheme.GOLD));
        preview.setPreferredSize(new Dimension(400, 34));
        preview.putClientProperty(TextSizeSupport.PREVIEW_FONT, true);
        previewCard.add(preview, BorderLayout.CENTER);
        updatePreview();
        options.add(previewCard);

        // Explain which settings currently affect gameplay.
        options.add(Box.createVerticalStrut(9));
        JLabel note = new JLabel("All preferences apply across the game after Done.");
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
        setContentPane(TextSizeSupport.content(root));

        getRootPane().setDefaultButton(done);
        getRootPane().registerKeyboardAction(e -> dispose(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                JComponent.WHEN_IN_FOCUSED_WINDOW);
        pack();
        TextSizeSupport.limitToScreen(this);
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

    /** The real slider and reset action are testable without opening a window. */
    static JSlider createTextSizeSlider(AccessibilitySettings.TextSize selected) {
        AccessibilitySettings.TextSize[] sizes = AccessibilitySettings.TextSize.values();
        JSlider slider = new JSlider(0, sizes.length - 1, selected.ordinal());
        slider.setName("accessibility.textSize");
        slider.setMajorTickSpacing(1);
        slider.setSnapToTicks(true);
        slider.setPaintTicks(false);
        slider.setPaintLabels(false);
        slider.setUI(new TextSizeSliderUI(slider));
        // Own the background so a moving thumb cannot leave old pixels behind.
        slider.setOpaque(true);
        GameTheme.applyDarkBackground(slider, GameTheme.NAVY);
        slider.getAccessibleContext().setAccessibleName("Text size");
        Runnable describe = () -> {
            AccessibilitySettings.TextSize value = sizes[slider.getValue()];
            slider.getAccessibleContext().setAccessibleDescription(value.toString()
                    + (value == AccessibilitySettings.TextSize.STANDARD ? " (default)" : ""));
        };
        slider.addChangeListener(e -> {
            describe.run();
            slider.repaint();
        });
        describe.run();
        return slider;
    }

    static JButton createResetTextSizeButton(JSlider slider) {
        JButton reset = new ActionButton("Reset to 100%", false);
        reset.setPreferredSize(new Dimension(154, 36));
        reset.getAccessibleContext().setAccessibleDescription("Restore the default text size");
        reset.addActionListener(e -> slider.setValue(AccessibilitySettings.TextSize.STANDARD.ordinal()));
        return reset;
    }

    private void updatePreview() {
        sizeValue.setText(selectedTextSize.toString());
        preview.setFont(TextSizeSupport.previewFont(Font.BOLD, 15, selectedTextSize));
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
            g.setFont(TextSizeSupport.fitFont(g, getFont(), getText(), w - 110, h - 8));
            FontMetrics fm = g.getFontMetrics();
            g.setColor(Color.WHITE);
            g.drawString(getText(), 14, (h + fm.getAscent() - fm.getDescent()) / 2);

            int pillW = (76);
            int pillH = (28);
            int x = w - pillW - 13;
            int y = (h - pillH) / 2;
            boolean on = isSelected();
            Color pill = on ? GameTheme.focusColor(new Color(0x1871D1)) : GameTheme.darkSurface(new Color(0x344A64));
            g.setColor(pill);
            g.fillRoundRect(x, y, pillW, pillH, pillH, pillH);
            g.setColor(on ? GameTheme.focusColor(new Color(0x65B1FF)) : GameTheme.darkBorder(OUTLINE));
            g.drawRoundRect(x, y, pillW - 1, pillH - 1, pillH, pillH);
            g.setColor(GameTheme.highContrast() ? GameTheme.foregroundOn(pill, Color.WHITE) : Color.WHITE);
            int knob = (20);
            int inset = (4);
            g.fillOval(on ? x + pillW - knob - inset : x + inset, y + inset, knob, knob);
            String state = on ? "ON" : "OFF";
            g.setFont(TextSizeSupport.fitFont(g, GameTheme.font(Font.BOLD, 11), state, 37, pillH - 4));
            FontMetrics labelMetrics = g.getFontMetrics();
            int textCenter = on ? x + (24) : x + (51);
            g.drawString(state, textCenter - labelMetrics.stringWidth(state) / 2,
                    y + (pillH + labelMetrics.getAscent() - labelMetrics.getDescent()) / 2);
            g.dispose();
        }
    }

    /** Standard keyboard-operable JSlider with a Panda Ludo track and thumb. */
    private static final class TextSizeSliderUI extends BasicSliderUI {
        TextSizeSliderUI(JSlider slider) { super(slider); }

        @Override protected Dimension getThumbSize() {
            int size = (22);
            return new Dimension(size, size);
        }

        @Override public void paintTrack(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            GameTheme.configure(g);
            int y = trackRect.y + trackRect.height / 2;
            int x1 = xPositionForValue(slider.getMinimum());
            int x2 = xPositionForValue(slider.getMaximum());
            int selected = xPositionForValue(slider.getValue());
            int height = (5);
            g.setColor(GameTheme.darkBorder(OUTLINE));
            g.fillRoundRect(x1, y - height / 2, Math.max(1, x2 - x1), height, height, height);
            if (selected > x1) {
                g.setColor(GameTheme.actionColor(GameTheme.GOLD));
                g.fillRoundRect(x1, y - height / 2, selected - x1, height, height, height);
            }
            g.dispose();
        }

        @Override public void paint(Graphics graphics, JComponent component) {
            super.paint(graphics, component);
            // Draw the marks independently of BasicSliderUI's track clipping.
            Graphics2D g = (Graphics2D) graphics.create();
            GameTheme.configure(g);
            int y = trackRect.y + trackRect.height / 2;
            for (int i = slider.getMinimum(); i <= slider.getMaximum(); i++) {
                g.setColor(i <= slider.getValue() ? GameTheme.actionColor(GameTheme.GOLD) : MUTED);
                int x = xPositionForValue(i);
                boolean defaultTick = i == AccessibilitySettings.TextSize.STANDARD.ordinal();
                int dot = (defaultTick ? 6 : 4);
                if (defaultTick) g.setColor(Color.WHITE);
                g.fillOval(x - dot / 2, y + (13), dot, dot);
            }
            g.dispose();
        }

        @Override public void setThumbLocation(int x, int y) {
            super.setThumbLocation(x, y);
            // The progress track also changes during a drag, not just the thumb.
            slider.repaint();
        }

        @Override public void paintThumb(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            GameTheme.configure(g);
            g.setColor(GameTheme.actionColor(GameTheme.GOLD));
            g.fillOval(thumbRect.x, thumbRect.y, thumbRect.width - 1, thumbRect.height - 1);
            g.setColor(Color.WHITE);
            g.setStroke(new BasicStroke(slider.hasFocus() ? 2.5f : 1.5f));
            g.drawOval(thumbRect.x, thumbRect.y, thumbRect.width - 2, thumbRect.height - 2);
            g.dispose();
        }

        @Override public void paintFocus(Graphics graphics) {
            // The focus outline is drawn on the thumb.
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
            g.setFont(TextSizeSupport.fitFont(g, getFont(), getText(), w - 12, h - 6));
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
