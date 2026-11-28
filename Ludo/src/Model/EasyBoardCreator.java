package Model;

/** Concrete Factory Method creator for Easy boards. */
public class EasyBoardCreator extends BoardCreator {

    /**
     * Builds a fresh Easy board using the supplied players.
     *
     * @param configuration an Easy game configuration
     * @return a new EasyBoard
     */
    @Override
    public GameBoard createBoard(GameConfiguration configuration) {
        validateConfiguration(configuration, "Easy");
        return new EasyBoard(configuration);
    }
}