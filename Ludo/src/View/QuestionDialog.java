package View;

import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.net.URL;
import java.util.Locale;
import java.util.function.IntConsumer;

import javax.swing.*;

import Model.Question;

public class QuestionDialog extends JDialog {

    private static final long serialVersionUID = 1L;

    private static final Color NAVY = new Color(26, 51, 93);
    private static final Color BLUE = new Color(38, 113, 209);
    private static final Color MUTED = new Color(100, 118, 143);
    private static final Color GREEN = new Color(24, 119, 73);
    private static final Color RED = new Color(183, 49, 67);

    private static final int CONTENT_WIDTH = 680;

    private final QuestionPanel questionPanel;
    private IntConsumer onAnswerSelected;

    public QuestionDialog(Window owner, Question question) {
        this(owner, question, null);
    }

    public QuestionDialog(
            Window owner,
            Question question,
            String playerName) {

        super(owner,
                "Panda Ludo - Question",
                Dialog.ModalityType.APPLICATION_MODAL);

        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);

        questionPanel = new QuestionPanel(
                question,
                playerName,
                index -> {
                    if (onAnswerSelected != null) {
                        onAnswerSelected.accept(index);
                    } else {
                        showAnswerFeedback(
                                question.isCorrectAnswer(index),
                                question.getCorrectAnswerIndex());
                    }
                });

        questionPanel.continueButton.addActionListener(e -> {
            if (getSelectedAnswerIndex() != -1) {
                setVisible(false);
            }
        });

        setContentPane(questionPanel);
        getRootPane().setDefaultButton(null);

        // Start with focus on the background, not on an answer.
        setFocusTraversalPolicy(new LayoutFocusTraversalPolicy() {
            @Override
            public Component getDefaultComponent(Container container) {
                return questionPanel;
            }
        });

        addWindowListener(new WindowAdapter() {

            @Override
            public void windowOpened(WindowEvent e) {
                questionPanel.requestFocusInWindow();
            }

            @Override
            public void windowClosing(WindowEvent e) {

                if (getSelectedAnswerIndex() != -1) {
                    setVisible(false);
                } else {
                    ExitConfirmation.showWarning(
                            QuestionDialog.this,
                            "Answer Required",
                            "Choose an answer before continuing the game.");
                }
            }
        });

        URL icon = getClass().getResource(
                "/View/Images/panda_app_icon.png");

        if (icon != null) {
            setIconImage(new ImageIcon(icon).getImage());
        }

        pack();

        Rectangle screen = GraphicsEnvironment
                .getLocalGraphicsEnvironment()
                .getMaximumWindowBounds();

        int width = Math.min(
                Math.max(780, getWidth()),
                screen.width - 32);

        int height = Math.min(
                getHeight(),
                screen.height - 40);

        setSize(width, height);

        setMinimumSize(new Dimension(
                Math.min(760, width),
                Math.min(520, height)));

