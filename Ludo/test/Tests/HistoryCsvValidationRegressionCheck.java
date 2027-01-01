package Tests;

import java.awt.Component;
import java.awt.Container;
import java.awt.GraphicsEnvironment;
import java.awt.Window;
import java.io.File;
import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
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
import Model.GameResult;
import Model.GameResultCsvReader;
import Model.GameResultCsvWriter;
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

// Focused HIS-08 regression: invalid history must not be read, assigned a new
// ID, or appended to. GUI checks use the original history error and warning UI.
public final class HistoryCsvValidationRegressionCheck {
    private static final String HEADER =
            "gameID,difficulty,timestamp(DD/MM/YYYY; HH:MM:SS),"
            + "1st_place_name,2nd_place_name,3rd_place_name,"
            + "4rd_place_name,game_duration(HH:MM:SS)";
    private static final String STAMP = "18/12/2026;13:05:09";
    private static final LocalDateTime TIME = LocalDateTime.of(2026, 12, 18, 13, 5, 9);
    private static final String H = HEADER + "\n";
    private static final String GOOD = "1,easy," + STAMP + ",A,B,,,00:00:05\n";
    private static final String SECOND = "2,medium," + STAMP + ",C,D,E,,00:00:08\n";
    private static final String MARKER = ".his08-test";
    private static final String CHILD = "--isolated";
    private static final String WARNING =
            "Warning: Game results could not be saved to game history.";
    private static final String NO_ACCESS = "No access to the history file.";

    public static void main(String[] args) throws Exception {
        if (args.length == 1 && args[0].equals("--headless")) {
            Path temp = Files.createTempDirectory("panda-his08-model-");
            try {
                modelChecks(temp, false);
                System.out.println("HIS-08 MODEL CHECKS PASSED (GUI checks not run)");
            } finally { deleteTree(temp); }
            return;
        }
        if (args.length == 1 && args[0].equals(CHILD)) {
            int exit = 1;
            try {
                check(Files.isRegularFile(Path.of(MARKER)), "Missing isolation marker");
                Path working = Path.of("").toAbsolutePath();
                check(GameController.resolveHistoryPath().equals(
                        working.resolve("data/game-history.csv")),
                        "Controller history must be confined to the test directory");
                check(!GraphicsEnvironment.isHeadless(), "Desktop required for full HIS-08");
                modelChecks(working, true);
                SwingUtilities.invokeAndWait(() -> {
                    try { saveWarningChecks(); }
                    catch (Exception e) { throw new RuntimeException(e); }
                });
                System.out.println("\nHIS-08 CSV VALIDATION REGRESSION PASSED");
                exit = 0;
            } catch (Throwable t) {
                t.printStackTrace();
                System.err.println("HIS-08 CSV VALIDATION REGRESSION FAILED");
            } finally {
                SwingUtilities.invokeAndWait(() -> {
                    for (Window w : Window.getWindows()) w.dispose();
                });
                System.exit(exit);
            }
            return;
        }

        check(!GraphicsEnvironment.isHeadless(),
                "Run as Java Application on a desktop, or use --headless for model checks only.");
        isolatedRun();
    }

    private static void isolatedRun() throws Exception {
        Path temp = Files.createTempDirectory("panda-his08-");
        Process child = null;
        try {
            Files.createFile(temp.resolve(MARKER));
            String[] cp = System.getProperty("java.class.path")
                    .split(Pattern.quote(File.pathSeparator), -1);
            for (int i = 0; i < cp.length; i++)
                cp[i] = Path.of(cp[i]).toAbsolutePath().normalize().toString();
            String java = Path.of(System.getProperty("java.home"), "bin",
                    System.getProperty("os.name").startsWith("Windows")
                            ? "java.exe" : "java").toString();
            child = new ProcessBuilder(java, "-ea", "-cp",
                    String.join(File.pathSeparator, cp),
                    HistoryCsvValidationRegressionCheck.class.getName(), CHILD)
                    .directory(temp.toFile()).inheritIO().start();
            check(child.waitFor(150, TimeUnit.SECONDS), "HIS-08 timed out");
            check(child.exitValue() == 0, "HIS-08 child failed");
        } finally {
            if (child != null && child.isAlive()) {
                child.destroyForcibly();
                child.waitFor();
            }
            deleteTree(temp);
        }
        System.out.println("Temporary directory removed; production files untouched.");
    }

