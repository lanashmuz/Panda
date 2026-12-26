package Model;

/**
 * Strategy interface for Surprise Square effects.
 *
 * <p><b>Design Pattern Justification (Strategy):</b>
 * Landing on a Surprise square triggers one of six distinct behaviors with
 * different probabilities and rules. Implementing all six outcomes inside a
 * single method would create a large, rigid conditional block (if-else / switch)
 * that is hard to test and violates the Open/Closed Principle.
 *
 * <p><b>Participating Classes:</b>
 * <ul>
 *   <li><b>Strategy (Interface):</b> {@link SurpriseStrategy}</li>
 *   <li><b>Concrete Strategies:</b> {@link MoveToFinishStrategy},
 *       {@link MoveOpponentBackStrategy}, {@link ReturnToCastleStrategy},
 *       {@link MoveBackwardThreeStrategy}, {@link LoseNextTurnStrategy},
 *       {@link SpecialUltraBoostTurnStrategy}</li>
 *   <li><b>Context (Selector &amp; Executor):</b> {@link SurpriseManager}</li>
 *   <li><b>Client:</b> {@code Controller.GameController}</li>
 * </ul>
 */
public interface SurpriseStrategy {

    /**
     * Returns the display name of this surprise effect.
     */
    String getName();
    
    // Describe the surprise before applying its effect.
    default String getPreview(SurpriseContext context) {
        return "Continue to apply this surprise.";
    }
    
    

    /**
     * Executes the surprise effect using the provided game context.
     *
     * @param context current game and turn context for the landing piece
     * @return outcome describing what happened and whether the piece moved
     */
    SurpriseOutcome execute(SurpriseContext context);
}