
package View;

import java.awt.*;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.function.BiPredicate;
import java.util.function.Predicate;
import java.util.function.Supplier;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

import Model.Question;

/**
 * Displays and manages the question bank
 * for an authenticated administrator.
 */
public final class QuestionManagerDialog {

    private QuestionManagerDialog() { }

    public static void showQuestions(
            JFrame parent,
            Supplier<List<Question>> questionSupplier,
            Predicate<Component> onAdd,
            BiPredicate<Component, Question> onEdit,
            BiPredicate<Component, Question> onDelete) {

        JDialog dialog = new JDialog(
                parent, "Question Manager", true);

        dialog.setDefaultCloseOperation(
                JDialog.DISPOSE_ON_CLOSE);

        List<Question> questions = new ArrayList<>();

        DefaultListModel<Question> listModel =
                new DefaultListModel<>();

        JList<Question> questionList =
                new JList<>(listModel);

        questionList.setSelectionMode(
                ListSelectionModel.SINGLE_SELECTION);

        questionList.setCellRenderer(
                new QuestionRenderer());

        questionList.setFixedCellHeight(65);
        questionList.setBackground(AdminTheme.PANEL);

        questionList.setBorder(
                BorderFactory.createEmptyBorder(4, 4, 4, 4));

        // Root layout: header, statistics,
        // workspace and session footer.
        JPanel root = new JPanel(
                new BorderLayout(0, 14));

        root.setBackground(AdminTheme.BACKGROUND);

        root.setBorder(
                BorderFactory.createEmptyBorder(
                        18, 18, 14, 18));

        // Action buttons
        JButton addButton = new JButton("+ Add Question");
        JButton editButton = new JButton("Edit Question");
        JButton deleteButton = new JButton("Delete Question");
        JButton closeButton = new JButton("Close");

        AdminTheme.stylePrimaryButton(addButton);
        AdminTheme.stylePrimaryButton(editButton);
        AdminTheme.styleDangerButton(deleteButton);
        AdminTheme.styleSecondaryButton(closeButton);

        editButton.setEnabled(false);
        deleteButton.setEnabled(false);

        // ============================
        // Header
        // ============================

        JPanel heading = new JPanel(
                new BorderLayout(12, 0));

        heading.setOpaque(false);

        JPanel identity = new JPanel(
                new BorderLayout(12, 0));

        identity.setOpaque(false);

        URL logoUrl = QuestionManagerDialog.class
                .getResource(
                        "/View/Images/panda_app_icon.png");

        if (logoUrl != null) {

            Image logo = new ImageIcon(logoUrl)
                    .getImage()
                    .getScaledInstance(
                            54, 54, Image.SCALE_SMOOTH);

            identity.add(
                    new JLabel(new ImageIcon(logo)),
                    BorderLayout.WEST);
        }

        JPanel titles = new JPanel();

        titles.setOpaque(false);

        titles.setLayout(
                new BoxLayout(titles, BoxLayout.Y_AXIS));

        titles.add(label(
                "PANDA LUDO / ADMINISTRATION",
                AdminTheme.SMALL_FONT,
                AdminTheme.PRIMARY));

        titles.add(label(
                "Question Manager",
                AdminTheme.TITLE_FONT,
                AdminTheme.TEXT));

        titles.add(label(
                "Manage your course question bank",
                AdminTheme.SMALL_FONT,
                AdminTheme.TEXT));

        identity.add(titles, BorderLayout.CENTER);

        heading.add(identity, BorderLayout.CENTER);

        JPanel addArea = new JPanel(
                new FlowLayout(FlowLayout.RIGHT, 0, 8));

        addArea.setOpaque(false);
        addArea.add(addButton);

        heading.add(addArea, BorderLayout.EAST);

        // ============================
        // Statistics cards
        // ============================

        JLabel totalCount = counter(AdminTheme.TEXT);
        JLabel easyCount = counter(AdminTheme.EASY);
        JLabel mediumCount = counter(AdminTheme.MEDIUM);
        JLabel hardCount = counter(AdminTheme.HARD);

        JPanel stats = new JPanel(
                new GridLayout(1, 4, 10, 0));

        stats.setOpaque(false);

        stats.add(statCard(
                "Total Questions", totalCount));

        stats.add(statCard("Easy", easyCount));
        stats.add(statCard("Medium", mediumCount));
        stats.add(statCard("Hard", hardCount));

        JPanel top = new JPanel(
                new BorderLayout(0, 12));

        top.setOpaque(false);

        top.add(heading, BorderLayout.NORTH);
        top.add(stats, BorderLayout.CENTER);

        root.add(top, BorderLayout.NORTH);

        // ============================
        // Search and difficulty filter
        // ============================

        JTextField searchField = new JTextField();

        AdminTheme.styleField(searchField);

        searchField.setToolTipText(
                "Search by question ID or question text");

        JComboBox<String> difficultyFilter =
                new JComboBox<>(
                        new String[] {
                                "All difficulties",
                                "Easy",
                                "Medium",
                                "Hard"
                        });

        difficultyFilter.setBackground(AdminTheme.FIELD);
        difficultyFilter.setForeground(AdminTheme.TEXT);
        difficultyFilter.setFont(AdminTheme.BODY_FONT);

        JLabel shownCount = label(
                "0 questions shown",
                AdminTheme.SMALL_FONT,
                AdminTheme.TEXT);

        JPanel filters = new JPanel(
                new GridLayout(0, 1, 0, 5));

        filters.setOpaque(false);

        filters.add(label(
                "QUESTION BANK",
                AdminTheme.LABEL_FONT,
                AdminTheme.TEXT));

        filters.add(label(
                "Search by ID or text",
                AdminTheme.SMALL_FONT,
                AdminTheme.TEXT));

        filters.add(searchField);
        filters.add(difficultyFilter);
        filters.add(shownCount);

        // ============================
        // Left workspace
        // ============================

        JPanel sidebar = new RoundedCard();

        sidebar.setLayout(new BorderLayout(0, 10));

        sidebar.setBorder(
                BorderFactory.createEmptyBorder(
                        12, 12, 12, 12));

        sidebar.add(filters, BorderLayout.NORTH);

        JScrollPane listScroll = scroll(questionList);

        listScroll.setHorizontalScrollBarPolicy(
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);

        sidebar.add(listScroll, BorderLayout.CENTER);

        sidebar.setMinimumSize(
                new Dimension(220, 150));

        // ============================
        // Right workspace
        // ============================

        JEditorPane details = new JEditorPane(
                "text/html", "");

        details.setEditable(false);
        details.setBackground(AdminTheme.PANEL);

        details.setBorder(
                BorderFactory.createEmptyBorder(
                        6, 4, 6, 4));

        JScrollPane detailsScroll = scroll(details);

        detailsScroll.setHorizontalScrollBarPolicy(
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);

        JPanel detailCard = new RoundedCard();

        detailCard.setLayout(
                new BorderLayout(0, 8));

        detailCard.setBorder(
                BorderFactory.createEmptyBorder(
                        12, 14, 12, 14));

        detailCard.add(
                detailsScroll, BorderLayout.CENTER);

        JPanel actions = new JPanel(
                new FlowLayout(FlowLayout.RIGHT, 8, 4));

        actions.setOpaque(false);

        actions.add(editButton);
        actions.add(deleteButton);

        detailCard.add(actions, BorderLayout.SOUTH);

        detailCard.setMinimumSize(
                new Dimension(340, 150));

        // ============================
        // Split workspace
        // ============================

        JSplitPane split = new JSplitPane(
                JSplitPane.HORIZONTAL_SPLIT,
                sidebar,
                detailCard);

        split.setBorder(
                BorderFactory.createEmptyBorder());

        split.setBackground(AdminTheme.BACKGROUND);
        split.setDividerSize(12);
        split.setResizeWeight(0.30);
        split.setContinuousLayout(true);

        root.add(split, BorderLayout.CENTER);

        // ============================
        // Footer
        // ============================

        JPanel footer = new JPanel(
                new BorderLayout());

        footer.setOpaque(false);

        footer.add(label(
                "\u25CF  Administrator session active",
                AdminTheme.SMALL_FONT,
                AdminTheme.SUCCESS),
                BorderLayout.WEST);

        footer.add(closeButton, BorderLayout.EAST);

        root.add(footer, BorderLayout.SOUTH);

        // ============================
        // Question selection
        // ============================

        questionList.addListSelectionListener(e -> {

            if (e.getValueIsAdjusting()) {
                return;
            }

            Question selected =
                    questionList.getSelectedValue();

            editButton.setEnabled(selected != null);
            deleteButton.setEnabled(selected != null);

            details.setText(selected == null
                    ? emptyDetails(
                            "Select a question to view its details.")
                    : formatQuestion(selected));

            details.setCaretPosition(0);
        });

        // ============================
        // Search and filtering logic
        // ============================

        Runnable applyFilters = () -> {

            Question previous =
                    questionList.getSelectedValue();

            String previousId = previous == null
                    ? null
                    : previous.getQuestionId();

            String query = searchField.getText()
                    .strip()
                    .toLowerCase(Locale.ROOT);

            String level = String.valueOf(
                    difficultyFilter.getSelectedItem());

            questionList.clearSelection();
            listModel.clear();

            int matchingIndex = -1;

            for (Question question : questions) {

                boolean matchesLevel =
                        "All difficulties".equals(level)
                        || level.equalsIgnoreCase(
                                question.getDifficulty());

                String searchable =
                        (safe(question.getQuestionId())
                        + " "
                        + safe(question.getQuestionText()))
                        .toLowerCase(Locale.ROOT);

                if (matchesLevel
                        && searchable.contains(query)) {

                    if (Objects.equals(
                            previousId,
                            question.getQuestionId())) {

                        matchingIndex = listModel.size();
                    }

                    listModel.addElement(question);
                }
            }

            shownCount.setText(
                    listModel.size()
                    + " of "
                    + questions.size()
                    + " questions shown");

            if (!listModel.isEmpty()) {

                questionList.setSelectedIndex(
                        matchingIndex >= 0
                                ? matchingIndex : 0);

                questionList.ensureIndexIsVisible(
                        questionList.getSelectedIndex());

            } else {

                editButton.setEnabled(false);
                deleteButton.setEnabled(false);

                details.setText(
                        emptyDetails("No matching questions."));

                details.setCaretPosition(0);
            }
        };

        // ============================
        // Reload question bank
        // ============================

        Runnable refreshQuestions = () -> {

            List<Question> updated =
                    questionSupplier.get();

            questions.clear();
            questions.addAll(updated);

            totalCount.setText(
                    String.valueOf(questions.size()));

            easyCount.setText(
                    String.valueOf(
                            countLevel(questions, "Easy")));

            mediumCount.setText(
                    String.valueOf(
                            countLevel(questions, "Medium")));

            hardCount.setText(
                    String.valueOf(
                            countLevel(questions, "Hard")));

            dialog.setTitle(
                    "Question Manager - "
                    + questions.size()
                    + " Questions");

            applyFilters.run();
        };

        // Search updates automatically while typing.
        searchField.getDocument().addDocumentListener(
                new DocumentListener() {

                    @Override
                    public void insertUpdate(
                            DocumentEvent e) {

                        applyFilters.run();
                    }

                    @Override
                    public void removeUpdate(
                            DocumentEvent e) {

                        applyFilters.run();
                    }

                    @Override
                    public void changedUpdate(
                            DocumentEvent e) {

                        applyFilters.run();
                    }
                });

        difficultyFilter.addActionListener(
                e -> applyFilters.run());

        // ============================
        // Add question
        // ============================

        addButton.addActionListener(e -> {

            if (onAdd.test(dialog)) {

                refreshQuestions.run();

                searchField.setText("");
                difficultyFilter.setSelectedIndex(0);
            }
        });

        // ============================
        // Edit question
        // ============================

        editButton.addActionListener(e -> {

            Question selected =
                    questionList.getSelectedValue();

            if (selected != null
                    && onEdit.test(dialog, selected)) {

                refreshQuestions.run();
            }
        });

        // ============================
        // Delete question
        // ============================
		
		
		deleteButton.addActionListener(e -> {
		
		    Question selected =
		            questionList.getSelectedValue();
		
		    if (selected == null) {
		        return;
		    }
		
		    boolean confirmed =
		            AdminMessageDialog.confirmDelete(
		                    dialog,
		                    selected.getQuestionId(),
		                    selected.getQuestionText());
		
		    if (confirmed
		            && onDelete.test(dialog, selected)) {
		
		        refreshQuestions.run();
		    }
		});


        // Close administrator workspace.
        closeButton.addActionListener(
                e -> dialog.dispose());

        // ============================
        // Display dialog
        // ============================

        dialog.setContentPane(root);

        refreshQuestions.run();

        Rectangle usable = GraphicsEnvironment
                .getLocalGraphicsEnvironment()
                .getMaximumWindowBounds();

        dialog.setSize(
                Math.min(1100, usable.width - 20),
                Math.min(760, usable.height - 20));

        dialog.setLocationRelativeTo(parent);

        SwingUtilities.invokeLater(
                () -> split.setDividerLocation(0.32));

        dialog.setVisible(true);
    }

