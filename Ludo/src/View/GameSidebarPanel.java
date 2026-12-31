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
import javax.swing.JLabel;
import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import javax.swing.SwingConstants;
import javax.swing.Scrollable;

import Model.Player;
import Model.GameEvent;
import Model.GameObserver;

/** Rounded sidebar cards. No gameplay logic lives here. */
public class GameSidebarPanel extends JPanel
                implements GameObserver, Scrollable {

        private static final long serialVersionUID = 1L;

        private static final Color STATUS_NAVY = GameTheme.TEXT;

        private static final Color WARNING_TEXT = new Color(0x79510F);

        private static final Color WARNING_TITLE = new Color(0x84530A);

        private static final Color SUCCESS_TEXT = new Color(0x12683A);

        private static final Color SUCCESS_TITLE = GameTheme.GREEN;

        private enum StatusTone {
                NORMAL, WARNING, SUCCESS
        }

        private final DicePanel dicePanel;
        private final JTextArea statusLabel;
        private final JLabel statusHeading;
        private final StatusCard statusContent;
        private final Section diceSection;
        private final Section playerSection;
        private final Section statusSection;
        private final JButton statusDetails;
        private static final int SECTION_GAP = 5;

        private final Map<Player, PlayerRow> playerRows = new LinkedHashMap<>();

        public GameSidebarPanel(
                        List<Player> players,
                        DicePanel dicePanel) {

                this.dicePanel = dicePanel;
                setOpaque(false);

                setLayout(null);

                setBorder(
                                BorderFactory.createEmptyBorder(0, 0, 1, 0));

                // Current turn and dice section.
                diceSection = new Section("CURRENT TURN & DICE", "");

                diceSection.addContent(dicePanel);

                add(diceSection);

                // Players section.
                playerSection = new Section("PLAYERS", "");

                JPanel list = new JPanel();

                list.setOpaque(false);

                list.setLayout(new GridLayout(0, 2, 4, 3));

                for (Player player : players) {

                        PlayerRow row = new PlayerRow(player, true);

                        playerRows.put(player, row);

                        list.add(row);

                }

                playerSection.addContent(list);

                add(playerSection);

                // Game status section.
                statusSection = new Section("GAME STATUS", "");

                statusContent = new StatusCard();

                statusHeading = new JLabel();

                statusHeading.setFont(
                                GameTheme.font(Font.BOLD, 15));

                GameTheme.applyDarkForeground(statusHeading, WARNING_TITLE);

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

                GameTheme.applyDarkForeground(statusLabel, STATUS_NAVY);

                statusLabel.setFont(
                                GameTheme.font(Font.BOLD, 15));

                statusContent.add(
                                statusLabel,
                                BorderLayout.CENTER);

                statusSection.addContent(statusContent);

                add(statusSection);

                statusDetails = new JButton("Details");
                statusDetails.setFont(GameTheme.font(Font.BOLD, 12));
                statusDetails.setMargin(new java.awt.Insets(0, 5, 0, 5));
                statusDetails.setBorder(GameTheme.lineBorder(GameTheme.BORDER, 1, true));
                GameTheme.applyDarkBackground(statusDetails, GameTheme.NAVY);
                GameTheme.applyDarkForeground(statusDetails, java.awt.Color.WHITE);
                statusDetails.setToolTipText("Read the complete game status");
                statusDetails.getAccessibleContext().setAccessibleName("Read the complete game status");
                statusDetails.addActionListener(e -> {
                        String title = statusContent.tone != StatusTone.NORMAL ? statusHeading.getText() : "Game Status";
                        if (statusContent.tone == StatusTone.WARNING) {
                                ExitConfirmation.showWarning(this, title, statusLabel.getText());
                        } else {
                                ExitConfirmation.showMessage(this, title, statusLabel.getText());
                        }
                });
                statusDetails.setVisible(false);
                statusSection.setHeaderAction(statusDetails);
        }

        /** Measure the wrapped message at the actual card width before laying out the column. */
        int preferredHeightForWidth(int width) {
                return diceSection.getPreferredSize().height
                        + playerSection.getPreferredSize().height
                        + preferredStatusHeight(width)
                        + 2 * SECTION_GAP + getInsets().bottom;
        }

        /** Preserve the enlarged fonts; omit redundant section headings only when space is tight. */
        int prepareForHeight(int width, int available) {
                int fullHeight = preferredHeightForWidth(width)
                        + diceSection.hiddenHeaderHeight() + playerSection.hiddenHeaderHeight();
                boolean hideDiceHeading = fullHeight > available;
                int withDiceAdjustment = fullHeight - (hideDiceHeading ? diceSection.headerHeight() : 0);
                boolean hidePlayersHeading = withDiceAdjustment > available;
                diceSection.setHeaderVisible(!hideDiceHeading);
                playerSection.setHeaderVisible(!hidePlayersHeading);
                return preferredHeightForWidth(width);
        }

        private int preferredStatusHeight(int width) {
                int contentWidth = width - statusSection.getInsets().left - statusSection.getInsets().right
                        - statusContent.getInsets().left - statusContent.getInsets().right;
                Dimension previousSize = statusLabel.getSize();
                statusLabel.setSize(Math.max(1, contentWidth), Math.max(1, previousSize.height));
                int textHeight = statusLabel.getPreferredSize().height;
                statusLabel.setSize(previousSize);
                return statusSection.fixedHeight() + statusContent.getInsets().top + statusContent.getInsets().bottom
                        + (statusContent.tone != StatusTone.NORMAL ? statusHeading.getPreferredSize().height + 3 : 0)
                        + textHeight;
        }

        @Override public Dimension getPreferredSize() {
                int width = getWidth() > 0 ? getWidth() : 330;
                return new Dimension(width, preferredHeightForWidth(width));
        }

        @Override public void doLayout() {
                int width = getWidth();
                int y = 0;
                int diceHeight = diceSection.getPreferredSize().height;
                diceSection.setBounds(0, y, width, diceHeight);
                y += diceHeight + SECTION_GAP;
                int playersHeight = playerSection.getPreferredSize().height;
                playerSection.setBounds(0, y, width, playersHeight);
                y += playersHeight + SECTION_GAP;
                int wanted = preferredStatusHeight(width);
                int statusHeight = Math.min(wanted, Math.max(0, getHeight() - y - getInsets().bottom));
                boolean overflow = statusHeight < wanted;
                statusDetails.setVisible(overflow);
                int lineHeight = statusLabel.getFontMetrics(statusLabel.getFont()).getHeight();
                int minimumWithHeading = statusSection.fixedHeight()
                        + (overflow ? Math.max(0, statusDetails.getPreferredSize().height - statusSection.headerHeight()) : 0)
                        + statusContent.getInsets().top + statusContent.getInsets().bottom
                        + statusHeading.getPreferredSize().height + 3 + lineHeight;
                statusHeading.setVisible(statusContent.tone != StatusTone.NORMAL && statusHeight >= minimumWithHeading);
                statusLabel.setToolTipText(overflow ? "<html>" + statusLabel.getText()
                        .replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                        .replace("\n", "<br>") + "</html>" : null);
                statusSection.setBounds(0, y, width, statusHeight);
        }

        public void setEnvironment(GameEnvironment environment) {
                dicePanel.setEnvironment(environment);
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

                boolean highlighted = tone != StatusTone.NORMAL;

                statusHeading.setText(
                                highlighted ? heading : "");

                statusHeading.setVisible(highlighted);

                GameTheme.applyDarkForeground(statusHeading,
                                tone == StatusTone.SUCCESS
                                                ? SUCCESS_TITLE
                                                : WARNING_TITLE);

                statusContent.setTone(tone);

                GameTheme.applyDarkForeground(statusLabel, switch (tone) {
                        case WARNING -> WARNING_TEXT;
                        case SUCCESS -> SUCCESS_TEXT;
                        case NORMAL -> STATUS_NAVY;
                });

                statusLabel.setFont(GameTheme.font(highlighted ? Font.PLAIN : Font.BOLD,
                                15));

                statusLabel.setText(message);

                revalidate();
                repaint();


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
                                                        3, 6, 4, 6));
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

                        Graphics2D g = (Graphics2D) graphics.create();

                        g.setRenderingHint(
                                        RenderingHints.KEY_ANTIALIASING,
                                        RenderingHints.VALUE_ANTIALIAS_ON);

                        g.setColor(GameTheme.darkSurface(tone == StatusTone.SUCCESS
                                        ? GameTheme.displayColor(new Color(235, 250, 240))
                                        : new Color(255, 247, 232)));

                        g.fillRoundRect(
                                        1, 1,
                                        getWidth() - 3,
                                        getHeight() - 3,
                                        15, 15);

                        g.setColor(tone == StatusTone.SUCCESS
                                        ? GameTheme.focusColor(GameTheme.displayColor(new Color(150, 210, 169)))
                                        : GameTheme.actionColor(new Color(225, 182, 110)));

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

                for (Map.Entry<Player, PlayerRow> entry : playerRows.entrySet()) {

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



        private static final class Section extends JPanel {

                private static final long serialVersionUID = 1L;

                private final JPanel body;
                private final JPanel header;
                private final JLabel heading;

                Section(String name, String symbol) {

                        setOpaque(false);

                        setLayout(new BorderLayout());

                        setBorder(
                                        BorderFactory.createEmptyBorder(
                                                        4, 8, 5, 8));

                        heading = new JLabel(name);

                        GameTheme.applyDarkForeground(heading, GameTheme.TEXT);

                        heading.setFont(
                                        GameTheme.font(Font.BOLD, 15));

                        heading.setHorizontalAlignment(
                                        SwingConstants.LEFT);

                        heading.setBorder(
                                        BorderFactory.createEmptyBorder(
                                                        0, 2, 2, 2));

                        header = new JPanel(new BorderLayout(4, 0));
                        header.setOpaque(false);
                        header.add(heading, BorderLayout.CENTER);
                        add(header, BorderLayout.NORTH);

                        body = new JPanel(new BorderLayout());

                        body.setOpaque(false);

                        body.setBorder(
                                        BorderFactory.createEmptyBorder(
                                                        1, 0, 0, 0));

                        add(body, BorderLayout.CENTER);
                }

                @Override
                public Dimension getMaximumSize() {

                        return new Dimension(
                                        Integer.MAX_VALUE,
                                        getPreferredSize().height);
                }

                void setHeaderAction(JButton action) {
                        header.add(action, BorderLayout.EAST);
                }

                void setHeaderVisible(boolean visible) {
                        if (header.isVisible() != visible) header.setVisible(visible);
                }

                int headerHeight() {
                        return heading.getPreferredSize().height;
                }

                int hiddenHeaderHeight() {
                        return header.isVisible() ? 0 : headerHeight();
                }

                int fixedHeight() {
                        return getInsets().top + getInsets().bottom + (header.isVisible() ? headerHeight() : 0)
                                + body.getInsets().top + body.getInsets().bottom;
                }

                void addContent(JPanel panel) {
                        body.add(panel, BorderLayout.CENTER);
                }

                @Override
                protected void paintComponent(Graphics graphics) {
                        super.paintComponent(graphics);
                        Graphics2D g = (Graphics2D) graphics.create();
                        GameTheme.configure(g);
                        int w = getWidth(), h = getHeight();
                        g.setColor(new Color(20, 44, 76, 19));
                        g.fillRoundRect(1, 3, w - 2, h - 3, 20, 20);
                        g.setColor(GameTheme.darkSurface(GameTheme.SURFACE));
                        g.fillRoundRect(0, 0, w - 1, h - 4, 20, 20);
                        g.setColor(GameTheme.darkBorder(GameTheme.BORDER));
                        g.drawRoundRect(0, 0, w - 1, h - 4, 20, 20);
                        g.dispose();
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

                        setBorder(
                                        BorderFactory.createEmptyBorder(
                                                        1,
                                                        compact ? 8 : 14,
                                                        1,
                                                        compact ? 5 : 12));

                        setToolTipText(player.getName());

                        JLabel coloredDot = new JLabel("\u25cf") {
                                @Override
                                protected void paintComponent(Graphics graphics) {
                                        if (!PlayerColorMarker.enabled()) {
                                                super.paintComponent(graphics);
                                                return;
                                        }
                                        int size = Math.min(17, Math.min(getWidth(), getHeight()));
                                        PlayerColorMarker.drawBadge((Graphics2D) graphics, player.getColor(),
                                                (getWidth() - size) / 2.0, (getHeight() - size) / 2.0, size);
                                }
                        };
                        coloredDot.getAccessibleContext().setAccessibleName(player.getColor() + " player");

                        coloredDot.setForeground(
                                        GameTheme.playerColor(player.getColor(), GameTheme.MUTED));

                        coloredDot.setFont(
                                        GameTheme.font(Font.BOLD, 19));

                        add(coloredDot, BorderLayout.WEST);

                        JLabel name = new JLabel(player.getName());

                        GameTheme.applyDarkForeground(name, GameTheme.TEXT);

                        name.setFont(
                                        GameTheme.font(Font.BOLD, 15));

                        add(name, BorderLayout.CENTER);
                }

                @Override public Dimension getPreferredSize() {
                        Dimension size = super.getPreferredSize();
                        return new Dimension(Math.max(125, size.width), Math.max(28, size.height + 2));
                }

                void setActive(boolean current) {

                        active = current;
                        setToolTipText(player.getName() + (current ? " (current turn)" : ""));
                        repaint();
                }

                @Override
                protected void paintComponent(Graphics graphics) {

                        Graphics2D g = (Graphics2D) graphics.create();

                        g.setRenderingHint(
                                        RenderingHints.KEY_ANTIALIASING,
                                        RenderingHints.VALUE_ANTIALIAS_ON);

                        Color tint = GameTheme.displayColor(GameTheme.playerColor(player.getColor(), GameTheme.MUTED));

                        g.setColor(GameTheme.darkSurface(active
                                        ? new Color(
                                                        tint.getRed(),
                                                        tint.getGreen(),
                                                        tint.getBlue(),
                                                        40)
                                        : new Color(0xF4F7FB)));

                        g.fillRoundRect(
                                        2, 1,
                                        getWidth() - 4,
                                        getHeight() - 3,
                                        12, 12);

                        g.setColor(GameTheme.highContrast()
                                        ? (active ? GameTheme.focusColor(tint) : GameTheme.darkBorder(GameTheme.BORDER))
                                        : new Color(tint.getRed(), tint.getGreen(), tint.getBlue(), active ? 205 : 45));

                        g.setStroke(new BasicStroke(
                                        active ? 2.0f : 1.0f));

                        g.drawRoundRect(
                                        2, 1,
                                        getWidth() - 4,
                                        getHeight() - 3,
                                        12, 12);

                        if (active) {
                                g.setColor(tint);
                                g.fillRoundRect(3, 5, 4, getHeight() - 10, 4, 4);
                        }
                        g.dispose();

                        super.paintComponent(graphics);
                }
        }
}
