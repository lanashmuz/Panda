package Tests;

import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.GraphicsEnvironment;
import java.awt.Window;
import java.io.File;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.regex.Pattern;

import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextPane;
import javax.swing.SwingUtilities;

import Controller.GameController;
import Controller.TurnManager;
import Model.BoostDie;
import Model.GameBoard;
import Model.GameConfiguration;
import Model.GameState;
import Model.GameState.BoardPathId;
import Model.GameState.PieceZone;
import Model.Piece;
import Model.Player;
import Model.Square;
import Model.SquareType;
import Model.StepsDie;
import Model.SurpriseManager;
import Model.UltraBoostDie;
import View.BoardPanel;
import View.DicePanel;
import View.GameFrame;
import View.GameSetupFrame;
import View.SurpriseDialog;

// Focused post-testing regression for DICE-13 and SUR-08.
// Exercises the genuine controller, real Surprise strategy and dice animation.
// The default run uses a separate, temporary working directory.
public final class UltraBoostDisplayRegressionCheck {
    private static final String CHILD = "--isolated";
    private static final String MARKER = ".ultraboost-display-test";
    private static final int WAIT_MS = 15000;
    private static final Color ULTRA_COLOR = new Color(142, 45, 185);
    private static final Color BOOST_COLOR = new Color(24, 137, 106);

    public static void main(String[] args) throws Exception {
        if (args.length == 1 && args[0].equals("--headless")) {
            edt(() -> { panelPreflight(); return null; });
            System.out.println("HEADLESS PREFLIGHT PASSED (desktop integration not run)");
            return;
        }
        if (args.length == 1 && args[0].equals(CHILD)) {
            int exit = 1;
            try {
                require(Files.isRegularFile(Path.of(MARKER))
                        && GameController.resolveHistoryPath().equals(
                                Path.of("").toAbsolutePath().resolve("data/game-history.csv")),
                        "Test must run in its isolated working directory");
                require(!GraphicsEnvironment.isHeadless(), "Desktop required for genuine GUI checks");
                edt(() -> { panelPreflight(); return null; });
                easy();
                scenario("Medium", 2, 2, "normal movement");
                scenario("Medium", 2, 1, "no legal move");
                scenario("Medium", 6, 2, "same-player regular bonus");
                scenario("Hard", 2, 2, "normal movement");
                scenario("Hard", 2, 1, "no legal move");
                require(!Files.exists(Path.of("data")), "Unexpected runtime data created");
                System.out.println("\nDICE-13 / SUR-08 DISPLAY REGRESSION PASSED");
                exit = 0;
            } catch (Throwable failure) {
                failure.printStackTrace();
                System.err.println("DICE-13 / SUR-08 DISPLAY REGRESSION FAILED");
            } finally {
                edt(() -> {
                    for (Window w : Window.getWindows()) w.dispose();
                    return null;
                });
                System.exit(exit);
            }
            return;
        }

        require(!GraphicsEnvironment.isHeadless(),
                "Run from Eclipse on a desktop (or --headless for panel preflight only)");
        isolatedRun();
    }

