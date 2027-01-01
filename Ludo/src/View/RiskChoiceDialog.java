package View;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GraphicsConfiguration;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.Rectangle;
import java.awt.Toolkit;
import java.awt.Window;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.Locale;
import java.util.function.IntConsumer;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingConstants;

/**
 * Displays the risk selection dialog before presenting a question.
 * The player must choose between a regular and a double multiplier.
 */
public final class RiskChoiceDialog extends JDialog {

    private static final long serialVersionUID = 1L;

    private int selectedMultiplier = 0;

    private RiskChoiceDialog(Window owner,
                             String playerName,
                             String difficulty,
                             int baseSteps) {

        super(owner,
              "Panda Ludo - Double Trouble",
              ModalityType.APPLICATION_MODAL);

        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);

        // Prevent closing the dialog without making a choice.
        addWindowListener(new WindowAdapter() {

            @Override
            public void windowClosing(WindowEvent e) {

                ExitConfirmation.showWarning(
                        RiskChoiceDialog.this,
                        "Choice Required",
                        "Choose \"Play It Safe\" or \"Double It!\" "
                        + "before continuing.");
            }
        });

        JPanel panel = content(
                playerName,
                difficulty,
                baseSteps,
                choice -> {

                    if (selectedMultiplier != 0) {
                        return;
                    }

                    selectedMultiplier = choice;
                    setVisible(false);
                });

        JScrollPane scrollPane = new JScrollPane(panel);

