package Tests;

import java.awt.Component;
import java.awt.Container;
import java.awt.Window;
import java.io.File;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;

import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.SwingUtilities;

import Controller.GameController;
import Model.BoardCreator;
import Model.GameBoard;
import Model.GameConfiguration;
import Model.GameState;
import Model.GameTimer;
import Model.Piece;
import Model.Player;
import View.BoardPanel;
import View.DicePanel;
import View.GameFrame;
import View.GameSetupFrame;
import View.GameSidebarPanel;

// Checks the game-end dialog when history saving succeeds or fails.
public class HistorySaveWarningCheck {

    private static final String WARNING =
            "Warning: Game results could not be saved to game history.";

    public static void main(String[] args) throws Exception {

        if (args.length > 0 && args[0].equals("child")) {
            try {
                SwingUtilities.invokeAndWait(() -> {
                    try {
                        runCase("Easy", 2, 65, false);

                        check(Files.readAllLines(
                        		Path.of("data", "game-history.csv")).size() == 2,
                                "Successful result not saved");

                        Files.writeString(
                        		Path.of("data", "game-history.csv"),
                                "invalid_header\n");

                        runCase("Medium", 4, 1115, true);

                        check(Files.readString(
                        		Path.of("data", "game-history.csv"))
                                .equals("invalid_header\n"),
                                "Invalid history overwritten");

                    } catch (Exception e) {
                        throw new RuntimeException(e);
                    }
                });

                System.out.println(
                        "ALL HISTORY SAVE WARNING CHECKS PASSED");

                System.exit(0);

            } catch (Throwable e) {
                e.printStackTrace();
                System.exit(1);
            }
        }

        // Run in an isolated directory.
        Path temp = Files.createTempDirectory(
                "panda-history-warning-");

        String[] entries = System.getProperty("java.class.path")
                .split(Pattern.quote(File.pathSeparator), -1);

        for (int i = 0; i < entries.length; i++) {
            entries[i] = Path.of(entries[i])
                    .toAbsolutePath().normalize().toString();
        }

        String java = Path.of(
                System.getProperty("java.home"), "bin",
                System.getProperty("os.name").startsWith("Windows")
                        ? "java.exe" : "java").toString();

        List<String> command = new ArrayList<>(List.of(
                java, "-cp",
                String.join(File.pathSeparator, entries),
                HistorySaveWarningCheck.class.getName(),
                "child"));

        try {
            Process child = new ProcessBuilder(command)
                    .directory(temp.toFile())
                    .inheritIO()
                    .start();

            try {
                check(child.waitFor(60, TimeUnit.SECONDS),
                        "Test timed out");

                check(child.exitValue() == 0,
                        "History warning test failed");

            } finally {
                if (child.isAlive()) {
                    child.destroyForcibly();
                    child.waitFor();
                }
            }

        } finally {
        	Files.deleteIfExists(temp.resolve("data").resolve("game-history.csv"));
        	Files.deleteIfExists(temp.resolve("data"));
        	Files.deleteIfExists(temp);
        }
    }

    private static void runCase(
            String difficulty, int count,
            long duration, boolean expectWarning) throws Exception {

        List<Player> players = List.of(
                new Player("Alice", "Red"),
                new Player("Bob", "Green"),
                new Player("Charlie", "Yellow"),
                new Player("Dana", "Blue"))
                .subList(0, count);

        GameConfiguration config =
                new GameConfiguration(players, difficulty);

        GameBoard board = BoardCreator.forDifficulty(difficulty)
                .createBoard(config);

        GameState state =
                new GameState(config, board.getCastles());

        GameSetupFrame setup = new GameSetupFrame();
        GameController controller = new GameController(
                setup, questionDifficulty -> java.util.List.of());
        BoardPanel boardPanel = new BoardPanel(board);
        boardPanel.setGameState(state);

        DicePanel dice =
                new DicePanel(controller, difficulty.equals("Medium"));

        GameSidebarPanel sidebar =
                new GameSidebarPanel(players, dice);

        GameFrame frame = new GameFrame(boardPanel, sidebar);

        GameTimer timer = new GameTimer();
        timer.start();
        timer.stop();

        // Set a known elapsed duration in the test fixture.
        setField(timer, "elapsedNanos",
                TimeUnit.SECONDS.toNanos(duration));

        setField(controller, "gameState", state);
        setField(controller, "gameTimer", timer);
        setField(controller, "dicePanel", dice);
        setField(controller, "sidebarPanel", sidebar);
        setField(controller, "gameFrame", frame);

        controller.initializeGame(players);
        state.addObserver(boardPanel);

        // Complete all but the last player.
        for (int i = 0; i < count - 1; i++) {
            for (Piece piece : state.getPieces()) {
                if (piece.getPlayerColor()
                        .equals(players.get(i).getColor())) {

                    state.markPieceFinished(piece);
                }
            }
        }

        String formatted = String.format(
                "%02d:%02d:%02d",
                duration / 3600,
                duration / 60 % 60,
                duration % 60);

        List<String> expected = new ArrayList<>(List.of(
                "Difficulty: " + difficulty,
                "Game Duration: " + formatted,
                "Final Rankings:"));

        for (int i = 0; i < count; i++) {
            expected.add(
                    (i + 1) + ". " + players.get(i).getName());
        }

        List<String> labels = new ArrayList<>();
        boolean[] inspected = {false};

        // Inspect and close the real game-end dialog.
        javax.swing.Timer inspect =
                new javax.swing.Timer(100, event -> {

            for (Window window : frame.getOwnedWindows()) {

                if (window instanceof JDialog
                        && window.isShowing()) {

                    collectLabels(window, labels);
                    inspected[0] = true;

                    ((javax.swing.Timer) event.getSource()).stop();

                    window.dispose();
                    break;
                }
            }
        });

        try {
            Method end = GameController.class.getDeclaredMethod(
                    "checkAndHandleGameEnd");

            end.setAccessible(true);

            System.out.println(
                    "Checking " + difficulty
                            + " / " + count + " players");

            inspect.start();

            check(Boolean.TRUE.equals(end.invoke(controller)),
                    "Game did not end");

            check(inspected[0],
                    "No visible game-end dialog was inspected");

            for (String line : expected) {
                check(labels.contains(line),
                        "Missing dialog text: " + line);
            }

            check(labels.contains(WARNING)
                    == expectWarning,
                    "Unexpected warning state");

            System.out.println(
                    "PASS: " + difficulty
                            + " / warning correct / rankings retained");

        } finally {
            inspect.stop();
            frame.dispose();
            setup.dispose();
        }
    }

    private static void collectLabels(
            Component component, List<String> labels) {

        // A hidden warning is not a warning shown to the user.
        if (component instanceof JLabel label
                && (!WARNING.equals(label.getText()) || label.isShowing())) {
            labels.add(label.getText());
        }

        if (component instanceof Container container) {
            for (Component child : container.getComponents()) {
                collectLabels(child, labels);
            }
        }
    }

    private static void setField(
            Object object, String name, Object value) throws Exception {

        Field field = object.getClass().getDeclaredField(name);
        field.setAccessible(true);
        field.set(object, value);
    }

    private static void check(boolean condition, String message) {

        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