        setLocationRelativeTo(owner);
    }

    public void setOnAnswerSelected(IntConsumer onAnswerSelected) {
        this.onAnswerSelected = onAnswerSelected;
    }

    public int getSelectedAnswerIndex() {
        return questionPanel.selectedAnswerIndex;
    }

    public void showAnswerFeedback(
            boolean correct,
            int correctAnswerIndex) {

        questionPanel.showResult(correct, correctAnswerIndex);

        // Keep the new feedback visible without unnecessarily
        // shrinking the question.
        int maxHeight = GraphicsEnvironment
                .getLocalGraphicsEnvironment()
                .getMaximumWindowBounds().height - 40;

        int desiredHeight = Math.min(
                getPreferredSize().height, maxHeight);

        if (desiredHeight > getHeight()) {
            setSize(getWidth(), desiredHeight);
            setLocationRelativeTo(getOwner());
        }
    }

    private static JLabel label(
            String text,
            int size,
            int style,
            Color color) {

        JLabel label = new JLabel(text);

        label.setFont(new Font(
                Font.SANS_SERIF, style, size));

        label.setForeground(color);

        return label;
    }

    private static String html(String text, int width) {

        String safe = text
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\n", "<br>");

        return "<html><div style='width:"
                + width
                + "px;'>"
                + safe
                + "</div></html>";
    }

    private static Color difficultyColor(String difficulty) {

        return switch (difficulty.trim().toLowerCase(Locale.ROOT)) {
            case "easy" -> GREEN;
            case "medium" -> new Color(163, 111, 23);
            case "hard" -> RED;
            default -> BLUE;
        };
    }

    private static final class QuestionPanel extends JPanel {

        private static final long serialVersionUID = 1L;

        private final AnswerButton[] answerButtons;

        private final JLabel feedback = label(
                "Choose your answer",
                17,
                Font.BOLD,
                NAVY);

        private final JLabel detail = label(
                "Click once to submit your choice.",
                13,
                Font.PLAIN,
                MUTED);

        private final JButton continueButton = new ContinueButton();

        private final RoundedPanel explanationCard = new RoundedPanel(
                new Color(239, 246, 254),
                new Color(239, 246, 254),
                14);

        private final JTextArea explanationText = new JTextArea();

        private int selectedAnswerIndex = -1;

        QuestionPanel(
                Question question,
                String playerName,
                IntConsumer onAnswer) {

            super(new BorderLayout(0, 14));

            setBackground(new Color(239, 246, 254));

            setBorder(BorderFactory.createEmptyBorder(
                    16, 24, 16, 24));

            setFocusable(true);

            // Header
            RoundedPanel header = new RoundedPanel(
                    NAVY,
                    new Color(41, 103, 183),
                    26);

            header.setLayout(new BorderLayout(18, 0));

            header.setBorder(BorderFactory.createEmptyBorder(
                    14, 22, 16, 22));

            JPanel titles = new JPanel();

            titles.setLayout(
                    new BoxLayout(titles, BoxLayout.Y_AXIS));

            titles.setOpaque(false);

            titles.add(label(
                    "PANDA QUIZ",
                    11,
                    Font.BOLD,
                    new Color(192, 220, 255)));

            titles.add(Box.createVerticalStrut(6));

            titles.add(label(
                    "Question time",
                    25,
                    Font.BOLD,
                    Color.WHITE));

            titles.add(Box.createVerticalStrut(5));

            titles.add(label(
                    playerName == null || playerName.isBlank()
                            ? "Take a moment, then choose your answer."
                            : playerName + ", it's your turn!",
                    14,
                    Font.PLAIN,
                    new Color(224, 237, 255)));

            header.add(titles, BorderLayout.CENTER);

            // Difficulty badge
            RoundedPanel difficulty = new RoundedPanel(
                    Color.WHITE,
                    new Color(240, 247, 255),
                    18);

            difficulty.setLayout(new GridBagLayout());

            difficulty.setBorder(
                    BorderFactory.createEmptyBorder(
                            10, 15, 10, 15));

            difficulty.add(label(
                    question.getDifficulty().toUpperCase(Locale.ROOT),
                    12,
                    Font.BOLD,
                    difficultyColor(question.getDifficulty())));

            JPanel badgeHolder = new JPanel(new GridBagLayout());

            badgeHolder.setOpaque(false);
            badgeHolder.add(difficulty);

            header.add(badgeHolder, BorderLayout.EAST);
            add(header, BorderLayout.NORTH);

            // Question card
            RoundedPanel questionCard = new RoundedPanel(
                    Color.WHITE, Color.WHITE, 24);

            questionCard.setLayout(new BorderLayout(0, 10));

            questionCard.setBorder(
                    BorderFactory.createEmptyBorder(
                            18, 22, 22, 22));

            questionCard.add(
                    label(
                            "YOUR CHALLENGE",
                            11,
                            Font.BOLD,
                            MUTED),
                    BorderLayout.NORTH);

            questionCard.add(
                    label(
                            html(question.getQuestionText(), 470),
                            21,
                            Font.BOLD,
                            NAVY),
                    BorderLayout.CENTER);

            // Answer cards
            JPanel answers = new JPanel(
                    new GridLayout(
                            question.getOptions().size(),
                            1,
                            0,
                            10));

            answers.setOpaque(false);

            answerButtons =
                    new AnswerButton[question.getOptions().size()];

            int rowHeight = 76;

            for (int i = 0; i < answerButtons.length; i++) {

                final int index = i;

                AnswerButton button = new AnswerButton(
                        i,
                        question.getOptions().get(i));

                button.setName("question.answer." + i);

                button.addActionListener(e -> {

                    if (selectedAnswerIndex != -1) {
                        return;
                    }

                    selectedAnswerIndex = index;

                    for (int j = 0; j < answerButtons.length; j++) {

                        answerButtons[j].setSelected(j == index);
                        answerButtons[j].setEnabled(false);

                        answerButtons[j].setCursor(
                                Cursor.getDefaultCursor());
                    }

                    onAnswer.accept(index);
                });

                answerButtons[i] = button;
                answers.add(button);

                rowHeight = Math.max(
                        rowHeight,
                        button.getPreferredSize().height);
            }

            answers.setPreferredSize(new Dimension(
                    CONTENT_WIDTH,
                    rowHeight * answerButtons.length
                            + 10 * (answerButtons.length - 1)));

            JPanel body = new QuestionBody();

            body.setOpaque(false);
            body.add(questionCard, BorderLayout.NORTH);
            body.add(answers, BorderLayout.CENTER);

            JScrollPane scroll = new JScrollPane(body);

            scroll.setOpaque(false);
            scroll.getViewport().setOpaque(false);

            scroll.setBorder(
                    BorderFactory.createEmptyBorder(2, 2, 4, 2));

            scroll.setHorizontalScrollBarPolicy(
                    ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);

            scroll.getVerticalScrollBar().setUnitIncrement(18);

            scroll.setPreferredSize(new Dimension(
                    CONTENT_WIDTH + 4,
                    body.getPreferredSize().height + 6));

            add(scroll, BorderLayout.CENTER);

            // Feedback remains visible while longer content can scroll.
            RoundedPanel footer = new RoundedPanel(
                    Color.WHITE, Color.WHITE, 22);

            footer.setLayout(new BorderLayout(0, 10));

            footer.setBorder(
                    BorderFactory.createEmptyBorder(12, 18, 14, 18));

            JPanel feedbackRow = new JPanel(new BorderLayout(14, 0));
            feedbackRow.setOpaque(false);

            JPanel status = new JPanel(new GridLayout(0, 1, 0, 5));
            status.setOpaque(false);

            feedback.setName("question.feedback");

            status.add(feedback);
            status.add(detail);

            feedbackRow.add(status, BorderLayout.CENTER);

            // Continue button is available only after submission.
            continueButton.setName("question.continue");
            continueButton.setEnabled(false);
            continueButton.setVisible(false);

            feedbackRow.add(continueButton, BorderLayout.EAST);

            footer.add(feedbackRow, BorderLayout.NORTH);

            // Show the educational explanation only after submission.
            explanationCard.setLayout(new BorderLayout(0, 6));

            explanationCard.setBorder(
                    BorderFactory.createEmptyBorder(10, 12, 10, 12));

            JLabel explanationTitle = label(
                    "Explanation", 13, Font.BOLD, NAVY);

            explanationCard.add(
                    explanationTitle, BorderLayout.NORTH);

            String explanation = question.getExplanation();

            explanationText.setText(
                    explanation == null || explanation.isBlank()
                            ? "No explanation is available for this question."
                            : explanation);

            explanationText.setName("question.explanation");

            explanationText.getAccessibleContext()
                    .setAccessibleName("Answer explanation");

            explanationText.setFont(
                    new Font(Font.SANS_SERIF, Font.PLAIN, 14));

            explanationText.setForeground(NAVY);
            explanationText.setEditable(false);
            explanationText.setLineWrap(true);
            explanationText.setWrapStyleWord(true);
            explanationText.setOpaque(false);
            explanationText.setCaretPosition(0);

            JScrollPane explanationScroll =
                    new JScrollPane(explanationText);

            explanationScroll.setOpaque(false);
            explanationScroll.getViewport().setOpaque(false);

            explanationScroll.setBorder(
                    BorderFactory.createEmptyBorder());

            explanationScroll.setHorizontalScrollBarPolicy(
                    ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);

            explanationScroll.setVerticalScrollBarPolicy(
                    ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED);

            explanationScroll.setPreferredSize(
                    new Dimension(0, 54));

            explanationCard.add(
                    explanationScroll, BorderLayout.CENTER);

            explanationCard.setVisible(false);

            footer.add(explanationCard, BorderLayout.SOUTH);

            add(footer, BorderLayout.SOUTH);
        }

        void showResult(boolean correct, int correctIndex) {

            if (selectedAnswerIndex < 0
                    || correctIndex < 0
                    || correctIndex >= answerButtons.length) {

                throw new IllegalStateException(
                        "An answer must be selected before displaying feedback.");
            }

            for (int i = 0; i < answerButtons.length; i++) {

                answerButtons[i].showResult(
                        i == correctIndex,
                        i == selectedAnswerIndex);
            }

            feedback.setText(
                    correct ? "Correct answer!" : "Incorrect answer");

            feedback.setForeground(correct ? GREEN : RED);

            detail.setText(
                    "Correct answer: " + (char) ('A' + correctIndex));

            explanationCard.setVisible(true);

            continueButton.setEnabled(true);
            continueButton.setVisible(true);

            revalidate();
            repaint();

            SwingUtilities.invokeLater(() -> {

                AnswerButton correctButton =
                        answerButtons[correctIndex];

                correctButton.scrollRectToVisible(
                        new Rectangle(
                                0,
                                0,
                                correctButton.getWidth(),
                                correctButton.getHeight()));

                continueButton.requestFocusInWindow();
            });
        }
    }

    private static final class ContinueButton extends JButton {

        private static final long serialVersionUID = 1L;

        ContinueButton() {

            super("Continue to Game");

            setFont(new Font(Font.SANS_SERIF, Font.BOLD, 14));
            setForeground(Color.WHITE);
            setPreferredSize(new Dimension(184, 44));

            setOpaque(false);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setRolloverEnabled(true);

            setCursor(
                    Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        }

        @Override
        protected void paintComponent(Graphics graphics) {

            Graphics2D g = (Graphics2D) graphics.create();

            g.setRenderingHint(
                    RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);

            Color top = getModel().isPressed()
                    ? BLUE
                    : new Color(62, 153, 236);

            Color bottom = getModel().isRollover()
                    ? new Color(27, 103, 193)
                    : new Color(20, 99, 188);

            g.setPaint(new GradientPaint(
                    0, 0, top,
                    0, getHeight(), bottom));

            g.fillRoundRect(
                    0,
                    0,
                    getWidth() - 1,
                    getHeight() - 1,
                    16,
                    16);

            if (hasFocus()) {

                g.setColor(Color.WHITE);

                g.drawRoundRect(
                        4,
                        4,
                        getWidth() - 9,
                        getHeight() - 9,
                        12,
                        12);
            }

            g.dispose();

            super.paintComponent(graphics);
        }
    }

    private static final class QuestionBody
            extends JPanel implements Scrollable {

        private static final long serialVersionUID = 1L;

        QuestionBody() {
            super(new BorderLayout(0, 16));
        }

        @Override
        public Dimension getPreferredScrollableViewportSize() {
            return getPreferredSize();
        }

        @Override
        public int getScrollableUnitIncrement(
                Rectangle visible,
                int orientation,
                int direction) {

            return 18;
        }

        @Override
        public int getScrollableBlockIncrement(
                Rectangle visible,
                int orientation,
                int direction) {

            return Math.max(18, visible.height - 18);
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

    private static final class RoundedPanel extends JPanel {

        private static final long serialVersionUID = 1L;

        private final Color top;
        private final Color bottom;
        private final int radius;

        RoundedPanel(Color top, Color bottom, int radius) {

            this.top = top;
            this.bottom = bottom;
            this.radius = radius;

            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics graphics) {

            Graphics2D g = (Graphics2D) graphics.create();

            g.setRenderingHint(
                    RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);

            g.setColor(new Color(30, 65, 110, 12));

            g.fillRoundRect(
                    1,
                    4,
                    getWidth() - 2,
                    getHeight() - 4,
                    radius,
                    radius);

            g.setPaint(new GradientPaint(
                    0, 0, top,
                    0, getHeight(), bottom));

            g.fillRoundRect(
                    0,
                    0,
                    getWidth() - 1,
                    getHeight() - 4,
                    radius,
                    radius);

            g.dispose();
        }
    }

    private static final class AnswerButton extends JButton {

        private static final long serialVersionUID = 1L;

        private final JLabel letter;
        private final JLabel answer;
        private final JLabel resultLabel;

        private int result;

        AnswerButton(int index, String text) {

            setLayout(new BorderLayout(12, 0));

            setBorder(
                    BorderFactory.createEmptyBorder(
                            12, 16, 15, 16));

            setOpaque(false);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setRolloverEnabled(true);
            setSelected(false);

            setCursor(
                    Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

            letter = label(
                    String.valueOf((char) ('A' + index)),
                    16,
                    Font.BOLD,
                    BLUE);

            letter.setHorizontalAlignment(SwingConstants.CENTER);

            letter.setPreferredSize(new Dimension(38, 38));

            answer = label(
                    html(text, 340),
                    16,
                    Font.BOLD,
                    NAVY);

            int answerHeight = answer.getPreferredSize().height;

            answer.setFont(
                    new Font(Font.SANS_SERIF, Font.PLAIN, 16));

            setPreferredSize(new Dimension(
                    CONTENT_WIDTH,
                    Math.max(76, answerHeight + 27)));

            resultLabel = label(
                    "",
                    11,
                    Font.BOLD,
                    NAVY);

            resultLabel.setPreferredSize(
                    new Dimension(112, 30));

            resultLabel.setBorder(
                    BorderFactory.createEmptyBorder(0, 0, 0, 29));

            resultLabel.setHorizontalAlignment(SwingConstants.RIGHT);

            add(letter, BorderLayout.WEST);
            add(answer, BorderLayout.CENTER);
            add(resultLabel, BorderLayout.EAST);

            getAccessibleContext().setAccessibleName(
                    (char) ('A' + index) + ". " + text);
        }

        void showResult(
                boolean correctAnswer,
                boolean chosenAnswer) {

            result = correctAnswer ? 1 : chosenAnswer ? -1 : 0;

            Color color = result > 0
                    ? GREEN
                    : result < 0 ? RED : MUTED;

            resultLabel.setText(
                    result > 0
                            ? "CORRECT"
                            : result < 0 ? "INCORRECT" : "");

            resultLabel.setForeground(color);
            letter.setForeground(color);

            answer.setForeground(
                    result == 0 ? MUTED : color);

            answer.setFont(new Font(
                    Font.SANS_SERIF,
                    correctAnswer || chosenAnswer
                            ? Font.BOLD
                            : Font.PLAIN,
                    16));

            getAccessibleContext().setAccessibleDescription(
                    (chosenAnswer ? "Your answer. " : "")
                            + resultLabel.getText());

            revalidate();
            repaint();
        }

        @Override
        protected void paintComponent(Graphics graphics) {

            Graphics2D g = (Graphics2D) graphics.create();

            g.setRenderingHint(
                    RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);

            boolean hover =
                    isEnabled() && getModel().isRollover();

            Color border = result > 0 ? GREEN
                    : result < 0 ? RED
                    : hover ? BLUE
                    : new Color(213, 226, 242);

            Color fill = result > 0 ? new Color(235, 249, 240)
                    : result < 0 ? new Color(255, 239, 242)
                    : hover ? new Color(248, 251, 255)
                    : Color.WHITE;

            g.setColor(new Color(30, 65, 110, 10));

            g.fillRoundRect(
                    1, 4,
                    getWidth() - 3,
                    getHeight() - 4,
                    22, 22);

            g.setColor(fill);

            g.fillRoundRect(
                    1, 1,
                    getWidth() - 3,
                    getHeight() - 6,
                    22, 22);

            g.setColor(border);

            g.setStroke(new BasicStroke(
                    result != 0 ? 2.4f : hover ? 1.8f : 1.2f));

            g.drawRoundRect(
                    1, 1,
                    getWidth() - 3,
                    getHeight() - 6,
                    22, 22);

            g.setColor(
                    result > 0 ? new Color(211, 239, 220)
                            : result < 0 ? new Color(250, 218, 225)
                            : new Color(234, 242, 252));

            g.fillRoundRect(
                    16,
                    (getHeight() - 38) / 2,
                    38,
                    38,
                    14,
                    14);

            int x = getWidth() - 30;
            int y = getHeight() / 2 - 2;

            g.setColor(
                    result == 0
                            ? new Color(190, 205, 223)
                            : border);

            g.setStroke(new BasicStroke(1.6f));

            if (result == 0) {

                g.drawOval(x - 8, y - 8, 16, 16);

            } else {

                g.fillOval(x - 9, y - 9, 18, 18);

                g.setColor(Color.WHITE);

                g.setStroke(new BasicStroke(
                        1.8f,
                        BasicStroke.CAP_ROUND,
                        BasicStroke.JOIN_ROUND));

                if (result > 0) {

                    g.drawLine(x - 4, y, x - 1, y + 3);
                    g.drawLine(x - 1, y + 3, x + 5, y - 4);

                } else {

                    g.drawLine(x - 3, y - 3, x + 3, y + 3);
                    g.drawLine(x - 3, y + 3, x + 3, y - 3);
                }
            }

            // Keyboard focus is shown separately from answer selection.
            if (isEnabled() && hasFocus()) {

                g.setColor(BLUE);

                g.setStroke(new BasicStroke(
                        1,
                        BasicStroke.CAP_BUTT,
                        BasicStroke.JOIN_ROUND,
                        1,
                        new float[] { 3, 3 },
                        0));

                g.drawRoundRect(
                        5, 5,
                        getWidth() - 11,
                        getHeight() - 14,
                        18, 18);
            }

            g.dispose();
        }
    }
}