package Tests;

import java.util.List;

import Model.GameBoard;
import Model.GameConfiguration;
import Model.GameState;
import Model.GameState.BoardPathId;
import Model.MediumBoard;
import Model.Piece;
import Model.PieceMovement;
import Model.Player;
import Model.Square;
import Model.SquareType;

// Verifies that opponents are captured when landing on question squares.
public class QuestionCaptureSmokeTest {

    public static void main(String[] args) {

        // Create a Medium game with two players.
        Player red = new Player("Red Player", "Red");
        Player green = new Player("Green Player", "Green");

        GameConfiguration config = new GameConfiguration(
                List.of(red, green), "Medium");

        GameBoard board = new MediumBoard(config);
        PieceMovement movement = new PieceMovement();

        int tested = 0;

        // Test every question square on both shared paths.
        for (BoardPathId path : board.getPaths().keySet()) {

            List<Square> squares = board.getPath(path);

            for (Square square : squares) {

                if (!square.getType().isQuestionSquare()) {
                    continue;
                }

                GameState state = new GameState(
                        config, board.getCastles());

                int target = square.getIndex();
                int previous = Math.floorMod(
                        target - 1, squares.size());

                Square previousSquare = squares.get(previous);

                // Avoid arrows that redirect the moving piece.
                boolean useGreen =
                        previousSquare.getType() == SquareType.ARROW
                        && red.getColor().equals(
                                previousSquare.getPlayerColor());

                Player activePlayer = useGreen ? green : red;

                Piece movingPiece = board.getCastles()
                        .get(useGreen ? 1 : 0).getPieces().get(0);

                Piece opponent = board.getCastles()
                        .get(useGreen ? 0 : 1).getPieces().get(0);

                // Place the moving piece before the question square.
                state.setBoardPathPosition(
                        movingPiece, path, previous);

                // Place the opponent on the question square.
                state.setBoardPathPosition(
                        opponent, path, target);

                // Set the dice results to produce a one-step move.
                state.setPendingDiceResults(1, 2);

                // Verify that the move is legal.
                if (!movement.movePiece(
                        movingPiece, activePlayer, board, state)) {

                    throw new AssertionError(
                            "Expected a legal move.");
                }

                var position = state.getPiecePosition(movingPiece);

                // Verify the landing and capture.
                if (position.getPath() != path
                        || position.getIndex() != target
                        || !state.isInCastle(opponent)) {

                    throw new AssertionError(
                            "Question square capture failed.");
                }

                tested++;

                System.out.println(
                        "PASS: " + square.getType() + " / " + path);
            }
        }

        // Verify that all six question squares were tested.
        if (tested != 6) {
            throw new AssertionError(
                    "Expected six question squares.");
        }

        System.out.println(
                "All six question square capture checks passed.");
    }
}