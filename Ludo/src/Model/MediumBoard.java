package Model;

import java.util.List;

import Model.GameState.BoardPathId;

/**
 * Builds the shared paths and fixed squares for Medium difficulty.
 *
 * <p>The inner path contains 52 squares and the outer path contains 64.
 * Outer index 0 is the top-left corner; indices increase clockwise.
 * Each path has its own local indices starting at 0.
 */
public class MediumBoard extends GameBoard {

    private static final String[] COLORS = {
        "Red", "Green", "Yellow", "Blue"
    };

    private static final int[] OUTER_STARTS = {0, 16, 32, 48};
    private static final int[] OUTER_ARROWS = {57, 9, 25, 41};

    // Inner indices follow the existing 52-square path coordinates.
    private static final int[] INNER_ARROWS = {50, 11, 24, 37};

    /**
     * Creates both paths, their fixed squares, and the player areas
     * inherited from GameBoard.
     *
     * @param configuration the players and difficulty of the game
     */
    public MediumBoard(GameConfiguration configuration) {
        super(configuration);

        List<Square> inner =
                createRegularPath(BoardPathId.PATH_52);

        List<Square> outer =
                createRegularPath(BoardPathId.PATH_64);

        placeFixedSquares(inner, outer);

        registerPath(BoardPathId.PATH_52, inner);
        registerPath(BoardPathId.PATH_64, outer);
    }

    /**
     * Places four outer starts and four arrows on each shared path.
     * Starting squares belong to the outer path.
     */
    private void placeFixedSquares(
            List<Square> inner, List<Square> outer) {

        for (int i = 0; i < COLORS.length; i++) {
            String color = COLORS[i];

            int start = OUTER_STARTS[i];
            outer.set(start,
                    new Square(start, SquareType.START, color));

            int outerArrow = OUTER_ARROWS[i];
            outer.set(outerArrow,
                    new Square(outerArrow, SquareType.ARROW, color));

            int innerArrow = INNER_ARROWS[i];
            inner.set(innerArrow,
                    new Square(innerArrow, SquareType.ARROW, color));
        }
    }
}