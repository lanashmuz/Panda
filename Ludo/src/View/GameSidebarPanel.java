package View;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.awt.Rectangle;
import java.awt.geom.RoundRectangle2D;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.Scrollable;

import Model.Player;
import Model.GameEvent;
import Model.GameObserver;

/** Rounded sidebar cards. No gameplay logic lives here. */
public class GameSidebarPanel extends JPanel
        implements GameObserver, Scrollable {

    private static final long serialVersionUID = 1L;

    private static final Color STATUS_NAVY =
            new Color(24, 52, 95);

    private static final Color WARNING_TEXT =
            new Color(117, 75, 22);

    private static final Color WARNING_TITLE =
            new Color(150, 93, 18);

    private static final Color SUCCESS_TEXT =
            new Color(27, 101, 63);

    private static final Color SUCCESS_TITLE =
            new Color(21, 110, 68);

    private enum StatusTone {
        NORMAL, WARNING, SUCCESS
    }

    private final JTextArea statusLabel;
    private final JLabel statusHeading;
    private final StatusCard statusContent;

    private final Map<Player, PlayerRow> playerRows =
            new LinkedHashMap<>();

    public GameSidebarPanel(
            List<Player> players,
            DicePanel dicePanel) {

        setOpaque(false);

        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));

        setBorder(
                BorderFactory.createEmptyBorder(2, 1, 3, 3));

        // Current turn and dice section.
        Section diceSection =
                new Section("CURRENT TURN & DICE", "");

        diceSection.addContent(dicePanel);

        add(diceSection);
        add(Box.createVerticalStrut(6));

        // Players section.
        Section playerSection =
                new Section("PLAYERS", "");

        JPanel list = new JPanel();

        list.setOpaque(false);

        boolean compactPlayers = players.size() == 4;

        list.setLayout(compactPlayers
                ? new GridLayout(2, 2, 4, 3)
                : new BoxLayout(list, BoxLayout.Y_AXIS));

        for (Player player : players) {

            PlayerRow row =
                    new PlayerRow(player, compactPlayers);

            playerRows.put(player, row);

            list.add(row);

            if (!compactPlayers) {
                list.add(Box.createVerticalStrut(2));
            }
        }

        playerSection.addContent(list);

        add(playerSection);
        add(Box.createVerticalStrut(6));

        // Game status section.
        Section statusSection =
                new Section("GAME STATUS", "");

        statusContent = new StatusCard();

        statusHeading = new JLabel();

        statusHeading.setFont(
                new Font(Font.SANS_SERIF, Font.BOLD, 15));

        statusHeading.setForeground(WARNING_TITLE);

        statusHeading.setVisible(false);

        statusContent.add(
                statusHeading,
                BorderLayout.NORTH);

        statusLabel = new JTextArea(
                "Game ready. Roll the dice!");

        statusLabel.setEditable(false);
        statusLabel.setLineWrap(true);
        statusLabel.setWrapStyleWord(true);
        statusLabel.setOpaque(false);
        statusLabel.setFocusable(false);

        statusLabel.setForeground(STATUS_NAVY);

        statusLabel.setFont(
                new Font(Font.SANS_SERIF, Font.BOLD, 15));

        statusContent.add(
                statusLabel,
                BorderLayout.CENTER);

        statusSection.addContent(statusContent);

        add(statusSection);

        add(Box.createVerticalGlue());
    }

    /**
     * Ordinary instructions restore the normal blue appearance.
     */
    public void updateStatus(String message) {
        showStatus(null, message, StatusTone.NORMAL);
    }

    public void showInvalidMove(String message) {

        showStatus(
                "Invalid Move",
                message,
                StatusTone.WARNING);
    }

    public void showNoLegalMove(String message) {

        showStatus(
                "No Legal Move",
                message,
                StatusTone.WARNING);
    }

    public void showSuccess(
            String heading,
            String message) {

        showStatus(
                heading,
                message,
                StatusTone.SUCCESS);
    }

    private void showStatus(
            String heading,
            String message,
            StatusTone tone) {

        boolean highlighted =
                tone != StatusTone.NORMAL;

        statusHeading.setText(
                highlighted ? heading : "");

        statusHeading.setVisible(highlighted);

        statusHeading.setForeground(
                tone == StatusTone.SUCCESS
                        ? SUCCESS_TITLE
                        : WARNING_TITLE);

        statusContent.setTone(tone);

        statusLabel.setForeground(switch (tone) {
            case WARNING -> WARNING_TEXT;
            case SUCCESS -> SUCCESS_TEXT;
            case NORMAL -> STATUS_NAVY;
        });

        statusLabel.setFont(new Font(
                Font.SANS_SERIF,
                highlighted ? Font.PLAIN : Font.BOLD,
                15));

        statusLabel.setText(message);

        revalidate();
        repaint();

        // Reveal warnings when necessary, without stealing focus.
        if (tone == StatusTone.WARNING) {

            SwingUtilities.invokeLater(() -> {

                if (statusContent.tone == StatusTone.WARNING
                        && statusContent.isShowing()) {

                    statusContent.scrollRectToVisible(
                            new Rectangle(
                                    0,
                                    0,
                                    statusContent.getWidth(),
                                    statusContent.getHeight()));
                }
            });
        }
    }

    /**
     * Keeps contextual feedback inside the existing sidebar.
     */
    private static final class StatusCard extends JPanel {

        private static final long serialVersionUID = 1L;

        private StatusTone tone = StatusTone.NORMAL;

        StatusCard() {

            super(new BorderLayout(0, 3));

            setOpaque(false);

            setBorder(
                    BorderFactory.createEmptyBorder(
                            7, 9, 7, 9));
        }

        void setTone(StatusTone tone) {

            this.tone = tone;

            repaint();
        }

        @Override
        protected void paintComponent(Graphics graphics) {

            super.paintComponent(graphics);

            if (tone == StatusTone.NORMAL
                    || getWidth() < 3
                    || getHeight() < 3) {
                return;
            }

            Graphics2D g =
                    (Graphics2D) graphics.create();

            g.setRenderingHint(
                    RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);

            g.setColor(tone == StatusTone.SUCCESS
                    ? new Color(235, 250, 240)
                    : new Color(255, 247, 232));

            g.fillRoundRect(
                    1, 1,
                    getWidth() - 3,
                    getHeight() - 3,
                    15, 15);

            g.setColor(tone == StatusTone.SUCCESS
                    ? new Color(150, 210, 169)
                    : new Color(225, 182, 110));

            g.setStroke(new BasicStroke(1.3f));

            g.drawRoundRect(
                    1, 1,
                    getWidth() - 3,
                    getHeight() - 3,
                    15, 15);

            g.dispose();
        }
    }

    @Override
    public Dimension getPreferredScrollableViewportSize() {
        return getPreferredSize();
    }

    @Override
    public int getScrollableUnitIncrement(
            Rectangle visibleRect,
            int orientation,
            int direction) {

        return 16;
    }

    @Override
    public int getScrollableBlockIncrement(
            Rectangle visibleRect,
            int orientation,
            int direction) {

        int size = orientation == SwingConstants.VERTICAL
                ? visibleRect.height
                : visibleRect.width;

        return Math.max(16, size - 16);
    }

    @Override
    public boolean getScrollableTracksViewportWidth() {
        return true;
    }

    @Override
    public boolean getScrollableTracksViewportHeight() {
        return false;
    }

    public void updateActivePlayer(Player activePlayer) {

        for (Map.Entry<Player, PlayerRow> entry
                : playerRows.entrySet()) {

            entry.getValue().setActive(
                    entry.getKey() == activePlayer);
        }

        repaint();
    }

    // Updates the sidebar according to game events.
    @Override
    public void update(GameEvent event) {

        if (event.getType() == GameEvent.Type.TURN_CHANGED) {

            updateActivePlayer(event.getPlayer());

        } else if (event.getType() == GameEvent.Type.GAME_ENDED) {

            updateStatus(
                    "Game Over! Winner: "
                            + event.getPlayer().getName());
        }
    }

    private static Color playerColor(String color) {

        return switch (color) {
            case "Red" -> new Color(227, 54, 71);
            case "Green" -> new Color(19, 170, 97);
            case "Blue" -> new Color(29, 111, 230);
            case "Yellow" -> new Color(238, 175, 20);
            default -> new Color(121, 144, 168);
        };
    }

    private static final class Section extends JPanel {

        private static final long serialVersionUID = 1L;

        private final JPanel body;

        Section(String name, String symbol) {

            setOpaque(false);

            setLayout(new BorderLayout());

            setBorder(
                    BorderFactory.createEmptyBorder(
                            2, 6, 9, 6));

            JLabel heading = new HeaderPill(name);

            heading.setForeground(Color.WHITE);

            heading.setFont(
                    new Font(Font.SANS_SERIF, Font.BOLD, 15));

            heading.setHorizontalAlignment(
                    SwingConstants.CENTER);

            heading.setBorder(
                    BorderFactory.createEmptyBorder(
                            4, 8, 4, 8));

            add(heading, BorderLayout.NORTH);

            body = new JPanel(new BorderLayout());

            body.setOpaque(false);

            body.setBorder(
                    BorderFactory.createEmptyBorder(
                            3, 3, 0, 3));

            add(body, BorderLayout.CENTER);
        }

        @Override
        public Dimension getMaximumSize() {

            return new Dimension(
                    Integer.MAX_VALUE,
                    getPreferredSize().height);
        }

        void addContent(JPanel panel) {
            body.add(panel, BorderLayout.CENTER);
        }

        @Override
        protected void paintComponent(Graphics graphics) {

            Graphics2D g =
                    (Graphics2D) graphics.create();

            g.setRenderingHint(
                    RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);

            int w = getWidth();
            int h = getHeight();

            g.setColor(new Color(29, 81, 140, 44));

            g.fill(new RoundRectangle2D.Double(
                    2, 5,
                    w - 5,
                    h - 7,
                    33, 33));

            g.setPaint(new GradientPaint(
                    0, 0, Color.WHITE,
                    0, h,
                    new Color(235, 246, 255)));

            g.fill(new RoundRectangle2D.Double(
                    1, 1,
                    w - 4,
                    h - 8,
                    33, 33));

            g.setColor(Color.WHITE);

            g.setStroke(new BasicStroke(2.5f));

            g.draw(new RoundRectangle2D.Double(
                    2, 2,
                    w - 6,
                    h - 10,
                    32, 32));

            g.dispose();

            super.paintComponent(graphics);
        }
    }

    private static final class HeaderPill extends JLabel {

        private static final long serialVersionUID = 1L;

        HeaderPill(String text) {

            super(text);

            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics graphics) {

            Graphics2D g =
                    (Graphics2D) graphics.create();

            g.setRenderingHint(
                    RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);

            g.setPaint(new GradientPaint(
                    0, 0,
                    new Color(43, 131, 221),
                    0, getHeight(),
                    new Color(21, 87, 165)));

            g.fillRoundRect(
                    0, 0,
                    getWidth(),
                    getHeight(),
                    getHeight(),
                    getHeight());

            g.dispose();

            super.paintComponent(graphics);
        }
    }

    private static final class PlayerRow extends JPanel {

        private static final long serialVersionUID = 1L;

        private final Player player;

        private boolean active;

        PlayerRow(Player player, boolean compact) {

            this.player = player;

            setOpaque(false);

            setLayout(
                    new BorderLayout(compact ? 6 : 11, 0));

            setPreferredSize(
                    new Dimension(
                            compact ? 130 : 260,
                            32));

            setMinimumSize(
                    new Dimension(0, 32));

            setMaximumSize(
                    new Dimension(Integer.MAX_VALUE, 32));

            setBorder(
                    BorderFactory.createEmptyBorder(
                            2,
                            compact ? 9 : 14,
                            2,
                            compact ? 7 : 12));

            setToolTipText(player.getName());

            JLabel coloredDot =
                    new JLabel("\u25cf");

            coloredDot.setForeground(
                    playerColor(player.getColor()));

            coloredDot.setFont(
                    new Font(Font.SANS_SERIF, Font.BOLD, 19));

            add(coloredDot, BorderLayout.WEST);

            JLabel name =
                    new JLabel(player.getName());

            name.setForeground(
                    new Color(25, 54, 106));

            name.setFont(
                    new Font(Font.SANS_SERIF, Font.BOLD, 15));

            add(name, BorderLayout.CENTER);
        }

        void setActive(boolean current) {

            active = current;

            repaint();
        }

        @Override
        protected void paintComponent(Graphics graphics) {

            Graphics2D g =
                    (Graphics2D) graphics.create();

            g.setRenderingHint(
                    RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);

            Color tint =
                    playerColor(player.getColor());

            g.setColor(active
                    ? new Color(
                            tint.getRed(),
                            tint.getGreen(),
                            tint.getBlue(),
                            40)
                    : new Color(222, 238, 255, 137));

            g.fillRoundRect(
                    2, 1,
                    getWidth() - 4,
                    getHeight() - 3,
                    23, 23);

            g.setColor(new Color(
                    tint.getRed(),
                    tint.getGreen(),
                    tint.getBlue(),
                    active ? 150 : 55));

            g.setStroke(new BasicStroke(
                    active ? 2.2f : 1.4f));

            g.drawRoundRect(
                    2, 1,
                    getWidth() - 4,
                    getHeight() - 3,
                    23, 23);

            g.dispose();

            super.paintComponent(graphics);
        }
    }
}