    // ============================
    // Statistics helper
    // ============================

    private static long countLevel(
            List<Question> questions,
            String level) {

        return questions.stream()
                .filter(q -> level.equalsIgnoreCase(
                        q.getDifficulty()))
                .count();
    }

    // ============================
    // UI helper methods
    // ============================

    private static JLabel label(
            String text,
            Font font,
            Color color) {

        JLabel label = new JLabel(text);

        label.setFont(font);
        label.setForeground(color);

        label.putClientProperty(
                "html.disable", Boolean.TRUE);

        return label;
    }

    private static JLabel counter(Color color) {

        return label(
                "0",
                AdminTheme.TITLE_FONT,
                color);
    }

    private static JPanel statCard(
            String title,
            JLabel count) {

        JPanel card = new RoundedCard();

        card.setLayout(new BorderLayout(0, 3));

        card.setBorder(
                BorderFactory.createEmptyBorder(
                        10, 14, 10, 14));

        card.add(label(
                title,
                AdminTheme.SMALL_FONT,
                AdminTheme.TEXT),
                BorderLayout.NORTH);

        card.add(count, BorderLayout.CENTER);

        return card;
    }

    private static JScrollPane scroll(
            Component content) {

        JScrollPane pane = new JScrollPane(content);

        pane.setBorder(
                BorderFactory.createEmptyBorder());

        pane.setBackground(AdminTheme.PANEL);

        pane.getViewport().setBackground(
                AdminTheme.PANEL);

        pane.getVerticalScrollBar()
                .setUnitIncrement(16);

        return pane;
    }

