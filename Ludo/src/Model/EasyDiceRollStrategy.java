package Model;

/**
 * Dice rolling strategy for Easy difficulty using only the Steps Die (1-6).
 */
public final class EasyDiceRollStrategy implements DiceRollStrategy {

    @Override
    public DiceRollOutcome roll(
            StepsDie stepsDie,
            BoostDie boostDie,
            UltraBoostDie ultraBoostDie,
            PieceMovement pieceMovement) {
        int steps = stepsDie.roll();
        int sharedSteps = pieceMovement.calculateEasySteps(steps);
        return new DiceRollOutcome(steps, null, sharedSteps, false);
    }

    @Override
    public void applyToState(DiceRollOutcome outcome, GameState gameState) {
        gameState.setPendingDiceResult(outcome.stepsResult());
    }
}