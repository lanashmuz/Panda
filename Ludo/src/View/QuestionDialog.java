package View;

import java.awt.*;
import java.awt.font.FontRenderContext;
import java.awt.font.LineBreakMeasurer;
import java.awt.font.TextAttribute;
import java.awt.font.TextLayout;
import java.text.AttributedString;
import java.util.ArrayList;
import java.util.List;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.net.URL;
import java.util.Locale;
import java.util.function.IntConsumer;

import javax.swing.*;

import Model.Question;

public class QuestionDialog extends JDialog {

    private static final long serialVersionUID = 1L;

    private static final int CONTENT_WIDTH = 710;
    private static final Color CORRECT_FILL = new Color(0xE6F4EA);
    private static final Color INCORRECT_FILL = new Color(0xFCE9EC);
    private static final Font QUESTION_FONT = GameTheme.font(Font.BOLD, 22);
    private static final Font ANSWER_FONT = GameTheme.font(Font.PLAIN, 16);
    private static final Font ANSWER_BOLD = GameTheme.font(Font.BOLD, 16);
    private static final FontRenderContext TEXT_CONTEXT = new FontRenderContext(null, true, true);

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

    private static JLabel label(String text, int size, int style, Color color) {
        JLabel label = new JLabel(text);
        label.setFont(GameTheme.font(style, size));
        label.setForeground(color);
        return label;
    }

    private static Color difficultyColor(String difficulty) {
        return switch (difficulty.trim().toLowerCase(Locale.ROOT)) {
            case "easy" -> GameTheme.GREEN;
            case "medium" -> GameTheme.YELLOW;
            case "hard" -> GameTheme.RED;
            default -> GameTheme.BLUE;
        };
    }

    /** Wraps text based on the actual available width, including long words and line breaks. */
    private static List<TextLayout> wrap(String text, Font font, int width) {
        List<TextLayout> lines = new ArrayList<>();
        String safe = text == null ? "" : text.replace(String.valueOf((char) 13), "");
        for (String line : safe.split(String.valueOf((char) 10), -1)) {
            if (line.isEmpty()) {
                lines.add(new TextLayout(" ", font, TEXT_CONTEXT));
                continue;
            }
            AttributedString attributed = new AttributedString(line);
            attributed.addAttribute(TextAttribute.FONT, font);
            LineBreakMeasurer measurer = new LineBreakMeasurer(attributed.getIterator(), TEXT_CONTEXT);
            while (measurer.getPosition() < line.length()) {
                TextLayout layout = measurer.nextLayout(Math.max(12, width));
                lines.add(layout);
            }
        }
        return lines;
    }

    private static int linesHeight(List<TextLayout> lines) {
        float height = 0;
        for (TextLayout line : lines) height += line.getAscent() + line.getDescent() + line.getLeading() + 3;
        return (int) Math.ceil(height);
    }

    private static void drawLines(Graphics2D g, List<TextLayout> lines, int x, int y) {
        g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
        float top = y;
        for (TextLayout line : lines) {
            top += line.getAscent();
            line.draw(g, x, top);
            top += line.getDescent() + line.getLeading() + 3;
        }
    }

    private static void drawCentered(Graphics2D g, String text, Rectangle bounds, Font font) {
        g.setFont(font);
        FontMetrics fm = g.getFontMetrics();
        g.drawString(text, bounds.x + (bounds.width - fm.stringWidth(text)) / 2,
                bounds.y + (bounds.height + fm.getAscent() - fm.getDescent()) / 2);
    }

    /** Package-private to allow independent, headless checks of the real Swing content. */
    static final class QuestionPanel extends JPanel {
        private static final long serialVersionUID = 1L;
        private final AnswerButton[] answerButtons;
        private final JLabel feedback = label("Choose one answer", 17, Font.BOLD, GameTheme.TEXT);
        private final JLabel detail = label("Your first selection is final.", 13, Font.PLAIN, GameTheme.MUTED);
        private final JButton continueButton = new ContinueButton();
        private final Card footer = new Card(Color.WHITE);
        private final Card explanationCard = new Card(new Color(0xF0F4F8));
        private final JTextArea explanationText = new JTextArea();
        private int selectedAnswerIndex = -1;