    private static Color levelColor(String level) {

        if ("Easy".equalsIgnoreCase(level)) {
            return AdminTheme.EASY;
        }

        if ("Medium".equalsIgnoreCase(level)) {
            return AdminTheme.MEDIUM;
        }

        if ("Hard".equalsIgnoreCase(level)) {
            return AdminTheme.HARD;
        }

        return AdminTheme.TEXT;
    }

    // ============================
    // Question card renderer
    // ============================

    private static final class QuestionRenderer
            implements ListCellRenderer<Question> {

        @Override
        public Component getListCellRendererComponent(
                JList<? extends Question> list,
                Question q,
                int index,
                boolean selected,
                boolean focused) {

            JPanel outer = new JPanel(
                    new BorderLayout());

            outer.setBackground(AdminTheme.PANEL);

            outer.setBorder(
                    BorderFactory.createEmptyBorder(
                            3, 2, 3, 2));

            JPanel card = new RoundedCard(
                    selected
                            ? AdminTheme.SELECTED
                            : AdminTheme.FIELD,
                    focused
                            ? AdminTheme.PRIMARY
                            : AdminTheme.BORDER);

            card.setLayout(
                    new BorderLayout(5, 3));

            card.setBorder(
                    BorderFactory.createEmptyBorder(
                            7, 10, 7, 10));

            JPanel line = new JPanel(
                    new BorderLayout(5, 0));

            line.setOpaque(false);

            line.add(label(
                    safe(q.getQuestionId()),
                    AdminTheme.LABEL_FONT,
                    AdminTheme.TEXT),
                    BorderLayout.WEST);

            line.add(label(
                    safe(q.getDifficulty()),
                    AdminTheme.LABEL_FONT,
                    levelColor(q.getDifficulty())),
                    BorderLayout.EAST);

            card.add(line, BorderLayout.NORTH);

            String snippet = safe(
                    q.getQuestionText())
                    .replaceAll("\\s+", " ");

            if (snippet.length() > 52) {

                snippet = snippet.substring(0, 49)
                        + "...";
            }

            card.add(label(
                    snippet,
                    AdminTheme.SMALL_FONT,
                    AdminTheme.TEXT),
                    BorderLayout.CENTER);

            outer.add(card, BorderLayout.CENTER);

            return outer;
        }
    }

