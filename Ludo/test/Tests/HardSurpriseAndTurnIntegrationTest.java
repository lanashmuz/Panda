package Tests;

import java.awt.Component;
import java.awt.Container;
import java.awt.Window;
import java.io.File;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import java.util.regex.Pattern;

import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JTextPane;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

import Controller.GameController;
import Controller.QuestionController;
import Controller.TurnManager;
import Model.Die;
import Model.GameBoard;
import Model.GameConfiguration;
import Model.GameResult;
import Model.GameResultCsvReader;
import Model.GameState;
import Model.GameState.BoardPathId;
import Model.GameState.PieceZone;
import Model.GameTimer;
import Model.LoseNextTurnStrategy;
import Model.MoveBackwardThreeStrategy;
import Model.MoveOpponentBackStrategy;
import Model.MoveToFinishStrategy;
import Model.Piece;
import Model.PieceMovement;
import Model.Player;
import Model.Question;
import Model.QuestionService;
import Model.ReturnToCastleStrategy;
import Model.SpecialUltraBoostTurnStrategy;
import Model.Square;
import Model.SquareType;
import Model.StepsDie;
import Model.SurpriseContext;
import Model.SurpriseManager;
import Model.SurpriseOutcome;
import Model.UltraBoostDie;
import View.BoardPanel;
import View.DicePanel;
import View.GameFrame;
import View.GameSetupFrame;
import View.GameSidebarPanel;
import View.QuestionDialog;
import View.RiskChoiceDialog;
import View.SurpriseDialog;

/**
 * Verifies all six Surprise events in Hard mode as well as full end-to-end
 * Hard turn flow (UltraBoost dice, Questions, Surprises, and game completion).
 */
public class HardSurpriseAndTurnIntegrationTest {

    private static int passed = 0;

    public static void main(String[] args) throws Exception {
        if (args.length == 1 && "child".equals(args[0])) {
            try {
                SwingUtilities.invokeAndWait(() -> {
                    try {
                        testAllSixSurprisesInHardMode();
                        testHardTurnFlowQuestionsSurprisesAndCompletion();
                    } catch (Exception e) {
                        throw new RuntimeException(e);
                    }
                });
                System.out.println("ALL HARD SURPRISE & END-TO-END INTEGRATION CHECKS PASSED: " + passed);
                System.exit(0);
            } catch (Throwable t) {
                t.printStackTrace();
                System.exit(1);
            }
        }

        // Run in an isolated working directory so real game-history.csv is untouched.
        Path tempDir = Files.createTempDirectory("panda-hard-e2e-");
        String[] cpEntries = System.getProperty("java.class.path")
                .split(Pattern.quote(File.pathSeparator), -1);
        for (int i = 0; i < cpEntries.length; i++) {
            cpEntries[i] = Path.of(cpEntries[i]).toAbsolutePath().normalize().toString();
        }
        String javaBin = Path.of(System.getProperty("java.home"), "bin",
                System.getProperty("os.name").startsWith("Windows") ? "java.exe" : "java").toString();

        Process process = new ProcessBuilder(
                javaBin, "-ea", "-cp", String.join(File.pathSeparator, cpEntries),
                HardSurpriseAndTurnIntegrationTest.class.getName(), "child")
                .directory(tempDir.toFile())
                .inheritIO()
                .start();

        try {
            if (!process.waitFor(90, TimeUnit.SECONDS)) {
                process.destroyForcibly();
                process.waitFor();
                throw new AssertionError("Hard integration suite timed out.");
            }
            check("Child JVM exited cleanly", process.exitValue() == 0);
        } finally {
            Files.deleteIfExists(tempDir.resolve("data").resolve("game-history.csv"));
            Files.deleteIfExists(tempDir.resolve("data"));
            Files.deleteIfExists(tempDir);
        }
    }

