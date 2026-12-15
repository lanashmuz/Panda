package ModelTests;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;

import java.util.List;

import org.junit.Test;

import Model.Castle;
import Model.GameConfiguration;
import Model.GameState.BoardPathId;
import Model.HardBoard;
import Model.HomePath;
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

    @Test
    public void keepsSquareIndexesLocalToEachPath() {
        HardBoard board = createBoard();

        for (List<Square> path : board.getPaths().values()) {
            for (int index = 0; index < path.size(); index++) {
                assertEquals(index, path.get(index).getIndex());
            }
        }
    }

    @Test
    public void createsOneCastleWithFourPiecesPerPlayer() {
        List<Player> players = List.of(
                new Player("Player 1", "Red"),
                new Player("Player 2", "Green"),
                new Player("Player 3", "Yellow"),
                new Player("Player 4", "Blue"));

        for (int playerCount = 2; playerCount <= 4; playerCount++) {
            List<Player> activePlayers = players.subList(0, playerCount);
            HardBoard board = new HardBoard(
                    new GameConfiguration(activePlayers, "Hard"));
            List<Castle> castles = board.getCastles();

            assertEquals(playerCount, castles.size());
            for (int index = 0; index < playerCount; index++) {
                String color = activePlayers.get(index).getColor();
                Castle castle = castles.get(index);

                assertEquals(color, castle.getPlayerColor());

                List<String> pieceColors = castle.getPieces().stream()
                        .map(piece -> piece.getPlayerColor())
                        .toList();
                assertEquals(List.of(color, color, color, color), pieceColors);
            }
        }
    }

    @Test
    public void createsSixHomeSquaresForEachActivePlayer() {
        List<HomePath> homePaths = createBoard().getHomePaths();
        List<String> expectedColors = List.of("Red", "Green");

        assertEquals(expectedColors.size(), homePaths.size());

        for (int player = 0; player < expectedColors.size(); player++) {
            HomePath home = homePaths.get(player);
            String color = expectedColors.get(player);
            List<Square> squares = home.getSquares();

            assertEquals(color, home.getPlayerColor());
            assertEquals(6, squares.size());
            for (int index = 0; index < squares.size(); index++) {
                assertSquare(squares, index, SquareType.HOME, color);
            }
        }
    }

    @Test
    public void exposesSharedPathsAsReadOnly() {
        HardBoard board = createBoard();

        for (List<Square> path : board.getPaths().values()) {
            assertThrows(UnsupportedOperationException.class, path::clear);
        }

        assertThrows(UnsupportedOperationException.class,
                () -> board.getPaths().clear());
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