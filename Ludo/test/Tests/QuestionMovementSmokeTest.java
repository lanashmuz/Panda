package Tests;

import java.util.List;

import Model.GameBoard;
import Model.GameConfiguration;
import Model.GameState;
import Model.GameState.BoardPathId;
import Model.GameState.PieceZone;
import Model.Piece;
import Model.PieceMovement;
import Model.Player;
import Model.Question;
import Model.QuestionService;
import Model.Square;
import Model.SquareType;

// Verifies answer-based movement using controlled board positions.
public class QuestionMovementSmokeTest {

    private static final BoardPathId PATH = BoardPathId.PATH_64;
    private static final int START = 20;

    public static void main(String[] args) {

        SquareType[] types = {
                SquareType.QUESTION_EASY,
                SquareType.QUESTION_MEDIUM,
                SquareType.QUESTION_HARD
        };

        // Verify correct and incorrect answers for every difficulty.
        for (int i = 0; i < types.length; i++) {
            checkMovement(types[i], true, i + 1, 0, false);
            checkMovement(types[i], false, -(i + 1), 0, false);
        }

        // Verify partial movement and complete blocking in both directions.
        checkMovement(SquareType.QUESTION_HARD, true, 1, 2, false);
        checkMovement(SquareType.QUESTION_HARD, false, -1, -2, false);

        checkMovement(SquareType.QUESTION_EASY, true, 0, 1, false);
        checkMovement(SquareType.QUESTION_EASY, false, 0, -1, false);

        // Verify capture after a correct or incorrect answer.
        checkMovement(SquareType.QUESTION_MEDIUM, true, 2, 0, true);
        checkMovement(SquareType.QUESTION_MEDIUM, false, -2, 0, true);

     // Verify path transitions and movement boundaries.
        checkPathTransitions();

        System.out.println("All 16 question movement checks passed.");
    }

    // Creates a fresh scenario and verifies the resulting piece position.
    private static void checkMovement(SquareType type, boolean correct,
            int expected, int blockOffset, boolean capture) {

        GameConfiguration config = new GameConfiguration(
                List.of(new Player("Red Player", "Red"),
                        new Player("Green Player", "Green")),
                "Medium");

        // Use fixed square positions to avoid random board placement.
        GameBoard board = new GameBoard(config) {
            {
                List<Square> outer = createRegularPath(PATH);

                outer.set(START, new Square(START, type, null));
                outer.set(0, new Square(0, SquareType.START, "Red"));
                outer.set(57, new Square(57, SquareType.ARROW, "Red"));

                registerPath(PATH, outer);

                List<Square> inner = createRegularPath(
                        BoardPathId.PATH_52);

                inner.set(50, new Square(50, SquareType.ARROW, "Red"));

                registerPath(BoardPathId.PATH_52, inner);
            }
        };

        GameState state = new GameState(config, board.getCastles());

        Piece piece = board.getCastles()
                .get(0).getPieces().get(0);

        List<Piece> opponents = board.getCastles()
                .get(1).getPieces();

        state.setBoardPathPosition(piece, PATH, START);

        // Place two opposing pieces to create a Double Block.
        if (blockOffset != 0) {

            state.setBoardPathPosition(
                    opponents.get(0), PATH, START + blockOffset);

            state.setBoardPathPosition(
                    opponents.get(1), PATH, START + blockOffset);
        }

        // Place an opponent on the expected destination.
        if (capture) {

            state.setBoardPathPosition(
                    opponents.get(0), PATH, START + expected);
        }

        // Create a question matching the square difficulty.
        String difficulty = type.getQuestionDifficulty();

        Question question = new Question(
                "Q01", "Test question",
                List.of("A", "B", "C", "D"),
                0, "Explanation", difficulty, "Test", "Test");

        QuestionService service = new QuestionService(
                d -> List.of(question));

        int steps = service.calculateMovementSteps(
                question, correct ? 0 : 1);

        // Apply the answer without any pending dice results.
        PieceMovement.MoveOutcome outcome =
                new PieceMovement().movePieceSteps(
                        piece, steps, board, state);

        // Verify the final position and the movement outcome.
        var position = state.getPiecePosition(piece);

        if (position.getZone() != PieceZone.BOARD_PATH
                || position.getPath() != PATH
                || position.getIndex() != START + expected
                || outcome.isMoved() != (expected != 0)
                || outcome.getActualStepsMoved() != Math.abs(expected)
                || (expected != 0 && outcome.getLandedSquare()
                        != board.getPath(PATH).get(START + expected))
                || (expected == 0 && outcome.getLandedSquare() != null)) {

            throw new AssertionError(
                    "Incorrect movement for " + difficulty);
        }

        // Verify that captured opponents return to their castle.
        if (capture && (!state.isInCastle(opponents.get(0))
                || !outcome.getCapturedPieces().contains(opponents.get(0)))) {

            throw new AssertionError("Opponent capture failed.");
        }

        // Verify that the opposing Double Block remains unchanged.
        if (blockOffset != 0
                && (state.getPiecePosition(opponents.get(0)).getIndex()
                        != START + blockOffset
                || state.getPiecePosition(opponents.get(1)).getIndex()
                        != START + blockOffset)) {

            throw new AssertionError("Double Block was changed.");
        }

        System.out.println(
                "PASS: " + difficulty
                + (correct ? " correct" : " incorrect")
                + " / expected movement: " + expected
                + (blockOffset != 0 ? " / Double Block" : "")
                + (capture ? " / capture" : ""));
    }
    
