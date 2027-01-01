package Tests;

import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.GraphicsEnvironment;
import java.awt.Window;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.KeyEvent;
import java.io.File;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;

import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JRootPane;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;

import Controller.GameController;
import Controller.TurnManager;
import Model.BoostDie;
import Model.GameConfiguration;
import Model.GameResultCsvReader;
import Model.GameState;
import Model.GameTimer;
import Model.Piece;
import Model.PieceMovement.MovementStep;
import Model.Player;
import Model.StepsDie;
import Model.UltraBoostDie;
import View.BoardPanel;
import View.DicePanel;
import View.ExitConfirmation;
import View.GameFrame;
import View.GameSetupFrame;

// NAV-09 / UX-08: genuine game-setup navigation, modal dialog,
// real animations, preserved game state on cancel and no history on leave.
public final class LeaveGameConfirmationRegressionCheck {
    private static final String CHILD = "--isolated";
    private static final String MARKER = ".panda-leave-test";
    private static final String TITLE = "Leave current game?";
    private static final String QUESTION = "Are you sure you want to return to Game Setup?";
    private static final String WARNING1 = "Your progress will be lost.";
    private static final String WARNING2 = "This game will not be saved to Game History.";
    private static final String CONTINUE = "Continue Playing";
    private static final String LEAVE = "Leave Game";

    private enum Response { CONTINUE, CLOSE, ESCAPE, LEAVE, EXIT_CANCEL, MESSAGE_OK }

    public static void main(String[] args) throws Exception {
        if (args.length == 1 && args[0].equals("--headless")) {
            edt(() -> { buttonPreflight(); return null; });
            System.out.println("HEADLESS BUTTON PREFLIGHT PASSED (desktop tests not run)");
            return;
        }

        if (args.length == 1 && args[0].equals(CHILD)) {
            int exit = 1;
            try {
                Path working = Path.of("").toAbsolutePath();
                Path history = GameController.resolveHistoryPath();
                check(Files.isRegularFile(working.resolve(MARKER))
                        && history.equals(working.resolve("data/game-history.csv")),
                        "History is not confined to the isolated test folder");
                check(!GraphicsEnvironment.isHeadless(), "Desktop required for this regression");
                edt(() -> { buttonPreflight(); return null; });

                Files.createDirectories(history.getParent());
                byte[] before = (GameResultCsvReader.HEADER + "\n"
                        + "1,easy,18/12/2026;12:00:00,A,B,,,00:00:10\n")
                        .getBytes(StandardCharsets.UTF_8);
                Files.write(history, before);

                for (String mode : List.of("Easy", "Medium", "Hard"))
                    scenario(mode, history, before);

                Files.delete(history);
                try (Session session = new Session()) {
                    session.start("Easy");
                    session.back(Response.LEAVE);
                    session.assertLeft();
                    check(Files.notExists(history), "Leaving created a history file");
                }
                System.out.println("PASS: no history created when the file was absent");
                System.out.println("\nNAV-09 / UX-08 LEAVE GAME REGRESSION PASSED");
                exit = 0;
            } catch (Throwable t) {
                t.printStackTrace();
                System.err.println("NAV-09 / UX-08 LEAVE GAME REGRESSION FAILED");
            } finally {
                edt(() -> {
                    for (Window window : Window.getWindows()) window.dispose();
                    return null;
                });
                System.exit(exit);
            }
            return;
        }

        check(!GraphicsEnvironment.isHeadless(),
                "Run as Java Application on a desktop; --headless checks button sizing only.");
        isolatedRun();
    }

