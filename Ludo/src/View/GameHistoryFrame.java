package View;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.io.IOException;
import java.nio.file.Path;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableModel;

import Model.GameResult;
import Model.GameResultCsvReader;

/**
 * Displays completed games loaded from the CSV history repository.
 */
public class GameHistoryFrame extends JFrame {

    private static final DateTimeFormatter DISPLAY_TIMESTAMP =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss", Locale.ROOT);

    private final Path historyPath;
    private final DefaultTableModel tableModel;
    private final JLabel statusLabel;
    private Runnable onBackToMainMenu;

    public GameHistoryFrame(Path historyPath) {
        super("Panda Ludo - Game History");
        this.historyPath = historyPath;

        setLayout(new BorderLayout(12, 12));
        getContentPane().setBackground(new Color(245, 247, 250));

        JLabel titleLabel = new JLabel("Completed Games History", SwingConstants.CENTER);
        titleLabel.setFont(new Font("SansSerif", Font.BOLD, 24));
        titleLabel.setBorder(BorderFactory.createEmptyBorder(16, 16, 4, 16));
        add(titleLabel, BorderLayout.NORTH);

        String[] columns = {
                "Game ID", "Difficulty", "Date & Time",
                "1st Place", "2nd Place", "3rd Place", "4th Place", "Duration"
        };

        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        JTable historyTable = new JTable(tableModel);
        historyTable.setRowHeight(28);
        historyTable.setFont(new Font("SansSerif", Font.PLAIN, 14));
        historyTable.getTableHeader().setFont(new Font("SansSerif", Font.BOLD, 14));
        historyTable.setFillsViewportHeight(true);

        JScrollPane scrollPane = new JScrollPane(historyTable);
        scrollPane.setBorder(BorderFactory.createEmptyBorder(0, 20, 0, 20));
        add(scrollPane, BorderLayout.CENTER);

        JPanel bottomPanel = new JPanel(new BorderLayout(10, 10));
        bottomPanel.setBorder(BorderFactory.createEmptyBorder(8, 20, 16, 20));
        bottomPanel.setOpaque(false);

        statusLabel = new JLabel(" ", SwingConstants.LEFT);
        statusLabel.setFont(new Font("SansSerif", Font.BOLD, 14));
        bottomPanel.add(statusLabel, BorderLayout.CENTER);

        JButton backButton = new JButton("Back to Main Menu");
        backButton.setFont(new Font("SansSerif", Font.BOLD, 14));
        backButton.addActionListener(e -> {
            if (onBackToMainMenu != null) {
                onBackToMainMenu.run();
            }
        });
        bottomPanel.add(backButton, BorderLayout.EAST);

        add(bottomPanel, BorderLayout.SOUTH);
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
                statusLabel.setForeground(new Color(80, 90, 100));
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

            statusLabel.setForeground(new Color(34, 110, 60));
            statusLabel.setText("Loaded " + results.size() + " completed game(s).");

        } catch (IOException ex) {
            statusLabel.setForeground(new Color(180, 35, 35));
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
}