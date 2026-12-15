package View;

import java.awt.*;
import java.awt.event.KeyEvent;
import java.util.List;
import java.util.function.Predicate;

import javax.swing.*;

import Model.Question;

/**
 * Displays the administrator's add and edit question form.
 */
public final class QuestionFormDialog {

    private QuestionFormDialog() {
    }

    public static boolean showAdd(
            Component parent,
            String questionId,
            Predicate<Question> onSave) {

        return showForm(parent, questionId, null, onSave);
    }

    public static boolean showEdit(
            Component parent,
            Question existingQuestion,
            Predicate<Question> onSave) {

        return showForm(
                parent,
                existingQuestion.getQuestionId(),
                existingQuestion,
                onSave);
    }

    private static boolean showForm(
            Component parent,
            String questionId,
            Question existingQuestion,
            Predicate<Question> onSave) {

        boolean editMode = existingQuestion != null;
        boolean[] saved = {false};

        Window owner = parent instanceof Window
                ? (Window) parent
                : parent == null
                    ? null
                    : SwingUtilities.getWindowAncestor(parent);

        JDialog dialog = new JDialog(
                owner,
                editMode ? "Edit Question" : "Add Question",
                Dialog.ModalityType.APPLICATION_MODAL);

        dialog.setDefaultCloseOperation(
                JDialog.DISPOSE_ON_CLOSE);

        // ============================
        // Input fields
        // ============================

        JTextArea questionField = createTextArea(3);

        JTextField option1 = createTextField();
        JTextField option2 = createTextField();
        JTextField option3 = createTextField();
        JTextField option4 = createTextField();

        JTextField[] optionFields = {
                option1, option2, option3, option4
        };

        JComboBox<String> correctAnswerBox =
                new JComboBox<>(new String[] {
                        "Option 1",
                        "Option 2",
                        "Option 3",
                        "Option 4"
                });

        JComboBox<String> difficultyBox =
                new JComboBox<>(new String[] {
                        "Easy",
                        "Medium",
                        "Hard"
                });

        styleComboBox(correctAnswerBox);
        styleComboBox(difficultyBox);

        correctAnswerBox.setSelectedIndex(-1);
        difficultyBox.setSelectedIndex(-1);

        JTextArea explanationField = createTextArea(3);

        JTextField topicField = createTextField();
        JTextField sourceField = createTextField();

        // ============================
        // Populate existing question
        // ============================

        if (editMode) {

            questionField.setText(
                    existingQuestion.getQuestionText());

            for (int i = 0; i < optionFields.length; i++) {

                optionFields[i].setText(
                        existingQuestion.getOptions().get(i));
            }

            correctAnswerBox.setSelectedIndex(
                    existingQuestion.getCorrectAnswerIndex());

            for (int i = 0;
                    i < difficultyBox.getItemCount();
                    i++) {

                if (difficultyBox.getItemAt(i)
                        .equalsIgnoreCase(
                                existingQuestion
                                        .getDifficulty()
                                        .trim())) {

                    difficultyBox.setSelectedIndex(i);
                    break;
                }
            }

            explanationField.setText(
                    existingQuestion.getExplanation());

            topicField.setText(
                    existingQuestion.getTopic());

            sourceField.setText(
                    existingQuestion.getSource());
        }

        // ============================
        // Root layout
        // ============================

        JPanel root = new JPanel(
                new BorderLayout(0, 14));

        root.setBackground(AdminTheme.BACKGROUND);

        root.setBorder(
                BorderFactory.createEmptyBorder(
                        20, 20, 16, 20));

        // ============================
        // Header
        // ============================

        JPanel header = new JPanel(
                new BorderLayout(12, 0));

        header.setOpaque(false);

        JPanel titles = verticalPanel();

        titles.add(createLabel(
                "PANDA LUDO / QUESTION MANAGER",
                AdminTheme.SMALL_FONT,
                AdminTheme.PRIMARY));

        titles.add(Box.createVerticalStrut(5));

        titles.add(createLabel(
                editMode ? "Edit Question" : "Add Question",
                AdminTheme.TITLE_FONT,
                AdminTheme.TEXT));

        titles.add(Box.createVerticalStrut(5));

        titles.add(createLabel(
                editMode
                    ? "Update an existing course question."
                    : "Create a new course question.",
                AdminTheme.BODY_FONT,
                AdminTheme.MUTED));

        header.add(titles, BorderLayout.CENTER);

        JPanel idCard = new RoundedCard();

        idCard.setLayout(
                new GridLayout(2, 1, 0, 5));

        idCard.setBorder(
                BorderFactory.createEmptyBorder(
                        10, 18, 10, 18));

        idCard.add(createLabel(
                "QUESTION ID",
                AdminTheme.SMALL_FONT,
                AdminTheme.MUTED));

        idCard.add(createLabel(
                questionId,
                AdminTheme.HEADING_FONT,
                AdminTheme.PRIMARY));

        header.add(idCard, BorderLayout.EAST);

        root.add(header, BorderLayout.NORTH);

        // ============================
        // Main scrollable form
        // ============================

        FormPanel form = new FormPanel();

        form.setLayout(
                new BoxLayout(form, BoxLayout.Y_AXIS));

        form.setBackground(AdminTheme.BACKGROUND);

        // ============================
        // Section 1: Question details
        // ============================

        JPanel questionContent = verticalPanel();

        questionContent.add(createLabel(
                "Question text",
                AdminTheme.LABEL_FONT,
                AdminTheme.TEXT));

        questionContent.add(
                Box.createVerticalStrut(7));

        questionContent.add(
                createAreaScroll(questionField, 90));

        form.add(createSection(
                "01",
                "Question Details",
                questionContent));

        form.add(Box.createVerticalStrut(12));

        // ============================
        // Section 2: Answer options
        // ============================

        JPanel answersContent = verticalPanel();

        answersContent.add(createLabel(
                "Enter four answer options.",
                AdminTheme.SMALL_FONT,
                AdminTheme.MUTED));

        answersContent.add(
                Box.createVerticalStrut(10));

        JLabel[] optionLabels = new JLabel[4];

        for (int i = 0; i < optionFields.length; i++) {

            JPanel optionRow = new JPanel(
                    new BorderLayout(10, 0));

            optionRow.setOpaque(false);

            JLabel optionLabel = new JLabel(
                    String.valueOf(i + 1),
                    SwingConstants.CENTER);

            optionLabel.setFont(
                    AdminTheme.LABEL_FONT);

            optionLabel.setForeground(
                    AdminTheme.TEXT);

            optionLabel.setBackground(
                    AdminTheme.BACKGROUND);

            optionLabel.setOpaque(true);

            optionLabel.setPreferredSize(
                    new Dimension(40, 38));

            optionLabels[i] = optionLabel;

            optionRow.add(
                    optionLabel,
                    BorderLayout.WEST);

            optionRow.add(
                    optionFields[i],
                    BorderLayout.CENTER);

            optionRow.setMaximumSize(
                    new Dimension(
                            Integer.MAX_VALUE, 42));

            optionRow.setAlignmentX(
                    Component.LEFT_ALIGNMENT);

            answersContent.add(optionRow);

            answersContent.add(
                    Box.createVerticalStrut(8));
        }

        answersContent.add(
                Box.createVerticalStrut(5));

        JPanel selectionRow = new JPanel(
                new GridLayout(1, 2, 12, 0));

        selectionRow.setOpaque(false);

        selectionRow.add(labeledField(
                "Correct answer",
                correctAnswerBox));

        selectionRow.add(labeledField(
                "Difficulty",
                difficultyBox));

        selectionRow.setAlignmentX(
                Component.LEFT_ALIGNMENT);

        answersContent.add(selectionRow);

        form.add(createSection(
                "02",
                "Answer Options",
                answersContent));

        form.add(Box.createVerticalStrut(12));

        // ============================
        // Highlight correct answer
        // ============================

        Runnable updateCorrectAnswer = () -> {

            int selected =
                    correctAnswerBox.getSelectedIndex();

            for (int i = 0;
                    i < optionFields.length;
                    i++) {

                boolean correct = i == selected;

                optionFields[i].setBackground(
                        correct
                            ? AdminTheme.SELECTED
                            : AdminTheme.FIELD);

                optionFields[i].setBorder(
                        BorderFactory.createCompoundBorder(
                                BorderFactory.createLineBorder(
                                        correct
                                            ? AdminTheme.SUCCESS
                                            : AdminTheme.BORDER),
                                BorderFactory.createEmptyBorder(
                                        9, 12, 9, 12)));

                optionLabels[i].setBackground(
                        correct
                            ? AdminTheme.PRIMARY
                            : AdminTheme.BACKGROUND);

                optionLabels[i].setForeground(
                        correct
                            ? AdminTheme.WHITE
                            : AdminTheme.TEXT);
            }
        };

        correctAnswerBox.addActionListener(
                e -> updateCorrectAnswer.run());

        updateCorrectAnswer.run();

        // ============================
        // Section 3: Additional info
        // ============================

        JPanel additionalContent = verticalPanel();

        additionalContent.add(createLabel(
                "Explanation",
                AdminTheme.LABEL_FONT,
                AdminTheme.TEXT));

        additionalContent.add(
                Box.createVerticalStrut(7));

        additionalContent.add(
                createAreaScroll(explanationField, 90));

        additionalContent.add(
                Box.createVerticalStrut(12));

        JPanel metadataRow = new JPanel(
                new GridLayout(1, 2, 12, 0));

        metadataRow.setOpaque(false);

        metadataRow.add(
                labeledField("Topic", topicField));

        metadataRow.add(
                labeledField("Source", sourceField));

        metadataRow.setAlignmentX(
                Component.LEFT_ALIGNMENT);

        additionalContent.add(metadataRow);

        form.add(createSection(
                "03",
                "Additional Information",
                additionalContent));

        form.add(Box.createVerticalGlue());

        // ============================
        // Form scrolling
        // ============================

        JScrollPane formScroll = new JScrollPane(form);

        formScroll.setBorder(
                BorderFactory.createEmptyBorder());

        formScroll.setBackground(
                AdminTheme.BACKGROUND);

        formScroll.getViewport().setBackground(
                AdminTheme.BACKGROUND);

        formScroll.setHorizontalScrollBarPolicy(
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);

        formScroll.setVerticalScrollBarPolicy(
                ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED);

        formScroll.getVerticalScrollBar()
                .setUnitIncrement(18);

        root.add(formScroll, BorderLayout.CENTER);

        // ============================
        // Footer and action buttons
        // ============================

        JButton cancelButton = new JButton("Cancel");

        JButton saveButton = new JButton(
                editMode ? "Save Changes" : "Add Question");

        AdminTheme.styleSecondaryButton(cancelButton);
        AdminTheme.stylePrimaryButton(saveButton);

        JLabel errorLabel = createLabel(
                " ",
                AdminTheme.SMALL_FONT,
                AdminTheme.DANGER);

        JPanel buttons = new JPanel(
                new FlowLayout(FlowLayout.RIGHT, 10, 0));

        buttons.setOpaque(false);
        buttons.add(cancelButton);
        buttons.add(saveButton);

        JPanel footer = new JPanel(
                new BorderLayout(0, 8));

        footer.setOpaque(false);

        footer.add(errorLabel, BorderLayout.NORTH);

        footer.add(createLabel(
                "Question Bank Management",
                AdminTheme.SMALL_FONT,
                AdminTheme.MUTED),
                BorderLayout.WEST);

        footer.add(buttons, BorderLayout.EAST);

        root.add(footer, BorderLayout.SOUTH);

        // ============================
        // Save operation
        // ============================

        saveButton.addActionListener(e -> {

            errorLabel.setText(" ");

            if (correctAnswerBox.getSelectedIndex() == -1
                    || difficultyBox.getSelectedIndex() == -1) {

                errorLabel.setText(
                        "Please select a correct answer "
                        + "and difficulty.");

                return;
            }

            // Preserve the original question creation logic.
            Question question = new Question(
                    questionId,
                    questionField.getText().strip(),
                    List.of(
                            option1.getText().strip(),
                            option2.getText().strip(),
                            option3.getText().strip(),
                            option4.getText().strip()
                    ),
                    correctAnswerBox.getSelectedIndex(),
                    explanationField.getText().strip(),
                    (String) difficultyBox.getSelectedItem(),
                    topicField.getText().strip(),
                    sourceField.getText().strip()
            );

            // Delegate validation and persistence
            // to the existing controller callback.
            if (onSave.test(question)) {

                saved[0] = true;
                dialog.dispose();
            }

            // If saving fails, the form remains open
            // and all entered values are preserved.
        });

        // ============================
        // Cancel operation
        // ============================

        cancelButton.addActionListener(
                e -> dialog.dispose());

        dialog.getRootPane().setDefaultButton(
                saveButton);

        dialog.getRootPane().registerKeyboardAction(
                e -> dialog.dispose(),
                KeyStroke.getKeyStroke(
                        KeyEvent.VK_ESCAPE, 0),
                JComponent.WHEN_IN_FOCUSED_WINDOW);

        // ============================
        // Display dialog
        // ============================

        dialog.setContentPane(root);

        Rectangle usable = GraphicsEnvironment
                .getLocalGraphicsEnvironment()
                .getMaximumWindowBounds();

        dialog.setSize(
                Math.min(800, usable.width - 30),
                Math.min(850, usable.height - 30));

        dialog.setLocationRelativeTo(parent);

        SwingUtilities.invokeLater(
                () -> questionField.requestFocusInWindow());

        dialog.setVisible(true);

        return saved[0];
    }