    private static void isolatedRun() throws Exception {
        Path temp = Files.createTempDirectory("panda-ultraboost-test-");
        Process child = null;
        try {
            Files.createFile(temp.resolve(MARKER));
            String[] cp = System.getProperty("java.class.path")
                    .split(Pattern.quote(File.pathSeparator), -1);
            for (int i = 0; i < cp.length; i++) {
                cp[i] = Path.of(cp[i]).toAbsolutePath().normalize().toString();
            }
            String java = Path.of(System.getProperty("java.home"), "bin",
                    System.getProperty("os.name").startsWith("Windows")
                            ? "java.exe" : "java").toString();
            child = new ProcessBuilder(java, "-ea", "-cp",
                    String.join(File.pathSeparator, cp),
                    UltraBoostDisplayRegressionCheck.class.getName(), CHILD)
                    .directory(temp.toFile()).inheritIO().start();
            require(child.waitFor(150, TimeUnit.SECONDS), "Test process timed out");
            require(child.exitValue() == 0, "Isolated test failed");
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

    // Small component checks also run without a visible desktop.
    private static void panelPreflight() throws Exception {
        DicePanel panel = new DicePanel(null, true);
        panel.updateDiceResults(4, 3, 8);
        type(panel, false);
        panel.setUltraBoostTurnDisplay(false);
        results(panel, 4, 3);

        panel.setUltraBoostTurnDisplay(true);
        type(panel, true);
        cleared(panel);
        panel.updateUltraBoostResults(3, 6, 15);
        panel.setUltraBoostTurnDisplay(true);
        results(panel, 3, 6);

        panel.setUltraBoostTurnDisplay(false);
        type(panel, false);
        cleared(panel);
        System.out.println("PASS: panel types, colors, clearing and same-type retention");
    }

    private static void easy() throws Exception {
        try (Game g = new Game("Easy")) {
            edt(() -> {
                require(!((JPanel) field(g.dice, "boostBox")).isVisible(),
                        "Easy must display only Steps");
                return null;
            });
            System.out.println("PASS: Easy initial dice");
        }
    }

    private static void scenario(String mode, int specialSteps, int specialMultiplier,
            String description) throws Exception {
        boolean hard = mode.equals("Hard");
        System.out.println("\n--- " + mode + ": " + description + " ---");
        try (Game g = new Game(mode)) {
            edt(() -> {
                type(g.dice, hard);
                cleared(g.dice);
                require(g.turns.getActivePlayer() == g.alice
                        && !g.turns.isSpecialUltraBoostTurnActive(),
                        "Wrong initial turn");
                return null;
            });

            // Normal roll 1 x (2 - 1) moves Alice from 19 to 20 (Surprise).
            g.roll(1, 2);
            edt(() -> {
                type(g.dice, hard);
                results(g.dice, 1, 2);
                require(g.state.getPendingDiceResult() == 1, "Wrong regular Steps");
                require(g.state.isPendingUltraBoost() == hard, "Wrong regular strategy");
                require(!g.button.isEnabled(), "Roll must be locked until move");
                return null;
            });
            g.move();
            waitFor("Surprise turn ready", () -> g.button.isEnabled()
                    && g.turns.isSpecialUltraBoostTurnActive()
                    && !g.dice.isRollAnimating()
                    && !((Boolean) field(g.controller, "movementInProgress")));
            edt(() -> {
                require(g.draws.get() == 1, "Surprise strategy did not execute exactly once");
                require(g.dialogs.get() == 1, "Special Surprise dialog missing");
                require(g.turns.getActivePlayer() == g.alice, "Wrong recipient");
                require(g.index() == 20, "Piece did not land on Surprise");
                require(g.state.getPendingDiceResult() == null, "Previous roll still pending");
                require(g.rolls.get() == 1, "Special dice were rolled too early");
                // Critical check: before the special Roll Dice click.
                type(g.dice, true);
                if (hard) results(g.dice, 1, 2);
                else cleared(g.dice);
                System.out.println("PASS: special type shown before Roll Dice; correct old-result handling");
                return null;
            });

            g.roll(specialSteps, specialMultiplier);
            if (specialMultiplier != 1) {
                edt(() -> {
                    type(g.dice, true);
                    results(g.dice, specialSteps, specialMultiplier);
                    require(g.state.isPendingUltraBoost(), "Actual roll was not UltraBoost");
                    require(g.state.getPendingDiceResult() == specialSteps
                            && g.state.getPendingBoostResult() == specialMultiplier,
                            "Wrong actual special dice results");
                    require(!g.button.isEnabled(), "Roll must remain locked until move");
                    return null;
                });
                g.move();
            }
            waitFor("next roll ready", () -> !g.turns.isSpecialUltraBoostTurnActive()
                    && g.button.isEnabled() && !g.dice.isRollAnimating()
                    && !((Boolean) field(g.controller, "movementInProgress")));
            edt(() -> {
                Player next = specialSteps == 6 ? g.alice : g.bob;
                require(g.turns.getActivePlayer() == next, "Wrong next player");
                require(g.turns.canRollDice(next), "Next roll is not allowed");
                require(g.state.getPendingDiceResult() == null, "Special roll still pending");
                require(g.rolls.get() == 2, "Next player rolled too early");
                require(g.draws.get() == 1 && g.dialogs.get() == 1, "Unexpected additional Surprise");
                if (specialMultiplier == 1) {
                    require(g.index() == 20, "Zero shared movement changed position");
                } else {
                    require(g.index() == 20 + specialSteps, "Unexpected special movement");
                }
                // Critical check: before the next regular Roll Dice click.
                type(g.dice, hard);
                if (hard) results(g.dice, specialSteps, specialMultiplier);
                else cleared(g.dice);
                System.out.println("PASS: correct die type and results before next regular roll");
                return null;
            });
        }
    }

    // Uses genuine startGame (including Hard's initial display), real dice and
    // piece animations, and the real controller's move callback.
    private static final class Game implements AutoCloseable {
        GameSetupFrame setup;
        GameController controller;
        GameFrame frame;
        DicePanel dice;
        JButton button;
        BoardPanel boardPanel;
        GameState state;
        TurnManager turns;
        Piece piece;
        BoardPathId path;
        final Player alice = new Player("Alice", "Red");
        final Player bob = new Player("Bob", "Green");
        final AtomicInteger rolls = new AtomicInteger();
        final AtomicInteger draws = new AtomicInteger();
        final AtomicInteger dialogs = new AtomicInteger();
        int steps = 1, multiplier = 2;
        javax.swing.Timer dialogTimer;
        Throwable failure;

        Game(String mode) throws Exception {
            try {
                edt(() -> {
                    setup = new GameSetupFrame();
                    // No real question repository, encryption key, or production data.
                    controller = new GameController(setup,
                        difficulty -> { throw new AssertionError("Unexpected question"); });
                    GameConfiguration config = new GameConfiguration(List.of(alice, bob), mode);
                    call(controller, "startGame", new Class<?>[]{GameConfiguration.class}, config);
                    frame = (GameFrame) field(controller, "gameFrame");
                    state = (GameState) field(controller, "gameState");
                    dice = (DicePanel) field(controller, "dicePanel");
                    button = (JButton) field(dice, "rollButton");
                    turns = controller.getTurnManager();
                    boardPanel = components(frame).stream()
                            .filter(c -> c instanceof BoardPanel).map(c -> (BoardPanel)c)
                            .findFirst().orElseThrow();
                    if (!mode.equals("Easy")) {
                        path = mode.equals("Hard") ? BoardPathId.PATH_72 : BoardPathId.PATH_64;
                        fixedBoard((GameBoard) field(controller, "board"), path);
                        piece = state.getPieces().stream()
                                .filter(p -> p.getPlayerColor().equals("Red") && p.getId() == 0)
                                .findFirst().orElseThrow();
                        state.setBoardPathPosition(piece, path, 19);

                        set(controller, "stepsDie", new StepsDie() {
                            @Override public int roll() { rolls.incrementAndGet(); return steps; }
                        });
                        set(controller, "boostDie", new BoostDie() {
                            @Override public int roll() { return multiplier; }
                        });
                        set(controller, "ultraBoostDie", new UltraBoostDie() {
                            @Override public int roll() { return multiplier; }
                        });
                        // .95 selects the genuine 10% Special UltraBoost strategy.
                        set(controller, "surpriseManager", new SurpriseManager(() -> {
                            draws.incrementAndGet(); return .95;
                        }));
                        autoConfirmSurprise();
                    }
                    return null;
                });
            } catch (Exception | Error e) {
                close();
                throw e;
            }
        }

        void roll(int steps, int multiplier) throws Exception {
            edt(() -> {
                this.steps = steps;
                this.multiplier = multiplier;
                require(button.isEnabled(), "Roll Dice disabled");
                button.doClick(0);
                return null;
            });
            waitFor("roll animation", () -> !dice.isRollAnimating());
            edt(() -> { checkedDialog(); return null; });
        }

        void move() throws Exception {
            edt(() -> {
                require(state.getPendingDiceResult() != null, "No pending legal move");
                call(controller, "attemptPieceMove",
                        new Class<?>[]{Piece.class, BoardPanel.class}, piece, boardPanel);
                return null;
            });
        }

        int index() {
            var pos = state.getPiecePosition(piece);
            require(pos.getZone() == PieceZone.BOARD_PATH && pos.getPath() == path,
                    "Piece unexpectedly left fixture path: " + pos);
            return pos.getIndex();
        }

        void checkedDialog() {
            if (failure != null) throw new AssertionError("Unexpected dialog", failure);
        }

        void autoConfirmSurprise() {
            dialogTimer = new javax.swing.Timer(50, event -> {
                for (Window w : Window.getWindows()) {
                    if (!(w instanceof JDialog d) || !d.isShowing() || d.getOwner() != frame)
                        continue;
                    try {
                        require(d instanceof SurpriseDialog,
                                "Unexpected dialog: " + d.getTitle());
                        List<Component> all = components(d);

                        // A gift reveals the already selected outcome.
                        var gift = all.stream()
                                .filter(c -> c instanceof JButton b
                                        && b.isShowing() && b.isEnabled()
                                        && "Open blue surprise gift".equals(b.getToolTipText()))
                                .map(c -> (JButton) c).findFirst();
                        if (gift.isPresent()) {
                            gift.get().doClick(0);
                            continue;
                        }

                        // The reveal animation may still be running.
                        var next = all.stream()
                                .filter(c -> c instanceof JButton b
                                        && b.isShowing() && b.isEnabled()
                                        && "Continue Game".equals(b.getText()))
                                .map(c -> (JButton) c).findFirst();
                        if (next.isEmpty()) continue;

                        String details = all.stream()
                                .filter(c -> c instanceof JTextPane && c.isShowing())
                                .map(c -> ((JTextPane) c).getText())
                                .filter(t -> t.startsWith("Special UltraBoost Turn\n"))
                                .findFirst().orElseThrow(() ->
                                        new AssertionError("Unexpected surprise title"));
                        require(details.contains(
                                "You get an extra turn with the Steps and UltraBoost dice!"),
                                "Unexpected Surprise message");
                        dialogs.incrementAndGet();
                        next.get().doClick(0);
                    } catch (Throwable problem) {
                        failure = problem;
                        d.dispose();
                    }
                }
            });
            dialogTimer.start();
        }

        @Override public void close() throws Exception {
            edt(() -> {
                if (dialogTimer != null) dialogTimer.stop();
                if (frame != null) frame.dispose();
                if (setup != null) setup.dispose();
                checkedDialog();
                return null;
            });
        }
    }

    // Preserve START/ARROW squares and replace random tiles in this test game only.
    @SuppressWarnings("unchecked")
    private static void fixedBoard(GameBoard board, BoardPathId path) throws Exception {
        Map<BoardPathId, List<Square>> paths =
                (Map<BoardPathId, List<Square>>) field(board, "paths");
        for (var entry : paths.entrySet()) {
            List<Square> squares = new ArrayList<>();
            for (Square s : entry.getValue()) {
                if (s.getType() == SquareType.START || s.getType() == SquareType.ARROW)
                    squares.add(s);
                else squares.add(new Square(s.getIndex(), SquareType.REGULAR, null));
            }
            if (entry.getKey() == path) {
                require(squares.get(20).getType() == SquareType.REGULAR,
                        "Fixture Surprise overlaps a fixed tile");
                squares.set(20, new Square(20, SquareType.SURPRISE, null));
            }
            entry.setValue(List.copyOf(squares));
        }
    }

    private static void type(DicePanel panel, boolean ultra) throws Exception {
        String expected = ultra ? "ULTRABOOST" : "BOOST";
        require(((JPanel) field(panel, "boostBox")).isVisible(), "Second die hidden");
        require(label(panel, "boostCaptionLabel").equals(expected),
                "Expected caption " + expected + ", got " + label(panel, "boostCaptionLabel"));
        Color color = (Color) field(field(panel, "boostFace"), "pipColor");
        require(color.equals(ultra ? ULTRA_COLOR : BOOST_COLOR), "Wrong die color");
        Color caption = ((JLabel) field(panel, "boostCaptionLabel")).getForeground();
        require(caption.equals(ultra ? ULTRA_COLOR : new Color(72, 111, 158)),
                "Wrong caption color");
    }

    private static void cleared(DicePanel panel) throws Exception {
        require(label(panel, "diceResultLabel").equals("-")
                && label(panel, "boostResultLabel").equals("-"), "Old dice labels retained");
        require(field(field(panel, "stepsFace"), "value").equals(0)
                && field(field(panel, "boostFace"), "value").equals(0), "Old dice pips retained");
        String movement = label(panel, "movementLabel");
        require(movement.contains("Shared path: -") && movement.contains("Home path: -"),
                "Old movement result retained");
    }

    private static void results(DicePanel panel, int steps, int multiplier) throws Exception {
        require(label(panel, "diceResultLabel").equals(String.valueOf(steps))
                && label(panel, "boostResultLabel").equals(String.valueOf(multiplier)),
                "Incorrect displayed dice results");
        require(field(field(panel, "stepsFace"), "value").equals(steps)
                && field(field(panel, "boostFace"), "value").equals(multiplier),
                "Incorrect resting dice faces");
    }

    private static String label(DicePanel panel, String name) throws Exception {
        return ((JLabel) field(panel, name)).getText();
    }

    private static void waitFor(String description, Callable<Boolean> condition) throws Exception {
        long deadline = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(WAIT_MS);
        while (System.nanoTime() < deadline) {
            if (edt(condition)) return;
            Thread.sleep(30);
        }
        throw new AssertionError("Timed out: " + description);
    }

    private static <T> T edt(Callable<T> action) throws Exception {
        FutureTask<T> task = new FutureTask<>(action);
        SwingUtilities.invokeAndWait(task);
        return task.get();
    }

    private static List<Component> components(Component root) {
        List<Component> result = new ArrayList<>();
        result.add(root);
        if (root instanceof Container c)
            for (Component child : c.getComponents()) result.addAll(components(child));
        return result;
    }

    private static Field findField(Object object, String name) throws Exception {
        for (Class<?> type = object.getClass(); type != null; type = type.getSuperclass()) {
            try {
                Field f = type.getDeclaredField(name);
                f.setAccessible(true);
                return f;
            } catch (NoSuchFieldException ignored) { }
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

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
