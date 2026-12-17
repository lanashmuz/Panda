package Model;

/**
 * Dice rolling strategy for Medium difficulty using Steps Die (1-6) and Boost Die (1-3).
 */
public final class MediumDiceRollStrategy implements DiceRollStrategy {

    @Override
    public DiceRollOutcome roll(
            StepsDie stepsDie,
            BoostDie boostDie,
            UltraBoostDie ultraBoostDie,
            PieceMovement pieceMovement) {
        int steps = stepsDie.roll();
        int boost = boostDie.roll();
        int sharedSteps = pieceMovement.calculateMediumSteps(steps, boost);
        return new DiceRollOutcome(steps, boost, sharedSteps, false);
    }

    @Override
    public void applyToState(DiceRollOutcome outcome, GameState gameState) {
        gameState.setPendingDiceResults(outcome.stepsResult(), outcome.boostResult());
    }
}