package Tests;

import java.awt.GraphicsEnvironment;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.CountDownLatch;

import javax.swing.JFrame;
import javax.swing.SwingUtilities;

import Model.GameResult;
import Model.GameResultCsvReader;
import Model.GameResultCsvWriter;
import View.GameHistoryFrame;

/**
 * Opens the real Game History view with fictional results.
 * Does not read or modify the application's actual history.
 */
public class GameHistoryPreview {

    public static void main(String[] args) throws Exception {

        Path directory = Files.createTempDirectory("panda-history-preview-");
        Path history = directory.resolve("preview-history.csv");

        // Fallback cleanup if the preview process is stopped normally.
        directory.toFile().deleteOnExit();
        history.toFile().deleteOnExit();

        try {
            createSampleHistory(history);
            int count = new GameResultCsvReader(history).readAll().size();

            if (count != 24) {
                throw new AssertionError("Expected 24 fictional games.");
            }

            System.out.println("Preview: " + count + " fictional game results.");
            System.out.println("Production history is not accessed.");

            if (GraphicsEnvironment.isHeadless()) {
                System.out.println("Sample data validated; no desktop display available.");
                return;
            }

            CountDownLatch closed = new CountDownLatch(1);

            SwingUtilities.invokeAndWait(() -> {
                GameHistoryFrame frame = new GameHistoryFrame(history);
                frame.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);

                // In the standalone preview, Back simply closes this window.
                frame.setOnBackToMainMenu(frame::dispose);

                frame.addWindowListener(new WindowAdapter() {
                    @Override
                    public void windowClosed(WindowEvent e) {
                        closed.countDown();
                    }
                });

                frame.refreshHistory();

                // Use the same usable screen area as the real game.
                frame.setBounds(GraphicsEnvironment.getLocalGraphicsEnvironment()
                        .getMaximumWindowBounds());
                frame.setVisible(true);
            });

            // Keep the temporary history available until the window closes.
            closed.await();

        } finally {
            Files.deleteIfExists(history);
            Files.deleteIfExists(directory);
            System.out.println("Temporary preview history removed.");
        }
    }

    private static void createSampleHistory(Path path) throws Exception {
        GameResultCsvWriter writer = new GameResultCsvWriter(path);
        LocalDateTime date = LocalDateTime.of(2026, 12, 10, 10, 15, 32);

        String[] difficulties = {"Easy", "Medium", "Hard", "Medium", "Easy", "Hard"};

        List<List<String>> rankings = List.of(
                List.of("Alice", "Daniel"),
                List.of("Ben", "Maya", "Charlie"),
                List.of("Olivia", "Noah", "Emma", "Liam"),
                List.of("Daniel", "Charlie", "Alice", "Maya"),
                List.of("Maya", "Ben"),
                List.of("Noah", "Emma", "Olivia"),
                List.of("Alexandra", "Bob, Jr.", "Liam"),
                List.of("Charlie", "Alice", "Daniel", "Ben"));

        for (int i = 0; i < 24; i++) {
            String difficulty = difficulties[i % difficulties.length];
            List<String> players = rankings.get(i % rankings.size());
            long duration = 180 + (i * 173L) % 1800;
            writer.append(new GameResult(i + 1L, difficulty,
                    date.plusHours(i * 8L).plusMinutes(i * 7L),
                    players, duration));
        }
    }
}