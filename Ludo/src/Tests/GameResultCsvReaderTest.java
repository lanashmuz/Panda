package Tests;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;

import Model.GameResult;
import Model.GameResultCsvReader;
import Model.GameResultCsvWriter;

public class GameResultCsvReaderTest {

    public static void main(String[] args) throws IOException {
        Path dir = Files.createTempDirectory("panda-reader-test-");
        Path csv = dir.resolve("game-history.csv");
        Path emptyCsv = dir.resolve("empty.csv");
        Path badCsv = dir.resolve("bad.csv");

        try {
            // 1. Missing file returns empty list
            GameResultCsvReader reader = new GameResultCsvReader(csv);
            check(reader.readAll().isEmpty(), "Missing file should return empty list");

            // 2. Empty file returns empty list
            Files.writeString(emptyCsv, "", StandardCharsets.UTF_8);
            check(new GameResultCsvReader(emptyCsv).readAll().isEmpty(), "Empty file should return empty list");

            // 3. Round-trip 2, 3, and 4 players + escaped characters + persistence across instances
            LocalDateTime ts = LocalDateTime.of(2026, 12, 10, 14, 25, 30);
            GameResultCsvWriter writer = new GameResultCsvWriter(csv);
            writer.append(new GameResult(1, "Easy", ts, List.of("Alice", "Bob"), 125));
            writer.append(new GameResult(2, "Medium", ts, List.of("Alice", "Bob", "Charlie"), 3665));
            writer.append(new GameResult(3, "Hard", ts, List.of("Alice, \"Pro\"", "Bob\nJr", "Charlie", "Dana"), 7200));

            List<GameResult> loaded = new GameResultCsvReader(csv).readAll();
            check(loaded.size() == 3, "Expected 3 loaded games");
            check(loaded.get(0).getRankedPlayerNames().equals(List.of("Alice", "Bob")), "2-player ranks mismatch");
            check(loaded.get(1).getRankedPlayerNames().equals(List.of("Alice", "Bob", "Charlie")), "3-player ranks mismatch");
            check(loaded.get(2).getRankedPlayerNames().equals(List.of("Alice, \"Pro\"", "Bob\nJr", "Charlie", "Dana")),
                    "4-player escaped ranks mismatch");
            check(loaded.get(2).getDifficulty().equals("hard"), "Difficulty mismatch");
            check(loaded.get(2).getDurationSeconds() == 7200, "Duration mismatch");

            // 4. Corrupted schema throws IOException
            Files.writeString(badCsv, "wrong,header\n", StandardCharsets.UTF_8);
            boolean threw = false;
            try {
                new GameResultCsvReader(badCsv).readAll();
            } catch (IOException expected) {
                threw = true;
            }
            check(threw, "Invalid header must throw IOException");

            System.out.println("ALL GameResultCsvReader TESTS PASSED");
        } finally {
            Files.deleteIfExists(csv);
            Files.deleteIfExists(emptyCsv);
            Files.deleteIfExists(badCsv);
            Files.deleteIfExists(dir);
        }
    }

    private static void check(boolean cond, String msg) {
        if (!cond) throw new AssertionError(msg);
    }
}