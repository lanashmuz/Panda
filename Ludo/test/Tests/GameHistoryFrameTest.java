package Tests;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;

import javax.swing.SwingUtilities;

import Model.GameResult;
import Model.GameResultCsvWriter;
import View.GameHistoryFrame;

public class GameHistoryFrameTest {

    public static void main(String[] args) throws Exception {
        Path dir = Files.createTempDirectory("panda-history-ui-");
        Path csv = dir.resolve("game-history.csv");

        try {
            SwingUtilities.invokeAndWait(() -> {
                try {
                    GameHistoryFrame frame = new GameHistoryFrame(csv);

                    // 1. Missing history file shows empty table + no-access message
                    frame.refreshHistory();
                    check(frame.getDisplayedRowCount() == 0, "Expected 0 rows when file is missing");
                    check(frame.getStatusText().equals("No access to the history file."),
                            "Expected no-access message when file is missing");

                    // 2. Completing a game creates the CSV file with the official schema and populates the table
                    GameResultCsvWriter writer = new GameResultCsvWriter(csv);
                    LocalDateTime now = LocalDateTime.of(2026, 12, 10, 12, 0);
                    writer.append(new GameResult(1, "Easy", now, List.of("Alice", "Bob"), 90));
                    writer.append(new GameResult(2, "Hard", now, List.of("A", "B", "C", "D"), 450));

                    check(Files.exists(csv), "Expected CSV file to be created after game completion");

                    frame.refreshHistory();
                    check(frame.getDisplayedRowCount() == 2, "Expected 2 displayed rows");
                    check(frame.getStatusText().contains("Loaded 2"), "Expected loaded count");

                    // 3. Corrupted / unreadable file shows empty table + no-access message
                    Files.writeString(csv, "corrupted_header\n", StandardCharsets.UTF_8);
                    frame.refreshHistory();
                    check(frame.getDisplayedRowCount() == 0, "Expected 0 rows on unreadable/corrupted file");
                    check(frame.getStatusText().equals("No access to the history file."),
                            "Expected no-access message on corrupted file");

                    frame.dispose();
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            });
            System.out.println("ALL GameHistoryFrame UI TESTS PASSED");
        } finally {
            Files.deleteIfExists(csv);
            Files.deleteIfExists(dir);
        }
    }

    private static void check(boolean cond, String msg) {
        if (!cond) throw new AssertionError(msg);
    }
}