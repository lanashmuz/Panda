package Model;

import java.util.Objects;

public final class SurpriseOutcome {

    private final String surpriseName;
    private final String message;
    private final boolean pieceMoved;

    private final Piece movedOpponentPiece;
    private final PieceMovement.MoveOutcome opponentMoveOutcome;

    private final PieceMovement.MoveOutcome triggeringMoveOutcome;

    public SurpriseOutcome(String surpriseName, String message,
            boolean pieceMoved) {

        this(surpriseName, message, pieceMoved,
                null, null, null);
    }

    // Stores the movement of the triggering piece.
    public SurpriseOutcome(String surpriseName, String message,
            boolean pieceMoved,
            PieceMovement.MoveOutcome triggeringMoveOutcome) {

        this(surpriseName, message, pieceMoved,
                null, null, triggeringMoveOutcome);
    }

    // Stores the movement of an opponent piece.
    public SurpriseOutcome(String surpriseName, String message,
            boolean pieceMoved, Piece movedOpponentPiece,
            PieceMovement.MoveOutcome opponentMoveOutcome) {

        this(surpriseName, message, pieceMoved,
                movedOpponentPiece, opponentMoveOutcome, null);
    }

    private SurpriseOutcome(String surpriseName, String message,
            boolean pieceMoved, Piece movedOpponentPiece,
            PieceMovement.MoveOutcome opponentMoveOutcome,
            PieceMovement.MoveOutcome triggeringMoveOutcome) {

        this.surpriseName = Objects.requireNonNull(
                surpriseName, "Surprise name cannot be null");

        this.message = Objects.requireNonNull(
                message, "Surprise message cannot be null");

        this.pieceMoved = pieceMoved;
        this.movedOpponentPiece = movedOpponentPiece;
        this.opponentMoveOutcome = opponentMoveOutcome;
        this.triggeringMoveOutcome = triggeringMoveOutcome;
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

    public Piece getMovedOpponentPiece() {
        return movedOpponentPiece;
    }

    public PieceMovement.MoveOutcome getOpponentMoveOutcome() {
        return opponentMoveOutcome;
    }

    public PieceMovement.MoveOutcome getTriggeringMoveOutcome() {
        return triggeringMoveOutcome;
    }
}