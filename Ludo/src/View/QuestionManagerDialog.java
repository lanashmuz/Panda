package View;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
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
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.function.BiPredicate;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.function.Supplier;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.DefaultListModel;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JEditorPane;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTextField;
import javax.swing.ListCellRenderer;
import javax.swing.ListSelectionModel;
import javax.swing.ScrollPaneConstants;
import javax.swing.SwingUtilities;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

import Model.Question;

/**
 * Displays and manages the question bank
 * for an authenticated administrator.
 */
public final class QuestionManagerDialog {

    private static final Color NAVY = GameTheme.NAVY;
    private static final Color MUTED = GameTheme.MUTED;
    private static final Color BORDER = GameTheme.BORDER;
    private static final Color FIELD = new Color(0xF4F7FB);
    private static final Color SELECTED = new Color(0xE4EEFD);
    private static final Color EASY = new Color(0x176B43);
    private static final Color MEDIUM = new Color(0x815916);
    private static final Color HARD = new Color(0xAD3342);
    private static final Color CORRECT_BG = new Color(0xE3F4EB);

    private QuestionManagerDialog() { }

    public static void showQuestions(
            JFrame parent,
            Supplier<List<Question>> questionSupplier,
            Predicate<Component> onAdd,
            BiPredicate<Component, Question> onEdit,
            BiPredicate<Component, Question> onDelete) {

        JDialog dialog = new JDialog(
                parent, "Question Manager", true);

        AdminTheme.applyWindowIcon(dialog);
        dialog.setDefaultCloseOperation(
                JDialog.DISPOSE_ON_CLOSE);

        ManagerContent content = createContent(dialog, questionSupplier,
                onAdd, onEdit, onDelete,
                (owner, selected) -> AdminMessageDialog.confirmDelete(
                        owner, selected.getQuestionId(), selected.getQuestionText()),
                dialog::setTitle, dialog::dispose);
        dialog.setContentPane(TextSizeSupport.content(content.root()));

        Rectangle usable = GraphicsEnvironment.getLocalGraphicsEnvironment()
                .getMaximumWindowBounds();
        dialog.setSize(Math.min(1240, usable.width - 20),
                Math.min(880, usable.height - 20));
        dialog.setLocationRelativeTo(parent);
        SwingUtilities.invokeLater(() -> content.split().setDividerLocation(0.32));
        dialog.setVisible(true);
    }

    /** UI-only construction, separated from the modal window for layout testing. */
    record ManagerContent(JPanel root, JSplitPane split) { }

