package Model;

/**
 * Concrete Strategy (30%): Moves the triggering piece 3 steps backward
 * using the shared movement rules (Double Blocks, path transitions, and captures).
 */
public class MoveBackwardThreeStrategy implements SurpriseStrategy {

    private static final int BACKWARD_STEPS = 3;

    @Override
    public String getName() {
        return "Move Back 3 Steps";
    }
    
    @Override
    public String getPreview(SurpriseContext context) {
        return "Your panda will move back up to "
                + BACKWARD_STEPS + " steps.";
    }

    @Override
    public SurpriseOutcome execute(SurpriseContext context) {
        Piece piece = context.getTriggeringPiece();
        PieceMovement.MoveOutcome outcome = context.getPieceMovement()
                .movePieceBackwardWithOutcome(piece, BACKWARD_STEPS,
                        context.getBoard(), context.getGameState());
        String msg;
        if (!outcome.isMoved()) {
            msg = context.getActivePlayer().getName()
                    + "'s piece could not move backward.";
        } else if (outcome.getActualStepsMoved() < BACKWARD_STEPS) {
            msg = context.getActivePlayer().getName()
                    + "'s piece moved back " + outcome.getActualStepsMoved()
                    + " out of " + BACKWARD_STEPS + " requested steps.";
        } else {
            msg = context.getActivePlayer().getName()
                    + "'s piece moved back 3 steps!";
        }

        return new SurpriseOutcome(
                getName(), msg, outcome.isMoved(), outcome);
    }
}