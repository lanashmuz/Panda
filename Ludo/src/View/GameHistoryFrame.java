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
import java.awt.GridLayout;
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
import javax.swing.SwingUtilities;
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
    // Shared Panda Ludo Club palette.
    private static final Color NAVY = GameTheme.NAVY;
    private static final Color BLUE = GameTheme.BLUE;
    private static final Color ROW_ALT = new Color(0xF5F8FC);
    private static final Color GRID = GameTheme.BORDER;
    private static final Color MUTED = GameTheme.MUTED;
    private final Path historyPath;
    private final DefaultTableModel tableModel;
    private final JLabel statusLabel;
    private Runnable onBackToMainMenu;
    public GameHistoryFrame(Path historyPath) {
        this.historyPath = Objects.requireNonNull(historyPath, "History path cannot be null.");
        setTitle("Panda Ludo - Game History");
        setMinimumSize(new Dimension(780, 480));
        setSize(1180, 680);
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
        statusLabel.setFont(GameTheme.font(Font.BOLD, 14));
        GameTheme.applyForeground(statusLabel, new Color(176, 32, 32));
        setContentPane(TextSizeSupport.frameContent(createContent(icon, tableModel, statusLabel, () -> {
            if (onBackToMainMenu != null) {
                onBackToMainMenu.run();
            }
        }, this::refreshHistory)));
    }
    // Keep the history UI separate from CSV loading and navigation.
    private static JPanel createContent(URL icon, DefaultTableModel model,
            JLabel status, Runnable onBack, Runnable onRefresh) {
        JPanel root = new HistoryBackground();
        root.setLayout(new BorderLayout(0, 16));
        root.setBorder(BorderFactory.createEmptyBorder(18, 22, 18, 22));
        JButton backButton = new HistoryButton("\u2190  Back to Main Menu", false);
        backButton.addActionListener(e -> onBack.run());
        JButton refreshButton = new HistoryButton("Refresh", true);
        refreshButton.addActionListener(e -> onRefresh.run());
        JLabel title = new JLabel("Game History", SwingConstants.CENTER);
        title.setForeground(Color.WHITE);
        title.setFont(GameTheme.font(Font.BOLD, 27));
        title.setIconTextGap(10);
        if (icon != null) {
            Image logo = new ImageIcon(icon).getImage()
                    .getScaledInstance(42, 42, Image.SCALE_SMOOTH);
            title.setIcon(new ImageIcon(logo));
        }
        // Balanced side areas keep the title centered at all supported sizes.
        JPanel header = new JPanel(new BorderLayout(10, 0)) {
            @Override protected void paintComponent(Graphics graphics) {
                Graphics2D g = (Graphics2D) graphics.create();
                GameTheme.configure(g);
                int w = getWidth(), h = getHeight();
                g.setPaint(new GradientPaint(0, 0, GameTheme.contrastColor(NAVY), w, h, GameTheme.contrastColor(GameTheme.NAVY_LIGHT)));
                g.fillRoundRect(0, 0, w, h, 20, 20);
                java.awt.Shape clip = new RoundRectangle2D.Double(0, 0, w, h, 20, 20);
                g.clip(clip);
                for (int i = 0; i < 4; i++) {
                    g.setColor(GameTheme.displayColor(GameTheme.PLAYER_COLORS.get(i)));
                    int start = i * w / 4;
                    g.fillRect(start, h - 5, (i + 1) * w / 4 - start, 5);
                }
                g.dispose();
            }
        };
        header.setOpaque(false);
        header.setBorder(BorderFactory.createEmptyBorder(8, 12, 13, 12));
        header.add(createHeaderActions(java.awt.FlowLayout.LEFT, backButton, refreshButton, false),
                BorderLayout.WEST);
        header.add(title, BorderLayout.CENTER);
        header.add(createHeaderActions(java.awt.FlowLayout.RIGHT, refreshButton, backButton, true),
                BorderLayout.EAST);
        JPanel top = new JPanel(new BorderLayout(0, 15));
        top.setOpaque(false);
        top.add(header, BorderLayout.NORTH);
        top.add(createSummary(model, status), BorderLayout.CENTER);
        root.add(top, BorderLayout.NORTH);
        JTable table = new HistoryTable(model);
        styleTable(table);
        JScrollPane scroll = new JScrollPane(table,
                ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        scroll.setColumnHeaderView(table.getTableHeader());
        scroll.getColumnHeader().setBackground(NAVY);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.setBackground(Color.WHITE);
        scroll.getViewport().setBackground(Color.WHITE);
        scroll.getVerticalScrollBar().setUnitIncrement(18);
        scroll.getHorizontalScrollBar().setUnitIncrement(18);
        JPanel card = new RoundedCard();
        card.setLayout(new BorderLayout(0, 12));
        card.setBorder(BorderFactory.createEmptyBorder(13, 14, 16, 14));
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
    /** Derived visual summary of the currently loaded history, not additional stored data. */
    private static JPanel createSummary(DefaultTableModel model, JLabel status) {
        JPanel summary = new JPanel(new GridLayout(1, 4, 12, 0));
        summary.setOpaque(false);
        String[] labels = {"Completed games", "Easy", "Medium", "Hard"};
        Color[] colors = {GameTheme.BLUE, GameTheme.GREEN,
                new Color(0xB77A13), GameTheme.RED};
        JLabel[] values = new JLabel[labels.length];
        for (int i = 0; i < labels.length; i++) {
            final Color accent = colors[i];
            JPanel metric = new RoundedCard(true) {
                @Override protected void paintComponent(Graphics graphics) {
                    super.paintComponent(graphics);
                    Graphics2D g = (Graphics2D) graphics.create();
                    GameTheme.configure(g);
                    g.setColor(GameTheme.displayColor(accent));
                    g.fillRoundRect(12, 16, 5, Math.max(1, getHeight() - 33), 5, 5);
                    g.dispose();
                }
            };
            metric.setLayout(new BorderLayout(0, 3));
            metric.setBorder(BorderFactory.createEmptyBorder(13, 28, 15, 12));
            JLabel caption = new JLabel(labels[i]);
            GameTheme.applyDarkForeground(caption, MUTED);
            caption.setFont(GameTheme.font(Font.BOLD, 13));
            values[i] = new JLabel("0");
            values[i].setFont(GameTheme.font(Font.BOLD, 28));
            GameTheme.applyDarkForeground(values[i], NAVY);
            metric.add(caption, BorderLayout.NORTH);
            metric.add(values[i], BorderLayout.CENTER);
            summary.add(metric);
        }
        Runnable update = () -> {
            boolean unavailable = "No access to the history file.".equals(status.getText());
            int[] counts = {model.getRowCount(), 0, 0, 0};
            for (int row = 0; row < model.getRowCount(); row++) {
                String difficulty = String.valueOf(model.getValueAt(row, 1));
                for (int i = 1; i < labels.length; i++) {
                    if (labels[i].equalsIgnoreCase(difficulty)) counts[i]++;
                }
            }
            for (int i = 0; i < values.length; i++) {
                values[i].setText(unavailable ? "—" : Integer.toString(counts[i]));
            }
        };
        // Coalesce a batch of row changes into one visual refresh.
        boolean[] queued = {false};
        Runnable schedule = () -> {
            if (queued[0]) return;
            queued[0] = true;
            SwingUtilities.invokeLater(() -> {
                queued[0] = false;
                update.run();
            });
        };
        model.addTableModelListener(event -> schedule.run());
        status.addPropertyChangeListener("text", event -> schedule.run());
        update.run();
        return summary;
    }
    // Equal side widths are recalculated during layout. Do not cache their widths:
    // font metrics can change when a frame is first shown on a scaled display.
    private static JPanel createHeaderActions(int alignment, JButton button,
            JButton otherButton, boolean includeAccessibility) {
        JPanel actions = new JPanel(new java.awt.FlowLayout(alignment, 4, 6)) {
            private static final long serialVersionUID = 1L;
            @Override
            public Dimension getPreferredSize() {
                Dimension first = button.getPreferredSize();
                Dimension second = otherButton.getPreferredSize();
                int backWidth = includeAccessibility ? second.width : first.width;
                int refreshWidth = includeAccessibility ? first.width : second.width;
                return new Dimension(
                        Math.max(backWidth, refreshWidth + 40) + 8,
                        Math.max(56, Math.max(first.height, second.height) + 12));
            }
        };
        actions.setOpaque(false);
        actions.add(button);
        if (includeAccessibility) {
            JButton accessibility = new AccessibilityButton();
            accessibility.setPreferredSize(new Dimension(36, 36));
            actions.add(accessibility);
        }
        return actions;
    }
    private static void styleTable(JTable table) {
        table.setRowHeight(48);
        table.setFont(GameTheme.font(Font.PLAIN, 14));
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
        header.setBackground(NAVY);
        header.setForeground(Color.WHITE);
        header.setFont(GameTheme.font(Font.BOLD, 14));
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
            setPreferredSize(new Dimension(0, 46));
        }
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value,
                boolean selected, boolean focused, int row, int column) {
            super.getTableCellRendererComponent(table, value, false, false, row, column);
            setText(String.valueOf(value));
            setOpaque(true);
            setBackground(NAVY);
            setForeground(Color.WHITE);
            setFont(GameTheme.font(Font.BOLD, 14));
            setHorizontalAlignment(SwingConstants.CENTER);
            setBorder(BorderFactory.createEmptyBorder(8, 5, 8, 5));
            return this;
        }
    }
    private static final class HistoryCellRenderer extends DefaultTableCellRenderer {
        private static final long serialVersionUID = 1L;
        private Color pillFill;
        HistoryCellRenderer() {
            putClientProperty("html.disable", Boolean.TRUE);
        }
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value,
                boolean selected, boolean focused, int row, int column) {
            super.getTableCellRendererComponent(table, value, selected, focused, row, column);
            setText(value == null ? "" : String.valueOf(value));
            setFont(GameTheme.font(column == 1 || column == 3 ? Font.BOLD : Font.PLAIN, 14));
            setBackground(selected ? table.getSelectionBackground()
                    : row % 2 == 0 ? Color.WHITE : ROW_ALT);
            setForeground(NAVY);
            setHorizontalAlignment(SwingConstants.CENTER);
            setBorder(BorderFactory.createEmptyBorder(3, 10, 3, 10));
            setOpaque(true);
            pillFill = null;
            if ("-".equals(value)) setForeground(MUTED);
            if (!selected && column == 3) {
                setBackground(new Color(0xFFF5DC));
                setForeground(new Color(0x815916));
            }
            if (!selected && column == 1) {
                if ("Easy".equals(value)) {
                    pillFill = new Color(0xE3F4EB);
                    setForeground(GameTheme.displayColor(new Color(0x176B43)));
                } else if ("Medium".equals(value)) {
                    pillFill = new Color(0xFFF0CE);
                    setForeground(GameTheme.displayColor(new Color(0x815916)));
                } else if ("Hard".equals(value)) {
                    pillFill = new Color(0xFBE6E8);
                    setForeground(GameTheme.displayColor(new Color(0xAD3342)));
                }
                if (pillFill != null) setOpaque(false);
            }
            return this;
        }
        @Override
        protected void paintComponent(Graphics graphics) {
            if (pillFill != null) {
                Graphics2D g = (Graphics2D) graphics.create();
                GameTheme.configure(g);
                g.setColor(GameTheme.contrastColor(getBackground()));
                g.fillRect(0, 0, getWidth(), getHeight());
                int width = Math.min(getWidth() - 12, Math.max(66,
                        g.getFontMetrics(getFont()).stringWidth(getText()) + 24));
                int height = Math.min(28, getHeight() - 6);
                g.setColor(GameTheme.displayColor(pillFill));
                g.fillRoundRect((getWidth() - width) / 2, (getHeight() - height) / 2,
                        width, height, 12, 12);
                g.dispose();
            }
            super.paintComponent(graphics);
        }
    }
    private static final class HistoryBackground extends JPanel {
        private static final long serialVersionUID = 1L;
        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth();
            int h = Math.max(1, getHeight());
            g.setPaint(new GradientPaint(0, 0, GameTheme.darkSurface(new Color(0xE9EFF6)),
                    w, h, GameTheme.darkSurface(GameTheme.BACKGROUND)));
            g.fillRect(0, 0, w, h);
            if (!GameTheme.highContrast()) {
                g.setColor(new Color(255, 255, 255, 80));
                g.fill(new Ellipse2D.Double(-120, h * .18, 360, 275));
                g.fill(new Ellipse2D.Double(w - 230, h * .60, 460, 290));
            }
            g.dispose();
        }
    }
    private static class RoundedCard extends JPanel {
        private static final long serialVersionUID = 1L;
        private final boolean dark;
        RoundedCard() { this(false); }
        RoundedCard(boolean dark) {
            this.dark = dark;
            setOpaque(false);
        }
        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            double w = Math.max(1, getWidth() - 5);
            double h = Math.max(1, getHeight() - 6);
            g.setColor(new Color(20, 44, 76, 28));
            g.fill(new RoundRectangle2D.Double(3, 5, w, h, 20, 20));
            g.setColor(dark ? GameTheme.darkSurface(Color.WHITE) : Color.WHITE);
            g.fill(new RoundRectangle2D.Double(0, 0, w, h, 20, 20));
            g.setColor(dark ? GameTheme.darkBorder(GRID) : GameTheme.contrastColor(GRID));
            g.draw(new RoundRectangle2D.Double(0.5, 0.5, w - 1, h - 1, 20, 20));
            g.dispose();
        }
    }
    private static final class HistoryButton extends JButton {
        private static final long serialVersionUID = 1L;
        private final boolean primary;
        HistoryButton(String text, boolean primary) {
            super(text);
            this.primary = primary;
            setFont(GameTheme.font(Font.BOLD, 15));
            setForeground(Color.WHITE);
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
            if (primary) {
                Color top = primary ? GameTheme.actionColor(GameTheme.displayColor(GameTheme.BLUE)) : Color.WHITE;
                Color bottom = primary ? GameTheme.actionColor(GameTheme.displayColor(new Color(0x1C54A8))) : new Color(0xF1F5FA);
                if (pressed) {
                    top = top.darker();
                    bottom = bottom.darker();
                } else if (getModel().isRollover()) {
                    top = top.brighter();
                }
                g.setPaint(new GradientPaint(0, 0, top, 0, Math.max(1, h), bottom));
                g.fillRoundRect(1, 1, w - 2, h - 2, 13, 13);
                g.setColor(GameTheme.contrastColor(primary ? GameTheme.displayColor(new Color(0x6497DE)) : GRID));
                g.setStroke(new BasicStroke(1.2f));
                g.drawRoundRect(1, 1, w - 3, h - 3, 13, 13);
                if (isFocusOwner()) {
                    g.setColor(GameTheme.highContrast() && primary ? Color.BLACK : GameTheme.contrastColor(primary ? Color.WHITE : NAVY));
                    g.drawRoundRect(4, 4, w - 9, h - 9, 9, 9);
                }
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
            g.setColor(GameTheme.highContrast() ? (primary ? Color.BLACK : Color.WHITE) : GameTheme.contrastColor(!isEnabled() ? MUTED : !primary && (getModel().isRollover() || isFocusOwner()) ? new Color(0xBBD8FF) : getForeground()));
            g.drawString(text, textX, textY);
            g.dispose();
        }
    }
    public void refreshHistory() {
        tableModel.setRowCount(0);
        if (Files.notExists(historyPath) || !Files.isReadable(historyPath)) {
            GameTheme.applyForeground(statusLabel, new Color(176, 32, 32));
            statusLabel.setText("No access to the history file.");
            return;
        }
        try {
            List<GameResult> results = new GameResultCsvReader(historyPath).readAll();
            if (results.isEmpty()) {
                GameTheme.applyForeground(statusLabel, new Color(31, 61, 107));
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
            GameTheme.applyForeground(statusLabel, new Color(31, 61, 107));
            statusLabel.setText("Loaded " + results.size() + " completed game(s).");
        } catch (IOException e) {
            GameTheme.applyForeground(statusLabel, new Color(176, 32, 32));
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
