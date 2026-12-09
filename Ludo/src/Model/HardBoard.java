package Model;

import java.util.List;

import Model.GameState.BoardPathId;

public class HardBoard extends GameBoard {

    public HardBoard(GameConfiguration configuration) {
        super(configuration);

        List<Square> innerPath = createRegularPath(BoardPathId.PATH_52);
        List<Square> middlePath = createRegularPath(BoardPathId.PATH_64);
        List<Square> outerPath = createRegularPath(BoardPathId.PATH_72);

        registerPath(BoardPathId.PATH_52, innerPath);
        registerPath(BoardPathId.PATH_64, middlePath);
        registerPath(BoardPathId.PATH_72, outerPath);
    }
}