        QuestionPanel(Question question, String playerName, IntConsumer onAnswer) {
            super(new BorderLayout(0, 10));
            setBackground(GameTheme.BACKGROUND);
            setBorder(BorderFactory.createEmptyBorder(15, 18, 15, 18));
            setFocusable(true);

            add(new QuizHeader(question.getDifficulty(), playerName), BorderLayout.NORTH);
            answerButtons = new AnswerButton[question.getOptions().size()];
            for (int i = 0; i < answerButtons.length; i++) {
                final int index = i;
                AnswerButton button = new AnswerButton(index, question.getOptions().get(index));
                button.setName("question.answer." + index);
                button.addActionListener(e -> {
                    if (selectedAnswerIndex != -1) return;
                    selectedAnswerIndex = index;
                    for (int j = 0; j < answerButtons.length; j++) {
                        answerButtons[j].setSelected(j == selectedAnswerIndex);
                        answerButtons[j].setEnabled(false);
                        answerButtons[j].setCursor(Cursor.getDefaultCursor());
                    }
                    onAnswer.accept(index);
                });
                answerButtons[i] = button;
            }

            QuestionBody body = new QuestionBody(question.getQuestionText(), answerButtons);
            JScrollPane scroll = new JScrollPane(body);
            scroll.setOpaque(false);
            scroll.getViewport().setOpaque(false);
            scroll.setBorder(BorderFactory.createEmptyBorder());
            scroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
            scroll.getVerticalScrollBar().setUnitIncrement(20);
            scroll.setPreferredSize(new Dimension(CONTENT_WIDTH + 5, body.getPreferredSize().height));
            // Recalculate wrapped row heights whenever the viewport width changes.
            scroll.getViewport().addComponentListener(new java.awt.event.ComponentAdapter() {
                @Override public void componentResized(java.awt.event.ComponentEvent e) {
                    body.revalidate();
                }
            });
            add(scroll, BorderLayout.CENTER);

            footer.setLayout(new BorderLayout(0, 10));
            footer.setBorder(BorderFactory.createEmptyBorder(10, 15, 10, 15));
            JPanel feedbackRow = new JPanel(new BorderLayout(12, 0));
            feedbackRow.setOpaque(false);
            JPanel status = new JPanel();
            status.setLayout(new BoxLayout(status, BoxLayout.Y_AXIS));
            status.setOpaque(false);
            feedback.setName("question.feedback");
            feedback.setAlignmentX(Component.LEFT_ALIGNMENT);
            detail.setAlignmentX(Component.LEFT_ALIGNMENT);
            status.add(feedback);
            status.add(Box.createVerticalStrut(3));
            status.add(detail);
            feedbackRow.add(status, BorderLayout.CENTER);

            continueButton.setName("question.continue");
            continueButton.setEnabled(false);
            continueButton.setVisible(false);
            JPanel continueHolder = new JPanel(new GridBagLayout());
            continueHolder.setOpaque(false);
            continueHolder.add(continueButton);
            feedbackRow.add(continueHolder, BorderLayout.EAST);
            footer.add(feedbackRow, BorderLayout.NORTH);

            explanationCard.setLayout(new BorderLayout(0, 5));
            explanationCard.setBorder(BorderFactory.createEmptyBorder(10, 13, 10, 13));
            explanationCard.add(label("Explanation", 14, Font.BOLD, GameTheme.TEXT), BorderLayout.NORTH);
            String explanation = question.getExplanation();
            explanationText.setText(explanation == null || explanation.isBlank()
                    ? "No explanation is available for this question." : explanation);
            explanationText.setName("question.explanation");
            explanationText.getAccessibleContext().setAccessibleName("Answer explanation");
            explanationText.setFont(GameTheme.font(Font.PLAIN, 14));
            explanationText.setForeground(GameTheme.TEXT);
            explanationText.setEditable(false);
            explanationText.setLineWrap(true);
            explanationText.setWrapStyleWord(true);
            explanationText.setOpaque(false);
            explanationText.setCaretPosition(0);
            JScrollPane explanationScroll = new JScrollPane(explanationText);
            explanationScroll.setOpaque(false);
            explanationScroll.getViewport().setOpaque(false);
            explanationScroll.setBorder(BorderFactory.createEmptyBorder());
            explanationScroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
            explanationScroll.setVerticalScrollBarPolicy(ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED);
            explanationScroll.getVerticalScrollBar().setUnitIncrement(16);
            explanationScroll.setPreferredSize(new Dimension(0, 61));
            explanationCard.add(explanationScroll, BorderLayout.CENTER);
            explanationCard.setVisible(false);
            footer.add(explanationCard, BorderLayout.SOUTH);
            add(footer, BorderLayout.SOUTH);
        }

