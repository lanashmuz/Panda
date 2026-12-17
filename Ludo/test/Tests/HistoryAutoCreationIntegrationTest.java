package Tests;

import java.awt.Window;
import java.io.File;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;

import javax.swing.JDialog;
import javax.swing.SwingUtilities;

import Controller.GameController;
import Model.BoardCreator;
import Model.GameBoard;
import Model.GameConfiguration;
import Model.GameResult;
import Model.GameResultCsvReader;
import Model.GameState;
import Model.GameTimer;
import Model.Piece;
import Model.Player;
import View.BoardPanel;
import View.DicePanel;
import View.GameFrame;
import View.GameHistoryFrame;
import View.GameSetupFrame;
import View.GameSidebarPanel;

/**
 * Verifies that when no history file exists, GameHistoryFrame shows an empty table
 * with "No access to the history file.", and completing a game automatically creates
 * data/game-history.csv using the mandatory schema.
 */
public class HistoryAutoCreationIntegrationTest {

    private static int passed = 0;

    public static void main(String[] args) throws Exception {
        if (args.length == 1 && "child".equals(args[0])) {
            try {
                SwingUtilities.invokeAndWait(() -> {
                    try {
                        runEndToEndMissingHistoryFlow();
                    } catch (Exception e) {
                        throw new RuntimeException(e);
                    }
                });
                System.out.println("ALL HISTORY AUTO-CREATION CHECKS PASSED: " + passed);
                System.exit(0);
            } catch (Throwable t) {
                t.printStackTrace();
                System.exit(1);
            }
        }

        // Run in an isolated temporary directory so real project history is untouched.
        Path tempDir = Files.createTempDirectory("panda-history-autocreate-");
        String[] cpEntries = System.getProperty("java.class.path")
                .split(Pattern.quote(File.pathSeparator), -1);
        for (int i = 0; i < cpEntries.length; i++) {
            cpEntries[i] = Path.of(cpEntries[i]).toAbsolutePath().normalize().toString();
        }
        String javaBin = Path.of(System.getProperty("java.home"), "bin",
                System.getProperty("os.name").startsWith("Windows") ? "java.exe" : "java").toString();

        Process process = new ProcessBuilder(
                javaBin, "-ea", "-cp", String.join(File.pathSeparator, cpEntries),
                HistoryAutoCreationIntegrationTest.class.getName(), "child")
                .directory(tempDir.toFile())
                .inheritIO()
                .start();

        try {
            if (!process.waitFor(90, TimeUnit.SECONDS)) {
                process.destroyForcibly();
                process.waitFor();
                throw new AssertionError("HistoryAutoCreationIntegrationTest timed out.");
            }
            check("Isolated child JVM exited cleanly", process.exitValue() == 0);
        } finally {
            try (var walk = Files.walk(tempDir)) {
                for (Path p : walk.sorted(Comparator.reverseOrder()).toList()) {
                    Files.deleteIfExists(p);
                }
            }
        }
    }

    private static void runEndToEndMissingHistoryFlow() throws Exception {
        Path historyPath = GameController.resolveHistoryPath();

        // 1. Confirm neither the data folder nor the history CSV exists initially.
        check("History file does not exist initially", Files.notExists(historyPath));
        check("Data directory does not exist initially", Files.notExists(historyPath.getParent()));

        GameHistoryFrame historyFrame = new GameHistoryFrame(historyPath);
        try {
            // 2. Opening Game History before any game finishes shows 0 rows + no-access message.
            historyFrame.refreshHistory();
            check("Empty table shown when history file is missing",
                    historyFrame.getDisplayedRowCount() == 0);
            check("No-access message shown when history file is missing",
                    "No access to the history file.".equals(historyFrame.getStatusText()));

            // 3. Complete a 2-player Hard game with NO pre-existing history file.
            completeSimulatedGame("Hard", 2, 125);

            check("History file was automatically created after 1st game",
                    Files.isRegularFile(historyPath));

            List<String> linesAfterFirst = Files.readAllLines(historyPath, StandardCharsets.UTF_8);
            check("Created file contains exact mandatory header + 1 record",
                    linesAfterFirst.size() == 2
                            && GameResultCsvReader.HEADER.equals(linesAfterFirst.get(0)));

            String[] firstCols = linesAfterFirst.get(1).split(",", -1);
            check("First auto-created record has 8 columns, gameID=1, difficulty=hard, and empty 3rd/4th ranks",
                    firstCols.length == 8
                            && "1".equals(firstCols[0])
                            && "hard".equals(firstCols[1])
                            && "Alice".equals(firstCols[3])
                            && "Bob".equals(firstCols[4])
                            && firstCols[5].isEmpty()
                            && firstCols[6].isEmpty()
                            && "00:02:05".equals(firstCols[7]));

            // 4. Refreshing GameHistoryFrame now loads the newly created CSV file.
            historyFrame.refreshHistory();
            check("GameHistoryFrame displays 1 row after auto-creation",
                    historyFrame.getDisplayedRowCount() == 1);
            check("GameHistoryFrame status shows loaded count",
                    historyFrame.getStatusText().contains("Loaded 1"));

            // 5. Complete a 3-player Medium game and a 4-player Easy game to verify appending.
            completeSimulatedGame("Medium", 3, 3661);
            completeSimulatedGame("Easy", 4, 540);

            List<GameResult> allResults = new GameResultCsvReader(historyPath).readAll();
            check("All 3 completed games are readable via GameResultCsvReader",
                    allResults.size() == 3
                            && allResults.get(0).getGameId() == 1
                            && allResults.get(1).getGameId() == 2
                            && allResults.get(2).getGameId() == 3);
            check("3-player and 4-player rankings preserved accurately",
                    allResults.get(1).getRankedPlayerNames().equals(List.of("Alice", "Bob", "Charlie"))
                            && allResults.get(2).getRankedPlayerNames().equals(List.of("Alice", "Bob", "Charlie", "Dana")));

            historyFrame.refreshHistory();
            check("GameHistoryFrame displays all 3 games after refresh",
                    historyFrame.getDisplayedRowCount() == 3);
        } finally {
            historyFrame.dispose();
        }
    }

