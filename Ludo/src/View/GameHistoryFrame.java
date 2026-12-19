package View;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.Point;
import java.awt.RenderingHints;
import java.awt.event.MouseEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import java.io.IOException;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Objects;

import javax.swing.BorderFactory;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JViewport;
import javax.swing.ScrollPaneConstants;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableColumn;

import Model.GameResult;
import Model.GameResultCsvReader;

public class GameHistoryFrame extends JFrame {

    private static final long serialVersionUID = 1L;
    private static final DateTimeFormatter DISPLAY_TIME_FORMAT =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");

    // The same sky-blue palette as the game board.
    private static final Color NAVY = new Color(25, 57, 112);
    private static final Color BLUE = new Color(31, 111, 204);
    private static final Color ROW_ALT = new Color(244, 249, 255);
    private static final Color GRID = new Color(220, 234, 247);
    private static final Color MUTED = new Color(104, 126, 156);

    private final Path historyPath;
    private final DefaultTableModel tableModel;
    private final JLabel statusLabel;
    private Runnable onBackToMainMenu;

    public GameHistoryFrame(Path historyPath) {
        this.historyPath = Objects.requireNonNull(historyPath, "History path cannot be null.");

        setTitle("Panda Ludo - Game History");
        setMinimumSize(new Dimension(780, 480));
        setSize(920, 560);
        setLocationRelativeTo(null);

        // Match the window/taskbar icon used by the other Panda Ludo frames.
        URL icon = getClass().getResource("/View/Images/panda_app_icon.png");
        if (icon != null) {
            setIconImage(new ImageIcon(icon).getImage());
        }

        String[] columns = {
            "Game ID", "Difficulty", "Timestamp",
            "1st Place", "2nd Place", "3rd Place", "4th Place", "Duration"
        };
        tableModel = new DefaultTableModel(columns, 0) {
            private static final long serialVersionUID = 1L;

            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        statusLabel = new JLabel("No access to the history file.", SwingConstants.LEFT);
        statusLabel.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 14));
        statusLabel.setForeground(new Color(176, 32, 32));

