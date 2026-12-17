package Model;

/**
 * Immutable result of a dice roll executed by a {@link DiceRollStrategy}.
 */
public record DiceRollOutcome(
        int stepsResult,
        Integer boostResult,
        int sharedSteps,
        boolean ultraBoost) {
}