package Model;

/** Concrete Factory Method creator for Medium boards. */
public class MediumBoardCreator extends BoardCreator {

    /**
     * Builds a fresh Medium board using the supplied players.
     *
     * @param configuration a Medium game configuration
     * @return a new MediumBoard
     */
    @Override
    public GameBoard createBoard(GameConfiguration configuration) {
        validateConfiguration(configuration, "Medium");
        return new MediumBoard(configuration);
    }
}