    private static void isolatedRun() throws Exception {
        Path temp = Files.createTempDirectory("panda-leave-");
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
                    LeaveGameConfirmationRegressionCheck.class.getName(), CHILD)
                    .directory(temp.toFile()).inheritIO().start();
            check(child.waitFor(150, TimeUnit.SECONDS), "Navigation test timed out");
            check(child.exitValue() == 0, "Isolated navigation test failed");
        } finally {
            if (child != null && child.isAlive()) {
                child.destroyForcibly();
                child.waitFor();
            }
            try (var paths = Files.walk(temp)) {
                for (Path p : paths.sorted(Comparator.reverseOrder()).toList())
                    Files.deleteIfExists(p);
            }
        }
        System.out.println("Temporary directory removed; production files untouched.");
    }

    private static void buttonPreflight() throws Exception {
        Method method = ExitConfirmation.class.getDeclaredMethod(
                "styledButton", String.class, Color.class, Color.class);
        method.setAccessible(true);
        for (String text : List.of(CONTINUE, LEAVE, "Cancel", "Exit", "OK")) {
            JButton button = (JButton) method.invoke(null, text, Color.BLUE, Color.BLUE);
            int required = button.getFontMetrics(button.getFont()).stringWidth(text)
                    + button.getInsets().left + button.getInsets().right;
            check(button.getPreferredSize().width >= required,
                    "Confirmation button text would be clipped: " + text);
        }
        System.out.println("PASS: all confirmation button labels fit");
    }

    private static void scenario(String mode, Path history, byte[] before) throws Exception {
        System.out.println("\n--- " + mode + " ---");

        try (Session s = new Session()) {
            s.start(mode);
            // Prepare a legal three-step home-path move, avoiding random special tiles.
            edt(() -> {
                s.state.setHomePathPosition(s.piece, 0);
                s.roll.doClick(0);
                check(s.dice.isRollAnimating(), "Real dice animation did not start");
                int previous = s.dialogCount;
                s.back.doClick(0);
                s.checkFailure();
                check(s.dialogCount == previous && s.frame.isVisible(),
                        "Back opened a dialog or left during dice animation");
                return null;
            });
            waitFor("roll complete", () -> !s.dice.isRollAnimating());
            edt(() -> {
                check(s.state.getPendingDiceResult() == 3 && !s.roll.isEnabled(),
                        "Pending legal roll missing");
                return null;
            });
            System.out.println("PASS: Back blocked during dice animation");

            Snapshot original = edt(s::snapshot);
            for (Response response : List.of(Response.CONTINUE, Response.CLOSE, Response.ESCAPE)) {
                s.back(response);
                edt(() -> { s.assertUnchanged(original); return null; });
                sameBytes(history, before);
                System.out.println("PASS: " + response + " preserves pending roll, active player and board");
            }

            if (mode.equals("Easy")) {
                s.existingDialogs();
                edt(() -> { s.assertUnchanged(original); return null; });
                System.out.println("PASS: existing Exit/Cancel and OK dialogs unchanged");
            }

            // Test a confirmed leave while a move is still pending in Medium.
            // In Easy and Hard, finish the real move and check animation locking.
            if (!mode.equals("Medium")) {
                edt(() -> {
                    call(s.controller, "attemptPieceMove",
                            new Class<?>[]{Piece.class, BoardPanel.class}, s.piece, s.board);
                    check(s.board.isAnimating(), "Real movement animation did not start");
                    int previous = s.dialogCount;
                    s.back.doClick(0);
                    s.checkFailure();
                    check(s.dialogCount == previous && s.frame.isVisible(),
                            "Back opened a dialog or left during movement");
                    return null;
                });
                waitFor("movement complete", () -> !s.board.isAnimating()
                        && s.roll.isEnabled());
                edt(() -> {
                    check(s.state.getPiecePosition(s.piece).getIndex() == 3
                            && s.state.getPendingDiceResult() == null
                            && s.turns.getActivePlayer() == s.players.get(1),
                            "Game did not continue correctly");
                    return null;
                });
                System.out.println("PASS: Back blocked during movement; play continued");
            }

            GameFrame previousFrame = s.frame;
            GameTimer previousTimer = s.clock;
            GameState previousState = s.state;
            s.back(Response.LEAVE);
            s.assertLeft();
            sameBytes(history, before);
            System.out.println("PASS: confirmed leave returns to setup, stops timer, preserves history");

            // Same controller can start a fresh game without stale state.
            s.start(mode);
            edt(() -> {
                check(s.frame != previousFrame && s.state != previousState
                        && s.clock != previousTimer && !previousTimer.isRunning(),
                        "Old game reused or old timer still running");
                check(s.state.getPendingDiceResult() == null
                        && s.state.getPieces().stream().allMatch(s.state::isInCastle)
                        && s.roll.isEnabled() && s.clock.isRunning(),
                        "Fresh game inherited pending dice/pieces or locks");
                return null;
            });
            s.back(Response.LEAVE);
            s.assertLeft();
            sameBytes(history, before);
            System.out.println("PASS: fresh game starts cleanly after leaving");
        }
    }

    private record Snapshot(GameFrame frame, GameState state, Player active,
            Integer steps, Integer multiplier, boolean ultra,
            Map<Piece, MovementStep> positions, String stepsText, String boostText,
            String caption, String movement, boolean rollEnabled) {}

    private static final class Session implements AutoCloseable {
        GameSetupFrame setup;
        GameController controller;
        GameFrame frame;
        DicePanel dice;
        BoardPanel board;
        GameState state;
        TurnManager turns;
        GameTimer clock;
        JButton roll, back;
        Piece piece;
        List<Player> players;
        javax.swing.Timer dialogTimer;
        Response response;
        Throwable dialogFailure;
        int dialogCount;

        Session() throws Exception {
            edt(() -> {
                setup = new GameSetupFrame();
                controller = new GameController(setup,
                        difficulty -> { throw new AssertionError("Unexpected question"); });
                set(controller, "stepsDie", new StepsDie() {
                    @Override public int roll() { return 3; }
                });
                set(controller, "boostDie", new BoostDie() {
                    @Override public int roll() { return 2; }
                });
                set(controller, "ultraBoostDie", new UltraBoostDie() {
                    @Override public int roll() { return 2; }
                });
                // All dialogs are automatically driven on the EDT.
                dialogTimer = new javax.swing.Timer(40, event -> handleDialog());
                dialogTimer.start();
                return null;
            });
        }

        void start(String mode) throws Exception {
            edt(() -> {
                players = List.of(new Player("Alice", "Red"), new Player("Bob", "Green"));
                GameConfiguration config = new GameConfiguration(players, mode);
                call(controller, "startGame", new Class<?>[]{GameConfiguration.class}, config);
                frame = (GameFrame) field(controller, "gameFrame");
                dice = (DicePanel) field(controller, "dicePanel");
                state = (GameState) field(controller, "gameState");
                clock = (GameTimer) field(controller, "gameTimer");
                turns = controller.getTurnManager();
                board = components(frame).stream().filter(c -> c instanceof BoardPanel)
                        .map(c -> (BoardPanel)c).findFirst().orElseThrow();
                roll = (JButton) field(dice, "rollButton");
                back = components(frame).stream().filter(c -> c instanceof JButton b
                        && b.getText().contains("Back to Game Setup"))
                        .map(c -> (JButton)c).findFirst().orElseThrow();
                piece = state.getPieces().stream().filter(p -> p.getId() == 0
                        && p.getPlayerColor().equals("Red")).findFirst().orElseThrow();
                return null;
            });
            waitFor("new game visible", () -> frame.isVisible() && !setup.isVisible());
        }

        void back(Response desired) throws Exception {
            edt(() -> {
                checkFailure();
                int previous = dialogCount;
                response = desired;
                back.doClick(0);
                checkFailure();
                check(response == null && dialogCount == previous + 1,
                        "Back did not open the expected confirmation");
                return null;
            });
        }

        void existingDialogs() throws Exception {
            edt(() -> {
                response = Response.EXIT_CANCEL;
                int previous = dialogCount;
                check(!ExitConfirmation.confirmExit(frame, true), "Old exit prompt confirmed unexpectedly");
                checkFailure();
                check(response == null && dialogCount == previous + 1, "Old exit prompt missing");
                response = Response.MESSAGE_OK;
                previous = dialogCount;
                ExitConfirmation.showMessage(frame, "Example message", "Existing information dialog.");
                checkFailure();
                check(response == null && dialogCount == previous + 1, "Existing message dialog missing");
                return null;
            });
        }

        Snapshot snapshot() throws Exception {
            return new Snapshot(frame, state, turns.getActivePlayer(), state.getPendingDiceResult(),
                    state.getPendingBoostResult(), state.isPendingUltraBoost(),
                    board.capturePiecePositions(), label(dice, "diceResultLabel"),
                    label(dice, "boostResultLabel"), label(dice, "boostCaptionLabel"),
                    label(dice, "movementLabel"), roll.isEnabled());
        }

        void assertUnchanged(Snapshot before) throws Exception {
            check(frame.isVisible() && frame.isDisplayable() && !setup.isVisible(), "Game closed on cancel");
            check(clock.isRunning(), "Timer stopped on cancel");
            check(before.equals(snapshot()), "Game state changed on cancel");
            check(turns.getActivePlayer() == players.get(0), "Active player changed on cancel");
        }

        void assertLeft() throws Exception {
            waitFor("return to Game Setup", () -> !frame.isDisplayable()
                    && setup.isVisible() && !clock.isRunning());
            edt(() -> {
                check(!frame.isVisible() && !dice.isRollAnimating(), "Old game still active");
                Object observers = field(turns, "observerSupport");
                check(!((java.util.Set<?>)field(observers, "observers")).contains(dice),
                        "Old dice observer still registered");
                return null;
            });
        }

        void checkFailure() {
            if (dialogFailure != null) throw new AssertionError("Unexpected dialog behavior", dialogFailure);
        }

        void handleDialog() {
            for (Window window : Window.getWindows()) {
                if (!(window instanceof JDialog dialog)
                        || !dialog.isShowing() || dialog.getOwner() != frame) continue;
                try {
                    Response desired = response;
                    check(desired != null, "Unexpected confirmation while input is locked");
                    response = null;
                    dialogCount++;

                    if (desired == Response.EXIT_CANCEL) {
                        check(hasLabel(dialog, "Exit Panda Ludo?")
                                && hasLabel(dialog, "Your current game progress will be lost."),
                                "Original Exit prompt changed");
                        check(dialog.getRootPane().getDefaultButton() == button(dialog, "Cancel"),
                                "Original Exit default changed");
                        button(dialog, "Exit"); // Verify original affirmative action remains available.
                        button(dialog, "Cancel").doClick(0);
                        continue;
                    }
                    if (desired == Response.MESSAGE_OK) {
                        check(hasLabel(dialog, "Example message"), "Original message title changed");
                        button(dialog, "OK").doClick(0);
                        continue;
                    }

                    check(dialog.isModal() && hasLabel(dialog, TITLE)
                            && hasLabel(dialog, QUESTION) && hasLabel(dialog, WARNING1)
                            && hasLabel(dialog, WARNING2), "Leave warning incomplete");
                    JButton safe = button(dialog, CONTINUE);
                    JButton destructive = button(dialog, LEAVE);
                    check(dialog.getRootPane().getDefaultButton() == safe, "Unsafe default action");
                    check(safe.getWidth() >= safe.getFontMetrics(safe.getFont()).stringWidth(CONTINUE)
                            + safe.getInsets().left + safe.getInsets().right,
                            "Continue Playing text clipped");
                    switch (desired) {
                        case CONTINUE -> safe.doClick(0);
                        case LEAVE -> destructive.doClick(0);
                        case CLOSE -> button(dialog, "\u00d7").doClick(0);
                        case ESCAPE -> {
                            JRootPane root = dialog.getRootPane();
                            ActionListener action = root.getActionForKeyStroke(
                                    KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0));
                            check(action != null, "Escape is not registered");
                            action.actionPerformed(new ActionEvent(root,
                                    ActionEvent.ACTION_PERFORMED, "escape"));
                        }
                        default -> throw new AssertionError("Unexpected response");
                    }
                } catch (Throwable t) {
                    dialogFailure = t;
                    dialog.dispose();
                }
            }
        }

        @Override public void close() throws Exception {
            edt(() -> {
                if (dialogTimer != null) dialogTimer.stop();
                if (frame != null) frame.dispose();
                if (setup != null) setup.dispose();
                checkFailure();
                return null;
            });
        }
    }

    private static String label(Object object, String name) throws Exception {
        return ((JLabel)field(object, name)).getText();
    }

    private static boolean hasLabel(Component root, String text) {
        return components(root).stream().anyMatch(c -> c instanceof JLabel l
                && text.equals(l.getText()));
    }

    private static JButton button(Component root, String text) {
        return components(root).stream().filter(c -> c instanceof JButton b
                && text.equals(b.getText())).map(c -> (JButton)c).findFirst().orElseThrow();
    }

    private static List<Component> components(Component root) {
        List<Component> result = new ArrayList<>();
        result.add(root);
        if (root instanceof Container c)
            for (Component child : c.getComponents()) result.addAll(components(child));
        return result;
    }

    private static void waitFor(String label, Callable<Boolean> condition) throws Exception {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(15);
        while (System.nanoTime() < deadline) {
            if (edt(condition)) return;
            Thread.sleep(30);
        }
        throw new AssertionError("Timed out: " + label);
    }

    private static <T> T edt(Callable<T> action) throws Exception {
        FutureTask<T> task = new FutureTask<>(action);
        SwingUtilities.invokeAndWait(task);
        return task.get();
    }

    private static Field findField(Object object, String name) throws Exception {
        for (Class<?> c = object.getClass(); c != null; c = c.getSuperclass()) {
            try {
                Field f = c.getDeclaredField(name);
                f.setAccessible(true);
                return f;
            } catch (NoSuchFieldException ignored) {}
        }
        throw new NoSuchFieldException(name);
    }

    private static Object field(Object object, String name) throws Exception {
        return findField(object, name).get(object);
    }

    private static void set(Object object, String name, Object value) throws Exception {
        findField(object, name).set(object, value);
    }

    private static void call(Object object, String name, Class<?>[] types, Object... args)
            throws Exception {
        Method method = object.getClass().getDeclaredMethod(name, types);
        method.setAccessible(true);
        method.invoke(object, args);
    }

    private static void sameBytes(Path history, byte[] before) throws Exception {
        check(Arrays.equals(before, Files.readAllBytes(history)), "Canceled/unfinished game modified history");
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}