package Tests;

import java.awt.Window;
import java.io.File;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;

import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;

import Controller.GameController;
import Model.BoardCreator;
import Model.GameBoard;
import Model.GameConfiguration;
import Model.GameEvent;
import Model.GameObserver;
import Model.GameState;
import Model.GameTimer;
import Model.Piece;
import Model.Player;
import View.BoardPanel;
import View.DicePanel;
import View.GameFrame;
import View.GameSetupFrame;
import View.GameSidebarPanel;

/** US-07: integration of game completion, final ranking and CSV persistence. */
public class GameCompletionIntegrationCheck {
	private static final Path HISTORY = Path.of("data", "game-history.csv");
    private static final String HEADER = "gameID,difficulty,timestamp(DD/MM/YYYY; HH:MM:SS),"
            + "1st_place_name,2nd_place_name,3rd_place_name,4rd_place_name,game_duration(HH:MM:SS)";

    public static void main(String[] args) throws Exception {
        // The controller uses a relative history path. Isolate it in a child process.
        if (args.length == 1 && "child".equals(args[0])) {
            try {
                SwingUtilities.invokeAndWait(() -> {
                    try {
                        int id = 0;
                        for (String difficulty : List.of("Easy", "Medium")) {
                            for (int count = 2; count <= 4; count++) {
                                runCase(difficulty, count, ++id);
                            }
                        }
                    } catch (Exception e) {
                        throw new RuntimeException(e);
                    }
                });
                System.out.println("ALL GAME COMPLETION INTEGRATION CHECKS PASSED: 6 scenarios");
                System.exit(0);
            } catch (Throwable e) {
                e.printStackTrace();
                System.exit(1);
            }
        }
        Path temp = Files.createTempDirectory("panda-completion-test-");
        String[] entries = System.getProperty("java.class.path")
                .split(Pattern.quote(File.pathSeparator), -1);
        for (int i = 0; i < entries.length; i++) {
            entries[i] = Path.of(entries[i]).toAbsolutePath().normalize().toString();
        }
        String java = Path.of(System.getProperty("java.home"), "bin",
                System.getProperty("os.name").startsWith("Windows") ? "java.exe" : "java").toString();
        Process process = new ProcessBuilder(java, "-cp", String.join(File.pathSeparator, entries),
                GameCompletionIntegrationCheck.class.getName(), "child")
                .directory(temp.toFile()).inheritIO().start();
        try {
            if (!process.waitFor(90, TimeUnit.SECONDS)) {
                process.destroyForcibly();
                process.waitFor();
                throw new AssertionError("Completion test timed out");
            }
            check(process.exitValue() == 0, "Completion integration check failed");
        } finally {
            if (process.isAlive()) { process.destroyForcibly(); process.waitFor(); }
            Files.deleteIfExists(temp.resolve(HISTORY));
            Files.deleteIfExists(temp.resolve("data"));
            Files.deleteIfExists(temp);
        }
    }