 // Verifies special movement across paths and the home entrance.
    private static void checkPathTransitions() {

        GameConfiguration config = new GameConfiguration(List.of(
                new Player("Red Player", "Red"),
                new Player("Green Player", "Green")), "Medium");

        // Create fixed paths with question squares near the transitions.
        GameBoard board = new GameBoard(config) {
            {
                List<Square> outer = createRegularPath(PATH);

                outer.set(0, new Square(0, SquareType.START, "Red"));
                outer.set(1, new Square(1, SquareType.QUESTION_HARD, null));
                outer.set(56, new Square(56, SquareType.QUESTION_MEDIUM, null));
                outer.set(57, new Square(57, SquareType.ARROW, "Red"));

                registerPath(PATH, outer);

                List<Square> inner = createRegularPath(BoardPathId.PATH_52);

                inner.set(49, new Square(49, SquareType.QUESTION_MEDIUM, null));
                inner.set(50, new Square(50, SquareType.ARROW, "Red"));
                inner.set(51, new Square(51, SquareType.QUESTION_MEDIUM, null));

                registerPath(BoardPathId.PATH_52, inner);
            }
        };

        GameState state = new GameState(config, board.getCastles());

        Piece piece = board.getCastles().get(0).getPieces().get(0);

        PieceMovement movement = new PieceMovement();

        BoardPathId inner = BoardPathId.PATH_52;

        // A correct Medium answer moves the piece to the inner path.
        state.setBoardPathPosition(piece, PATH, 56);

        checkPosition("Forward path transition", piece, state,
                movement.movePieceSteps(piece, 2, board, state),
                PieceZone.BOARD_PATH, inner, 51, 2);

        // An incorrect Medium answer moves the piece back to the outer path.
        checkPosition("Backward path transition", piece, state,
                movement.movePieceSteps(piece, -2, board, state),
                PieceZone.BOARD_PATH, PATH, 56, 2);

        // A correct Medium answer can move a piece into its home path.
        state.setBoardPathPosition(piece, inner, 49);

        checkPosition("Home path entrance", piece, state,
                movement.movePieceSteps(piece, 2, board, state),
                PieceZone.HOME_PATH, null, 0, 2);

        // An incorrect Hard answer cannot move the piece past its start square.
        state.setBoardPathPosition(piece, PATH, 1);

        checkPosition("Backward start boundary", piece, state,
                movement.movePieceSteps(piece, -3, board, state),
                PieceZone.BOARD_PATH, PATH, 0, 1);
    }
    
 // Checks the final zone, path, index and number of steps moved.
    private static void checkPosition(String name, Piece piece,
            GameState state, PieceMovement.MoveOutcome outcome,
            PieceZone zone, BoardPathId path, int index, int steps) {

        var position = state.getPiecePosition(piece);

        if (!outcome.isMoved()
                || outcome.getActualStepsMoved() != steps
                || position.getZone() != zone
                || position.getPath() != path
                || position.getIndex() != index) {

            throw new AssertionError("FAILED: " + name);
        }

        System.out.println("PASS: " + name);
    }
}