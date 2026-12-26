package Model;

/**
 * Concrete Strategy (30%): Causes the active player to lose their next turn.
 * If the player was entitled to an immediate extra roll (e.g., from rolling a 6),
 * that immediate extra roll is canceled; otherwise, their next turn in rotation is skipped.
 */
public class LoseNextTurnStrategy implements SurpriseStrategy {

    @Override
    public String getName() {
        return "Lose Next Turn";
    }
    
    @Override
    public String getPreview(SurpriseContext context) {
        return context.isImmediateExtraTurnEntitled()
                ? "You lose the bonus roll from rolling a 6."
                : "You will skip your next turn.";
    }

    @Override
    public SurpriseOutcome execute(SurpriseContext context) {
        Player activePlayer = context.getActivePlayer();
        boolean hadImmediateExtraTurn = context.isImmediateExtraTurnEntitled();

        context.getTurnManager().applyLoseNextTurn(activePlayer, hadImmediateExtraTurn);

        String msg = hadImmediateExtraTurn
                ? activePlayer.getName() + " loses their next turn! Their bonus roll from rolling 6 is canceled."
                : activePlayer.getName() + " will skip their next turn!";

        return new SurpriseOutcome(getName(), msg, false);
    }
}