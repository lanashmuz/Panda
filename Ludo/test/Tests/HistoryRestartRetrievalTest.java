package Tests;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;

import javax.swing.SwingUtilities;

import Controller.GameController;
import Model.GameResult;
import Model.GameResultCsvReader;
import Model.GameResultCsvWriter;
import View.GameHistoryFrame;

/**
 * Verifies that saved game history (2-4 players across Easy, Medium, Hard)
 * remains retrievable via GameResultCsvReader and GameHistoryFrame across
 * separate JVM executions (application restarts).
 */
public class HistoryRestartRetrievalTest {

    public static void main(String[] args) throws Exception {
        if (args.length == 1 && "write".equals(args[0])) {
            Path csv = GameController.resolveHistoryPath();
            GameResultCsvWriter writer = new GameResultCsvWriter(csv);
            LocalDateTime ts = LocalDateTime.of(2026, 12, 16, 18, 30, 0);
            writer.append(new GameResult(1, "Easy", ts, List.of("Alice", "Bob"), 120));
            writer.append(new GameResult(2, "Medium", ts.plusMinutes(10), List.of("Alice", "Bob", "Charlie"), 645));
            writer.append(new GameResult(3, "Hard", ts.plusMinutes(25), List.of("Alice", "Bob", "Charlie", "Dana"), 1820));
            System.out.println("PASS: Process 1 wrote 3 completed games");
            System.exit(0);
        }

        if (args.length == 1 && "read".equals(args[0])) {
            Path csv = GameController.resolveHistoryPath();
            List<GameResult> results = new GameResultCsvReader(csv).readAll();
            check("Loaded all 3 games after restart", results.size() == 3);
            check("Easy 2-player record preserved",
                    "easy".equals(results.get(0).getDifficulty())
                            && results.get(0).getRankedPlayerNames().equals(List.of("Alice", "Bob")));
            check("Medium 3-player record preserved",
                    "medium".equals(results.get(1).getDifficulty())
                            && results.get(1).getRankedPlayerNames().equals(List.of("Alice", "Bob", "Charlie")));
            check("Hard 4-player record preserved",
                    "hard".equals(results.get(2).getDifficulty())
                            && results.get(2).getRankedPlayerNames().equals(List.of("Alice", "Bob", "Charlie", "Dana")));
            check("Next game ID continues at 4 after restart",
                    new GameResultCsvWriter(csv).getNextGameId() == 4);

            SwingUtilities.invokeAndWait(() -> {
                GameHistoryFrame frame = new GameHistoryFrame(csv);
                try {
                    frame.refreshHistory();
                    check("GameHistoryFrame displays 3 rows after restart", frame.getDisplayedRowCount() == 3);
                    check("GameHistoryFrame status shows Loaded 3", frame.getStatusText().contains("Loaded 3"));
                } finally {
                    frame.dispose();
                }
            });

            System.out.println("PASS: Process 2 verified CSV + UI retrieval after restart");
            System.exit(0);
        }

        Path tempDir = Files.createTempDirectory("panda-restart-retrieval-");
        try {
            runChild(tempDir, "write");
            runChild(tempDir, "read");
            System.out.println("ALL HISTORY RESTART RETRIEVAL CHECKS PASSED");
        } finally {
            try (var walk = Files.walk(tempDir)) {
                for (Path p : walk.sorted(Comparator.reverseOrder()).toList()) {
                    Files.deleteIfExists(p);
                }
            }
        }
    }

    private static void runChild(Path workDir, String mode) throws Exception {
        String[] cpEntries = System.getProperty("java.class.path")
                .split(Pattern.quote(File.pathSeparator), -1);
        for (int i = 0; i < cpEntries.length; i++) {
            cpEntries[i] = Path.of(cpEntries[i]).toAbsolutePath().normalize().toString();
        }
        String javaBin = Path.of(System.getProperty("java.home"), "bin",
                System.getProperty("os.name").startsWith("Windows") ? "java.exe" : "java").toString();

        Process process = new ProcessBuilder(
                javaBin, "-ea", "-cp", String.join(File.pathSeparator, cpEntries),
                HistoryRestartRetrievalTest.class.getName(), mode)
                .directory(workDir.toFile())
                .inheritIO()
                .start();

        if (!process.waitFor(60, TimeUnit.SECONDS)) {
            process.destroyForcibly();
            process.waitFor();
            throw new AssertionError("Child process timed out in mode: " + mode);
        }
        check("Child process succeeded (" + mode + ")", process.exitValue() == 0);
    }

    private static void check(String label, boolean cond) {
        if (!cond) {
            throw new AssertionError("FAILED: " + label);
        }
        System.out.println("PASS: " + label);
    }
}