        scrollPane.setBorder(null);
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);

        setContentPane(scrollPane);
        // Start with focus on the panel instead of a risk option.
        panel.setFocusable(true);

        addWindowListener(new WindowAdapter() {

            @Override
            public void windowOpened(WindowEvent e) {
                panel.requestFocusInWindow();
            }
        });

        pack();

        GraphicsConfiguration config =
                getGraphicsConfiguration();

        Rectangle screen = config.getBounds();

        Insets insets = Toolkit.getDefaultToolkit()
                .getScreenInsets(config);

        int availableWidth = screen.width
                - insets.left - insets.right - 20;

        int availableHeight = screen.height
                - insets.top - insets.bottom - 20;

        setSize(
                Math.min(getWidth() + 8, availableWidth),
                Math.min(getHeight() + 8, availableHeight));

        setResizable(false);
        setLocationRelativeTo(owner);
    }

    /**
     * Opens the dialog and returns the selected multiplier.
     */
    public static int choose(Window owner,
                             String playerName,
                             String difficulty,
                             int baseSteps) {

        RiskChoiceDialog dialog = new RiskChoiceDialog(
                owner,
                playerName,
                difficulty,
                baseSteps);

        try {

            dialog.setVisible(true);

            if (dialog.selectedMultiplier == 0) {
                throw new IllegalStateException(
                        "Missing risk choice.");
            }

            return dialog.selectedMultiplier;

        } finally {
            dialog.dispose();
        }
    }

    /**
     * Creates a styled text label.
     */
    private static JLabel label(String text,
                                int size,
                                Color color) {

        JLabel label = new JLabel(
                text,
                SwingConstants.CENTER);

        label.setFont(GameTheme.font(
                size > 14 ? Font.BOLD : Font.PLAIN,
                size));

        label.setForeground(color);
        label.setAlignmentX(Component.CENTER_ALIGNMENT);

        return label;
    }

    /**
     * Builds the complete dialog content.
     */
    static JPanel content(String playerName,
                          String difficulty,
                          int baseSteps,
                          IntConsumer onChoice) {

        JPanel page = new JPanel(new BorderLayout());

        page.setBackground(GameTheme.BACKGROUND);

        // Header
        JPanel header = new JPanel();

        header.setLayout(
                new BoxLayout(header, BoxLayout.Y_AXIS));

        header.setBorder(
                BorderFactory.createEmptyBorder(
                        10, 12, 12, 12));

        header.setBackground(GameTheme.NAVY);

        // Four decorative player colors.
        JPanel stripes = new JPanel(
                new FlowLayout(FlowLayout.CENTER, 5, 6));

        stripes.setOpaque(false);

        for (Color color : GameTheme.PLAYER_COLORS) {

            JPanel stripe = new JPanel();

            stripe.setPreferredSize(
                    new Dimension(30, 5));

            stripe.setBackground(
                    GameTheme.displayColor(color));

            stripes.add(stripe);
        }

        header.add(stripes);
        header.add(Box.createVerticalStrut(4));

        header.add(label(
                "DOUBLE TROUBLE",
                24,
                Color.WHITE));
        header.add(Box.createVerticalStrut(6));

        String turn = playerName == null
                || playerName.isBlank()
                ? ""
                : playerName + "'s turn   •   ";

        JLabel playerInfo = label(
                "",
                15,
                new Color(0xFFD985));

        playerInfo.putClientProperty(
                "html.disable", Boolean.TRUE);

        playerInfo.setText(
                turn + difficulty.toUpperCase(Locale.ROOT));

        header.add(playerInfo);

        page.add(header, BorderLayout.NORTH);

        // Main content
        JPanel body = new JPanel();

        body.setOpaque(false);

        body.setLayout(
                new BoxLayout(body, BoxLayout.Y_AXIS));

        body.setBorder(
                BorderFactory.createEmptyBorder(
                        8, 20, 16, 20));

        // Reuse the existing question panda.
        JPanel mascot = new JPanel() {

            private static final long serialVersionUID = 1L;

            @Override
            protected void paintComponent(Graphics g) {

                super.paintComponent(g);

                QuestionPandaRenderer.draw(
                        (Graphics2D) g,
                        (getWidth() - 115) / 2,
                        0,
                        115);
            }
        };

        mascot.setOpaque(false);

        mascot.setPreferredSize(
                new Dimension(115, 116));

        body.add(mascot);

        body.add(label(
                "Feeling lucky?",
                23,
                GameTheme.NAVY));

        body.add(label(
                "Choose regular or double steps before seeing the question.",
                14,
                GameTheme.MUTED));

        body.add(Box.createVerticalStrut(16));

        // Risk selection buttons.
        JPanel choices = new JPanel(
                new GridLayout(1, 2, 14, 0));

        choices.setOpaque(false);

        for (int factor = 1; factor <= 2; factor++) {

            int choice = factor;

            JButton card = new ChoiceButton(
                    choice,
                    baseSteps * choice);

            card.addActionListener(
                    e -> onChoice.accept(choice));

            choices.add(card);
        }

        body.add(choices);

        body.add(Box.createVerticalStrut(14));

        body.add(label(
                "Your choice is final. All movement rules still apply.",
                13,
                GameTheme.MUTED));

        page.add(body, BorderLayout.CENTER);

        return page;
    }

    /**
     * Custom button representing a risk option.
     */
    private static final class ChoiceButton extends JButton {

        private static final long serialVersionUID = 1L;

        private final int factor;
        private final int steps;

        ChoiceButton(int factor, int steps) {

            super(factor == 1
                    ? "Play It Safe"
                    : "Double It!");

            this.factor = factor;
            this.steps = steps;

            setName("risk." + factor);

            setOpaque(false);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setRolloverEnabled(true);

            setCursor(Cursor.getPredefinedCursor(
                    Cursor.HAND_CURSOR));

            setPreferredSize(
                    new Dimension(228, 198));

            getAccessibleContext().setAccessibleName(
                    getText()
                    + ", times " + factor
                    + ", correct plus " + steps
                    + ", incorrect minus " + steps);
        }

        /**
         * Draws centered text inside the card.
         */
        private void center(Graphics2D g,
                            String text,
                            int size,
                            int y,
                            Color color) {

            g.setFont(TextSizeSupport.fitFont(
                    g,
                    GameTheme.designFont(Font.BOLD, size),
                    text,
                    getWidth() - 32,
                    size + 6));

            g.setColor(color);

            g.drawString(
                    text,
                    (getWidth()
                    - g.getFontMetrics().stringWidth(text)) / 2,
                    y);
        }

        @Override
        protected void paintComponent(Graphics graphics) {

            Graphics2D g =
                    (Graphics2D) graphics.create();

            GameTheme.configure(g);

            boolean safe = factor == 1;

            Color accent = safe
                    ? new Color(0x147044)
                    : new Color(0xAF4714);

            int w = getWidth();
            int h = getHeight();

            boolean active = isFocusOwner()
                    || getModel().isRollover();

            // Hover and click effects.
            g.translate(
                    0,
                    getModel().isPressed()
                            ? 3
                            : active ? -2 : 0);

            // Card background.
            g.setColor(safe
                    ? new Color(0xE3F6EB)
                    : new Color(0xFFF0D6));

            g.fillRoundRect(
                    4, 5, w - 8, h - 12, 32, 32);

            // Card border.
            g.setColor(isFocusOwner()
                    ? GameTheme.BLUE
                    : accent);

            g.setStroke(new BasicStroke(
                    active ? 3 : 1.5f));

            g.drawRoundRect(
                    4, 5, w - 8, h - 12, 32, 32);

            g.setColor(accent);

            int x = w / 2;

            if (safe) {

                // Shield icon.
                g.fillPolygon(
                        new int[]{
                                x, x + 16, x + 14,
                                x, x - 14, x - 16
                        },
                        new int[]{
                                16, 22, 39, 51, 39, 22
                        },
                        6);

                g.setColor(Color.WHITE);

                g.setStroke(new BasicStroke(3));

                g.drawLine(x - 8, 32, x - 2, 38);
                g.drawLine(x - 2, 38, x + 8, 26);

            } else {

                // Fire icon.
                g.setColor(new Color(0xE85B1D));

                g.fillPolygon(
                        new int[]{
                                x, x + 5, x + 14,
                                x + 17, x + 10, x,
                                x - 12, x - 17,
                                x - 9, x - 7
                        },
                        new int[]{
                                13, 29, 22, 39, 49,
                                52, 48, 36, 23, 32
                        },
                        10);

                g.setColor(GameTheme.GOLD);

                g.fillOval(x - 7, 34, 14, 16);
            }

            // Multiplier and option title.
            center(g,
                    "×" + factor,
                    28,
                    81,
                    accent);

            center(g,
                    getText(),
                    19,
                    105,
                    accent);

            // Possible movement outcomes.
            center(g,
                    "Correct +" + steps
                    + "    Wrong −" + steps,
                    14,
                    129,
                    GameTheme.NAVY);

            // Action button background.
            g.setColor(active
                    ? accent.darker()
                    : accent);

            g.fillRoundRect(
                    16,
                    h - 54,
                    w - 32,
                    35,
                    18,
                    18);

            center(g,
                    safe ? "Play It Safe" : "Double It!",
                    16,
                    h - 31,
                    Color.WHITE);

            g.dispose();
        }
    }
}
