package Model;

import java.util.ArrayList;
import java.util.List;

import Model.GameState.BoardPathId;

public class HardBoard extends GameBoard {

    private static final String[] COLORS = {
            "Red", "Green", "Yellow", "Blue"
    };

    private static final int[] OUTER_STARTS = {0, 18, 36, 54};
    private static final int[] OUTER_ARROWS = {65, 11, 29, 47};
    private static final int[] MIDDLE_ARROWS = {57, 9, 25, 41};
    private static final int[] INNER_ARROWS = {50, 11, 24, 37};

    private static final int SAFE_SQUARES = 12;
    private static final int SURPRISE_SQUARES = 3;
    private static final int QUESTIONS_PER_DIFFICULTY = 3;

    public HardBoard(GameConfiguration configuration) {
        super(configuration);

        List<Square> innerPath = createRegularPath(BoardPathId.PATH_52);
        List<Square> middlePath = createRegularPath(BoardPathId.PATH_64);
        List<Square> outerPath = createRegularPath(BoardPathId.PATH_72);

        placeFixedSquares(innerPath, middlePath, outerPath);

        List<Square> completed = placeRandomSpecialSquares(
                innerPath, middlePath, outerPath);

        int middleStart = innerPath.size();
        int outerStart = middleStart + middlePath.size();

        registerPath(BoardPathId.PATH_52, completed.subList(0, middleStart));
        registerPath(BoardPathId.PATH_64, completed.subList(middleStart, outerStart));
        registerPath(BoardPathId.PATH_72, completed.subList(outerStart, completed.size()));
    }

    private static void placeFixedSquares(
            List<Square> innerPath, List<Square> middlePath, List<Square> outerPath) {
        for (int i = 0; i < COLORS.length; i++) {
            String color = COLORS[i];

            int start = OUTER_STARTS[i];
            outerPath.set(start, new Square(start, SquareType.START, color));

            int outerArrow = OUTER_ARROWS[i];
            outerPath.set(outerArrow, new Square(outerArrow, SquareType.ARROW, color));

            int middleArrow = MIDDLE_ARROWS[i];
            middlePath.set(middleArrow, new Square(middleArrow, SquareType.ARROW, color));

            int innerArrow = INNER_ARROWS[i];
            innerPath.set(innerArrow, new Square(innerArrow, SquareType.ARROW, color));
        }
    }

    private List<Square> placeRandomSpecialSquares(
            List<Square> innerPath, List<Square> middlePath, List<Square> outerPath) {
        List<Square> squares = new ArrayList<>(
                innerPath.size() + middlePath.size() + outerPath.size());

        squares.addAll(innerPath);
        squares.addAll(middlePath);
        squares.addAll(outerPath);

        placeRandomSquares(squares, SquareType.SAFE, SAFE_SQUARES);
        placeRandomSquares(squares, SquareType.SURPRISE, SURPRISE_SQUARES);

        return new QuestionSquarePlacement().placeQuestions(
                squares, QUESTIONS_PER_DIFFICULTY);
    }
}