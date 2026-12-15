package View;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Objects;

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

public class GameHistoryFrame extends JFrame {

    private static final long serialVersionUID = 1L;
    private static final DateTimeFormatter DISPLAY_TIME_FORMAT =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");

    private final Path historyPath;
    private final DefaultTableModel tableModel;
    private final JLabel statusLabel;
    private Runnable onBackToMainMenu;

    public GameHistoryFrame(Path historyPath) {
        this.historyPath = Objects.requireNonNull(historyPath, "History path cannot be null.");

        setTitle("Panda - Game History");
        setMinimumSize(new Dimension(780, 480));
        setSize(920, 560);
        setLocationRelativeTo(null);

        JPanel root = new JPanel(new BorderLayout(12, 12));
        root.setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));
        root.setBackground(new Color(242, 247, 253));

        JButton backButton = new JButton("Back to Main Menu");
        backButton.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 14));
        backButton.addActionListener(e -> {
            if (onBackToMainMenu != null) {
                onBackToMainMenu.run();
            }
        });

        JButton refreshButton = new JButton("Refresh");
        refreshButton.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 14));
        refreshButton.addActionListener(e -> refreshHistory());

        JLabel titleLabel = new JLabel("Completed Games History", SwingConstants.CENTER);
        titleLabel.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 22));
        titleLabel.setForeground(new Color(26, 58, 113));

        JPanel leftActions = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        leftActions.setOpaque(false);
        leftActions.add(backButton);

        JPanel rightActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        rightActions.setOpaque(false);
        rightActions.add(refreshButton);

        JPanel headerPanel = new JPanel(new BorderLayout(8, 8));
        headerPanel.setOpaque(false);
        headerPanel.add(leftActions, BorderLayout.WEST);
        headerPanel.add(titleLabel, BorderLayout.CENTER);
        headerPanel.add(rightActions, BorderLayout.EAST);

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

        JTable historyTable = new JTable(tableModel);
        historyTable.setRowHeight(28);
        historyTable.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 14));
        historyTable.getTableHeader().setFont(new Font(Font.SANS_SERIF, Font.BOLD, 14));
        historyTable.setFillsViewportHeight(true);

        statusLabel = new JLabel("No access to the history file.", SwingConstants.CENTER);
        statusLabel.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 14));
        statusLabel.setForeground(new Color(176, 32, 32));

        root.add(headerPanel, BorderLayout.NORTH);
        root.add(new JScrollPane(historyTable), BorderLayout.CENTER);
        root.add(statusLabel, BorderLayout.SOUTH);

        setContentPane(root);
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