package Model;

/**
 * Concrete Strategy (10%): Sends the piece that landed on the Surprise square
 * back to its starting castle.
 */
public class ReturnToCastleStrategy implements SurpriseStrategy {

    @Override
    public String getName() {
        return "Return to Castle";
    }
    
    @Override
    public String getPreview(SurpriseContext context) {
        return "Your panda will return to its castle.";
    }

    @Override
    public SurpriseOutcome execute(SurpriseContext context) {
        Piece piece = context.getTriggeringPiece();
        boolean moved = context.getPieceMovement()
                .returnPieceToCastle(piece, context.getGameState());

        String msg = moved
                ? "Oh no! " + context.getActivePlayer().getName()
                        + "'s piece was sent back to its castle!"
                : "Piece is already in its castle.";

        return new SurpriseOutcome(getName(), msg, moved);
    }
}
