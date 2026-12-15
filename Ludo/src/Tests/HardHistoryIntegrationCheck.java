package Tests;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;

import Model.GameResult;
import Model.GameResultCsvReader;
import Model.GameResultCsvWriter;

public class HardHistoryIntegrationCheck {

    public static void main(String[] args) throws Exception {
        Path tempDir = Files.createTempDirectory("panda-hard-integration-");
        Path historyFile = tempDir.resolve("data").resolve("game-history.csv");

        try {
            GameResultCsvWriter writer = new GameResultCsvWriter(historyFile);
            long id = writer.getNextGameId();
            GameResult hardGame = new GameResult(
                    id, "Hard", LocalDateTime.now(),
                    List.of("Lana", "Stav", "Hila", "Shira"), 1420);
            writer.append(hardGame);

            List<GameResult> loaded = new GameResultCsvReader(historyFile).readAll();
            if (loaded.size() != 1 || !"hard".equals(loaded.get(0).getDifficulty())
                    || loaded.get(0).getRankedPlayerNames().size() != 4) {
                throw new AssertionError("Hard game history round-trip failed.");
            }

            System.out.println("PASS: Hard game saved and retrieved from game-history.csv");
        } finally {
            Files.deleteIfExists(historyFile);
            Files.deleteIfExists(historyFile.getParent());
            Files.deleteIfExists(tempDir);
        }
    }
}