package Tests;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import Model.Castle;
import Model.GameConfiguration;
import Model.GameState.BoardPathId;
import Model.MediumBoard;
import Model.BoardCreator;
import Model.GameBoard;
import Model.Player;
import Model.Square;
import Model.SquareType;

/**
 * Checks Medium structure, special-square counts, and random placement
 * on 100 boards for each supported player count.
 */
public class MediumBoardModelCheck {

    public static void main(String[] args) {
        String[] colors = { "Red", "Green", "Yellow", "Blue" };

        for (int playerCount = 2; playerCount <= 4; playerCount++) {
            List<Player> players = new ArrayList<>();

            for (int i = 0; i < playerCount; i++) {
                players.add(
                        new Player("Player " + (i + 1), colors[i]));
            }

            GameConfiguration configuration = new GameConfiguration(players, "Medium");

            // Select the creator once for this game configuration.
            BoardCreator creator = BoardCreator.forDifficulty(
                    configuration.getDifficulty());

            Set<List<SquareType>> layouts = new HashSet<>();

            for (int run = 0; run < 100; run++) {
                GameBoard board = creator.createBoard(configuration);
                layouts.add(checkBoard(board, playerCount));
            }

            check(layouts.size() > 1,
                    "Special-square layout did not vary");

            System.out.println(
                    "PASS: Medium / " + playerCount
                            + " players / 100 boards");
        }

        System.out.println("ALL MEDIUM MODEL CHECKS PASSED");
    }

    /**
     * Checks one board and returns a layout signature.
     * The signature includes both paths in a fixed order.
     */
    private static List<SquareType> checkBoard(
        GameBoard board, int playerCount) {

        List<Square> inner = board.getPath(BoardPathId.PATH_52);
        List<Square> outer = board.getPath(BoardPathId.PATH_64);

        check(board.getPaths().size() == 2,
                "Expected exactly two shared paths");

        check(inner.size() == 52,
                "Expected 52 inner squares");

        check(outer.size() == 64,
                "Expected 64 outer squares");

        checkIndices(inner);
        checkIndices(outer);

        check(countType(inner, SquareType.START) == 0,
                "Starting squares must be on the outer path");

        check(countType(outer, SquareType.START) == 4,
                "Expected four outer starting squares");

        check(countType(inner, SquareType.ARROW) == 4,
                "Expected four inner arrows");

        check(countType(outer, SquareType.ARROW) == 4,
                "Expected four outer arrows");

        String[] colors = { "Red", "Green", "Yellow", "Blue" };
        int[] starts = { 0, 16, 32, 48 };
        int[] outerArrows = { 57, 9, 25, 41 };
        int[] innerArrows = { 50, 11, 24, 37 };

        for (int i = 0; i < colors.length; i++) {
            checkFixed(
                    outer, starts[i],
                    SquareType.START, colors[i]);

            checkFixed(
                    outer, outerArrows[i],
                    SquareType.ARROW, colors[i]);

            checkFixed(
                    inner, innerArrows[i],
                    SquareType.ARROW, colors[i]);
        }

        List<Square> allSquares = new ArrayList<>(inner.size() + outer.size());

        allSquares.addAll(inner);
        allSquares.addAll(outer);

        check(countType(allSquares, SquareType.SAFE) == 8,
                "Expected eight safe squares");

        check(countType(allSquares, SquareType.SURPRISE) == 2,
                "Expected two surprise squares");

        check(countType(allSquares, SquareType.QUESTION_EASY) == 2,
                "Expected two easy question squares");

        check(countType(allSquares, SquareType.QUESTION_MEDIUM) == 2,
                "Expected two medium question squares");

        check(countType(allSquares, SquareType.QUESTION_HARD) == 2,
                "Expected two hard question squares");

        check(countType(allSquares, SquareType.REGULAR) == 88,
                "Expected 88 remaining regular squares");

        check(board.getCastles().size() == playerCount,
                "Incorrect number of castles");

        check(board.getHomePaths().size() == playerCount,
                "Incorrect number of home paths");

        for (Castle castle : board.getCastles()) {
            check(castle.getPieces().size() == 4,
                    "Expected four pieces per player");
        }

        // Random placement must not affect personal home paths.
        board.getHomePaths().forEach(home -> {
            check(home.getSquares().size() == 6,
                    "Expected six squares in each home path");

            for (Square square : home.getSquares()) {
                check(square.getType() == SquareType.HOME,
                        "Special square found in a home path");
            }
        });

        List<SquareType> layout = new ArrayList<>();

        for (Square square : allSquares) {
            layout.add(square.getType());
        }

        return List.copyOf(layout);
    }

    /** Verifies that indices are local and consecutive within a path. */
    private static void checkIndices(List<Square> path) {
        for (int i = 0; i < path.size(); i++) {
            check(path.get(i).getIndex() == i,
                    "Incorrect square index at " + i);
        }
    }

    private static int countType(
            List<Square> path, SquareType type) {

        int count = 0;

        for (Square square : path) {
            if (square.getType() == type) {
                count++;
            }
        }

        return count;
    }

    /** Checks the type and player color of a fixed square. */
    private static void checkFixed(
            List<Square> path, int index,
            SquareType type, String color) {

        Square square = path.get(index);

        check(square.getType() == type
                && color.equals(square.getPlayerColor()),
                "Incorrect fixed square at index " + index);
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new IllegalStateException(message);
        }
    }
}