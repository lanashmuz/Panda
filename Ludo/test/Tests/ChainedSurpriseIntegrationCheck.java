package Tests;

import java.awt.Window;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

import javax.swing.JDialog;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

import Controller.GameController;
import Controller.TurnManager;
import Model.BoostDie;
import Model.GameBoard;
import Model.GameConfiguration;
import Model.GameEvent;
import Model.GameState;
import Model.GameState.BoardPathId;
import Model.GameState.PieceZone;
import Model.MediumBoard;
import Model.Piece;
import Model.PieceMovement;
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
import View.GameSidebarPanel;

public class ChainedSurpriseIntegrationCheck {

    private static final BoardPathId PATH = BoardPathId.PATH_64;
    private static int passed;

    public static void main(String[] args) throws Exception {

        SwingUtilities.invokeAndWait(() -> {
            try {
                double[] draws = { .05, .15, .25, .45, .75, .95 };

                String[] effects = {
                        "Finish", "Push", "Castle",
                        "Backward", "Skip", "UltraBoost"
                };

                for (int i = 0; i < effects.length; i++) {
                    testEffect(effects[i], draws[i]);
                }

            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        });

        System.out.println(
                "All chained Surprise checks passed: " + passed);
    }

    private static void testEffect(String effect, double secondDraw)
            throws Exception {

        Player red = new Player("Red", "Red");
        Player green = new Player("Green", "Green");
        Player yellow = new Player("Yellow", "Yellow");

        List<Player> players = List.of(red, green, yellow);

        GameConfiguration config =
                new GameConfiguration(players, "Medium");

        GameBoard board = new FixedBoard(config);
        GameState state = new GameState(config, board.getCastles());

        Piece rp = piece(board, "Red", 0);
        Piece gp = piece(board, "Green", 0);
        Piece yp = piece(board, "Yellow", 0);
        Piece otherGreen = piece(board, "Green", 1);

        state.setBoardPathPosition(rp, PATH, 4);
        state.setBoardPathPosition(gp, PATH, 21);
        state.setBoardPathPosition(yp, PATH, 40);

        if (effect.equals("UltraBoost")) {
            state.setBoardPathPosition(otherGreen, PATH, 22);
        }

        GameSetupFrame setup = new GameSetupFrame();
        GameController controller = new GameController(
                setup, questionDifficulty -> java.util.List.of());
        TestBoardPanel panel =
                new TestBoardPanel(board, gp, yp);

        panel.setGameState(state);
        state.addObserver(panel);

        DicePanel dice = new DicePanel(controller, true);

        GameSidebarPanel sidebar =
                new GameSidebarPanel(players, dice);

        GameFrame frame = new GameFrame(panel, sidebar);

        int[] draws = { 0 };
        int[] rolls = { 0 };

        // Inject deterministic dice, surprises and test components.
        set(controller, "board", board);
        set(controller, "gameState", state);
        set(controller, "pieceMovement", new PieceMovement());
        set(controller, "dicePanel", dice);
        set(controller, "sidebarPanel", sidebar);
        set(controller, "gameFrame", frame);

        set(controller, "stepsDie", new StepsDie() {

            @Override
            public int roll() {
                int n = rolls[0]++;

                return n == 0 ? 6 : n == 1 ? 1
                        : effect.equals("UltraBoost") ? 2 : 1;
            }
        });

        set(controller, "boostDie", new BoostDie() {

            @Override
            public int roll() {
                return 2;
            }
        });

        set(controller, "ultraBoostDie", new UltraBoostDie() {

            @Override
            public int roll() {
                return 3;
            }
        });

        set(controller, "surpriseManager", new SurpriseManager(() -> {

            int n = draws[0]++;

            if (n == 0) return .15;
            if (n == 1) return secondDraw;

            throw new AssertionError(
                    "Unexpected additional Surprise");
        }));

        controller.initializeGame(players);
        TurnManager turns = controller.getTurnManager();

        List<Player> changes = new ArrayList<>();

        turns.addObserver(event -> {
            if (event.getType() == GameEvent.Type.TURN_CHANGED) {
                changes.add(event.getPlayer());
            }
        });

        // Automatically dismiss this fixture's informational dialogs.
        Timer closeDialogs = new Timer(25, e -> {

            for (Window w : Window.getWindows()) {

                if (w instanceof JDialog
                        && w.getOwner() == frame
                        && w.isShowing()) {

                    w.dispose();
                }
            }
        });

        closeDialogs.start();

        try {

            controller.attemptDiceRoll(red);

            check(effect + ": Red rolls six",
                    state.getPendingDiceResult() == 6);

            move(controller, panel, rp);

            check(effect + ": both Surprises activated",
                    draws[0] == 2);

            check(effect + ": Red remains on square 10",
                    index(state, rp) == 10);

            switch (effect) {

                case "Finish" -> check(
                        "Green piece finishes",
                        state.getPiecePosition(gp).getZone()
                                == PieceZone.FINISHED);

                case "Push" -> check(
                        "Green pushes Yellow",
                        panel.selections == 2
                                && index(state, yp) == 39);

                case "Castle" -> check(
                        "Green returns to castle",
                        state.getPiecePosition(gp).getZone()
                                == PieceZone.CASTLE);

                case "Backward" -> check(
                        "Green moves back three",
                        index(state, gp) == 17);

                case "Skip" -> check(
                        "Only Green receives skip",
                        turns.getPendingSkippedTurns(green) == 1
                                && turns.getPendingSkippedTurns(red) == 0);

                case "UltraBoost" -> {

                    check("Green receives immediate special roll",
                            turns.getActivePlayer() == green
                            && turns.isSpecialUltraBoostTurnActive());

                    JTextArea status = (JTextArea) field(
                            GameSidebarPanel.class,
                            "statusLabel").get(sidebar);

                    check("Status identifies Green",
                            status.getText().startsWith("Green,"));

                    controller.attemptDiceRoll(red);

                    check("Red cannot roll during Green's special",
                            state.getPendingDiceResult() == null);

                    controller.attemptDiceRoll(green);

                    check("Controller stores special dice results",
                            state.getPendingDiceResult() == 2
                            && state.getPendingBoostResult() == 3);

                    move(controller, panel, otherGreen);

                    check("Green can move a different piece",
                            index(state, otherGreen) == 26
                            && index(state, gp) == 20);

                    check("Red resumes with original six counter",
                            turns.getActivePlayer() == red
                            && !turns.isSpecialUltraBoostTurnActive()
                            && turns.getConsecutiveSixes() == 1);

                    check("Observer reports Green then Red",
                            changes.equals(List.of(green, red)));
                }

                default -> throw new AssertionError("Unknown effect");
            }

            if (!effect.equals("UltraBoost")) {

                check(effect + ": Red retains bonus",
                        turns.getActivePlayer() == red
                        && turns.getConsecutiveSixes() == 1);
            }

            check(effect + ": next roll is enabled",
                    turns.canRollDice(red)
                    && state.getPendingDiceResult() == null);

        } finally {

            closeDialogs.stop();
            frame.dispose();
            setup.dispose();
        }
    }

    // Invoke the controller's real move handling without a mouse click.
    private static void move(
            GameController controller,
            BoardPanel panel,
            Piece piece) throws Exception {

        Method method = GameController.class.getDeclaredMethod(
                "attemptPieceMove", Piece.class, BoardPanel.class);

        method.setAccessible(true);
        method.invoke(controller, piece, panel);
    }

    private static Piece piece(
            GameBoard board, String color, int number) {

        return board.getCastles().stream()
                .filter(c -> color.equals(c.getPlayerColor()))
                .findFirst().orElseThrow()
                .getPieces().get(number);
    }

    private static int index(GameState state, Piece piece) {
        return state.getPiecePosition(piece).getIndex();
    }

    private static Field field(Class<?> type, String name)
            throws Exception {

        Field field = type.getDeclaredField(name);
        field.setAccessible(true);

        return field;
    }

    private static void set(
            GameController controller,
            String name,
            Object value) throws Exception {

        field(GameController.class, name).set(controller, value);
    }

    private static void check(String name, boolean condition) {

        if (!condition) {
            throw new AssertionError("FAILED: " + name);
        }

        passed++;
        System.out.println("PASS: " + name);
    }

    // Keep fixed board features and control the two Surprise squares.
    private static class FixedBoard extends MediumBoard {

        @SuppressWarnings("unchecked")
        FixedBoard(GameConfiguration config) throws Exception {

            super(config);

            Map<BoardPathId, List<Square>> paths =
                    (Map<BoardPathId, List<Square>>)
                            field(GameBoard.class, "paths").get(this);

            for (BoardPathId path : List.of(BoardPathId.PATH_52, PATH)) {

                List<Square> squares = new ArrayList<>();

                for (Square s : getPath(path)) {

                    squares.add(
                            s.getType() == SquareType.START
                            || s.getType() == SquareType.ARROW
                            ? s
                            : new Square(
                                    s.getIndex(), SquareType.REGULAR, null));
                }

                if (path == PATH) {

                    squares.set(10,
                            new Square(10, SquareType.SURPRISE, null));

                    squares.set(20,
                            new Square(20, SquareType.SURPRISE, null));
                }

                paths.put(path, List.copyOf(squares));
            }
        }
    }

    // Skip animation delays and simulate legal board selections.
    private static class TestBoardPanel extends BoardPanel {

        private final Piece first, second;
        int selections;

        TestBoardPanel(GameBoard board, Piece first, Piece second) {

            super(board);
            this.first = first;
            this.second = second;
        }

        @Override
        public void animateMovement(
                Piece piece,
                List<PieceMovement.MovementStep> steps,
                Map<Piece, PieceMovement.MovementStep> previous,
                Runnable onComplete) {

            onComplete.run();
        }

        @Override
        public void beginOpponentSelection(
                List<Piece> eligible,
                Consumer<Piece> onSelected) {

            Piece target = selections++ == 0 ? first : second;

            if (!eligible.contains(target)) {
                throw new AssertionError(
                        "Expected legal opponent is missing");
            }

            SwingUtilities.invokeLater(
                    () -> onSelected.accept(target));
        }
    }
}
