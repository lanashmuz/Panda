package Model;

import java.util.Locale;

/**
 * Creator in the Factory Method pattern.
 * Concrete creators implement createBoard for their board type.
 */
public abstract class BoardCreator {

    /**
     * Factory Method implemented by each concrete creator.
     *
     * @param configuration the players and difficulty of the game
     * @return a newly constructed board
     */
    public abstract GameBoard createBoard(
            GameConfiguration configuration);

    /**
     * Selects the creator for a supported difficulty.
     *
     * @param difficulty Easy or Medium
     * @return the matching concrete creator
     * @throws IllegalArgumentException if the difficulty is unsupported
     */
    public static BoardCreator forDifficulty(String difficulty) {
        if (difficulty == null) {
            throw new IllegalArgumentException(
                    "Difficulty cannot be null");
        }

        return switch (difficulty.trim().toLowerCase(Locale.ROOT)) {
            case "easy" -> new EasyBoardCreator();
            case "medium" -> new MediumBoardCreator();
            case "hard" -> new HardBoardCreator();
            default -> throw new IllegalArgumentException(
                    "Unsupported difficulty: " + difficulty);
        };
    }

    /**
     * Prevents a creator from receiving configuration for another board type.
     */
    protected final void validateConfiguration(
            GameConfiguration configuration,
            String expectedDifficulty) {

        if (configuration == null
                || configuration.getDifficulty() == null
                || !expectedDifficulty.equalsIgnoreCase(
                        configuration.getDifficulty().trim())) {

            throw new IllegalArgumentException(
                    "Expected " + expectedDifficulty + " configuration");
        }
    }
}