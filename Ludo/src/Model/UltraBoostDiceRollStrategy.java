package Model;

/**
 * Dice rolling strategy for regular Hard rolls and special Surprise UltraBoost turns
 * using Steps Die (1-6) and UltraBoost Die (1-6).
 */
public final class UltraBoostDiceRollStrategy implements DiceRollStrategy {

    @Override
    public DiceRollOutcome roll(
            StepsDie stepsDie,
            BoostDie boostDie,
            UltraBoostDie ultraBoostDie,
            PieceMovement pieceMovement) {
        int steps = stepsDie.roll();
        int ultraBoost = ultraBoostDie.roll();
        int sharedSteps = pieceMovement.calculateUltraBoostSteps(steps, ultraBoost);
        return new DiceRollOutcome(steps, ultraBoost, sharedSteps, true);
    }

    @Override
    public void applyToState(DiceRollOutcome outcome, GameState gameState) {
        gameState.setPendingUltraBoostResults(outcome.stepsResult(), outcome.boostResult());
    }
}