    /**
     * Verifies all six SurpriseStrategy implementations on a Hard board
     * (PATH_72 / PATH_64 / PATH_52), including Double Blocks and six-counter rules.
     */
    private static void testAllSixSurprisesInHardMode() throws Exception {
        Player red = new Player("Alice", "Red");
        Player green = new Player("Bob", "Green");
        List<Player> players = List.of(red, green);
        GameConfiguration config = new GameConfiguration(players, "Hard");

        GameBoard board = createHardFixtureBoard(config);
        GameState state = new GameState(config, board.getCastles());
        PieceMovement movement = new PieceMovement();
        TurnManager turns = new TurnManager(players);

        Piece r0 = piece(board, "Red", 0);
        Piece r1 = piece(board, "Red", 1);
        Piece g0 = piece(board, "Green", 0);
        Piece g1 = piece(board, "Green", 1);

        // 1. Instant Finish (10%) on Hard outer path (PATH_72)
        state.setBoardPathPosition(r0, BoardPathId.PATH_72, 10);
        SurpriseOutcome finishOut = new MoveToFinishStrategy().execute(
                new SurpriseContext(board, state, movement, turns, red, r0, false, new StepsDie(), null));
        check("Hard Surprise 1 (Instant Finish) moves piece to FINISHED",
                finishOut.isPieceMoved() && state.getPiecePosition(r0).getZone() == PieceZone.FINISHED);

        // 2. Push Opponent Back (10%) on Hard PATH_72
        state.setBoardPathPosition(r1, BoardPathId.PATH_72, 10);
        state.setBoardPathPosition(g0, BoardPathId.PATH_72, 25);
        Die fixedSixDie = new Die(6) {
            @Override
            public int roll() {
                return 6; // ceil(6/2) = 3 steps backward
            }
        };
        SurpriseOutcome pushOut = new MoveOpponentBackStrategy().execute(
                new SurpriseContext(board, state, movement, turns, red, r1, false, fixedSixDie,
                        (p, choices) -> Optional.of(g0)));
        check("Hard Surprise 2 (Push Opponent Back) moves opponent 3 steps back on PATH_72",
                pushOut.getMovedOpponentPiece() == g0
                        && state.getPiecePosition(g0).getPath() == BoardPathId.PATH_72
                        && state.getPiecePosition(g0).getIndex() == 22);

        // 3. Return to Castle (10%) on Hard PATH_64
        state.setBoardPathPosition(r1, BoardPathId.PATH_64, 15);
        SurpriseOutcome castleOut = new ReturnToCastleStrategy().execute(
                new SurpriseContext(board, state, movement, turns, red, r1, false, new StepsDie(), null));
        check("Hard Surprise 3 (Return to Castle) sends piece back to castle",
                castleOut.isPieceMoved() && state.isInCastle(r1));

        // 4. Move Back 3 Steps (30%) on Hard PATH_72 respecting Double Block
        state.setBoardPathPosition(r1, BoardPathId.PATH_72, 30);
        state.setBoardPathPosition(g0, BoardPathId.PATH_72, 28);
        state.setBoardPathPosition(g1, BoardPathId.PATH_72, 28);
        SurpriseOutcome back3Out = new MoveBackwardThreeStrategy().execute(
                new SurpriseContext(board, state, movement, turns, red, r1, false, new StepsDie(), null));
        check("Hard Surprise 4 (Move Back 3 Steps) stops before Double Block on PATH_72",
                back3Out.isPieceMoved()
                        && state.getPiecePosition(r1).getIndex() == 29
                        && back3Out.getTriggeringMoveOutcome().getActualStepsMoved() == 1);
        state.returnToCastle(g0);
        state.returnToCastle(g1);

        // 5. Lose Next Turn (30%) cancels bonus roll when Steps == 6 in Hard
        check("Hard regular 6 accepted", turns.processDiceRoll(6));
        SurpriseOutcome loseTurnOut = new LoseNextTurnStrategy().execute(
                new SurpriseContext(board, state, movement, turns, red, r1,
                        turns.hasImmediateExtraTurn(red, 6), new StepsDie(), null));
        turns.finalizeTurn(6);
        check("Hard Surprise 5 (Lose Next Turn) cancels immediate extra roll on 6",
                !loseTurnOut.isPieceMoved() && turns.getActivePlayer() == green);

        // 6. Special UltraBoost Turn (10%) preserves consecutive sixes in Hard
        TurnManager hardTurns = new TurnManager(players);
        check("Hard 1st regular 6 recorded", hardTurns.processDiceRoll(6));
        SurpriseOutcome specialUbOut = new SpecialUltraBoostTurnStrategy().execute(
                new SurpriseContext(board, state, movement, hardTurns, red, r1, true, new StepsDie(), null));
        hardTurns.finalizeTurn(6);
        check("Hard Surprise 6 (Special UltraBoost Turn) activates special roll",
                !specialUbOut.isPieceMoved()
                        && hardTurns.isSpecialUltraBoostTurnActive()
                        && hardTurns.getActivePlayer() == red);

        check("Special UltraBoost roll of 6 does not increment regular sixes",
                hardTurns.processDiceRoll(6) && hardTurns.getConsecutiveSixes() == 1);
        hardTurns.finalizeTurn(6);
        check("Regular Hard bonus turn resumes with consecutiveSixes == 1",
                !hardTurns.isSpecialUltraBoostTurnActive()
                        && hardTurns.getActivePlayer() == red
                        && hardTurns.getConsecutiveSixes() == 1);
    }

