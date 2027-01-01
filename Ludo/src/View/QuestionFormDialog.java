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
import java.awt.GridLayout;
import java.awt.Image;
import java.awt.Rectangle;
import java.awt.Window;
import java.awt.event.KeyEvent;
import java.awt.geom.RoundRectangle2D;
import java.net.URL;
import java.util.List;
import java.util.function.Predicate;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.JViewport;
import javax.swing.KeyStroke;
import javax.swing.ScrollPaneConstants;
import javax.swing.Scrollable;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.text.JTextComponent;

import Model.Question;

/** Presents the administrator's add and edit question form. */
public final class QuestionFormDialog {

    private static final Color FIELD = new Color(0xF4F7FB);
    private static final Color SELECTED = new Color(0xE4EEFD);
    private static final Color CORRECT = new Color(0x176B43);
    private static final Color CORRECT_FILL = new Color(0xE3F4EB);
    private static final Color ERROR_TEXT = new Color(0xA72D3B);
    private static final Color ERROR_FILL = new Color(0xFDECEF);

    private QuestionFormDialog() { }

    public static boolean showAdd(Component parent, String questionId,
            Predicate<Question> onSave) {
        return showForm(parent, questionId, null, onSave);
    }

    public static boolean showEdit(Component parent, Question existingQuestion,
            Predicate<Question> onSave) {
        return showForm(parent, existingQuestion.getQuestionId(), existingQuestion, onSave);
    }

    private static boolean showForm(Component parent, String questionId,
            Question existingQuestion, Predicate<Question> onSave) {

        Window owner = parent instanceof Window ? (Window) parent
                : parent == null ? null : SwingUtilities.getWindowAncestor(parent);
        JDialog dialog = new JDialog(owner,
                existingQuestion == null ? "Add Question" : "Edit Question",
                Dialog.ModalityType.APPLICATION_MODAL);

        AdminTheme.applyWindowIcon(dialog);
        dialog.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);

        boolean[] saved = {false};
        FormContent form = new FormContent(questionId, existingQuestion, onSave,
                saved, dialog::dispose);
        dialog.setContentPane(TextSizeSupport.content(form));
        dialog.getRootPane().setDefaultButton(form.saveButton);
        dialog.getRootPane().registerKeyboardAction(
                e -> dialog.dispose(), KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                JComponent.WHEN_IN_FOCUSED_WINDOW);

