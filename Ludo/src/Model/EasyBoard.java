package Model;

import java.util.List;

import Model.GameState.BoardPathId;

// Easy-specific board configuration.
public class EasyBoard extends GameBoard {

    public static final int PATH_LENGTH =
            BoardPathId.PATH_52.getLength();

    public EasyBoard(GameConfiguration configuration) {
        super(configuration);

        List<Square> squares =
                createRegularPath(BoardPathId.PATH_52);

        placeFixedSquares(squares);
        placeRandomSquares(squares, SquareType.SAFE, 4);

        registerPath(BoardPathId.PATH_52, squares);
    }

    private void placeFixedSquares(List<Square> squares) {
        squares.set(0,
                new Square(0, SquareType.START, "Green"));

        squares.set(13,
                new Square(13, SquareType.START, "Yellow"));

        squares.set(26,
                new Square(26, SquareType.START, "Blue"));

        squares.set(39,
                new Square(39, SquareType.START, "Red"));

        squares.set(50,
                new Square(50, SquareType.ARROW, "Green"));

        squares.set(11,
                new Square(11, SquareType.ARROW, "Yellow"));

        squares.set(24,
                new Square(24, SquareType.ARROW, "Blue"));

        squares.set(37,
                new Square(37, SquareType.ARROW, "Red"));
    }
}