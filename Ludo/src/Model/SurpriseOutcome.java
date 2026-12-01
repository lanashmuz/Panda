package Model;

import java.util.Objects;

/**
 * Immutable result produced when a {@link SurpriseStrategy} executes.
 */
public final class SurpriseOutcome {

    private final String surpriseName;
    private final String message;
    private final boolean pieceMoved;
    private final Piece movedOpponentPiece;
    private final PieceMovement.MoveOutcome opponentMoveOutcome;

    public SurpriseOutcome(String surpriseName, String message,
            boolean pieceMoved) {

        this(surpriseName, message, pieceMoved, null, null);
    }

    // Stores the opponent's movement without changing the original result.
    public SurpriseOutcome(String surpriseName, String message,
            boolean pieceMoved, Piece movedOpponentPiece,
            PieceMovement.MoveOutcome opponentMoveOutcome) {

        this.surpriseName = Objects.requireNonNull(
                surpriseName, "Surprise name cannot be null");

        this.message = Objects.requireNonNull(
                message, "Surprise message cannot be null");

        this.pieceMoved = pieceMoved;
        this.movedOpponentPiece = movedOpponentPiece;
        this.opponentMoveOutcome = opponentMoveOutcome;
    }

    public String getSurpriseName() {
        return surpriseName;
    }

    public String getMessage() {
        return message;
    }

    public boolean isPieceMoved() {
        return pieceMoved;
    }
    
 // Returns the opponent piece that moved, or null if none moved.
    public Piece getMovedOpponentPiece() {
        return movedOpponentPiece;
    }

    // Returns the movement outcome of the opponent piece.
    public PieceMovement.MoveOutcome getOpponentMoveOutcome() {
        return opponentMoveOutcome;
    }
}