    // ============================
    // UI helper methods
    // ============================

    private static JLabel createLabel(
            String text,
            Font font,
            Color color) {

        JLabel label = new JLabel(text);

        label.setFont(font);
        label.setForeground(color);

        label.setAlignmentX(
                Component.LEFT_ALIGNMENT);

        label.putClientProperty(
                "html.disable", Boolean.TRUE);

        return label;
    }

    private static JTextField createTextField() {

        JTextField field = new JTextField(30);

        AdminTheme.styleField(field);

        field.setMaximumSize(
                new Dimension(
                        Integer.MAX_VALUE, 42));

        return field;
    }

    private static JTextArea createTextArea(int rows) {

        JTextArea area = new JTextArea(rows, 30);

        area.setLineWrap(true);
        area.setWrapStyleWord(true);

        AdminTheme.styleField(area);

        return area;
    }

    private static void styleComboBox(
            JComboBox<String> combo) {

        combo.setBackground(AdminTheme.FIELD);
        combo.setForeground(AdminTheme.TEXT);
        combo.setFont(AdminTheme.BODY_FONT);

        combo.setPreferredSize(
                new Dimension(200, 40));

        combo.setMaximumSize(
                new Dimension(
                        Integer.MAX_VALUE, 40));

        combo.setCursor(
                Cursor.getPredefinedCursor(
                        Cursor.HAND_CURSOR));
    }

