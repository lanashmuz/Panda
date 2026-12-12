package View;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import java.io.IOException;
import java.net.URL;
import java.nio.file.Path;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

import javax.swing.BorderFactory;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;

import Model.GameResult;
import Model.GameResultCsvReader;

/**
 * Displays completed games loaded from the CSV history repository.
 */
public class GameHistoryFrame extends JFrame {

    private static final long serialVersionUID = 1L;
    private static final Color NAVY = new Color(25, 57, 112);

    private static final DateTimeFormatter DISPLAY_TIMESTAMP =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss", Locale.ROOT);

    private final Path historyPath;
    private final DefaultTableModel tableModel;
    private final JLabel statusLabel;
    private Runnable onBackToMainMenu;

    public GameHistoryFrame(Path historyPath) {
        super("Panda Ludo - Game History");
        this.historyPath = historyPath;

        URL icon = getClass().getResource("/View/Images/panda_app_icon.png");
        if (icon != null) {
            setIconImage(new ImageIcon(icon).getImage());
        }

        SkyBackground root = new SkyBackground();
        root.setLayout(new BorderLayout(12, 12));
        root.setBorder(BorderFactory.createEmptyBorder(16, 24, 20, 24));

        // Top bar with Back button and Title
        JPanel header = new JPanel(new BorderLayout(12, 0));
        header.setOpaque(false);

        PillButton backButton = new PillButton("\u2190  Back to Main Menu");
        backButton.setPreferredSize(new Dimension(250, 50));
        backButton.addActionListener(e -> {
            if (onBackToMainMenu != null) {
                onBackToMainMenu.run();
            }
        });
        header.add(backButton, BorderLayout.WEST);

        JLabel titleLabel = new JLabel("GAME HISTORY", SwingConstants.CENTER);
        titleLabel.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 34));
        titleLabel.setForeground(NAVY);
        header.add(titleLabel, BorderLayout.CENTER);

        // Spacer on the right to keep title truly centered
        JPanel spacer = new JPanel();
        spacer.setOpaque(false);
        spacer.setPreferredSize(new Dimension(250, 50));
        header.add(spacer, BorderLayout.EAST);

        root.add(header, BorderLayout.NORTH);

        // Rounded white card holding the table
        RoundedCard tableCard = new RoundedCard();
        tableCard.setLayout(new BorderLayout(0, 10));
        tableCard.setBorder(BorderFactory.createEmptyBorder(18, 20, 16, 20));

        String[] columns = {
                "Game ID", "Difficulty", "Date & Time",
                "1st Place", "2nd Place", "3rd Place", "4th Place", "Duration"
        };

        tableModel = new DefaultTableModel(columns, 0) {
            private static final long serialVersionUID = 1L;

            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        JTable historyTable = new JTable(tableModel);
        historyTable.setRowHeight(32);
        historyTable.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 15));
        historyTable.setForeground(NAVY);
        historyTable.setGridColor(new Color(220, 234, 248));
        historyTable.setSelectionBackground(new Color(220, 236, 255));
        historyTable.setSelectionForeground(NAVY);
        historyTable.getTableHeader().setFont(new Font(Font.SANS_SERIF, Font.BOLD, 15));
        historyTable.getTableHeader().setBackground(new Color(232, 244, 255));
        historyTable.getTableHeader().setForeground(NAVY);
        historyTable.setFillsViewportHeight(true);

        DefaultTableCellRenderer centerRenderer = new DefaultTableCellRenderer();
        centerRenderer.setHorizontalAlignment(SwingConstants.CENTER);
        for (int i = 0; i < columns.length; i++) {
            historyTable.getColumnModel().getColumn(i).setCellRenderer(centerRenderer);
        }

        JScrollPane scrollPane = new JScrollPane(historyTable);
        scrollPane.setBorder(BorderFactory.createLineBorder(new Color(195, 218, 240), 1));
        tableCard.add(scrollPane, BorderLayout.CENTER);

        statusLabel = new JLabel(" ", SwingConstants.LEFT);
        statusLabel.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 15));
        tableCard.add(statusLabel, BorderLayout.SOUTH);

        root.add(tableCard, BorderLayout.CENTER);
        setContentPane(root);

        setMinimumSize(new Dimension(900, 560));
        WindowManager.prepare(this);
    }

    public void setOnBackToMainMenu(Runnable onBackToMainMenu) {
        this.onBackToMainMenu = onBackToMainMenu;
    }

    /**
     * Reloads game records from disk and updates the table and status banner.
     */
    public void refreshHistory() {
        tableModel.setRowCount(0);
        try {
            List<GameResult> results = new GameResultCsvReader(historyPath).readAll();
            if (results.isEmpty()) {
                statusLabel.setForeground(new Color(80, 95, 115));
                statusLabel.setText("No completed games found in history yet.");
                return;
            }

            for (GameResult r : results) {
                List<String> ranks = r.getRankedPlayerNames();
                tableModel.addRow(new Object[] {
                        r.getGameId(),
                        capitalize(r.getDifficulty()),
                        DISPLAY_TIMESTAMP.format(r.getTimestamp()),
                        ranks.size() > 0 ? ranks.get(0) : "-",
                        ranks.size() > 1 ? ranks.get(1) : "-",
                        ranks.size() > 2 ? ranks.get(2) : "-",
                        ranks.size() > 3 ? ranks.get(3) : "-",
                        formatDuration(r.getDurationSeconds())
                });
            }

            statusLabel.setForeground(new Color(24, 119, 73));
            statusLabel.setText("Loaded " + results.size() + " completed game(s).");

        } catch (IOException ex) {
            statusLabel.setForeground(new Color(183, 49, 67));
            statusLabel.setText("Error loading game history: " + ex.getMessage());
        }
    }

    public int getDisplayedRowCount() {
        return tableModel.getRowCount();
    }

    public String getStatusText() {
        return statusLabel.getText();
    }

    private static String capitalize(String s) {
        if (s == null || s.isEmpty()) return "";
        return s.substring(0, 1).toUpperCase(Locale.ROOT) + s.substring(1).toLowerCase(Locale.ROOT);
    }

    private static String formatDuration(long seconds) {
        return String.format(Locale.ROOT, "%02d:%02d:%02d",
                seconds / 3600, (seconds % 3600) / 60, seconds % 60);
    }

    private static final class SkyBackground extends JPanel {
        private static final long serialVersionUID = 1L;

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth(), h = getHeight();
            g.setPaint(new GradientPaint(0, 0, new Color(152, 216, 252), 0, h, new Color(193, 235, 255)));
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
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth(), h = getHeight();
            g.setColor(new Color(26, 76, 131, 47));
            g.fill(new RoundRectangle2D.Double(3, 6, w - 7, h - 9, 35, 35));
            g.setColor(new Color(252, 254, 255));
            g.fill(new RoundRectangle2D.Double(2, 2, w - 6, h - 10, 34, 34));
            g.setColor(Color.WHITE);
            g.setStroke(new BasicStroke(3));
            g.draw(new RoundRectangle2D.Double(4, 4, w - 10, h - 14, 32, 32));
            g.dispose();
            super.paintComponent(graphics);
        }
    }

    private static final class PillButton extends JButton {
        private static final long serialVersionUID = 1L;

        PillButton(String text) {
            super(text);
            setFont(new Font(Font.SANS_SERIF, Font.BOLD, 17));
            setForeground(NAVY);
            setBorderPainted(false);
            setContentAreaFilled(false);
            setFocusPainted(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth(), h = getHeight();
            g.setColor(new Color(29, 84, 130, 42));
            g.fillRoundRect(4, 6, w - 8, h - 8, h, h);
            g.setPaint(new GradientPaint(0, 0, Color.WHITE, 0, h,
                    getModel().isRollover() ? new Color(210, 232, 250) : new Color(232, 245, 255)));
            g.fillRoundRect(2, 1, w - 6, h - 9, h, h);
            g.setColor(new Color(177, 211, 239));
            g.setStroke(new BasicStroke(2));
            g.drawRoundRect(2, 1, w - 6, h - 9, h, h);
            g.dispose();
            super.paintComponent(graphics);
        }
    }
}