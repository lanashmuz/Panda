package Model;

/**
 * Concrete Strategy (10%): Immediately moves the landing piece to the Finish home,
 * ignoring Double Blocks, and updates player completion status.
 */
public class MoveToFinishStrategy implements SurpriseStrategy {

    @Override
    public String getName() {
        return "Instant Finish";
    }
    
    @Override
    public String getPreview(SurpriseContext context) {
        return "Your panda will go straight to the finish!";
    }

    @Override
    public SurpriseOutcome execute(SurpriseContext context) {
        Piece piece = context.getTriggeringPiece();
        boolean moved = context.getPieceMovement()
                .movePieceDirectToFinish(piece, context.getGameState());

        String msg = moved
                ? "Lucky Panda! " + context.getActivePlayer().getName()
                        + "'s piece jumped straight to the Finish home!"
                : "Piece is already finished.";

        return new SurpriseOutcome(getName(), msg, moved);
    }
}