    private record InvalidCase(String name, String csv) {}

    private static void modelChecks(Path root, boolean gui) throws Exception {
        Path csv = root.resolve("model-history.csv");
        GameResultCsvReader reader = new GameResultCsvReader(csv);
        GameResultCsvWriter writer = new GameResultCsvWriter(csv);
        // Preserve the old valid history behavior before testing corruption.
        check(reader.readAll().isEmpty() && writer.getNextGameId() == 1, "Missing history");
        Files.writeString(csv, "");
        check(reader.readAll().isEmpty() && writer.getNextGameId() == 1, "Empty history");
        Files.writeString(csv, H);
        check(reader.readAll().isEmpty() && writer.getNextGameId() == 1, "Header-only history");
        System.out.println("PASS: missing, empty and header-only histories");

        Files.writeString(csv, H + GOOD.stripTrailing());
        byte[] original = Files.readAllBytes(csv);
        writer.append(result(5, "Medium", List.of("Bob, Jr.", "Alice \"Ace\"", "First\nLine"), 3605));
        writer.append(result(9, "Hard", List.of("A", "B", "C", "D"), 360005));
        byte[] changed = Files.readAllBytes(csv);
        check(changed.length > original.length
                && Arrays.equals(original, Arrays.copyOf(changed, original.length)),
                "Valid append changed existing bytes");
        List<GameResult> loaded = reader.readAll();
        check(loaded.size() == 3 && writer.getNextGameId() == 10, "Valid history or ID continuity");
        check(loaded.get(1).getRankedPlayerNames().equals(
                List.of("Bob, Jr.", "Alice \"Ace\"", "First\nLine")), "Lost CSV escaping");
        check(loaded.get(2).getDurationSeconds() == 360005, "Long duration not preserved");
        check(loaded.get(0).getTimestamp().equals(TIME), "Timestamp changed");
        byte[] valid = Files.readAllBytes(csv);
        rejects(() -> writer.append(result(5, "Easy", List.of("A", "B"), 1)),
                "Duplicate appended ID");
        sameBytes(csv, valid, "Duplicate append");
        rejects(() -> writer.append(new GameResult(10, "Easy",
                LocalDateTime.of(10000, 1, 1, 0, 0), List.of("A", "B"), 1)),
                "Unrepresentable new timestamp");
        sameBytes(csv, valid, "Unrepresentable new timestamp");
        System.out.println("PASS: valid append without final newline, 2-4 players, quotes, multiline names, ID gaps");

        Files.writeString(csv, H + "7,hard,29/02/2024;23:59:59,A,B,,,00:00:00\n");
        check(reader.readAll().get(0).getTimestamp().equals(
                LocalDateTime.of(2024, 2, 29, 23, 59, 59)), "Valid leap day rejected");
        check(writer.getNextGameId() == 8, "Leap-day history ID wrong");
        writer.append(result(8, "Easy", List.of("A", "B"), Long.MAX_VALUE));
        check(reader.readAll().get(1).getDurationSeconds() == Long.MAX_VALUE, "Maximum duration changed");
        System.out.println("PASS: valid leap day and maximum supported duration");

        List<InvalidCase> cases = List.of(
                new InvalidCase("wrong header", "wrong,header\n" + GOOD),
                new InvalidCase("missing column", H + GOOD + "2,easy," + STAMP + ",A,B,,00:00:05\n"),
                new InvalidCase("extra column", H + GOOD + SECOND.stripTrailing() + ",extra\n"),
                new InvalidCase("duplicate ID", H + GOOD + GOOD),
                new InvalidCase("non-positive ID", H + GOOD + SECOND.replaceFirst("2,", "0,")),
                new InvalidCase("non-numeric ID", H + GOOD + SECOND.replaceFirst("2,", "abc,")),
                new InvalidCase("bad timestamp syntax", H + GOOD + SECOND.replace(STAMP, "not-a-date")),
                new InvalidCase("impossible date", H + GOOD + SECOND.replace(STAMP, "31/02/2026;13:05:09")),
                new InvalidCase("non-leap February 29", H + GOOD + SECOND.replace(STAMP, "29/02/2026;13:05:09")),
                new InvalidCase("invalid month", H + GOOD + SECOND.replace(STAMP, "10/13/2026;13:05:09")),
                new InvalidCase("invalid hour", H + GOOD + SECOND.replace(STAMP, "18/12/2026;24:00:00")),
                new InvalidCase("invalid second", H + GOOD + SECOND.replace(STAMP, "18/12/2026;13:05:60")),
                new InvalidCase("year zero", H + GOOD + SECOND.replace(STAMP, "18/12/0000;13:05:09")),
                new InvalidCase("invalid duration", H + GOOD + SECOND.replace("00:00:08", "00:60:05")),
                new InvalidCase("negative duration", H + GOOD + SECOND.replace("00:00:08", "-01:00:05")),
                new InvalidCase("trailing duration separator", H + GOOD + SECOND.replace("00:00:08", "00:00:08:")),
                new InvalidCase("duration overflow", H + GOOD + SECOND.replace("00:00:08", "9223372036854775807:00:00")),
                new InvalidCase("unclosed quote", H + GOOD + "2,easy," + STAMP + ",\"Alice,Bob,,,00:00:05\n"),
                new InvalidCase("unquoted embedded quote", H + GOOD + "2,easy," + STAMP + ",A\"B,C,,,00:00:05\n"),
                new InvalidCase("text after closing quote", H + GOOD + "2,easy," + STAMP + ",\"A\"oops,B,,,00:00:05\n"),
                new InvalidCase("ranking gap", H + GOOD + "2,easy," + STAMP + ",A,,C,,00:00:05\n"),
                new InvalidCase("one ranked player", H + GOOD + "2,easy," + STAMP + ",A,,,,00:00:05\n"),
                new InvalidCase("invalid difficulty", H + GOOD + SECOND.replace(",medium,", ",impossible,")),
                new InvalidCase("invalid record in middle", H + GOOD
                        + SECOND.replace(STAMP, "31/04/2026;10:00:00")
                        + "3,hard," + STAMP + ",F,G,,,00:00:09\n")
        );

        GameHistoryFrame[] frame = {null};
        try {
            if (gui) {
                SwingUtilities.invokeAndWait(() -> frame[0] = new GameHistoryFrame(csv));
            }
            for (InvalidCase invalid : cases) {
                Files.writeString(csv, invalid.csv(), StandardCharsets.UTF_8);
                byte[] before = Files.readAllBytes(csv);
                rejects(reader::readAll, invalid.name() + " / reader");
                sameBytes(csv, before, invalid.name() + " / read");
                rejects(writer::getNextGameId, invalid.name() + " / next ID");
                sameBytes(csv, before, invalid.name() + " / next ID");
                rejects(() -> writer.append(result(100, "Easy", List.of("New A", "New B"), 1)),
                        invalid.name() + " / append");
                sameBytes(csv, before, invalid.name() + " / append");

                if (gui) {
                    SwingUtilities.invokeAndWait(() -> {
                        frame[0].refreshHistory();
                        check(frame[0].getDisplayedRowCount() == 0, invalid.name() + " / stale rows");
                        check(frame[0].getStatusText().equals(NO_ACCESS), invalid.name() + " / no error");
                    });
                    sameBytes(csv, before, invalid.name() + " / UI");
                }
                System.out.println("PASS: " + invalid.name()
                        + " | read/ID/append rejected | bytes preserved"
                        + (gui ? " | error displayed" : ""));
            }

            // Confirm recovery when the test history is repaired.
            Files.writeString(csv, H + GOOD + SECOND);
            check(reader.readAll().size() == 2 && writer.getNextGameId() == 3, "History recovery failed");
            if (gui) SwingUtilities.invokeAndWait(() -> {
                frame[0].refreshHistory();
                check(frame[0].getDisplayedRowCount() == 2, "History UI recovery failed");
            });
            System.out.println("PASS: valid history loads again after repair");
        } finally {
            if (frame[0] != null) SwingUtilities.invokeAndWait(frame[0]::dispose);
        }
    }