    /**
     * End-to-end integration test in Hard mode:
     * UltraBoost dice roll -> landing on Question square -> answering correctly ->
     * chaining onto Surprise square -> finishing game -> verifying CSV persistence.
     */
    private static void testHardTurnFlowQuestionsSurprisesAndCompletion() throws Exception {
        Player red = new Player("Lana", "Red");
        Player green = new Player("Stav", "Green");
        List<Player> players = List.of(red, green);
        GameConfiguration config = new GameConfiguration(players, "Hard");

        GameBoard board = createHardFixtureBoard(config);
        GameState state = new GameState(config, board.getCastles());

        // Red has 3 pieces already finished; 4th piece is on PATH_72 index 1.
        for (int i = 0; i < 3; i++) {
            state.markPieceFinished(piece(board, "Red", i));
        }
        Piece finalRedPiece = piece(board, "Red", 3);
        state.setBoardPathPosition(finalRedPiece, BoardPathId.PATH_72, 1);

        GameSetupFrame setup = new GameSetupFrame();
        GameController controller = new GameController(setup, diff -> List.of());
        InstantBoardPanel boardPanel = new InstantBoardPanel(board);
        boardPanel.setGameState(state);
        state.addObserver(boardPanel);

        DicePanel dice = new DicePanel(controller, true);
        GameSidebarPanel sidebar = new GameSidebarPanel(players, dice);
        GameFrame frame = new GameFrame(boardPanel, sidebar);
        GameTimer timer = new GameTimer();
        timer.start();

        // Deterministic QuestionService: Hard question grants +3 steps on correct answer (index 0)
        Question hardQuestion = new Question(
                "Q_HARD_E2E", "Hard E2E Question",
                List.of("Correct", "Wrong1", "Wrong2", "Wrong3"), 0,
                "Explanation", "Hard", "Testing", "Lecture");
        QuestionController qController = new QuestionController(
                new QuestionService(diff -> List.of(hardQuestion)));

        setField(controller, "board", board);
        setField(controller, "gameState", state);
        setField(controller, "pieceMovement", new PieceMovement());
        setField(controller, "dicePanel", dice);
        setField(controller, "sidebarPanel", sidebar);
        setField(controller, "gameFrame", frame);
        setField(controller, "gameTimer", timer);
        setField(controller, "questionController", qController);

        // Roll Steps = 2, UltraBoost = 4 => 2 * (4 - 1) = 6 steps:
        // Index 1 + 6 = Index 7 (QUESTION_HARD) -> +3 steps = Index 10 (SURPRISE) -> Instant Finish!
        setField(controller, "stepsDie", new StepsDie() {
            @Override
            public int roll() {
                return 2;
            }
        });
        setField(controller, "ultraBoostDie", new UltraBoostDie() {
            @Override
            public int roll() {
                return 4;
            }
        });
        setField(controller, "surpriseManager", new SurpriseManager(() -> 0.05)); // Instant Finish (0.0..0.10)

        controller.initializeGame(players);
        dice.setRollEnabled(true);

        // Use the actual risk choice, answer submission and gift reveal controls.
        boolean[] riskChosen = {false};
        boolean[] answerCommitted = {false};
        boolean[] surpriseRevealed = {false};
        Throwable[] responderFailure = {null};
        Timer autoResponder = new Timer(30, e -> {
            for (Window w : Window.getWindows()) {
                if (!(w instanceof JDialog d) || !d.isShowing()) continue;
                try {
                    if (d instanceof RiskChoiceDialog) {
                        // x1 preserves the original expected +3 movement.
                        JButton safe = namedButton(d, "risk.1");
                        check("Regular risk option is available",
                                safe != null && safe.isShowing() && safe.isEnabled());
                        riskChosen[0] = true;
                        safe.doClick(0);
                    } else if (d instanceof QuestionDialog qd) {
                        if (qd.getSelectedAnswerIndex() == -1) {
                            JButton answer = namedButton(d, "question.answer.0");
                            JButton submit = namedButton(d, "question.submit");
                            check("Answer and Submit controls exist",
                                    answer != null && submit != null);
                            answer.doClick(0);
                            check("Answer selection does not commit immediately",
                                    qd.getSelectedAnswerIndex() == -1 && submit.isEnabled());
                            submit.doClick(0);
                            check("Correct answer submitted", qd.getSelectedAnswerIndex() == 0);
                            answerCommitted[0] = true;
                        }
                        JButton next = namedButton(d, "question.continue");
                        if (next != null && next.isShowing() && next.isEnabled()) {
                            next.doClick(0);
                        }
                    } else if (d instanceof SurpriseDialog) {
                        JButton gift = findButton(d, b ->
                                "Open blue surprise gift".equals(b.getToolTipText())
                                        && b.isShowing() && b.isEnabled());
                        if (gift != null) {
                            gift.doClick(0);
                        } else {
                            JButton next = findButton(d, b ->
                                    "Continue Game".equals(b.getText())
                                            && b.isShowing() && b.isEnabled());
                            if (next != null) {
                                check("Instant Finish surprise revealed",
                                        containsVisibleText(d, "Instant Finish"));
                                surpriseRevealed[0] = true;
                                next.doClick(0);
                            }
                        }
                    } else {
                        // Close informational and final-results dialogs, as before.
                        d.dispose();
                    }
                } catch (Throwable failure) {
                    responderFailure[0] = failure;
                    ((Timer) e.getSource()).stop();
                    d.dispose();
                    break;
                }
            }
        });
        autoResponder.start();

        try {
            controller.attemptDiceRoll(red);
            check("Hard roll stored Steps=2 and UltraBoost=4",
                    state.getPendingDiceResult() == 2 && state.getPendingBoostResult() == 4);

            Method attemptMove = GameController.class.getDeclaredMethod(
                    "attemptPieceMove", Piece.class, BoardPanel.class);
            attemptMove.setAccessible(true);
            try {
                attemptMove.invoke(controller, finalRedPiece, boardPanel);
            } catch (Exception failure) {
                if (responderFailure[0] != null) {
                    throw new AssertionError("Dialog automation failed", responderFailure[0]);
                }
                throw failure;
            }
            if (responderFailure[0] != null) {
                throw new AssertionError("Dialog automation failed", responderFailure[0]);
            }
            check("Risk selected, answer submitted and surprise revealed",
                    riskChosen[0] && answerCommitted[0] && surpriseRevealed[0]);

            check("Hard E2E chain (UltraBoost -> Question -> Surprise -> Finish) completed Red",
                    red.hasFinishedGame()
                            && state.getPiecePosition(finalRedPiece).getZone() == PieceZone.FINISHED);

            List<GameResult> saved = new GameResultCsvReader(GameController.resolveHistoryPath()).readAll();
            check("Completed Hard game persisted to CSV history",
                    !saved.isEmpty()
                            && "hard".equals(saved.get(saved.size() - 1).getDifficulty())
                            && saved.get(saved.size() - 1).getRankedPlayerNames().equals(List.of("Lana", "Stav")));
        } finally {
            autoResponder.stop();
            frame.dispose();
            setup.dispose();
        }
    }