    private static JPanel verticalPanel() {

        JPanel panel = new JPanel();

        panel.setOpaque(false);

        panel.setLayout(
                new BoxLayout(panel, BoxLayout.Y_AXIS));

        panel.setAlignmentX(
                Component.LEFT_ALIGNMENT);

        return panel;
    }

    private static JPanel labeledField(
            String title,
            JComponent component) {

        JPanel panel = new JPanel(
                new BorderLayout(0, 6));

        panel.setOpaque(false);

        panel.add(createLabel(
                title,
                AdminTheme.LABEL_FONT,
                AdminTheme.TEXT),
                BorderLayout.NORTH);

        panel.add(component, BorderLayout.CENTER);

        return panel;
    }

    private static JScrollPane createAreaScroll(
            JTextArea area,
            int height) {

        JScrollPane scroll = new JScrollPane(area);

        scroll.setBorder(
                BorderFactory.createLineBorder(
                        AdminTheme.BORDER));

        scroll.setPreferredSize(
                new Dimension(200, height));

        scroll.setMaximumSize(
                new Dimension(
                        Integer.MAX_VALUE, height));

        scroll.setHorizontalScrollBarPolicy(
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);

        scroll.setAlignmentX(
                Component.LEFT_ALIGNMENT);

        return scroll;
    }

