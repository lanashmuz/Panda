package Model;

import java.util.Locale;

/**
 * Strategy interface for difficulty-based and special-turn dice rolling (FR 8.1).
 */
public interface DiceRollStrategy {

    /**
     * Rolls the applicable dice for this strategy and calculates shared-path steps.
     */
    DiceRollOutcome roll(
            StepsDie stepsDie,
            BoostDie boostDie,
            UltraBoostDie ultraBoostDie,
            PieceMovement pieceMovement);

    /**
     * Stores the rolled dice values in {@link GameState} without losing the original Steps result.
     */
    void applyToState(DiceRollOutcome outcome, GameState gameState);

    /**
     * Selects the appropriate dice strategy for the active difficulty and turn type.
     */
    static DiceRollStrategy forTurn(String difficulty, boolean specialUltraBoostTurnActive) {
        if (specialUltraBoostTurnActive) {
            return new UltraBoostDiceRollStrategy();
        }
        if (difficulty == null) {
            throw new IllegalArgumentException("Difficulty cannot be null.");
        }
        return switch (difficulty.trim().toLowerCase(Locale.ROOT)) {
            case "easy" -> new EasyDiceRollStrategy();
            case "medium" -> new MediumDiceRollStrategy();
            case "hard" -> new UltraBoostDiceRollStrategy();
            default -> throw new IllegalArgumentException("Unsupported difficulty: " + difficulty);
        };
    }
}