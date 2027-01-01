package Tests;

import java.lang.reflect.Field;
import java.util.List;

import javax.swing.SwingUtilities;

import Controller.GameController;
import Controller.QuestionController;
import Controller.TurnManager;
import Model.BoardCreator;
import Model.GameBoard;
import Model.GameConfiguration;
import Model.GameState;
import Model.GameState.BoardPathId;
import Model.GameState.PieceZone;
import Model.Piece;
import Model.PieceMovement;
import Model.Player;
import Model.QuestionService;
import Model.Square;
import Model.SquareType;
import Model.StepsDie;
import Model.UltraBoostDie;
import View.BoardPanel;
import View.DicePanel;
import View.GameFrame;
import View.GameSetupFrame;
import View.GameSidebarPanel;

/**
 * Regression suite for FR 8.10 in Hard mode:
 * zero shared-path movement (UltraBoost = 1) must not reactivate Question
 * or Surprise squares on PATH_72, PATH_64, or PATH_52, while preserving
 * castle exit on Steps = 6 and raw Steps movement on Home paths.
 */
public class HardZeroStepRegressionTest {

    private static int passed = 0;

    public static void main(String[] args) throws Exception {
        testModelZeroMultiplierAcrossAllHardPathsAndSpecialSquares();
        testZeroMultiplierCastleExitAndHomePathInHard();
        SwingUtilities.invokeAndWait(() -> {
            try {
                testControllerZeroStepDoesNotReactivateSpecialSquares();
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        });
        System.out.println("ALL HARD ZERO-STEP REGRESSION CHECKS PASSED: " + passed);
    }

    private static void testModelZeroMultiplierAcrossAllHardPathsAndSpecialSquares() {
        List<Player> players = List.of(
                new Player("Alice", "Red"),
                new Player("Bob", "Green"));
        GameConfiguration config = new GameConfiguration(players, "Hard");
        PieceMovement movement = new PieceMovement();

        SquareType[] specialTypes = {
            SquareType.QUESTION_EASY,
            SquareType.QUESTION_MEDIUM,
            SquareType.QUESTION_HARD,
            SquareType.SURPRISE
        };

        for (BoardPathId path : List.of(BoardPathId.PATH_72, BoardPathId.PATH_64, BoardPathId.PATH_52)) {
            for (SquareType type : specialTypes) {
                GameBoard board = createBoardWithSpecialAt(config, path, 10, type);
                GameState state = new GameState(config, board.getCastles());
                Piece piece = board.getCastles().get(0).getPieces().get(0);

                state.setBoardPathPosition(piece, path, 10);
                for (int steps = 1; steps <= 6; steps++) {
                    state.setPendingUltraBoostResults(steps, 1);
                    check("canMove false on " + path + " / " + type + " (Steps=" + steps + ", UB=1)",
                            !movement.canMove(piece, players.get(0), board, state));

                    PieceMovement.MoveOutcome outcome =
                            movement.movePieceWithOutcome(piece, players.get(0), board, state);
                    check("No movement or square reactivation on " + path + " / " + type,
                            !outcome.isMoved()
                                    && outcome.getLandedSquare() == null
                                    && state.getPiecePosition(piece).getPath() == path
                                    && state.getPiecePosition(piece).getIndex() == 10);
                }
            }
        }
    }

    private static void testZeroMultiplierCastleExitAndHomePathInHard() {
        List<Player> players = List.of(
                new Player("Alice", "Red"),
                new Player("Bob", "Green"));
        GameConfiguration config = new GameConfiguration(players, "Hard");
        GameBoard board = BoardCreator.forDifficulty("Hard").createBoard(config);
        GameState state = new GameState(config, board.getCastles());
        PieceMovement movement = new PieceMovement();

        Piece p0 = board.getCastles().get(0).getPieces().get(0);
        Piece p1 = board.getCastles().get(0).getPieces().get(1);

        // Castle exit succeeds on Steps = 6 even with UltraBoost = 1.
        state.setPendingUltraBoostResults(6, 1);
        check("Castle exit allowed on Steps=6, UB=1 in Hard",
                movement.movePiece(p0, players.get(0), board, state)
                        && state.getPiecePosition(p0).getZone() == PieceZone.BOARD_PATH
                        && state.getPiecePosition(p0).getPath() == BoardPathId.PATH_72);

        // Home path uses raw Steps even when UltraBoost = 1.
        state.setHomePathPosition(p1, 1);
        state.setPendingUltraBoostResults(3, 1);
        check("Home path moves 3 steps on Steps=3, UB=1 in Hard",
                movement.movePiece(p1, players.get(0), board, state)
                        && state.getPiecePosition(p1).getZone() == PieceZone.HOME_PATH
                        && state.getPiecePosition(p1).getIndex() == 4);
    }

    private static void testControllerZeroStepDoesNotReactivateSpecialSquares() throws Exception {
        Player red = new Player("Alice", "Red");
        Player green = new Player("Bob", "Green");
        List<Player> players = List.of(red, green);
        GameConfiguration config = new GameConfiguration(players, "Hard");
        GameBoard board = createBoardWithSpecialAt(config, BoardPathId.PATH_72, 10, SquareType.QUESTION_HARD);
        GameState state = new GameState(config, board.getCastles());

        // Put all 4 of Red's pieces on square 10 (QUESTION_HARD) so Steps=4, UB=1 has 0 legal moves.
        for (Piece p : board.getCastles().get(0).getPieces()) {
            state.setBoardPathPosition(p, BoardPathId.PATH_72, 10);
        }

        GameSetupFrame setup = new GameSetupFrame();
        GameController controller = new GameController(setup, d -> List.of());
        BoardPanel boardPanel = new BoardPanel(board);
        boardPanel.setGameState(state);
        DicePanel dice = new DicePanel(controller, true);
        GameSidebarPanel sidebar = new GameSidebarPanel(players, dice);
        GameFrame frame = new GameFrame(boardPanel, sidebar);

        int[] questionTriggerCount = { 0 };
        QuestionController failingQuestionController = new QuestionController(
                new QuestionService(d -> {
                    questionTriggerCount[0]++;
                    throw new AssertionError("Question must not reactivate on zero movement");
                }));

        int[] rollSequence = { 4, 6 };
        int[] rollIdx = { 0 };

        setField(controller, "board", board);
        setField(controller, "gameState", state);
        setField(controller, "pieceMovement", new PieceMovement());
        setField(controller, "dicePanel", dice);
        setField(controller, "sidebarPanel", sidebar);
        setField(controller, "gameFrame", frame);
        setField(controller, "questionController", failingQuestionController);
        setField(controller, "stepsDie", new StepsDie() {
            @Override
            public int roll() {
                return rollSequence[rollIdx[0]++];
            }
        });
        setField(controller, "ultraBoostDie", new UltraBoostDie() {
            @Override
            public int roll() {
                return 1; // Always 0 shared-path steps
            }
        });

        try {
            controller.initializeGame(players);
            TurnManager turns = controller.getTurnManager();

            // Roll 1: Steps=4, UltraBoost=1 -> 0 legal moves, passes turn to Green without re-triggering question.
            controller.attemptDiceRoll(red);
            check("Zero-step non-6 passes turn without reactivating question",
                    turns.getActivePlayer() == green
                            && state.getPendingDiceResult() == null
                            && questionTriggerCount[0] == 0);

            // Roll 2: Green rolls Steps=6, UltraBoost=1 with all pieces in castle -> castle exit IS legal!
            controller.attemptDiceRoll(green);
            check("Zero-step with Steps=6 keeps pending roll for castle exit",
                    turns.getActivePlayer() == green
                            && Integer.valueOf(6).equals(state.getPendingDiceResult())
                            && Integer.valueOf(1).equals(state.getPendingBoostResult())
                            && questionTriggerCount[0] == 0);
        } finally {
            frame.dispose();
            setup.dispose();
        }
    }

private static GameBoard createBoardWithSpecialAt(
            GameConfiguration config, BoardPathId targetPath, int index, SquareType type) {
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

                if (targetPath == BoardPathId.PATH_72) {
                    p72.set(index, new Square(index, type, null));
                } else if (targetPath == BoardPathId.PATH_64) {
                    p64.set(index, new Square(index, type, null));
                } else {
                    p52.set(index, new Square(index, type, null));
                }

                registerPath(BoardPathId.PATH_72, p72);
                registerPath(BoardPathId.PATH_64, p64);
                registerPath(BoardPathId.PATH_52, p52);
            }
        };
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
}