    // ============================
    // Section card
    // ============================

    private static JPanel createSection(
            String number,
            String title,
            JPanel content) {

        JPanel card = new RoundedCard();

        card.setLayout(new BorderLayout(0, 14));

        card.setBorder(
                BorderFactory.createEmptyBorder(
                        16, 18, 16, 18));

        card.setAlignmentX(
                Component.LEFT_ALIGNMENT);

        JPanel heading = new JPanel(
                new FlowLayout(
                        FlowLayout.LEFT, 10, 0));

        heading.setOpaque(false);

        JLabel numberLabel = new JLabel(
                number,
                SwingConstants.CENTER);

        numberLabel.setFont(
                AdminTheme.LABEL_FONT);

        numberLabel.setBackground(
                AdminTheme.SELECTED);

        numberLabel.setForeground(
                AdminTheme.PRIMARY);

        numberLabel.setOpaque(true);

        numberLabel.setPreferredSize(
                new Dimension(34, 30));

        heading.add(numberLabel);

        heading.add(createLabel(
                title,
                AdminTheme.HEADING_FONT,
                AdminTheme.TEXT));

        card.add(heading, BorderLayout.NORTH);
        card.add(content, BorderLayout.CENTER);

        return card;
    }

    // ============================
    // Rounded card component
    // ============================