    private static void runCase(String difficulty, int count, int id) throws Exception {
        List<Player> players = List.of(new Player("Alice", "Red"), new Player("Bob", "Green"),
                new Player("Charlie", "Yellow"), new Player("Dana", "Blue")).subList(0, count);
        GameConfiguration config = new GameConfiguration(players, difficulty);
        GameBoard board = BoardCreator.forDifficulty(difficulty).createBoard(config);
        GameState state = new GameState(config, board.getCastles());
        GameSetupFrame setup = new GameSetupFrame();
        GameController controller = new GameController(
                setup, questionDifficulty -> java.util.List.of());        
        TrackingBoard boardPanel = new TrackingBoard(board);
        boardPanel.setGameState(state);
        DicePanel dice = new DicePanel(controller, difficulty.equals("Medium"));
        GameSidebarPanel sidebar = new GameSidebarPanel(players, dice);
        GameFrame frame = new GameFrame(boardPanel, sidebar);
        GameTimer timer = new GameTimer();
        timer.start();
        // Make the timer nonzero without waiting for a full match.
        setField(timer, "startNanos", System.nanoTime() - TimeUnit.SECONDS.toNanos(65L * id));
        setField(controller, "gameState", state);
        setField(controller, "gameTimer", timer);
        setField(controller, "dicePanel", dice);
        setField(controller, "sidebarPanel", sidebar);
        setField(controller, "gameFrame", frame);
        controller.initializeGame(players);
        state.addObserver(boardPanel);
        // Records game completion notifications.
        List<GameEvent> gameEndEvents = new ArrayList<>();

        GameObserver endObserver = event -> {
            if (event.getType() == GameEvent.Type.GAME_ENDED) {
                gameEndEvents.add(event);
            }
        };

        state.addObserver(endObserver);
        dice.setRollEnabled(true);
        JButton rollButton = (JButton) field(dice, "rollButton").get(dice);
        Method end = GameController.class.getDeclaredMethod(
                "checkAndHandleGameEnd");
        end.setAccessible(true);
        int[] dialogs = {0};
        javax.swing.Timer closeDialog = new javax.swing.Timer(50, e -> {
            for (Window window : frame.getOwnedWindows()) {
                if (window instanceof JDialog && window.isShowing()) {
                    dialogs[0]++;
                    window.dispose();
                }
            }
        });
        closeDialog.start();
        try {
            List<String> previous = history();
            check(previous.size() == (id == 1 ? 0 : id), "Unexpected existing record count");
            // Leave Alice last with three finished pieces: she must still be ranked last.
            List<Piece> remaining = piecesOf(state, players.get(0));
            check(remaining.size() == 4, "Expected four pieces per player");
            for (int i = 0; i < 3; i++) state.markPieceFinished(remaining.get(i));
            check(!players.get(0).hasFinishedGame(), "Remaining player finished early");
            // Finish in reverse join order, checking that the game stays active until N-1 finish.
            for (int p = count - 1; p >= 1; p--) {
                List<Piece> pieces = piecesOf(state, players.get(p));
                check(pieces.size() == 4, "Expected four pieces per player");
                for (int i = 0; i < 3; i++) state.markPieceFinished(pieces.get(i));
                check(!invokeEnd(end, controller), "Game ended before enough players finished");
                check(timer.isRunning() && rollButton.isEnabled(), "Game controls stopped too early");
                check(history().equals(previous), "Incomplete game was saved");
                check(dialogs[0] == 0, "Premature result dialog");
                if (p > 1) {
                    state.markPieceFinished(pieces.get(3));
                    check(!invokeEnd(end, controller), "Game ended while at least two players remained");
                    check(history().equals(previous), "Incomplete game was saved");
                } else {
                    state.markPieceFinished(pieces.get(3));
                }
            }
            check(gameEndEvents.isEmpty(), "Premature game ended notification");
            LocalDateTime before = LocalDateTime.now().withNano(0);
            check(invokeEnd(end, controller), "Game did not end when N-1 players finished");
            LocalDateTime after = LocalDateTime.now().withNano(0);
            check(dialogs[0] == 1, "Expected one game-over dialog");
            // Verify that exactly one completion event was published.
            check(gameEndEvents.size() == 1,
                    "Expected exactly one game ended notification");

            // Verify that the event contains the correct winner.
            Player winner = players.get(count - 1);

            check(gameEndEvents.get(0).getPlayer() == winner,
                    "Incorrect winner in game ended event");

            // Verify the sidebar response to the completion event.
            JTextArea statusLabel = (JTextArea)
                    field(sidebar, "statusLabel").get(sidebar);

            check(statusLabel.getText().equals(
                    "Game Over! Winner: " + winner.getName()),
                    "Incorrect game over status");
            check(boardPanel.gameEndNotifications == 1,
                    "Incorrect number of board completion notifications");
            check(!timer.isRunning() && !rollButton.isEnabled(), "Timer or dice still active");
            check(players.get(0).hasFinishedGame(), "Last player not marked inactive");
            check(state.getPiecePosition(remaining.get(3)).getZone() != GameState.PieceZone.FINISHED,
                    "Remaining player's last piece was incorrectly moved to finish");
            List<String> saved = history();
            check(saved.size() == id + 1 && HEADER.equals(saved.get(0)), "Incorrect history schema or record count");
            if (!previous.isEmpty()) check(saved.subList(0, previous.size()).equals(previous), "Previous games modified");
            String[] columns = saved.get(id).split(",", -1);
            check(columns.length == 8, "Expected eight CSV columns");
            check(columns[0].equals(Integer.toString(id)), "Incorrect game ID");
            check(columns[1].equals(difficulty.toLowerCase(Locale.ROOT)), "Incorrect difficulty");
            LocalDateTime timestamp = LocalDateTime.parse(columns[2], DateTimeFormatter.ofPattern("dd/MM/uuuu;HH:mm:ss"));
            check(!timestamp.isBefore(before) && !timestamp.isAfter(after), "Incorrect completion timestamp");
            for (int rank = 0; rank < 4; rank++) {
                String expected = rank < count ? players.get(count - 1 - rank).getName() : "";
                check(columns[3 + rank].equals(expected), "Incorrect rank " + (rank + 1));
            }
            long seconds = timer.getElapsedSeconds();
            check(seconds >= 65L * id, "Unexpected elapsed duration");
            String duration = String.format(Locale.ROOT, "%02d:%02d:%02d", seconds / 3600, seconds / 60 % 60, seconds % 60);
            check(columns[7].equals(duration), "CSV duration differs from stopped timer");
            check(invokeEnd(end, controller), "Completed game not recognized");
            check(gameEndEvents.size() == 1, "Duplicate game ended notification");
            check(boardPanel.gameEndNotifications == 1, "Duplicate board completion notification");
            check(history().equals(saved) && dialogs[0] == 1, "Duplicate save or duplicate dialog");
            check(timer.getElapsedSeconds() == seconds, "Final duration changed");
            System.out.println("PASS: " + difficulty + " / " + count + " players / final ranks and CSV");
        } finally {
            closeDialog.stop();
            frame.dispose();
            setup.dispose();
            state.removeObserver(endObserver);
        }
    }

    private static List<Piece> piecesOf(GameState state, Player player) {
        return state.getPieces().stream().filter(p -> p.getPlayerColor().equals(player.getColor())).toList();
    }
    private static List<String> history() throws Exception {
        return Files.exists(HISTORY) ? Files.readAllLines(HISTORY) : List.of();
    }
    private static boolean invokeEnd(
            Method end, GameController controller)
            throws Exception {

        return Boolean.TRUE.equals(end.invoke(controller));
    }
    private static Field field(Object object, String name) throws Exception {
        Field field = object.getClass().getDeclaredField(name);
        field.setAccessible(true);
        return field;
    }
    private static void setField(Object object, String name, Object value) throws Exception {
        field(object, name).set(object, value);
    }
    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
    // Tracks board updates caused by game completion.
    private static class TrackingBoard extends BoardPanel {

        int gameEndNotifications;
        int repaintCount;

        TrackingBoard(GameBoard board) {
            super(board);
        }

        @Override
        public void repaint() {
            repaintCount++;
            super.repaint();
        }

        @Override
        public void update(GameEvent event) {

            int before = repaintCount;

            super.update(event);

            if (event.getType() == GameEvent.Type.GAME_ENDED) {

                gameEndNotifications++;

                check(repaintCount > before,
                        "Game ended event did not repaint the board");
            }
        }
    }
}