        setContentPane(createContent(icon, tableModel, statusLabel, () -> {
            if (onBackToMainMenu != null) {
                onBackToMainMenu.run();
            }
        }, this::refreshHistory));
    }

    // Keep the history UI separate from CSV loading and navigation.
    private static JPanel createContent(URL icon, DefaultTableModel model,
            JLabel status, Runnable onBack, Runnable onRefresh) {

        JPanel root = new SkyBackground();
        root.setLayout(new BorderLayout(0, 16));
        root.setBorder(BorderFactory.createEmptyBorder(18, 22, 18, 22));

        JButton backButton = new HistoryButton("Back to Main Menu", false);
        backButton.addActionListener(e -> onBack.run());

        JButton refreshButton = new HistoryButton("Refresh", true);
        refreshButton.addActionListener(e -> onRefresh.run());

        JLabel title = new JLabel("Game History", SwingConstants.CENTER);
        title.setForeground(NAVY);
        title.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 28));
        title.setIconTextGap(10);
        if (icon != null) {
            Image logo = new ImageIcon(icon).getImage()
                    .getScaledInstance(52, 52, Image.SCALE_SMOOTH);
            title.setIcon(new ImageIcon(logo));
        }

        // Balanced side areas keep the title centered at all supported sizes.
        JPanel header = new JPanel(new BorderLayout(10, 0));
        header.setOpaque(false);
        header.add(createHeaderActions(java.awt.FlowLayout.LEFT, backButton, refreshButton),
                BorderLayout.WEST);
        header.add(title, BorderLayout.CENTER);
        header.add(createHeaderActions(java.awt.FlowLayout.RIGHT, refreshButton, backButton),
                BorderLayout.EAST);
        root.add(header, BorderLayout.NORTH);

        JTable table = new HistoryTable(model);
        styleTable(table);

        JScrollPane scroll = new JScrollPane(table,
                ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        scroll.setColumnHeaderView(table.getTableHeader());
        scroll.getColumnHeader().setBackground(BLUE);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.setBackground(Color.WHITE);
        scroll.getViewport().setBackground(Color.WHITE);
        scroll.getVerticalScrollBar().setUnitIncrement(18);
        scroll.getHorizontalScrollBar().setUnitIncrement(18);

        JPanel card = new RoundedCard();
        card.setLayout(new BorderLayout(0, 12));
        card.setBorder(BorderFactory.createEmptyBorder(14, 14, 18, 14));
        card.add(scroll, BorderLayout.CENTER);

        JPanel footer = new JPanel(new BorderLayout());
        footer.setOpaque(false);
        footer.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, GRID),
                BorderFactory.createEmptyBorder(12, 6, 2, 6)));
        footer.add(status, BorderLayout.WEST);
        card.add(footer, BorderLayout.SOUTH);

        root.add(card, BorderLayout.CENTER);
        return root;
    }

    // Equal side widths are recalculated during layout. Do not cache their widths:
    // font metrics can change when a frame is first shown on a scaled display.
    private static JPanel createHeaderActions(int alignment, JButton button, JButton otherButton) {
        JPanel actions = new JPanel(new java.awt.FlowLayout(alignment, 4, 6)) {
            private static final long serialVersionUID = 1L;

            @Override
            public Dimension getPreferredSize() {
                Dimension first = button.getPreferredSize();
                Dimension second = otherButton.getPreferredSize();
                return new Dimension(
                        Math.max(first.width, second.width) + 8,
                        Math.max(56, Math.max(first.height, second.height) + 12));
            }
        };
        actions.setOpaque(false);
        actions.add(button);
        return actions;
    }

    private static void styleTable(JTable table) {
        table.setRowHeight(40);
        table.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 14));
        table.setForeground(NAVY);
        table.setBackground(Color.WHITE);
        table.setSelectionBackground(new Color(214, 234, 255));
        table.setSelectionForeground(NAVY);
        table.setShowVerticalLines(false);
        table.setShowHorizontalLines(true);
        table.setGridColor(GRID);
        table.setIntercellSpacing(new Dimension(0, 1));
        table.setFillsViewportHeight(true);
        table.setAutoResizeMode(JTable.AUTO_RESIZE_ALL_COLUMNS);
        table.setDefaultRenderer(Object.class, new HistoryCellRenderer());

        JTableHeader header = table.getTableHeader();
        header.setReorderingAllowed(false);
        header.setBackground(BLUE);
        header.setForeground(Color.WHITE);
        header.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 14));
        header.setDefaultRenderer(new HeaderRenderer());

        int[] min = {66, 90, 174, 96, 96, 96, 96, 94};
        int[] preferred = {85, 112, 190, 142, 142, 142, 142, 112};
        for (int i = 0; i < preferred.length; i++) {
            TableColumn column = table.getColumnModel().getColumn(i);
            column.setMinWidth(min[i]);
            column.setPreferredWidth(preferred[i]);
        }
    }

    // At small window sizes, scroll horizontally instead of clipping columns.
    private static final class HistoryTable extends JTable {
        private static final long serialVersionUID = 1L;

        HistoryTable(DefaultTableModel model) {
            super(model);
        }

        @Override
        public boolean getScrollableTracksViewportWidth() {
            if (getParent() instanceof JViewport viewport) {
                int required = 0;
                for (int i = 0; i < getColumnCount(); i++) {
                    required += getColumnModel().getColumn(i).getMinWidth();
                }
                return viewport.getWidth() >= required;
            }
            return super.getScrollableTracksViewportWidth();
        }

        // Long or multiline player names remain accessible without changing their values.
        @Override
        public String getToolTipText(MouseEvent event) {
            Point point = event.getPoint();
            int row = rowAtPoint(point);
            int column = columnAtPoint(point);
            if (row < 0 || column < 0) {
                return null;
            }
            Object value = getValueAt(row, column);
            if (value == null) {
                return null;
            }
            String text = String.valueOf(value)
                    .replace("&", "&amp;")
                    .replace("<", "&lt;")
                    .replace(">", "&gt;")
                    .replace("\r\n", "\n")
                    .replace("\r", "\n")
                    .replace("\n", "<br>");
            return "<html>" + text + "</html>";
        }
    }

    private static final class HeaderRenderer extends DefaultTableCellRenderer {
        private static final long serialVersionUID = 1L;

        HeaderRenderer() {
            setPreferredSize(new Dimension(0, 42));
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value,
                boolean selected, boolean focused, int row, int column) {
            super.getTableCellRendererComponent(table, value, false, false, row, column);
            setText(String.valueOf(value));
            setOpaque(true);
            setBackground(BLUE);
            setForeground(Color.WHITE);
            setFont(new Font(Font.SANS_SERIF, Font.BOLD, 14));
            setHorizontalAlignment(SwingConstants.CENTER);
            setBorder(BorderFactory.createEmptyBorder(8, 5, 8, 5));
            return this;
        }
    }

    private static final class HistoryCellRenderer extends DefaultTableCellRenderer {
        private static final long serialVersionUID = 1L;

        HistoryCellRenderer() {
            // Display user-entered names as text, not as HTML.
            putClientProperty("html.disable", Boolean.TRUE);
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value,
                boolean selected, boolean focused, int row, int column) {

            super.getTableCellRendererComponent(table, value, selected, focused, row, column);
            setText(value == null ? "" : String.valueOf(value));
            setFont(new Font(Font.SANS_SERIF,
                    column == 1 || column == 3 ? Font.BOLD : Font.PLAIN, 14));
            setForeground(table.getSelectionForeground());
            setBackground(selected ? table.getSelectionBackground()
                    : row % 2 == 0 ? Color.WHITE : ROW_ALT);
            setHorizontalAlignment(SwingConstants.CENTER);
            setBorder(BorderFactory.createEmptyBorder(3, 10, 3, 10));

            if (!selected) {
                setForeground(NAVY);
                if ("-".equals(value)) {
                    setForeground(MUTED);
                } else if (column == 1) {
                    if ("Easy".equals(value)) setForeground(new Color(30, 119, 72));
                    else if ("Medium".equals(value)) setForeground(new Color(145, 101, 21));
                    else if ("Hard".equals(value)) setForeground(new Color(167, 56, 66));
                }
            }
            return this;
        }
    }

    private static final class SkyBackground extends JPanel {
        private static final long serialVersionUID = 1L;

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth();
            int h = Math.max(1, getHeight());
            g.setPaint(new GradientPaint(0, 0, new Color(152, 216, 252),
                    0, h, new Color(193, 235, 255)));
            g.fillRect(0, 0, w, h);
            g.setColor(new Color(255, 255, 255, 52));
            g.fill(new Ellipse2D.Double(-120, h * .18, 360, 275));
            g.fill(new Ellipse2D.Double(w - 230, h * .60, 460, 290));
            g.dispose();
        }
    }

    private static final class RoundedCard extends JPanel {
        private static final long serialVersionUID = 1L;

        RoundedCard() {
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            double w = Math.max(1, getWidth() - 5);
            double h = Math.max(1, getHeight() - 6);
            g.setColor(new Color(26, 76, 131, 35));
            g.fill(new RoundRectangle2D.Double(3, 5, w, h, 28, 28));
            g.setColor(Color.WHITE);
            g.fill(new RoundRectangle2D.Double(0, 0, w, h, 28, 28));
            g.dispose();
        }
    }

    private static final class HistoryButton extends JButton {
        private static final long serialVersionUID = 1L;
        private final boolean primary;

        HistoryButton(String text, boolean primary) {
            super(text);
            this.primary = primary;
            setFont(new Font(Font.SANS_SERIF, Font.BOLD, 15));
            setForeground(primary ? Color.WHITE : NAVY);
            setBorder(BorderFactory.createEmptyBorder(10, 20, 10, 20));
            setBorderPainted(false);
            setContentAreaFilled(false);
            setOpaque(false);
            setFocusPainted(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setRolloverEnabled(true);
        }

        @Override
        public Dimension getPreferredSize() {
            FontMetrics metrics = getFontMetrics(getFont());
            return new Dimension(
                    Math.max(112, metrics.stringWidth(getText()) + 48),
                    Math.max(42, metrics.getHeight() + 20));
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth();
            int h = getHeight();
            boolean pressed = getModel().isPressed();
            Color top = primary ? new Color(67, 157, 246) : Color.WHITE;
            Color bottom = primary ? new Color(17, 104, 208) : new Color(233, 246, 255);
            if (pressed) {
                top = top.darker();
                bottom = bottom.darker();
            } else if (getModel().isRollover()) {
                top = top.brighter();
            }
            g.setPaint(new GradientPaint(0, 0, top, 0, Math.max(1, h), bottom));
            g.fillRoundRect(1, 1, w - 2, h - 2, 23, 23);
            g.setColor(primary ? new Color(24, 100, 189) : new Color(141, 187, 229));
            g.setStroke(new BasicStroke(1.2f));
            g.drawRoundRect(1, 1, w - 3, h - 3, 23, 23);
            if (isFocusOwner()) {
                g.setColor(primary ? Color.WHITE : NAVY);
                g.drawRoundRect(4, 4, w - 9, h - 9, 17, 17);
            }
            // Paint the entire label directly. Native Windows button UIs may reserve
            // additional insets and replace part of the text with an ellipsis.
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                    RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.setFont(getFont());
            FontMetrics metrics = g.getFontMetrics();
            String text = getText();
            int textX = (w - metrics.stringWidth(text)) / 2;
            int textY = (h - metrics.getHeight()) / 2 + metrics.getAscent();
            g.setColor(isEnabled() ? getForeground() : MUTED);
            g.drawString(text, textX, textY);

            g.dispose();
        }
    }

    public void refreshHistory() {
        tableModel.setRowCount(0);

        if (Files.notExists(historyPath) || !Files.isReadable(historyPath)) {
            statusLabel.setForeground(new Color(176, 32, 32));
            statusLabel.setText("No access to the history file.");
            return;
        }

        try {
            List<GameResult> results = new GameResultCsvReader(historyPath).readAll();
            if (results.isEmpty()) {
                statusLabel.setForeground(new Color(31, 61, 107));
                statusLabel.setText("No completed games found in history.");
                return;
            }

            for (GameResult r : results) {
                List<String> ranks = r.getRankedPlayerNames();
                String diff = r.getDifficulty();
                String formattedDiff = diff.substring(0, 1).toUpperCase() + diff.substring(1);

                tableModel.addRow(new Object[] {
                    r.getGameId(),
                    formattedDiff,
                    DISPLAY_TIME_FORMAT.format(r.getTimestamp()),
                    ranks.size() > 0 ? ranks.get(0) : "-",
                    ranks.size() > 1 ? ranks.get(1) : "-",
                    ranks.size() > 2 ? ranks.get(2) : "-",
                    ranks.size() > 3 ? ranks.get(3) : "-",
                    formatDuration(r.getDurationSeconds())
                });
            }

            statusLabel.setForeground(new Color(31, 61, 107));
            statusLabel.setText("Loaded " + results.size() + " completed game(s).");
        } catch (IOException e) {
            statusLabel.setForeground(new Color(176, 32, 32));
            statusLabel.setText("No access to the history file.");
        }
    }

    public void setOnBackToMainMenu(Runnable onBackToMainMenu) {
        this.onBackToMainMenu = onBackToMainMenu;
    }

    public int getDisplayedRowCount() {
        return tableModel.getRowCount();
    }

    public String getStatusText() {
        return statusLabel.getText();
    }

    private static String formatDuration(long seconds) {
        long hours = seconds / 3600;
        long minutes = (seconds % 3600) / 60;
        long secs = seconds % 60;
        return String.format("%02d:%02d:%02d", hours, minutes, secs);
    }
}