    private static GameBoard createHardFixtureBoard(GameConfiguration config) {
        return new GameBoard(config) {
            {
                String[] colors = { "Red", "Green", "Yellow", "Blue" };
                int[] starts72 = { 0, 18, 36, 54 };
                int[] arrows72 = { 65, 11, 29, 47 };
                int[] arrows64 = { 57, 9, 25, 41 };
                int[] arrows52 = { 50, 11, 24, 37 };

                List<Square> p72 = createRegularPath(BoardPathId.PATH_72);
                List<Square> p64 = createRegularPath(BoardPathId.PATH_64);
                List<Square> p52 = createRegularPath(BoardPathId.PATH_52);

                for (int i = 0; i < colors.length; i++) {
                    p72.set(starts72[i], new Square(starts72[i], SquareType.START, colors[i]));
                    p72.set(arrows72[i], new Square(arrows72[i], SquareType.ARROW, colors[i]));
                    p64.set(arrows64[i], new Square(arrows64[i], SquareType.ARROW, colors[i]));
                    p52.set(arrows52[i], new Square(arrows52[i], SquareType.ARROW, colors[i]));
                }

                p72.set(7, new Square(7, SquareType.QUESTION_HARD, null));
                p72.set(10, new Square(10, SquareType.SURPRISE, null));

                registerPath(BoardPathId.PATH_72, p72);
                registerPath(BoardPathId.PATH_64, p64);
                registerPath(BoardPathId.PATH_52, p52);
            }
        };
    }