    private static void completeSimulatedGame(String difficulty, int playerCount, long durationSeconds)
            throws Exception {
        List<Player> players = List.of(
                new Player("Alice", "Red"),
                new Player("Bob", "Green"),
                new Player("Charlie", "Yellow"),
                new Player("Dana", "Blue")).subList(0, playerCount);

        GameConfiguration config = new GameConfiguration(players, difficulty);
        GameBoard board = BoardCreator.forDifficulty(difficulty).createBoard(config);
        GameState state = new GameState(config, board.getCastles());

        GameSetupFrame setup = new GameSetupFrame();
        GameController controller = new GameController(setup, diff -> List.of());

        BoardPanel boardPanel = new BoardPanel(board);
        boardPanel.setGameState(state);

        DicePanel dice = new DicePanel(controller, !"Easy".equalsIgnoreCase(difficulty));
        GameSidebarPanel sidebar = new GameSidebarPanel(players, dice);
        GameFrame frame = new GameFrame(boardPanel, sidebar);

        GameTimer timer = new GameTimer();
        timer.start();
        timer.stop();
        setField(timer, "elapsedNanos", TimeUnit.SECONDS.toNanos(durationSeconds));

        setField(controller, "board", board);
        setField(controller, "gameState", state);
        setField(controller, "gameTimer", timer);
        setField(controller, "dicePanel", dice);
        setField(controller, "sidebarPanel", sidebar);
        setField(controller, "gameFrame", frame);

        controller.initializeGame(players);
        state.addObserver(boardPanel);

        // Finish N - 1 players so checkAndHandleGameEnd() triggers game completion & CSV save.
        for (int i = 0; i < playerCount - 1; i++) {
            String color = players.get(i).getColor();
            for (Piece piece : state.getPieces()) {
                if (color.equals(piece.getPlayerColor())) {
                    state.markPieceFinished(piece);
                }
            }
        }

        javax.swing.Timer closeDialog = new javax.swing.Timer(40, e -> {
            for (Window window : frame.getOwnedWindows()) {
                if (window instanceof JDialog && window.isShowing()) {
                    window.dispose();
                }
            }
        });
        closeDialog.start();

        try {
            Method checkEnd = GameController.class.getDeclaredMethod("checkAndHandleGameEnd");
            checkEnd.setAccessible(true);
            boolean ended = Boolean.TRUE.equals(checkEnd.invoke(controller));
            check("Game ended cleanly for " + difficulty.toLowerCase(Locale.ROOT)
                    + " (" + playerCount + " players)", ended);
        } finally {
            closeDialog.stop();
            frame.dispose();
            setup.dispose();
        }
    }

    private static void setField(Object target, String name, Object value) throws Exception {
        Field f = target.getClass().getDeclaredField(name);
        f.setAccessible(true);
        f.set(target, value);
    }

    private static void check(String label, boolean condition) {
        if (!condition) {
            throw new AssertionError("FAILED: " + label);
        }
        passed++;
        System.out.println("PASS: " + label);
    }
}