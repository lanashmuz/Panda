package View;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Cursor;
import java.awt.Dialog;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GraphicsConfiguration;
import java.awt.Insets;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Toolkit;
import java.awt.Window;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.font.FontRenderContext;
import java.awt.font.LineBreakMeasurer;
import java.awt.font.TextAttribute;
import java.awt.font.TextLayout;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import java.net.URL;
import java.text.AttributedString;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.IntConsumer;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JViewport;
import javax.swing.LayoutFocusTraversalPolicy;
import javax.swing.ScrollPaneConstants;
import javax.swing.Scrollable;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;

import Model.Question;

public class QuestionDialog extends JDialog {

    private static final long serialVersionUID = 1L;

    private static final int CONTENT_WIDTH = 850;
    private static final Color QUIZ_BACKGROUND = GameTheme.NAVY;
    private static final Color ANSWER_FILL = new Color(0x1C3859);
    private static final Color ANSWER_BORDER = new Color(0x7599BC);
    private static final Color QUIZ_GOLD = new Color(0xF5D27D);
    private static final Color BUBBLE_FILL = new Color(0xFFF8E7);
    private static final Color LIGHT_TEXT = new Color(0xF5F8FC);
    private static final Color MUTED_TEXT = new Color(0xBCD0E4);
    private static final Color CORRECT_FILL = new Color(0x1C4A3B);
    private static final Color INCORRECT_FILL = new Color(0x593341);
    private static final Color CORRECT_ACCENT = new Color(0x83DEAA);
    private static final Color INCORRECT_ACCENT = new Color(0xFFAFB8);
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