        void showResult(boolean correct, int correctIndex) {
            if (selectedAnswerIndex < 0 || correctIndex < 0 || correctIndex >= answerButtons.length)
                throw new IllegalStateException("An answer must be selected before displaying feedback.");

            for (int i = 0; i < answerButtons.length; i++) {
                answerButtons[i].showResult(i == correctIndex, i == selectedAnswerIndex);
            }
            feedback.setText(correct ? "Correct answer!" : "Incorrect answer");
            feedback.setForeground(correct ? GameTheme.GREEN : GameTheme.RED);
            detail.setText("Correct answer: " + (char) ('A' + correctIndex));
            explanationCard.setVisible(true);
            continueButton.setEnabled(true);
            continueButton.setVisible(true);
            revalidate();
            repaint();

            SwingUtilities.invokeLater(() -> {
                AnswerButton correctButton = answerButtons[correctIndex];
                correctButton.scrollRectToVisible(new Rectangle(0, 0,
                        correctButton.getWidth(), correctButton.getHeight()));
                continueButton.requestFocusInWindow();
            });
        }
    }

    private static final class QuizHeader extends JPanel {
        private static final long serialVersionUID = 1L;
        private final String difficulty, playerName;
        private final Color difficultyColor;
        private final Image pandaIcon;

        QuizHeader(String difficulty, String playerName) {
            this.difficulty = difficulty.toUpperCase(Locale.ROOT);
            this.playerName = playerName;
            this.difficultyColor = difficultyColor(difficulty);
            URL image = QuestionDialog.class.getResource("/View/Images/panda_app_icon.png");
            pandaIcon = image == null ? null : new ImageIcon(image).getImage();
            setOpaque(false);
            setPreferredSize(new Dimension(CONTENT_WIDTH, 70));
            getAccessibleContext().setAccessibleName("Question time. " + difficulty + " difficulty");
        }

        @Override protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            GameTheme.configure(g);
            int w = getWidth(), h = getHeight();
            g.setColor(GameTheme.NAVY);
            g.fillRoundRect(0, 0, w, h, 16, 16);
            g.fillRect(0, h - 20, w, 20);
            for (int i = 0; i < 4; i++) {
                g.setColor(GameTheme.PLAYER_COLORS.get(i));
                int start = w * i / 4, end = w * (i + 1) / 4;
                g.fillRect(start, h - 5, end - start, 5);
            }

            int textX = 17;
            if (pandaIcon != null) {
                g.drawImage(pandaIcon, 17, 12, 40, 40, this);
                textX = 69;
            }
            g.setColor(Color.WHITE);
            g.setFont(GameTheme.font(Font.BOLD, 24));
            g.drawString("QUESTION TIME", textX, playerName == null || playerName.isBlank() ? 43 : 29);
            String subtitle = playerName == null || playerName.isBlank() ? "" : playerName + "'s turn";
            g.setFont(GameTheme.font(Font.PLAIN, 14));
            g.setColor(new Color(0xDDE8F7));

