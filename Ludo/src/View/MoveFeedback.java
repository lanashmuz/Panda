package View;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import Model.PieceMovement.MoveRejection;

/** Translates movement rejection reasons into player-facing messages. */
public final class MoveFeedback {

    private MoveFeedback() {
    }

    public static String forSelection(MoveRejection reason) {
        return switch (reason) {
            case ROLL_REQUIRED -> "Roll the dice before selecting a piece.";
            case NOT_YOUR_PIECE -> "Select one of your own pieces.";
            case CASTLE_REQUIRES_SIX -> "Roll a 6 to leave the castle. Select another eligible piece.";
            case ALREADY_FINISHED -> "This piece has already finished. Select another piece.";
            case ZERO_SHARED_STEPS -> "This roll gives 0 shared-path steps. Select another eligible piece.";
            case DOUBLE_BLOCK -> "An opposing Double Block prevents this move. Select another eligible piece.";
            case FULL_MOVE_AVAILABLE -> "This piece would stop at a Double Block. Choose a piece that can make the full move.";
            case FINISH_OVERSHOOT -> "This piece needs an exact roll to finish. Select another eligible piece.";
            default -> "This piece cannot move. Select another eligible piece.";
        };
    }

    /** Summarizes why the current player has no legal move. */
    public static String forNoLegalMove(Set<MoveRejection> reasons) {
        List<String> details = new ArrayList<>();

        if (reasons.contains(MoveRejection.DOUBLE_BLOCK)) {
            details.add("Double Block");
        }
        if (reasons.contains(MoveRejection.FINISH_OVERSHOOT)) {
            details.add("exact roll needed to finish");
        }
        if (reasons.contains(MoveRejection.ZERO_SHARED_STEPS)) {
            details.add("0 shared-path steps");
        }
        if (reasons.contains(MoveRejection.CASTLE_REQUIRES_SIX)) {
            details.add("a 6 is needed to leave the castle");
        }

        return details.isEmpty() ? "" : ": " + String.join("; ", details);
    }
}