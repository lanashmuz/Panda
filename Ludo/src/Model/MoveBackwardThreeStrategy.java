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
    public SurpriseOutcome execute(SurpriseContext context) {
        Piece piece = context.getTriggeringPiece();
        PieceMovement.MoveOutcome outcome = context.getPieceMovement()
                .movePieceBackward(piece, BACKWARD_STEPS, context.getBoard(), context.getGameState());

        String msg;
        if (!outcome.isMoved()) {
            msg = context.getActivePlayer().getName()
                    + "'s piece had to move back 3 steps, but was stopped immediately by a Double Block.";
        } else if (outcome.getActualStepsMoved() < BACKWARD_STEPS) {
            msg = context.getActivePlayer().getName()
                    + "'s piece moved back " + outcome.getActualStepsMoved()
                    + " step(s) and stopped before a Double Block.";
        } else {
            msg = context.getActivePlayer().getName()
                    + "'s piece moved back 3 steps!";
        }

        return new SurpriseOutcome(getName(), msg, outcome.isMoved());
    }
}