        Rectangle usable = GraphicsEnvironment.getLocalGraphicsEnvironment()
                .getMaximumWindowBounds();
        dialog.setSize(Math.min(1080, usable.width - 30),
                Math.min(750, usable.height - 30));
        dialog.setLocationRelativeTo(parent);
        SwingUtilities.invokeLater(() -> form.questionField.requestFocusInWindow());
        dialog.setVisible(true);
        return saved[0];
    }

    /** UI content separated from the modal window for layout and interaction checks. */
    static final class FormContent extends JPanel {
        private final JTextArea questionField = createTextArea(3, "Question text");
        private final JTextField[] optionFields = {
                createTextField("Option 1"), createTextField("Option 2"),
                createTextField("Option 3"), createTextField("Option 4")
        };
        private final JComboBox<String> correctAnswerBox = combo(
                "Correct answer", new String[]{"Option 1", "Option 2", "Option 3", "Option 4"});
        private final JComboBox<String> difficultyBox = combo(
                "Difficulty", new String[]{"Easy", "Medium", "Hard"});
        private final JTextArea explanationField = createTextArea(4, "Explanation");
        private final JTextField topicField = createTextField("Topic");
        private final JTextField sourceField = createTextField("Source");
        private final JLabel[] optionLabels = new JLabel[4];
        private final JLabel errorLabel = label(" ", 13, Font.PLAIN, ERROR_TEXT);
        private final JButton saveButton;
        private final JButton cancelButton = new FormButton("Cancel", false);

        FormContent(String questionId, Question existingQuestion,
                Predicate<Question> onSave, boolean[] saved, Runnable close) {
            super(new BorderLayout(0, 14));
            boolean editMode = existingQuestion != null;
            saveButton = new FormButton(editMode ? "Save Changes" : "Add Question", true);
            setBorder(BorderFactory.createEmptyBorder(17, 18, 16, 18));
            setBackground(GameTheme.BACKGROUND);

            if (editMode) {
                questionField.setText(existingQuestion.getQuestionText());
                for (int i = 0; i < optionFields.length; i++) {
                    optionFields[i].setText(
                            existingQuestion.getOptions().get(i));

                    optionFields[i].setCaretPosition(0);
                    optionFields[i].setScrollOffset(0);
                }
                correctAnswerBox.setSelectedIndex(existingQuestion.getCorrectAnswerIndex());
                for (int i = 0; i < difficultyBox.getItemCount(); i++) {
                    if (difficultyBox.getItemAt(i).equalsIgnoreCase(
                            existingQuestion.getDifficulty().trim())) {
                        difficultyBox.setSelectedIndex(i);
                        break;
                    }
                }
                explanationField.setText(existingQuestion.getExplanation());
                topicField.setText(existingQuestion.getTopic());
                sourceField.setText(existingQuestion.getSource());
            }

            add(createHeader(editMode, questionId), BorderLayout.NORTH);

            JPanel left = verticalPanel();
            left.add(section("Question text", areaScroll(questionField, 100)));
            left.add(Box.createVerticalStrut(12));

            JPanel answers = verticalPanel();
            for (int i = 0; i < optionFields.length; i++) {
                JPanel row = new JPanel(new BorderLayout(9, 0));
                row.setOpaque(false);
                row.setAlignmentX(Component.LEFT_ALIGNMENT);
                JLabel number = new JLabel(String.valueOf(i + 1), SwingConstants.CENTER);
                number.setFont(GameTheme.font(Font.BOLD, 14));
                number.setOpaque(true);
                number.setPreferredSize(new Dimension(37, 41));
                number.setLabelFor(optionFields[i]);
                optionLabels[i] = number;
                row.add(number, BorderLayout.WEST);
                row.add(optionFields[i], BorderLayout.CENTER);
                row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 41));
                row.setPreferredSize(new Dimension(280, 41));
                answers.add(row);
                if (i < optionFields.length - 1) answers.add(Box.createVerticalStrut(9));
            }
            left.add(section("Answer options", answers));

            JPanel right = verticalPanel();
            JPanel settings = new JPanel(new GridLayout(1, 2, 10, 0));
            settings.setOpaque(false);
            settings.add(labeledField("Correct answer", correctAnswerBox));
            settings.add(labeledField("Difficulty", difficultyBox));
            right.add(section("Answer settings", settings));
            right.add(Box.createVerticalStrut(12));

            JPanel extra = verticalPanel();
            JLabel explanationLabel = label("Explanation", 14, Font.BOLD, GameTheme.TEXT);
            explanationLabel.setLabelFor(explanationField);
            extra.add(explanationLabel);
            extra.add(Box.createVerticalStrut(6));
            extra.add(areaScroll(explanationField, 113));
            extra.add(Box.createVerticalStrut(10));
            JPanel metadata = new JPanel(new GridLayout(1, 2, 10, 0));
            metadata.setOpaque(false);
            metadata.setAlignmentX(Component.LEFT_ALIGNMENT);
            metadata.add(labeledField("Topic", topicField));
            metadata.add(labeledField("Source", sourceField));
            metadata.setMaximumSize(new Dimension(Integer.MAX_VALUE,
                    metadata.getPreferredSize().height));
            extra.add(metadata);
            right.add(section("Additional information", extra));

            FormColumns columns = new FormColumns(left, right);
            JScrollPane scroll = new JScrollPane(columns,
                    ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
                    ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
            scroll.setBorder(BorderFactory.createEmptyBorder());
            scroll.setOpaque(false);
            scroll.getViewport().setOpaque(false);
            scroll.getVerticalScrollBar().setUnitIncrement(18);
            add(scroll, BorderLayout.CENTER);

            correctAnswerBox.addActionListener(e -> updateCorrectAnswer());
            updateCorrectAnswer();

            JPanel footer = new JPanel(new BorderLayout(0, 5));
            footer.setOpaque(false);
            errorLabel.setBorder(BorderFactory.createEmptyBorder(6, 9, 6, 9));
            errorLabel.setVisible(false);
            footer.add(errorLabel, BorderLayout.NORTH);
            JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
            buttons.setOpaque(false);
            buttons.add(cancelButton);
            buttons.add(saveButton);
            footer.add(buttons, BorderLayout.SOUTH);
            add(footer, BorderLayout.SOUTH);

            // Preserve validation, Question construction and persistence callback.
            saveButton.addActionListener(e -> {
                errorLabel.setText(" ");
                errorLabel.setOpaque(false);
                errorLabel.setVisible(false);
                if (correctAnswerBox.getSelectedIndex() == -1
                        || difficultyBox.getSelectedIndex() == -1) {
                    errorLabel.setText("Please select a correct answer and difficulty.");
                    GameTheme.applyBackground(errorLabel, ERROR_FILL);
                    errorLabel.setOpaque(true);
                    errorLabel.setVisible(true);
                    errorLabel.repaint();
                    return;
                }

                Question question = new Question(questionId,
                        questionField.getText().strip(),
                        List.of(optionFields[0].getText().strip(),
                                optionFields[1].getText().strip(),
                                optionFields[2].getText().strip(),
                                optionFields[3].getText().strip()),
                        correctAnswerBox.getSelectedIndex(),
                        explanationField.getText().strip(),
                        (String) difficultyBox.getSelectedItem(),
                        topicField.getText().strip(),
                        sourceField.getText().strip());

                // All existing controller/repository checks remain authoritative.
                if (onSave.test(question)) {
                    saved[0] = true;
                    close.run();
                }
                // A failed save leaves the form and its entered values unchanged.
            });
            cancelButton.addActionListener(e -> close.run());
        }

        private void updateCorrectAnswer() {
            int selected = correctAnswerBox.getSelectedIndex();
            for (int i = 0; i < optionFields.length; i++) {
                boolean correct = i == selected;
                GameTheme.applyBackground(optionFields[i], correct ? CORRECT_FILL : FIELD);
                optionFields[i].setBorder(fieldBorder(correct ? CORRECT : GameTheme.BORDER));
                GameTheme.applyBackground(optionLabels[i], correct ? CORRECT : SELECTED);
                optionLabels[i].setForeground(correct ? Color.WHITE : GameTheme.NAVY);
            }
        }

        @Override protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            GameTheme.configure(g);
            g.setPaint(new GradientPaint(0, 0, GameTheme.contrastColor(new Color(0xE9EFF6)),
                    getWidth(), getHeight(), GameTheme.contrastColor(GameTheme.BACKGROUND)));
            g.fillRect(0, 0, getWidth(), getHeight());
            g.dispose();
        }
    }

    private static JPanel createHeader(boolean editMode, String questionId) {
        JPanel header = new JPanel(new BorderLayout(14, 0)) {
            @Override protected void paintComponent(Graphics graphics) {
                Graphics2D g = (Graphics2D) graphics.create();
                GameTheme.configure(g);
                int w = getWidth(), h = getHeight();
                g.setPaint(new GradientPaint(0, 0, GameTheme.contrastColor(GameTheme.NAVY), w, h, GameTheme.contrastColor(GameTheme.NAVY_LIGHT)));
                g.fillRoundRect(0, 0, w, h, 20, 20);
                g.clip(new RoundRectangle2D.Double(0, 0, w, h, 20, 20));
                for (int i = 0; i < 4; i++) {
                    g.setColor(GameTheme.displayColor(GameTheme.PLAYER_COLORS.get(i)));
                    int start = i * w / 4;
                    g.fillRect(start, h - 5, (i + 1) * w / 4 - start, 5);
                }
                g.dispose();
            }
        };
        header.setOpaque(false);
        header.setBorder(BorderFactory.createEmptyBorder(13, 17, 18, 17));

        URL logo = QuestionFormDialog.class.getResource("/View/Images/panda_app_icon.png");
        if (logo != null) {
            Image image = new ImageIcon(logo).getImage().getScaledInstance(45, 45, Image.SCALE_SMOOTH);
            header.add(new JLabel(new ImageIcon(image)), BorderLayout.WEST);
        }
        header.add(label(editMode ? "Edit Question" : "Add Question",
                26, Font.BOLD, Color.WHITE), BorderLayout.CENTER);

        JPanel id = new JPanel(new GridLayout(2, 1, 0, 3));
        id.setOpaque(false);
        JLabel idCaption = label("QUESTION ID", 11, Font.BOLD, new Color(0xDDE9FA));
        JLabel idValue = label(questionId, 19, Font.BOLD, Color.WHITE);
        idCaption.setHorizontalAlignment(SwingConstants.RIGHT);
        idValue.setHorizontalAlignment(SwingConstants.RIGHT);
        id.add(idCaption);
        id.add(idValue);
        header.add(id, BorderLayout.EAST);
        return header;
    }

    private static JLabel label(String text, int size, int style, Color color) {
        JLabel label = new JLabel(text);
        label.setFont(GameTheme.font(style, size));
        GameTheme.applyForeground(label, color);
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        label.putClientProperty("html.disable", Boolean.TRUE);
        return label;
    }

    private static JTextField createTextField(String name) {
        JTextField field = new JTextField(24);
        styleField(field, name);
        field.setPreferredSize(new Dimension(200, 41));
        field.setMaximumSize(new Dimension(Integer.MAX_VALUE, 41));
        return field;
    }

    private static JTextArea createTextArea(int rows, String name) {
        JTextArea area = new JTextArea(rows, 24);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        styleField(area, name);
        return area;
    }

    private static void styleField(JTextComponent field, String name) {
        field.setBackground(FIELD);
        field.setForeground(GameTheme.TEXT);
        field.setCaretColor(GameTheme.NAVY);
        field.setFont(GameTheme.font(Font.PLAIN, 14));
        field.setBorder(fieldBorder(GameTheme.BORDER));
        field.getAccessibleContext().setAccessibleName(name);
    }

    private static javax.swing.border.Border fieldBorder(Color color) {
        return BorderFactory.createCompoundBorder(
                GameTheme.lineBorder(color, 1, true),
                BorderFactory.createEmptyBorder(8, 10, 8, 10));
    }

    private static JComboBox<String> combo(String name, String[] options) {
        JComboBox<String> combo = new JComboBox<>(options);
        combo.setBackground(FIELD);
        combo.setForeground(GameTheme.TEXT);
        combo.setFont(GameTheme.font(Font.PLAIN, 14));
        combo.setPreferredSize(new Dimension(200, 40));
        combo.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        combo.setSelectedIndex(-1);
        combo.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        combo.getAccessibleContext().setAccessibleName(name);
        return combo;
    }

    private static JPanel verticalPanel() {
        JPanel panel = new JPanel();
        panel.setOpaque(false);
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setAlignmentX(Component.LEFT_ALIGNMENT);
        return panel;
    }

    private static JPanel labeledField(String title, JComponent component) {
        JPanel panel = new JPanel(new BorderLayout(0, 6));
        panel.setOpaque(false);
        panel.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel label = label(title, 14, Font.BOLD, GameTheme.TEXT);
        label.setLabelFor(component);
        panel.add(label, BorderLayout.NORTH);
        panel.add(component, BorderLayout.CENTER);
        panel.setMaximumSize(new Dimension(Integer.MAX_VALUE, panel.getPreferredSize().height));
        return panel;
    }

    private static JScrollPane areaScroll(JTextArea area, int height) {
        JScrollPane scroll = new JScrollPane(area);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.setPreferredSize(new Dimension(200, height));
        scroll.setMaximumSize(new Dimension(Integer.MAX_VALUE, height));
        scroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setAlignmentX(Component.LEFT_ALIGNMENT);
        return scroll;
    }

    private static JPanel section(String title, JComponent content) {
        JPanel card = new RoundedCard();
        card.setLayout(new BorderLayout(0, 12));
        card.setBorder(BorderFactory.createEmptyBorder(15, 17, 17, 17));
        card.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(label(title, 18, Font.BOLD, GameTheme.NAVY), BorderLayout.NORTH);
        card.add(content, BorderLayout.CENTER);
        return card;
    }

    private static final class RoundedCard extends JPanel {
        RoundedCard() { setOpaque(false); }
        @Override public Dimension getMaximumSize() {
            return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
        }
        @Override protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            GameTheme.configure(g);
            int w = getWidth(), h = getHeight();
            g.setColor(Color.WHITE);
            g.fillRoundRect(0, 0, w - 1, h - 1, 18, 18);
            g.setColor(GameTheme.contrastColor(GameTheme.BORDER));
            g.drawRoundRect(0, 0, w - 1, h - 1, 18, 18);
            g.dispose();
        }
    }

    /** Wide displays use two columns; narrow displays stack the same editable fields. */
    private static final class FormColumns extends JPanel implements Scrollable {
        private static final int GAP = 14;
        private static final int WIDE = 780;
        private final JPanel left;
        private final JPanel right;

        FormColumns(JPanel left, JPanel right) {
            super(null);
            this.left = left;
            this.right = right;
            setOpaque(false);
            add(left);
            add(right);
        }

        private int availableWidth() {
            if (getParent() instanceof JViewport vp && vp.getExtentSize().width > 0)
                return vp.getExtentSize().width;
            return getWidth() > 0 ? getWidth() : 1000;
        }

        @Override public Dimension getPreferredSize() {
            int w = availableWidth();
            int lh = left.getPreferredSize().height, rh = right.getPreferredSize().height;
            return new Dimension(w, w >= WIDE ? Math.max(lh, rh) : lh + GAP + rh);
        }

        @Override public void doLayout() {
            int w = getWidth();
            int lh = left.getPreferredSize().height, rh = right.getPreferredSize().height;
            if (w >= WIDE) {
                int lw = (int) ((w - GAP) * .57);
                left.setBounds(0, 0, lw, lh);
                right.setBounds(lw + GAP, 0, w - lw - GAP, rh);
            } else {
                left.setBounds(0, 0, w, lh);
                right.setBounds(0, lh + GAP, w, rh);
            }
        }

        @Override public Dimension getPreferredScrollableViewportSize() {
            return getPreferredSize();
        }
        @Override public int getScrollableUnitIncrement(Rectangle r, int orientation, int direction) {
            return 18;
        }
        @Override public int getScrollableBlockIncrement(Rectangle r, int orientation, int direction) {
            return Math.max(18, r.height - 18);
        }
        @Override public boolean getScrollableTracksViewportWidth() { return true; }
        @Override public boolean getScrollableTracksViewportHeight() { return false; }
    }

    private static final class FormButton extends JButton {
        private final boolean primary;
        FormButton(String text, boolean primary) {
            super(text);
            this.primary = primary;
            setFont(GameTheme.font(Font.BOLD, 15));
            setForeground(primary ? Color.WHITE : GameTheme.NAVY);
            setBorder(BorderFactory.createEmptyBorder(12, 22, 12, 22));
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setOpaque(false);
            setRolloverEnabled(true);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        }

        @Override protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            GameTheme.configure(g);
            int w = getWidth(), h = getHeight();
            Color fill = primary ? GameTheme.displayColor(GameTheme.BLUE) : Color.WHITE;
            if (getModel().isPressed()) fill = GameTheme.shade(fill, .86);
            else if (getModel().isRollover()) fill = GameTheme.shade(fill, .95);
            g.setColor(GameTheme.contrastColor(primary ? GameTheme.PRIMARY : GameTheme.BORDER));
            g.fillRoundRect(1, 4, w - 2, h - 4, 12, 12);
            g.setColor(GameTheme.contrastColor(fill));
            g.fillRoundRect(1, 1, w - 2, h - 5, 12, 12);
            if (!primary) {
                g.setColor(GameTheme.contrastColor(GameTheme.BORDER));
                g.drawRoundRect(1, 1, w - 3, h - 6, 12, 12);
            }
            if (isFocusOwner()) {
                g.setColor(primary ? GameTheme.foregroundOn(fill, Color.WHITE)
                        : (GameTheme.highContrast() ? Color.BLACK : GameTheme.displayColor(GameTheme.BLUE)));
                g.drawRoundRect(5, 5, w - 11, h - 13, 8, 8);
            }
            g.setFont(getFont());
            g.setColor(GameTheme.contrastColor(primary
                    ? GameTheme.foregroundOn(fill, getForeground()) : getForeground()));
            FontMetrics fm = g.getFontMetrics();
            g.drawString(getText(), (w - fm.stringWidth(getText())) / 2,
                    (h - 4 - fm.getHeight()) / 2 + fm.getAscent());
            g.dispose();
        }
    }
}