    private static final class RoundedCard
            extends JPanel {

        RoundedCard() {
            setOpaque(false);
        }

        @Override
        public Dimension getMaximumSize() {

            return new Dimension(
                    Integer.MAX_VALUE,
                    getPreferredSize().height);
        }

        @Override
        protected void paintComponent(Graphics g) {

            super.paintComponent(g);

            Graphics2D g2 =
                    (Graphics2D) g.create();

            g2.setRenderingHint(
                    RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);

            g2.setColor(AdminTheme.PANEL);

            g2.fillRoundRect(
                    0, 0,
                    getWidth() - 1,
                    getHeight() - 1,
                    18, 18);

            g2.setColor(AdminTheme.BORDER);

            g2.drawRoundRect(
                    0, 0,
                    getWidth() - 1,
                    getHeight() - 1,
                    18, 18);

            g2.dispose();
        }
    }

    // ============================
    // Responsive scrollable form
    // ============================

    private static final class FormPanel
            extends JPanel implements Scrollable {

        @Override
        public Dimension getPreferredScrollableViewportSize() {
            return getPreferredSize();
        }

        @Override
        public int getScrollableUnitIncrement(
                Rectangle visibleRect,
                int orientation,
                int direction) {

            return 18;
        }

        @Override
        public int getScrollableBlockIncrement(
                Rectangle visibleRect,
                int orientation,
                int direction) {

            return Math.max(
                    18, visibleRect.height - 18);
        }

        @Override
        public boolean getScrollableTracksViewportWidth() {
            return true;
        }

        @Override
        public boolean getScrollableTracksViewportHeight() {
            return false;
        }
    }
}
