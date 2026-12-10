package Model;

public class HardBoardCreator extends BoardCreator {

    @Override
    public GameBoard createBoard(GameConfiguration configuration) {
        validateConfiguration(configuration, "Hard");
        return new HardBoard(configuration);
    }
}