    // ============================
    // Rounded panel component
    // ============================

    private static final class RoundedCard
            extends JPanel {

        private final Color fill;
        private final Color outline;

        RoundedCard() {

            this(
                    AdminTheme.PANEL,
                    AdminTheme.BORDER);
        }

        RoundedCard(Color fill, Color outline) {

            this.fill = fill;
            this.outline = outline;

            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {

            super.paintComponent(g);

            Graphics2D g2 =
                    (Graphics2D) g.create();

            g2.setRenderingHint(
                    RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);

            g2.setColor(fill);

            g2.fillRoundRect(
                    0, 0,
                    getWidth() - 1,
                    getHeight() - 1,
                    16, 16);

            g2.setColor(outline);

            g2.drawRoundRect(
                    0, 0,
                    getWidth() - 1,
                    getHeight() - 1,
                    16, 16);

            g2.dispose();
        }
    }

    // ============================
    // HTML helper methods
    // ============================

    private static String safe(String value) {

        return value == null ? "" : value;
    }

    // Escape question content before displaying HTML.
    private static String html(String value) {

        return safe(value)
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;")
                .replace("\r\n", "\n")
                .replace("\n", "<br>");
    }

    private static String hex(Color color) {

        return String.format(
                "#%06X",
                color.getRGB() & 0xFFFFFF);
    }

    private static String htmlStart() {

        return "<html><body style='"
                + "font-family:sans-serif;"
                + "font-size:12pt;"
                + "color:" + hex(AdminTheme.TEXT) + ";"
                + "background-color:"
                + hex(AdminTheme.PANEL)
                + ";'>";
    }

    private static String emptyDetails(String message) {

        return htmlStart()
                + "<p>"
                + html(message)
                + "</p></body></html>";
    }

    // ============================
    // Structured question details
    // ============================

    private static String formatQuestion(Question q) {

        StringBuilder out =
                new StringBuilder(htmlStart());

        // Question ID and difficulty
        out.append("<p style='font-size:10pt; color:")
                .append(hex(AdminTheme.PRIMARY))
                .append(";'><b>QUESTION ")
                .append(html(q.getQuestionId()))
                .append("</b> &nbsp; | &nbsp; ")
                .append("<b style='color:")
                .append(hex(levelColor(q.getDifficulty())))
                .append(";'>")
                .append(html(q.getDifficulty()))
                .append("</b></p>");

        // Question title
        out.append("<h2 style='font-size:16pt;'>")
                .append(html(q.getQuestionText()))
                .append("</h2>");

        out.append(
                "<p style='font-size:10pt;'>"
                + "<b>ANSWER OPTIONS</b></p>");

        // Individual answer cards
        for (int i = 0;
                i < q.getOptions().size();
                i++) {

            boolean correct =
                    i == q.getCorrectAnswerIndex();

            out.append(
                    "<table width='100%' "
                    + "cellpadding='10' "
                    + "cellspacing='0' border='0'>"
                    + "<tr><td bgcolor='")

                    .append(hex(correct
                            ? AdminTheme.SELECTED
                            : AdminTheme.FIELD))

                    .append("' style='border:1px solid ")

                    .append(hex(correct
                            ? AdminTheme.ACCENT
                            : AdminTheme.BORDER))

                    .append(";'>");

            if (correct) {

                out.append("<b style='color:")
                        .append(hex(AdminTheme.SUCCESS))
                        .append(";'>");
            }

            out.append(i + 1)
                    .append(". ")
                    .append(html(q.getOptions().get(i)));

            if (correct) {

                out.append(
                        " &nbsp; [Correct answer]</b>");
            }

            out.append("</td></tr></table>")
                    .append(
                            "<p style='margin-top:0;"
                            + "margin-bottom:4px;"
                            + "font-size:3pt;'>"
                            + "&nbsp;</p>");
        }

        // Explanation
        out.append("<p><b>EXPLANATION</b><br>")
                .append(html(q.getExplanation()))
                .append("</p>");

        // Topic and source
        out.append("<hr>")
                .append("<p style='font-size:10pt;'>")
                .append("<b>Topic:</b> ")
                .append(html(q.getTopic()))
                .append("<br><b>Source:</b> ")
                .append(html(q.getSource()))
                .append("</p>");

        return out.append("</body></html>")
                .toString();
    }
}