    private static Piece piece(GameBoard board, String color, int idx) {
        return board.getCastles().stream()
                .filter(c -> color.equals(c.getPlayerColor()))
                .findFirst().orElseThrow()
                .getPieces().get(idx);
    }

    private static JButton namedButton(Component root, String name) {
        return findButton(root, button -> name.equals(button.getName()));
    }

    private static JButton findButton(Component root,
            java.util.function.Predicate<JButton> predicate) {
        if (root instanceof JButton button && predicate.test(button)) return button;
        if (root instanceof Container container) {
            for (Component child : container.getComponents()) {
                JButton found = findButton(child, predicate);
                if (found != null) return found;
            }
        }
        return null;
    }

    private static boolean containsVisibleText(Component root, String text) {
        if (root instanceof JTextPane pane && pane.isShowing()
                && pane.getText().contains(text)) return true;
        if (root instanceof Container container) {
            for (Component child : container.getComponents()) {
                if (containsVisibleText(child, text)) return true;
            }
        }
        return false;
    }

    private static void setField(Object obj, String name, Object val) throws Exception {
        Field f = obj.getClass().getDeclaredField(name);
        f.setAccessible(true);
        f.set(obj, val);
    }

    private static void check(String label, boolean cond) {
        if (!cond) {
            throw new AssertionError("FAILED: " + label);
        }
        passed++;
        System.out.println("PASS: " + label);
    }

    private static class InstantBoardPanel extends BoardPanel {
        InstantBoardPanel(GameBoard board) {
            super(board);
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
        public void beginOpponentSelection(List<Piece> eligible, Consumer<Piece> onSelected) {
            SwingUtilities.invokeLater(() -> onSelected.accept(eligible.get(0)));
        }
    }
}