    // Exercise the actual game-end path, not merely direct writer calls.
    private static void saveWarningChecks() throws Exception {
        Path history = GameController.resolveHistoryPath();
        Files.createDirectories(history.getParent());

        Files.writeString(history, H + GOOD);
        completeAndInspect(false);
        check(new GameResultCsvReader(history).readAll().size() == 2, "Valid game was not saved");
        System.out.println("PASS: game-end success retains both results");

        Files.writeString(history, H + GOOD + SECOND.replace(STAMP, "31/02/2026;13:05:09"));
        byte[] before = Files.readAllBytes(history);
        completeAndInspect(true);
        sameBytes(history, before, "Game-end save on damaged history");
        System.out.println("PASS: game-end warning shown, ranking retained, corrupted history unchanged");
    }

    private static void completeAndInspect(boolean expectWarning) throws Exception {
        List<Player> players = List.of(new Player("Alice", "Red"), new Player("Bob", "Green"));
        GameConfiguration config = new GameConfiguration(players, "Medium");
        GameBoard board = BoardCreator.forDifficulty("Medium").createBoard(config);
        GameState state = new GameState(config, board.getCastles());
        GameSetupFrame setup = new GameSetupFrame();
        GameController controller = new GameController(setup, difficulty -> List.of());
        BoardPanel panel = new BoardPanel(board);
        panel.setGameState(state);
        DicePanel dice = new DicePanel(controller, true);
        GameSidebarPanel sidebar = new GameSidebarPanel(players, dice);
        GameFrame frame = new GameFrame(panel, sidebar);
        GameTimer timer = new GameTimer();
        timer.start();
        timer.stop();
        set(timer, "elapsedNanos", TimeUnit.SECONDS.toNanos(65));
        set(controller, "gameState", state);
        set(controller, "gameTimer", timer);
        set(controller, "dicePanel", dice);
        set(controller, "sidebarPanel", sidebar);
        set(controller, "gameFrame", frame);
        controller.initializeGame(players);
        state.addObserver(panel);

        for (Piece p : state.getPieces()) {
            if (p.getPlayerColor().equals("Red")) state.markPieceFinished(p);
        }

        List<String> labels = new ArrayList<>();
        boolean[] inspected = {false};
        javax.swing.Timer inspect = new javax.swing.Timer(100, e -> {
            for (Window window : frame.getOwnedWindows()) {
                if (window instanceof JDialog && window.isShowing()) {
                    collectLabels(window, labels);
                    inspected[0] = true;
                    ((javax.swing.Timer)e.getSource()).stop();
                    window.dispose();
                    break;
                }
            }
        });

        try {
            Method end = GameController.class.getDeclaredMethod("checkAndHandleGameEnd");
            end.setAccessible(true);
            inspect.start();
            check(Boolean.TRUE.equals(end.invoke(controller)), "Game did not finish");
            check(inspected[0], "No game-end dialog");
            check(labels.contains("1. Alice") && labels.contains("2. Bob")
                    && labels.contains("Game Duration: 00:01:05"), "Game result UI was lost");
            check(labels.contains(WARNING) == expectWarning, "Incorrect save-warning status");
        } finally {
            inspect.stop();
            frame.dispose();
            setup.dispose();
        }
    }