        this(owner, question, playerName, 1);
    }

    // Creates a question dialog with the selected risk multiplier.
    public QuestionDialog(
            Window owner,
            Question question,
            String playerName,
            int multiplier) {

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

        // Display the selected risk multiplier in the question header.
        JLabel riskBadge = new JLabel(
                multiplier == 2 ? "DOUBLE ×2" : "SAFE ×1") {

            private static final long serialVersionUID = 1L;

            @Override
            protected void paintComponent(Graphics graphics) {

                Graphics2D g = (Graphics2D) graphics.create();

                GameTheme.configure(g);

                g.setColor(multiplier == 2
                        ? QUIZ_GOLD
                        : CORRECT_ACCENT);

                g.fillRoundRect(
                        0, 0,
                        getWidth(),
                        getHeight(),
                        12, 12);

                g.dispose();

                super.paintComponent(graphics);
            }
        };

        riskBadge.setOpaque(false);

        riskBadge.setFont(
                GameTheme.font(Font.BOLD, 15));

        riskBadge.setForeground(GameTheme.NAVY);

        riskBadge.setHorizontalAlignment(
                SwingConstants.CENTER);

        riskBadge.setBorder(
                BorderFactory.createEmptyBorder(
                        5, 10, 5, 10));

        riskBadge.setName("question.riskBadge");

        // Add the badge before the sound button.
        questionPanel.header.add(
                Box.createHorizontalStrut(10), 0);

        questionPanel.header.add(riskBadge, 0);
        
        questionPanel.continueButton.addActionListener(e -> {
            if (questionPanel.canContinue()) {
                setVisible(false);
            }
        });

        TextSizeSupport.refresh(questionPanel);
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

                if (questionPanel.canContinue()) {
                    setVisible(false);
                } else {
                    ExitConfirmation.showWarning(
                            QuestionDialog.this,
                            "Answer Required",
                            "Select and submit an answer before continuing the game.");
                }
            }
        });

        URL icon = getClass().getResource(
                "/View/Images/panda_app_icon.png");

        if (icon != null) {
            setIconImage(new ImageIcon(icon).getImage());
        }

        pack();
        fitToScreen();
        setMinimumSize(new Dimension(
                Math.min(760, getWidth()),
                Math.min(380, getHeight())));
    }

    /**
     * Size against the actual monitor's usable logical bounds (including HiDPI).
     * First fit all the wrapped content, then use extra horizontal room if needed.
     * Scrollbars are retained only when the text still cannot fit on screen.
     */
    private void fitToScreen() {
        GraphicsConfiguration configuration = getGraphicsConfiguration();
        Rectangle usable = new Rectangle(configuration.getBounds());
        Insets screenInsets = Toolkit.getDefaultToolkit().getScreenInsets(configuration);
        usable.x += screenInsets.left;
        usable.y += screenInsets.top;
        usable.width -= screenInsets.left + screenInsets.right;
        usable.height -= screenInsets.top + screenInsets.bottom;
        int maxWidth = Math.max(1, usable.width - 16);
        int maxHeight = Math.max(1, usable.height - 16);
        Insets frame = getInsets();
        int frameWidth = frame.left + frame.right;
        int frameHeight = frame.top + frame.bottom;
        int width = Math.min(maxWidth, Math.max((900), getWidth()));
        int height = questionPanel.requiredHeightForWidth(width - frameWidth) + frameHeight;
        if (height > maxHeight && width < maxWidth) {
            width = maxWidth;
            height = questionPanel.requiredHeightForWidth(width - frameWidth) + frameHeight;
        }
        setSize(width, Math.min(maxHeight, height));
        validate();
        setLocationRelativeTo(getOwner());
        setLocation(Math.max(usable.x, Math.min(getX(), usable.x + usable.width - getWidth())),
                Math.max(usable.y, Math.min(getY(), usable.y + usable.height - getHeight())));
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

        boolean firstFeedback = !questionPanel.canContinue();
        questionPanel.showResult(correct, correctAnswerIndex);

        if (firstFeedback) {
            GameSoundEffects.play(correct
                    ? GameSoundEffects.Effect.CORRECT
                    : GameSoundEffects.Effect.WRONG);
        }

        fitToScreen();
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
        private final QuizHeader header;
        private final QuestionBody body;
        private final JScrollPane scroll;
        private final JLabel feedback = label("Choose one answer", 17, Font.BOLD, LIGHT_TEXT);
        private final JLabel detail = label("Submit when ready.", 13, Font.PLAIN, MUTED_TEXT);
        private final JButton submitButton = new ContinueButton("Submit Answer");
        private final JButton continueButton = new ContinueButton("Continue to Game");
        private final CardLayout actionsLayout = new CardLayout();
        private final JPanel actions = new JPanel(actionsLayout);
        private final Card footer = new Card(ANSWER_FILL);
        private final Card explanationCard = new Card(new Color(0x203F61));
        private final JTextArea explanationText = new JTextArea();
        private final JScrollPane explanationScroll;
        private int pendingAnswerIndex = -1;
        private int selectedAnswerIndex = -1; // Committed answer, set only on Submit.

        QuestionPanel(Question question, String playerName, IntConsumer onAnswer) {
            super(new BorderLayout(0, 6));
            setBackground(QUIZ_BACKGROUND);
            setBorder(BorderFactory.createEmptyBorder(10, 16, 10, 16));
            setFocusable(true);

            header = new QuizHeader(question.getDifficulty(), playerName);
            header.setLayout(new FlowLayout(FlowLayout.RIGHT, 0, 10));
            header.add(GameSoundEffects.createMuteButton());
            add(header, BorderLayout.NORTH);
            answerButtons = new AnswerButton[question.getOptions().size()];
            for (int i = 0; i < answerButtons.length; i++) {
                final int index = i;
                AnswerButton button = new AnswerButton(index, question.getOptions().get(index));
                button.setName("question.answer." + index);
                button.addActionListener(e -> {
                    if (selectedAnswerIndex != -1) return;
                    pendingAnswerIndex = index;
                    for (int j = 0; j < answerButtons.length; j++) {
                        answerButtons[j].setSelected(j == pendingAnswerIndex);
                        answerButtons[j].repaint();
                    }
                    feedback.setText("Answer selected");
                    submitButton.setEnabled(true);
                });
                answerButtons[i] = button;
            }

            body = new QuestionBody(question.getQuestionText(), answerButtons);
            scroll = new JScrollPane(body);
            scroll.setName("question.body.scroll");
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

            footer.setLayout(new BorderLayout(0, 6));
            footer.setBorder(BorderFactory.createEmptyBorder(6, 12, 6, 12));
            JPanel feedbackRow = new JPanel(new BorderLayout(12, 0));
            feedbackRow.setOpaque(false);
            JPanel status = new JPanel();
            status.setLayout(new BoxLayout(status, BoxLayout.X_AXIS));
            status.setOpaque(false);
            feedback.setName("question.feedback");
            // Reserve space for every status so the longer result text never clips.
            FontMetrics statusMetrics = feedback.getFontMetrics(GameTheme.designFont(Font.BOLD, 17));
            int statusWidth = 0;
            for (String text : List.of("Choose one answer", "Answer selected", "Correct answer!", "Incorrect answer"))
                statusWidth = Math.max(statusWidth, statusMetrics.stringWidth(text));
            Dimension statusSize = new Dimension(statusWidth + 8, statusMetrics.getHeight());
            feedback.setPreferredSize(statusSize);
            feedback.setMinimumSize(statusSize);
            feedback.setMaximumSize(statusSize);
            feedback.setAlignmentY(Component.CENTER_ALIGNMENT);
            detail.setAlignmentY(Component.CENTER_ALIGNMENT);
            status.add(feedback);
            status.add(Box.createHorizontalStrut(12));
            status.add(detail);
            status.add(Box.createHorizontalGlue());
            feedbackRow.add(status, BorderLayout.CENTER);

            submitButton.setName("question.submit");
            submitButton.setEnabled(false);
            submitButton.addActionListener(e -> {
                if (pendingAnswerIndex < 0 || selectedAnswerIndex != -1) return;
                selectedAnswerIndex = pendingAnswerIndex;
                submitButton.setEnabled(false);
                for (AnswerButton button : answerButtons) {
                    button.setEnabled(false);
                    button.setCursor(Cursor.getDefaultCursor());
                }
                // Commit once before calling the controller, including repeated click attempts.
                onAnswer.accept(selectedAnswerIndex);
            });
            continueButton.setName("question.continue");
            continueButton.setEnabled(false);
            actions.setOpaque(false);
            actions.add(submitButton, "submit");
            actions.add(continueButton, "continue");
            actionsLayout.show(actions, "submit");
            feedbackRow.add(actions, BorderLayout.EAST);
            footer.add(feedbackRow, BorderLayout.NORTH);

            explanationCard.setLayout(new BorderLayout(0, 3));
            explanationCard.setBorder(BorderFactory.createEmptyBorder(7, 10, 7, 10));
            explanationCard.add(label("Explanation", 14, Font.BOLD, QUIZ_GOLD), BorderLayout.NORTH);
            String explanation = question.getExplanation();
            explanationText.setText(explanation == null || explanation.isBlank()
                    ? "No explanation is available for this question." : explanation);
            explanationText.setName("question.explanation");
            explanationText.getAccessibleContext().setAccessibleName("Answer explanation");
            explanationText.setFont(GameTheme.font(Font.PLAIN, 14));
            explanationText.setForeground(LIGHT_TEXT);
            explanationText.setEditable(false);
            explanationText.setLineWrap(true);
            explanationText.setWrapStyleWord(true);
            explanationText.setOpaque(false);
            explanationText.setBorder(BorderFactory.createEmptyBorder());
            explanationText.setMargin(new Insets(0, 0, 0, 0));
            explanationText.setCaretPosition(0);
            explanationScroll = new JScrollPane(explanationText);
            explanationScroll.setName("question.explanation.scroll");
            explanationScroll.setOpaque(false);
            explanationScroll.getViewport().setOpaque(false);
            explanationScroll.setBorder(BorderFactory.createEmptyBorder());
            explanationScroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
            explanationScroll.setVerticalScrollBarPolicy(ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED);
            explanationScroll.getVerticalScrollBar().setUnitIncrement(16);
            explanationScroll.setPreferredSize(new Dimension(0, 22));
            explanationCard.add(explanationScroll, BorderLayout.CENTER);
            explanationCard.setVisible(false);
            footer.add(explanationCard, BorderLayout.SOUTH);
            add(footer, BorderLayout.SOUTH);
        }

        /** Measure the explanation using the actual Swing text area and available width. */
        private void resizeExplanation(int panelWidth) {
            if (!explanationCard.isVisible()) return;
            Insets outer = getInsets(), foot = footer.getInsets(), card = explanationCard.getInsets();
            int width = Math.max(60, panelWidth - outer.left - outer.right
                    - foot.left - foot.right - card.left - card.right);
            // BasicTextUI computes the wrapped height after the text area receives its width.
            explanationText.setSize(width, Short.MAX_VALUE);
            int textHeight = explanationText.getPreferredSize().height + 3;
            int height = Math.min((110), Math.max((20), textHeight));
            if (explanationScroll.getPreferredSize().height != height)
                explanationScroll.setPreferredSize(new Dimension(0, height));
        }

        /** Exact layout height for the given width without a question/answer scrollbar. */
        int requiredHeightForWidth(int panelWidth) {
            resizeExplanation(panelWidth);
            Insets insets = getInsets();
            int width = Math.max(120, panelWidth - insets.left - insets.right);
            return insets.top + insets.bottom + header.getPreferredSize().height
                    + body.heightForWidth(width) + footer.getPreferredSize().height
                    + 12 + 4; // two BorderLayout gaps and a small rounding allowance
        }

        @Override public Dimension getPreferredSize() {
            int width = getWidth() > 0 ? getWidth() : CONTENT_WIDTH + 32;
            
            return new Dimension(width, requiredHeightForWidth(width));
        }

        @Override public void doLayout() {
            resizeExplanation(getWidth());
            super.doLayout();
        }

        boolean canContinue() { return selectedAnswerIndex >= 0 && continueButton.isEnabled(); }

        int committedAnswerIndex() { return selectedAnswerIndex; }
        int pendingAnswerIndex() { return pendingAnswerIndex; }

        void showResult(boolean correct, int correctIndex) {
            if (selectedAnswerIndex < 0 || correctIndex < 0 || correctIndex >= answerButtons.length)
                throw new IllegalStateException("An answer must be selected before displaying feedback.");

            for (int i = 0; i < answerButtons.length; i++) {
                answerButtons[i].showResult(i == correctIndex, i == selectedAnswerIndex);
            }
            feedback.setText(correct ? "Correct answer!" : "Incorrect answer");
            GameTheme.applyForeground(feedback, correct ? CORRECT_ACCENT : INCORRECT_ACCENT);
            detail.setText("Correct answer: " + (char) ('A' + correctIndex));
            explanationCard.setVisible(true);
            continueButton.setEnabled(true);
            actionsLayout.show(actions, "continue");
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

        QuizHeader(String difficulty, String playerName) {
            this.difficulty = difficulty.toUpperCase(Locale.ROOT);
            this.playerName = playerName;
            this.difficultyColor = difficultyColor(difficulty);
            setOpaque(false);
            setPreferredSize(new Dimension(CONTENT_WIDTH, 54));
            getAccessibleContext().setAccessibleName("Question time. " + difficulty + " difficulty");
        }

        @Override protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            GameTheme.configure(g);
            int w = getWidth();
            // The same four-color accent as the game results screen.
            for (int i = 0; i < 4; i++) {
                g.setColor(GameTheme.displayColor(GameTheme.PLAYER_COLORS.get(i)));
                g.fillRoundRect(w / 2 - 66 + i * 34, 2, 30, 5, 5, 5);
            }

            Font titleFont = TextSizeSupport.fitFont(g, GameTheme.designFont(Font.BOLD, 26), "QUESTION TIME", Math.max(1,w-155), 38);
            Font badgeFont = TextSizeSupport.fitFont(g, GameTheme.designFont(Font.BOLD, 14), difficulty, 120, 24);
            int titleW = g.getFontMetrics(titleFont).stringWidth("QUESTION TIME");
            int badgeW = g.getFontMetrics(badgeFont).stringWidth(difficulty) + 26;
            int startX = (w - titleW - badgeW - 16) / 2;
            g.setColor(GameTheme.contrastColor(LIGHT_TEXT));
            drawCentered(g, "QUESTION TIME", new Rectangle(startX, 8, titleW, 28), titleFont);
            int badgeX = startX + titleW + 16;
            Color badge = GameTheme.difficultyAccent(difficulty, difficultyColor);
            g.setColor(badge);
            g.fillRoundRect(badgeX, 9, badgeW, 26, 10, 10);
            g.setColor(GameTheme.contrastColor(GameTheme.foregroundOn(badge, "MEDIUM".equals(difficulty) ? GameTheme.NAVY : Color.WHITE)));
            drawCentered(g, difficulty, new Rectangle(badgeX, 9, badgeW, 26), badgeFont);
            if (playerName != null && !playerName.isBlank()) {
                Font nameFont = TextSizeSupport.fitFont(g, GameTheme.designFont(Font.PLAIN, 14), playerName + "'s turn", w - 22, 18);
                String subtitle = playerName + "'s turn";
                FontMetrics fm = g.getFontMetrics(nameFont);
                while (subtitle.length() > 1 && fm.stringWidth(subtitle + "…") > w - 22) {
                    subtitle = subtitle.substring(0, subtitle.length() - 1);
                }
                if (!subtitle.equals(playerName + "'s turn")) subtitle += "…";
                g.setColor(GameTheme.contrastColor(MUTED_TEXT));
                drawCentered(g, subtitle, new Rectangle(0, 36, w, 17), nameFont);
            }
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

        int heightForWidth(int width) {
            int contentW = Math.max(120, width - 4);
            int height = questionCard.heightFor(contentW) + 8;
            for (AnswerButton button : buttons) height += button.heightFor(contentW) + 5;
            return height;
        }

        @Override public Dimension getPreferredSize() {
            int width = preferredWidth();
            return new Dimension(width, heightForWidth(width));
        }

        @Override public void doLayout() {
            int w = Math.max(120, getWidth() - 4), y = 0;
            int questionH = questionCard.heightFor(w);
            questionCard.setBounds(1, y, w, questionH);
            y += questionH + 8;
            for (AnswerButton b : buttons) {
                int h = b.heightFor(w);
                b.setBounds(1, y, w, h);
                y += h + 5;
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

    /** The scholar panda sits beside a thought bubble whose height follows the question. */
    private static final class QuestionCard extends JPanel {
        private static final long serialVersionUID = 1L;
        private static final int BUBBLE_PADDING = 28;
        private final String text;

        QuestionCard(String text) {
            this.text = text;
            setOpaque(false);
            setName("question.text");
            getAccessibleContext().setAccessibleName(text);
        }

        private int mascotSize(int width) {
            // On exceptionally narrow windows preserve the readable area for the text.
            return width < 310 ? 0 : Math.max(90, Math.min(108, width / 6));
        }

        private int bubbleX(int width) {
            int mascot = mascotSize(width);
            return mascot == 0 ? 0 : mascot + 25;
        }

        private int textWidth(int width) {
            return Math.max(12, width - bubbleX(width) - BUBBLE_PADDING * 2);
        }

        int heightFor(int width) {
            int textHeight = linesHeight(wrap(text, GameTheme.font(Font.BOLD, 22), textWidth(width)));
            return Math.max(mascotSize(width) + 8, textHeight + 40);
        }

        @Override protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            GameTheme.configure(g);
            int w = getWidth(), h = getHeight();
            int mascot = mascotSize(w), bx = bubbleX(w), bw = w - bx;
            int bh = h - 4;
            if (mascot > 0) {
                QuestionPandaRenderer.draw(g, 0, (bh - mascot) / 2.0, mascot);
                // Small dots connect the panda's gaze to the thought bubble.
                int dotY = Math.max(8, (bh - mascot) / 2 + mascot / 5);
                g.setColor(BUBBLE_FILL);
                g.fillOval(mascot - 9, dotY + 12, 9, 9);
                g.fillOval(mascot + 5, dotY + 2, 13, 13);
            }
            // A rounded core guarantees a safe text region even with very long questions.
            g.setColor(BUBBLE_FILL);
            Area cloud = new Area(new RoundRectangle2D.Double(bx + 13, 15, bw - 26, bh - 30, 52, 52));
            double sideHeight = Math.max(50, bh * .68);
            double sideWidth = Math.min(64, bw * .38);
            cloud.add(new Area(new Ellipse2D.Double(bx, (bh - sideHeight) / 2, sideWidth, sideHeight)));
            cloud.add(new Area(new Ellipse2D.Double(bx + bw - sideWidth, (bh - sideHeight) / 2,
                    sideWidth, sideHeight)));
            int scallops = Math.max(2, bw / 100);
            double step = (bw - 26.0) / scallops;
            for (int i = 0; i < scallops; i++) {
                double cx = bx + 13 + step * (i + .5);
                double radius = Math.min(step * (i % 2 == 0 ? .64 : .59),
                        Math.min(cx - bx - 11, bx + bw - cx - 11));
                double lobeHeight = i % 2 == 0 ? 56 : 49;
                cloud.add(new Area(new Ellipse2D.Double(cx - radius, 56 - lobeHeight, 2 * radius, lobeHeight)));
                cloud.add(new Area(new Ellipse2D.Double(cx - radius, bh - 56, 2 * radius, lobeHeight)));
            }
            g.fill(cloud);
            List<TextLayout> lines = wrap(text, GameTheme.font(Font.BOLD, 22), textWidth(w));
            g.setColor(GameTheme.contrastColor(GameTheme.NAVY));
            drawLines(g, lines, bx + BUBBLE_PADDING, Math.max(17, (bh - linesHeight(lines)) / 2));
            g.dispose();
        }
    }

    private static final class AnswerButton extends JButton {
        private static final long serialVersionUID = 1L;
        private static final int TEXT_LEFT = 66, TEXT_RIGHT = 42;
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
            int textHeight = linesHeight(wrap(answer, GameTheme.font(Font.BOLD, 16), width - TEXT_LEFT - TEXT_RIGHT));
            return Math.max(48, textHeight + 16);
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
            boolean pending = !submitted && isSelected();
            Color accent = result == 1 ? CORRECT_ACCENT : result == -1 ? INCORRECT_ACCENT
                    : pending || hover || hasFocus() ? QUIZ_GOLD : ANSWER_BORDER;
            Color fill = result == 1 ? CORRECT_FILL : result == -1 ? INCORRECT_FILL
                    : pending ? new Color(0x4B493B) : hover ? new Color(0x28496C) : ANSWER_FILL;

            g.setColor(new Color(20, 44, 76, 16));
            g.fillRoundRect(1, 3, w - 2, h - 3, 14, 14);
            g.setColor(GameTheme.displayColor(fill));
            g.fillRoundRect(0, 0, w - 1, h - 4, 14, 14);
            g.setStroke(new BasicStroke(result != 0 || hover || pending ? 2f : 1f));
            g.setColor(GameTheme.displayColor(accent));
            g.drawRoundRect(0, 0, w - 1, h - 4, 14, 14);

            int cy = (h - 4) / 2;
            if (result != 0) {
                g.fillRoundRect(1, 6, 5, h - 16, 5, 5);
            }
            Color letterColor = result == 1 ? CORRECT_ACCENT : result == -1 ? INCORRECT_ACCENT : QUIZ_GOLD;
            g.setColor(GameTheme.displayColor(letterColor));
            g.fillOval(16, cy - 18, 36, 36);
            g.setColor(GameTheme.contrastColor(GameTheme.NAVY));
            drawCentered(g, String.valueOf((char) ('A' + index)), new Rectangle(16, cy - 18, 36, 36),
                    GameTheme.font(Font.BOLD, 17));

            Font font = result != 0 || pending ? GameTheme.font(Font.BOLD, 16) : GameTheme.font(Font.PLAIN, 16);
            List<TextLayout> lines = wrap(answer, font, w - TEXT_LEFT - TEXT_RIGHT);
            g.setColor(GameTheme.contrastColor(LIGHT_TEXT));
            drawLines(g, lines, TEXT_LEFT, Math.max(6, (h - 4 - linesHeight(lines)) / 2));

            int cx = w - 24;
            if (result != 0) {
                g.setColor(GameTheme.displayColor(letterColor));
                g.fillOval(cx - 9, cy - 9, 18, 18);
                g.setColor(GameTheme.contrastColor(GameTheme.NAVY));
                g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                if (result == 1) {
                    g.drawLine(cx - 4, cy, cx - 1, cy + 3);
                    g.drawLine(cx - 1, cy + 3, cx + 5, cy - 4);
                } else {
                    g.drawLine(cx - 3, cy - 3, cx + 3, cy + 3);
                    g.drawLine(cx + 3, cy - 3, cx - 3, cy + 3);
                }
            } else if (!submitted) {
                g.setColor(GameTheme.contrastColor(pending || hover ? QUIZ_GOLD : ANSWER_BORDER));
                g.setStroke(new BasicStroke(1.7f));
                g.drawOval(cx - 8, cy - 8, 16, 16);
                if (pending) g.fillOval(cx - 4, cy - 4, 8, 8);
            }

            if (hasFocus() && isEnabled()) {
                g.setStroke(new BasicStroke(1.4f));
                g.setColor(QUIZ_GOLD);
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
            g.setColor(GameTheme.contrastColor(color));
            g.fillRoundRect(0, 0, w - 1, h - 3, 14, 14);
            g.setColor(new Color(0x456584));
            g.drawRoundRect(0, 0, w - 1, h - 3, 14, 14);
            g.dispose();
        }
    }

    private static final class ContinueButton extends JButton {
        private static final long serialVersionUID = 1L;

        ContinueButton(String text) {
            super(text);
            setFont(GameTheme.font(Font.BOLD, 15));
            setForeground(GameTheme.NAVY);
            setPreferredSize(new Dimension(182, 38));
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
                    ? GameTheme.shade(QUIZ_GOLD, .83) : (getModel().isRollover() || hasFocus())
                    ? GameTheme.shade(QUIZ_GOLD, 1.08) : QUIZ_GOLD;
            g.setColor(GameTheme.shade(color, .78));
            g.fillRoundRect(0, 3, w, h - 3, 12, 12);
            g.setColor(GameTheme.contrastColor(color));
            g.fillRoundRect(0, 0, w, h - 4, 12, 12);
            g.setColor(GameTheme.contrastColor(GameTheme.NAVY));
            drawCentered(g, getText(), new Rectangle(0, 0, w, h - 4), getFont());
            g.dispose();
        }
    }
}
