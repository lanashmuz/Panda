package ModelTests;

import static org.junit.Assert.assertEquals;

import java.util.List;

import org.junit.Test;

import Model.GameConfiguration;
import Model.GameState.BoardPathId;
import Model.HardBoard;
import Model.Player;
import Model.Square;
import Model.SquareType;

public class HardBoardTest {

    @Test
    public void createsThreeSharedPathsWithRequiredLengths() {
        HardBoard board = createBoard();

        assertEquals(3, board.getPaths().size());
        assertEquals(52, board.getPath(BoardPathId.PATH_52).size());
        assertEquals(64, board.getPath(BoardPathId.PATH_64).size());
        assertEquals(72, board.getPath(BoardPathId.PATH_72).size());
    }

    @Test
    public void placesFourStartsInOuterCorners() {
        HardBoard board = createBoard();
        List<Square> outerPath = board.getPath(BoardPathId.PATH_72);

        long startCount = board.getPaths().values().stream()
                .flatMap(List::stream)
                .filter(square -> square.getType() == SquareType.START)
                .count();

        assertEquals(4L, startCount);
        assertSquare(outerPath, 0, SquareType.START, "Red");
        assertSquare(outerPath, 18, SquareType.START, "Green");
        assertSquare(outerPath, 36, SquareType.START, "Yellow");
        assertSquare(outerPath, 54, SquareType.START, "Blue");
    }

    @Test
    public void placesFourArrowsOnEachSharedPath() {
        HardBoard board = createBoard();

        assertArrows(board.getPath(BoardPathId.PATH_52), 50, 11, 24, 37);
        assertArrows(board.getPath(BoardPathId.PATH_64), 57, 9, 25, 41);
        assertArrows(board.getPath(BoardPathId.PATH_72), 65, 11, 29, 47);
    }

    @Test
    public void placesTwelveSafeSquaresOnSharedPaths() {
        HardBoard board = createBoard();

        assertEquals(12L, countSquares(board, SquareType.SAFE));
    }

    @Test
    public void placesThreeSurpriseSquaresOnSharedPaths() {
        HardBoard board = createBoard();

        assertEquals(3L, countSquares(board, SquareType.SURPRISE));
    }

    @Test
    public void placesThreeQuestionSquaresForEachDifficulty() {
        HardBoard board = createBoard();

        assertEquals(3L, countSquares(board, SquareType.QUESTION_EASY));
        assertEquals(3L, countSquares(board, SquareType.QUESTION_MEDIUM));
        assertEquals(3L, countSquares(board, SquareType.QUESTION_HARD));
    }

    private static long countSquares(HardBoard board, SquareType type) {
        return board.getPaths().values().stream()
                .flatMap(List::stream)
                .filter(square -> square.getType() == type)
                .count();
    }


    private static HardBoard createBoard() {
        GameConfiguration configuration = new GameConfiguration(
                List.of(new Player("Player 1", "Red"),
                        new Player("Player 2", "Green")),
                "Hard");
        return new HardBoard(configuration);
    }

    private static void assertArrows(
            List<Square> path, int red, int green, int yellow, int blue) {
        long arrowCount = path.stream()
                .filter(square -> square.getType() == SquareType.ARROW)
                .count();

        assertEquals(4L, arrowCount);
        assertSquare(path, red, SquareType.ARROW, "Red");
        assertSquare(path, green, SquareType.ARROW, "Green");
        assertSquare(path, yellow, SquareType.ARROW, "Yellow");
        assertSquare(path, blue, SquareType.ARROW, "Blue");
    }

    private static void assertSquare(
            List<Square> path, int index, SquareType type, String color) {
        Square square = path.get(index);
        assertEquals(type, square.getType());
        assertEquals(color, square.getPlayerColor());
    }
}