    private static GameResult result(long id, String mode, List<String> names, long duration) {
        return new GameResult(id, mode, TIME, names, duration);
    }

    @FunctionalInterface private interface IoAction { void run() throws IOException; }
    private static void rejects(IoAction action, String description) throws IOException {
        try {
            action.run();
        } catch (IOException expected) {
            return;
        }
        throw new AssertionError(description + " accepted invalid data");
    }

    private static void sameBytes(Path path, byte[] original, String description) throws IOException {
        check(Arrays.equals(original, Files.readAllBytes(path)), description + " modified original bytes");
    }

    private static void collectLabels(Component component, List<String> labels) {
        if (component instanceof JLabel label
                && (!WARNING.equals(label.getText()) || label.isShowing())) {
            labels.add(label.getText());
        }
        if (component instanceof Container container)
            for (Component child : container.getComponents()) collectLabels(child, labels);
    }

    private static void set(Object object, String name, Object value) throws Exception {
        Field f = object.getClass().getDeclaredField(name);
        f.setAccessible(true);
        f.set(object, value);
    }

    private static void deleteTree(Path root) throws IOException {
        try (var paths = Files.walk(root)) {
            for (Path p : paths.sorted(Comparator.reverseOrder()).toList()) Files.deleteIfExists(p);
        }
    }

    private static void check(boolean condition, String description) {
        if (!condition) throw new AssertionError(description);
    }
}
