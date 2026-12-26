package Model;

/**
 * Concrete Strategy (10%): Grants the active player a special extra turn
 * using both the regular Steps Die (1-6) and the UltraBoost Die (1-6),
 * without modifying the consecutive-sixes counter.
 */
public class SpecialUltraBoostTurnStrategy implements SurpriseStrategy {

    @Override
    public String getName() {
        return "Special UltraBoost Turn";
    }
    
    @Override
    public String getPreview(SurpriseContext context) {
        return "You get an extra turn with the Steps "
                + "and UltraBoost dice!";
    }

    @Override
    public SurpriseOutcome execute(SurpriseContext context) {
    	context.getTurnManager().grantSpecialUltraBoostTurn(context.getActivePlayer());

        String msg = "UltraBoost Surprise! " + context.getActivePlayer().getName()
                + " gets a special extra turn with Steps + UltraBoost dice (1-6)!";

        return new SurpriseOutcome(getName(), msg, false);
    }
}