    static ManagerContent createContent(
            Component owner,
            Supplier<List<Question>> questionSupplier,
            Predicate<Component> onAdd,
            BiPredicate<Component, Question> onEdit,
            BiPredicate<Component, Question> onDelete,
            BiPredicate<Component, Question> confirmDelete,
            Consumer<String> setTitle,
            Runnable close) {

        List<Question> questions = new ArrayList<>();

        DefaultListModel<Question> listModel =
                new DefaultListModel<>();

        JList<Question> questionList =
                new JList<Question>(listModel) {
                    @Override public boolean getScrollableTracksViewportWidth() {
                        return true;
                    }
                };

        questionList.getAccessibleContext().setAccessibleName("Question bank");
        questionList.setSelectionMode(
                ListSelectionModel.SINGLE_SELECTION);

        questionList.setCellRenderer(
                new QuestionRenderer());

        questionList.setFixedCellHeight(66);
        questionList.setBackground(Color.WHITE);

        questionList.setBorder(
                BorderFactory.createEmptyBorder(4, 4, 4, 4));

        // Root layout: header, statistics,
        // workspace and session footer.
        JPanel root = new JPanel(new BorderLayout(0, 14)) {
            @Override protected void paintComponent(Graphics graphics) {
                Graphics2D g = (Graphics2D) graphics.create();
                GameTheme.configure(g);
                g.setPaint(new GradientPaint(0, 0, GameTheme.darkSurface(new Color(0xE9EFF6)),
                        getWidth(), getHeight(), GameTheme.darkSurface(GameTheme.BACKGROUND)));
                g.fillRect(0, 0, getWidth(), getHeight());
                g.dispose();
            }
        };

        root.setBackground(GameTheme.BACKGROUND);

        root.setBorder(
                BorderFactory.createEmptyBorder(
                        18, 18, 14, 18));

        // Action buttons
        JButton addButton = new ManagerButton("+ Add Question", GameTheme.BLUE);
        JButton editButton = new ManagerButton("Edit Question", GameTheme.BLUE);
        JButton deleteButton = new ManagerButton("Delete Question", GameTheme.RED);
        JButton closeButton = new ManagerButton("Close", null);

        editButton.setEnabled(false);
        deleteButton.setEnabled(false);

        // ============================
        // Header
        // ============================

        JPanel heading = new JPanel(new BorderLayout(12, 0)) {
            @Override protected void paintComponent(Graphics graphics) {
                Graphics2D g = (Graphics2D) graphics.create();
                GameTheme.configure(g);
                int w = getWidth(), h = getHeight();
                g.setPaint(new GradientPaint(0, 0, GameTheme.contrastColor(NAVY), w, h, GameTheme.contrastColor(GameTheme.NAVY_LIGHT)));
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
        heading.setOpaque(false);
        heading.setBorder(BorderFactory.createEmptyBorder(10, 16, 15, 16));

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
                "Question Manager",
                GameTheme.font(Font.BOLD, 26),
                Color.WHITE));

        titles.add(label(
                "Manage your course question bank",
                GameTheme.font(Font.PLAIN, 13),
                new Color(0xDDE9FA)));

        identity.add(titles, BorderLayout.CENTER);

        heading.add(identity, BorderLayout.CENTER);

        JPanel addArea = new JPanel(
                new FlowLayout(FlowLayout.RIGHT, 10, 8));

        addArea.setOpaque(false);
        addArea.add(addButton);
        JButton accessibility = new AccessibilityButton();
        accessibility.setPreferredSize(new Dimension(36, 36));
        addArea.add(accessibility);

        heading.add(addArea, BorderLayout.EAST);

        // ============================
        // Statistics cards
        // ============================

        JLabel totalCount = counter(NAVY);
        JLabel easyCount = counter(EASY);
        JLabel mediumCount = counter(MEDIUM);
        JLabel hardCount = counter(HARD);

        JPanel stats = new JPanel(
                new GridLayout(1, 4, 10, 0));

        stats.setOpaque(false);

        stats.add(statCard(
                "Total Questions", totalCount, GameTheme.BLUE));

        stats.add(statCard("Easy", easyCount, GameTheme.GREEN));
        stats.add(statCard("Medium", mediumCount, new Color(0xB77A13)));
        stats.add(statCard("Hard", hardCount, GameTheme.RED));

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

        searchField.setFont(GameTheme.font(Font.PLAIN, 14));
        searchField.setBackground(FIELD);
        searchField.setForeground(NAVY);
        searchField.setCaretColor(NAVY);
        searchField.setBorder(BorderFactory.createCompoundBorder(
                GameTheme.lineBorder(BORDER, 1, true),
                BorderFactory.createEmptyBorder(8, 10, 8, 10)));
        searchField.getAccessibleContext().setAccessibleName("Search by ID or text");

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

        difficultyFilter.setBackground(FIELD);
        difficultyFilter.setForeground(NAVY);
        difficultyFilter.setFont(GameTheme.font(Font.PLAIN, 14));

        JLabel shownCount = label(
                "0 questions shown",
                GameTheme.font(Font.PLAIN, 12),
                NAVY);

        JPanel filters = new JPanel();
        filters.setOpaque(false);
        filters.setLayout(new BoxLayout(filters, BoxLayout.Y_AXIS));
        filters.add(label("Question Bank", GameTheme.font(Font.BOLD, 18), NAVY));
        filters.add(Box.createVerticalStrut(12));
        JLabel searchLabel = label("Search by ID or text", GameTheme.font(Font.PLAIN, 12), MUTED);
        searchLabel.setLabelFor(searchField);
        filters.add(searchLabel);
        filters.add(Box.createVerticalStrut(4));
        searchField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        searchField.setAlignmentX(Component.LEFT_ALIGNMENT);
        filters.add(searchField);
        filters.add(Box.createVerticalStrut(8));
        difficultyFilter.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        difficultyFilter.setPreferredSize(new Dimension(200, 36));
        difficultyFilter.setAlignmentX(Component.LEFT_ALIGNMENT);
        difficultyFilter.getAccessibleContext().setAccessibleName("Difficulty filter");
        filters.add(difficultyFilter);
        filters.add(Box.createVerticalStrut(9));
        shownCount.setFont(GameTheme.font(Font.BOLD, 12));
        shownCount.setForeground(MUTED);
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
        details.setBackground(Color.WHITE);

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

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 6));

        actions.setOpaque(false);
        actions.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, BORDER));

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

        GameTheme.applyDarkBackground(split, GameTheme.BACKGROUND);
        split.setDividerSize(12);
        split.setResizeWeight(0.32);
        split.setContinuousLayout(true);

        root.add(split, BorderLayout.CENTER);

        // ============================
        // Footer
        // ============================

        JPanel footer = new JPanel(
                new BorderLayout());

        footer.setOpaque(false);

        JLabel sessionLabel = label(
                "\u25CF  Administrator session active",
                GameTheme.font(Font.PLAIN, 12), EASY);
        GameTheme.applyDarkForeground(sessionLabel, EASY);
        footer.add(sessionLabel, BorderLayout.WEST);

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
        // The details pane contains HTML colors, so rebuild it when the palette changes.
        if (owner instanceof javax.swing.RootPaneContainer window) {
            java.beans.PropertyChangeListener refreshDetails = e -> {
                Question selected = questionList.getSelectedValue();
                details.setText(selected == null
                        ? emptyDetails("Select a question to view its details.") : formatQuestion(selected));
                details.setCaretPosition(0);
            };
            window.getRootPane().addPropertyChangeListener(GameTheme.PALETTE_PROPERTY, refreshDetails);
            window.getRootPane().addPropertyChangeListener(TextSizeSupport.PROPERTY, refreshDetails);
        }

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

            setTitle.accept(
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

            if (onAdd.test(owner)) {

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
                    && onEdit.test(owner, selected)) {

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
		
		    boolean confirmed = confirmDelete.test(owner, selected);
		
		    if (confirmed
		            && onDelete.test(owner, selected)) {
		
		        refreshQuestions.run();
		    }
		});


        // Close administrator workspace.
        closeButton.addActionListener(
                e -> close.run());

        refreshQuestions.run();
        return new ManagerContent(root, split);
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
        GameTheme.applyForeground(label, color);
        label.setAlignmentX(Component.LEFT_ALIGNMENT);

        label.putClientProperty(
                "html.disable", Boolean.TRUE);

        return label;
    }

    private static JLabel counter(Color color) {

        return label(
                "0",
                GameTheme.font(Font.BOLD, 28),
                color);
    }

    private static JPanel statCard(
            String title,
            JLabel count,
            Color accent) {

        JPanel card = new RoundedCard() {
            @Override protected void paintComponent(Graphics graphics) {
                super.paintComponent(graphics);
                Graphics2D g = (Graphics2D) graphics.create();
                GameTheme.configure(g);
                g.setColor(GameTheme.displayColor(accent));
                g.fillRoundRect(12, 13, 5, Math.max(1, getHeight() - 26), 5, 5);
                g.dispose();
            }
        };

        card.setLayout(new BorderLayout(0, 3));

        card.setBorder(
                BorderFactory.createEmptyBorder(
                        10, 28, 10, 14));

        card.add(label(
                title,
                GameTheme.font(Font.BOLD, 13),
                MUTED),
                BorderLayout.NORTH);

        card.add(count, BorderLayout.CENTER);

        return card;
    }

    private static JScrollPane scroll(
            Component content) {

        JScrollPane pane = new JScrollPane(content);

        pane.setBorder(
                BorderFactory.createEmptyBorder());

        pane.setBackground(Color.WHITE);

        pane.getViewport().setBackground(
                Color.WHITE);

        pane.getVerticalScrollBar()
                .setUnitIncrement(16);

        return pane;
    }

    private static Color levelColor(String level) {

        if ("Easy".equalsIgnoreCase(level)) {
            return EASY;
        }

        if ("Medium".equalsIgnoreCase(level)) {
            return MEDIUM;
        }

        if ("Hard".equalsIgnoreCase(level)) {
            return HARD;
        }

        return NAVY;
    }

    private static Color levelFill(String level) {
        if ("Easy".equalsIgnoreCase(level)) return new Color(0xE3F4EB);
        if ("Medium".equalsIgnoreCase(level)) return new Color(0xFFF0CE);
        if ("Hard".equalsIgnoreCase(level)) return new Color(0xFBE6E8);
        return FIELD;
    }

    /** Keeps the regular Swing button actions and keyboard behavior. */
    private static final class ManagerButton extends JButton {
        private final Color base;
        ManagerButton(String text, Color base) {
            super(text);
            this.base = base;
            setFont(GameTheme.font(Font.BOLD, 14));
            setForeground(base == null ? NAVY : Color.WHITE);
            setBorder(BorderFactory.createEmptyBorder(10, 18, 10, 18));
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
            Color fill = base == null ? Color.WHITE : GameTheme.BLUE.equals(base)
                    ? GameTheme.actionColor(GameTheme.displayColor(base)) : GameTheme.displayColor(base);
            if (!isEnabled()) fill = new Color(0xE1E7EF);
            else if (getModel().isPressed()) fill = GameTheme.shade(fill, .85);
            else if (getModel().isRollover()) fill = GameTheme.shade(fill, .95);
            g.setColor(GameTheme.contrastColor(isEnabled() && base != null ? GameTheme.shade(GameTheme.displayColor(base), .78) : BORDER));
            g.fillRoundRect(1, 4, w - 2, h - 4, 12, 12);
            g.setColor(GameTheme.contrastColor(fill));
            g.fillRoundRect(1, 1, w - 2, h - 5, 12, 12);
            if (base == null) {
                g.setColor(GameTheme.contrastColor(BORDER));
                g.drawRoundRect(1, 1, w - 3, h - 6, 12, 12);
            }
            if (isFocusOwner()) {
                g.setColor(base == null ? GameTheme.displayColor(GameTheme.BLUE) : GameTheme.foregroundOn(fill, Color.WHITE));
                g.drawRoundRect(5, 5, w - 11, h - 13, 8, 8);
            }
            g.setColor(GameTheme.contrastColor(isEnabled() ? (base == null ? getForeground() : GameTheme.foregroundOn(fill, Color.WHITE)) : MUTED));
            g.setFont(getFont());
            FontMetrics fm = g.getFontMetrics();
            g.drawString(getText(), (w - fm.stringWidth(getText())) / 2,
                    (h - 4 - fm.getHeight()) / 2 + fm.getAscent());
            g.dispose();
        }
    }

    // ============================
    // Question card renderer
    // ============================

    private static final class QuestionRenderer extends JLabel
            implements ListCellRenderer<Question> {
        private Question question;
        private boolean selected;
        private boolean focused;

        @Override public Component getListCellRendererComponent(
                JList<? extends Question> list, Question q, int index,
                boolean selected, boolean focused) {
            this.question = q;
            this.selected = selected;
            this.focused = focused;
            putClientProperty("html.disable", Boolean.TRUE);
            setText(safe(q.getQuestionId()) + " " + safe(q.getDifficulty())
                    + " " + safe(q.getQuestionText()));
            setBackground(Color.WHITE);
            setOpaque(true);
            return this;
        }

        @Override protected void paintComponent(Graphics graphics) {
            if (question == null) return;
            Graphics2D g = (Graphics2D) graphics.create();
            GameTheme.configure(g);
            int w = getWidth(), h = getHeight();
            g.setColor(Color.WHITE);
            g.fillRect(0, 0, w, h);
            g.setColor(GameTheme.contrastColor(selected ? SELECTED : FIELD));
            g.fillRoundRect(2, 3, w - 5, h - 7, 12, 12);
            g.setColor(GameTheme.contrastColor(selected || focused ? GameTheme.displayColor(GameTheme.BLUE) : BORDER));
            g.drawRoundRect(2, 3, w - 6, h - 8, 12, 12);
            if (selected) {
                g.setColor(GameTheme.displayColor(GameTheme.BLUE));
                g.fillRoundRect(3, 9, 4, h - 19, 4, 4);
            }

            String level = safe(question.getDifficulty());
            g.setFont(GameTheme.designFont(Font.BOLD, 12));
            FontMetrics badgeMetrics = g.getFontMetrics(new Font(Font.SANS_SERIF, Font.BOLD, 12));
            int badgeWidth = Math.min(Math.max(1, w - 65),
                    badgeMetrics.stringWidth(level) + 18);
            int badgeX = w - badgeWidth - 13;
            g.setColor(GameTheme.displayColor(levelFill(level)));
            g.fillRoundRect(badgeX, 11, badgeWidth, 21, 8, 8);
            g.setColor(GameTheme.displayColor(levelColor(level)));
            g.setFont(TextSizeSupport.fitFont(g, g.getFont(), level, badgeWidth - 8, 20));
            drawClipped(g, level, badgeX + 4, 25, badgeWidth - 8);

            g.setFont(GameTheme.designFont(Font.BOLD, 14));
            g.setColor(GameTheme.contrastColor(NAVY));
            drawClipped(g, safe(question.getQuestionId()), 13, 26, badgeX - 22);

            g.setFont(GameTheme.designFont(Font.PLAIN, 13));
            g.setColor(GameTheme.contrastColor(NAVY));
            String snippet = safe(question.getQuestionText()).replaceAll("\\s+", " ");
            drawClipped(g, snippet, 13, 48, w - 27);
            g.dispose();
        }

        private static void drawClipped(Graphics2D g, String text, int x, int y, int maxWidth) {
            if (maxWidth <= 0) return;
            FontMetrics fm = g.getFontMetrics();
            if (fm.stringWidth(text) <= maxWidth) {
                g.drawString(text, x, y);
                return;
            }
            String ellipsis = "…";
            int end = text.length();
            while (end > 0 && fm.stringWidth(text.substring(0, end) + ellipsis) > maxWidth) {
                end = text.offsetByCodePoints(end, -1);
            }
            if (fm.stringWidth(ellipsis) <= maxWidth)
                g.drawString(text.substring(0, end) + ellipsis, x, y);
        }
    }

    // ============================
    // Rounded panel component
    // ============================

    private static class RoundedCard
            extends JPanel {

        private final Color fill;
        private final Color outline;

        RoundedCard() {

            this(
                    Color.WHITE,
                    BORDER);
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

            g2.setColor(GameTheme.contrastColor(fill));

            g2.fillRoundRect(
                    0, 0,
                    getWidth() - 1,
                    getHeight() - 1,
                    16, 16);

            g2.setColor(GameTheme.contrastColor(outline));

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
        color = GameTheme.displayColor(color);

        return String.format(
                "#%06X",
                color.getRGB() & 0xFFFFFF);
    }

    private static String htmlStart() {

        return "<html><body style='"
                + "font-family:sans-serif;"
                + "font-size:" + TextSizeSupport.textPixels(14) + "pt;"
                + "color:" + hex(NAVY) + ";"
                + "background-color:"
                + hex(Color.WHITE)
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
        out.append("<p style='font-size:" + TextSizeSupport.textPixels(12) + "pt; color:")
                .append(hex(GameTheme.BLUE))
                .append(";'><b>QUESTION ")
                .append(html(q.getQuestionId()))
                .append("</b> &nbsp; | &nbsp; ")
                .append("<b style='color:")
                .append(hex(levelColor(q.getDifficulty())))
                .append(";'>")
                .append(html(q.getDifficulty()))
                .append("</b></p>");

        // Question title
        out.append("<h2 style='font-size:" + TextSizeSupport.textPixels(19) + "pt; margin-top:5px; margin-bottom:8px;'>")
                .append(html(q.getQuestionText()))
                .append("</h2>");

        out.append(
                "<p style='font-size:" + TextSizeSupport.textPixels(12) + "pt; margin-top:4px; margin-bottom:4px;'>"
                + "<b>ANSWER OPTIONS</b></p>");

        // Individual answer cards
        for (int i = 0;
                i < q.getOptions().size();
                i++) {

            boolean correct =
                    i == q.getCorrectAnswerIndex();

            out.append(
                    "<table width='100%' "
                    + "cellpadding='8' "
                    + "cellspacing='0' border='0'>"
                    + "<tr><td bgcolor='")

                    .append(hex(correct
                            ? CORRECT_BG
                            : FIELD))

                    .append("' style='border:1px solid ")

                    .append(hex(correct
                            ? EASY
                            : BORDER))

                    .append(";'>");

            if (correct) {

                out.append("<b style='color:")
                        .append(hex(EASY))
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
                            + "margin-bottom:2px;"
                            + "font-size:" + TextSizeSupport.textPixels(3) + "pt;'>"
                            + "&nbsp;</p>");
        }

        // Explanation
        out.append("<p style='font-size:" + TextSizeSupport.textPixels(12) + "pt; margin-top:8px; margin-bottom:4px;'><b>EXPLANATION</b></p>")
                .append("<table width='100%' cellpadding='10' cellspacing='0' border='0'><tr><td bgcolor='#F1F5FA'>")
                .append(html(q.getExplanation()))
                .append("</td></tr></table>");

        // Topic and source
        out.append("<hr>")
                .append("<p style='font-size:" + TextSizeSupport.textPixels(12) + "pt;'>")
                .append("<b>Topic:</b> ")
                .append(html(q.getTopic()))
                .append("<br><b>Source:</b> ")
                .append(html(q.getSource()))
                .append("</p>");

        return out.append("</body></html>")
                .toString();
    }
}