            Font badgeFont = GameTheme.font(Font.BOLD, 14);
            int badgeW = g.getFontMetrics(badgeFont).stringWidth(difficulty) + 32;
            int badgeX = w - badgeW - 18;
            if (!subtitle.isBlank()) {
                FontMetrics fm = g.getFontMetrics();
                int maxW = Math.max(10, badgeX - textX - 14);
                if (fm.stringWidth(subtitle) > maxW) {
                    while (!subtitle.isEmpty() && fm.stringWidth(subtitle + "…") > maxW)
                        subtitle = subtitle.substring(0, subtitle.length() - 1);
                    subtitle += "…";
                }
                g.drawString(subtitle, textX, 49);
            }
            g.setColor(difficultyColor);
            g.fillRoundRect(badgeX, 16, badgeW, 32, 10, 10);
            g.setColor("MEDIUM".equals(difficulty) ? GameTheme.NAVY : Color.WHITE);
            drawCentered(g, difficulty, new Rectangle(badgeX, 16, badgeW, 32), badgeFont);
            g.dispose();
        }
    }

    /** Scrollable body: each answer is measured independently rather than forcing all rows to one height. */
    private static final class QuestionBody extends JPanel implements Scrollable {
        private static final long serialVersionUID = 1L;
        private final QuestionCard questionCard;
        private final AnswerButton[] buttons;

        QuestionBody(String questionText, AnswerButton[] buttons) {
            setLayout(null);
            setOpaque(false);
            this.questionCard = new QuestionCard(questionText);
            this.buttons = buttons;
            add(questionCard);
            for (AnswerButton button : buttons) add(button);
        }

        private int preferredWidth() {
            if (getParent() instanceof JViewport viewport && viewport.getExtentSize().width > 0)
                return viewport.getExtentSize().width;
            return CONTENT_WIDTH;
        }

        @Override public Dimension getPreferredSize() {
            int width = preferredWidth(), contentW = Math.max(120, width - 4);
            int height = questionCard.heightFor(contentW) + 10;
            for (AnswerButton button : buttons) height += button.heightFor(contentW) + 6;
            return new Dimension(width, height);
        }

        @Override public void doLayout() {
            int w = Math.max(120, getWidth() - 4), y = 0;
            int questionH = questionCard.heightFor(w);
            questionCard.setBounds(1, y, w, questionH);
            y += questionH + 10;
            for (AnswerButton b : buttons) {
                int h = b.heightFor(w);
                b.setBounds(1, y, w, h);
                y += h + 6;
            }
        }

        @Override public Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }
        @Override public int getScrollableUnitIncrement(Rectangle visible, int orientation, int direction) { return 20; }
        @Override public int getScrollableBlockIncrement(Rectangle visible, int orientation, int direction) {
            return Math.max(20, visible.height - 20);
        }
        @Override public boolean getScrollableTracksViewportWidth() { return true; }
        @Override public boolean getScrollableTracksViewportHeight() { return false; }
    }

    private static final class QuestionCard extends JPanel {
        private static final long serialVersionUID = 1L;
        private final String text;

        QuestionCard(String text) {
            this.text = text;
            setOpaque(false);
            getAccessibleContext().setAccessibleName(text);
        }

        int heightFor(int width) {
            return Math.max(90, linesHeight(wrap(text, QUESTION_FONT, width - 86)) + 30);
        }

        @Override protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            GameTheme.configure(g);
            int w = getWidth(), h = getHeight();
            g.setColor(new Color(20, 44, 76, 18));
            g.fillRoundRect(1, 4, w - 2, h - 4, 18, 18);
            g.setColor(Color.WHITE);
            g.fillRoundRect(0, 0, w - 1, h - 4, 18, 18);
            g.setColor(GameTheme.BORDER);
            g.drawRoundRect(0, 0, w - 1, h - 4, 18, 18);
            List<TextLayout> lines = wrap(text, QUESTION_FONT, w - 86);
            int top = Math.max(14, (h - 4 - linesHeight(lines)) / 2);
            int iconY = lines.size() <= 1 ? (h - 4 - 42) / 2 : Math.max(12, top - 2);
            g.setColor(GameTheme.GOLD);
            g.fillRoundRect(16, iconY, 42, 42, 11, 11);
            g.setColor(GameTheme.NAVY);
            drawCentered(g, "?", new Rectangle(16, iconY, 42, 42), GameTheme.font(Font.BOLD, 26));
            g.setColor(GameTheme.TEXT);
            drawLines(g, lines, 70, top);
            g.dispose();
        }
    }

    private static final class AnswerButton extends JButton {
        private static final long serialVersionUID = 1L;
        private final int index;
        private final String answer;
        private int result; // 1=correct, -1=chosen incorrect, 0=other
        private boolean submitted;
        private boolean chosen;

        AnswerButton(int index, String answer) {
            this.index = index;
            this.answer = answer;
            setText(answer);
            setOpaque(false);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setRolloverEnabled(true);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            getAccessibleContext().setAccessibleName((char) ('A' + index) + ". " + answer);
        }

        int heightFor(int width) {
            // Measure bold even before selection; feedback cannot change the layout height.
            int textHeight = linesHeight(wrap(answer, ANSWER_BOLD, width - 197));
            return Math.max(58, textHeight + 20);
        }

        void showResult(boolean correctAnswer, boolean chosenAnswer) {
            submitted = true;
            chosen = chosenAnswer;
            result = correctAnswer ? 1 : chosenAnswer ? -1 : 0;
            getAccessibleContext().setAccessibleDescription((chosenAnswer ? "Your answer. " : "")
                    + (result > 0 ? "Correct" : result < 0 ? "Incorrect" : ""));
            repaint();
        }

        @Override protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            GameTheme.configure(g);
            int w = getWidth(), h = getHeight();
            boolean hover = isEnabled() && getModel().isRollover();
            Color accent = result == 1 ? GameTheme.GREEN : result == -1 ? GameTheme.RED
                    : hover || hasFocus() ? GameTheme.BLUE : GameTheme.BORDER;
            Color fill = result == 1 ? CORRECT_FILL : result == -1 ? INCORRECT_FILL
                    : hover ? new Color(0xECF3FC) : Color.WHITE;

            g.setColor(new Color(20, 44, 76, 16));
            g.fillRoundRect(1, 3, w - 2, h - 3, 14, 14);
            g.setColor(fill);
            g.fillRoundRect(0, 0, w - 1, h - 4, 14, 14);
            g.setStroke(new BasicStroke(result != 0 || hover ? 2f : 1f));
            g.setColor(accent);
            g.drawRoundRect(0, 0, w - 1, h - 4, 14, 14);

            int cy = (h - 4) / 2;
            if (result != 0) {
                g.fillRoundRect(1, 6, 5, h - 16, 5, 5);
            }
            Color letterColor = result == 1 ? GameTheme.GREEN : result == -1 ? GameTheme.RED : GameTheme.NAVY;
            g.setColor(result != 0 ? letterColor : new Color(0xE5ECF6));
            g.fillRoundRect(13, cy - 20, 40, 40, 10, 10);
            g.setColor(result != 0 ? Color.WHITE : GameTheme.NAVY);
            drawCentered(g, String.valueOf((char) ('A' + index)), new Rectangle(13, cy - 20, 40, 40),
                    GameTheme.font(Font.BOLD, 17));

            Font font = result != 0 ? ANSWER_BOLD : ANSWER_FONT;
            List<TextLayout> lines = wrap(answer, font, w - 197);
            g.setColor(GameTheme.TEXT);
            drawLines(g, lines, 66, Math.max(8, (h - 4 - linesHeight(lines)) / 2));

            int cx = w - 24;
            if (result != 0) {
                g.setColor(letterColor);
                String state = result == 1 ? "CORRECT" : "INCORRECT";
                g.setFont(GameTheme.font(Font.BOLD, 11));
                FontMetrics fm = g.getFontMetrics();
                g.drawString(state, cx - 16 - fm.stringWidth(state),
                        cy + (fm.getAscent() - fm.getDescent()) / 2);
                g.fillOval(cx - 9, cy - 9, 18, 18);
                g.setColor(Color.WHITE);
                g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                if (result == 1) {
                    g.drawLine(cx - 4, cy, cx - 1, cy + 3);
                    g.drawLine(cx - 1, cy + 3, cx + 5, cy - 4);
                } else {
                    g.drawLine(cx - 3, cy - 3, cx + 3, cy + 3);
                    g.drawLine(cx + 3, cy - 3, cx - 3, cy + 3);
                }
            } else if (!submitted) {
                g.setColor(hover ? GameTheme.BLUE : new Color(0x9CAEC1));
                g.setStroke(new BasicStroke(1.7f));
                g.drawOval(cx - 8, cy - 8, 16, 16);
            }

            if (hasFocus() && isEnabled()) {
                g.setStroke(new BasicStroke(1.4f));
                g.setColor(GameTheme.BLUE);
                g.drawRoundRect(4, 4, w - 9, h - 12, 10, 10);
            }
            g.dispose();
        }
    }

    private static final class Card extends JPanel {
        private static final long serialVersionUID = 1L;
        private final Color color;

        Card(Color color) { this.color = color; setOpaque(false); }

        @Override protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            GameTheme.configure(g);
            int w = getWidth(), h = getHeight();
            g.setColor(new Color(20, 44, 76, 14));
            g.fillRoundRect(0, 3, w, h - 3, 14, 14);
            g.setColor(color);
            g.fillRoundRect(0, 0, w - 1, h - 3, 14, 14);
            g.setColor(GameTheme.BORDER);
            g.drawRoundRect(0, 0, w - 1, h - 3, 14, 14);
            g.dispose();
        }
    }

    private static final class ContinueButton extends JButton {
        private static final long serialVersionUID = 1L;

        ContinueButton() {
            super("Continue to Game");
            setFont(GameTheme.font(Font.BOLD, 15));
            setForeground(Color.WHITE);
            setPreferredSize(new Dimension(182, 44));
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
            Color color = !isEnabled() ? GameTheme.MUTED : getModel().isPressed()
                    ? GameTheme.shade(GameTheme.GREEN, .83) : getModel().isRollover()
                    ? GameTheme.shade(GameTheme.GREEN, 1.08) : GameTheme.GREEN;
            g.setColor(GameTheme.shade(color, .78));
            g.fillRoundRect(0, 3, w, h - 3, 12, 12);
            g.setColor(color);
            g.fillRoundRect(0, 0, w, h - 4, 12, 12);
            g.setColor(Color.WHITE);
            drawCentered(g, getText(), new Rectangle(0, 0, w, h - 4), getFont());
            if (hasFocus()) g.drawRoundRect(4, 4, w - 9, h - 12, 8, 8);
            g.dispose();
        }
    }
}