package Model;

import java.util.List;
import java.util.Optional;

import Model.GameState.PiecePosition;
import Model.GameState.PieceZone;

/**
 * Concrete Strategy (10%): Lets the active player select an opponent's piece on the
 * board, rolls a regular die (1-6), and moves that opponent's piece backward by
 * half the die result rounded up, following shared movement and Double Block rules.
 */
public class MoveOpponentBackStrategy implements SurpriseStrategy {

    @Override
    public String getName() {
        return "Push Opponent Back";
    }

    @Override
    public SurpriseOutcome execute(SurpriseContext context) {
        GameState state = context.getGameState();
        Player activePlayer = context.getActivePlayer();

        List<Piece> eligibleOpponentPieces = state.getPieces().stream()
                .filter(p -> !p.getPlayerColor().equals(activePlayer.getColor()))
                .filter(p -> {
                    PieceZone zone = state.getPiecePosition(p).getZone();
                    return zone == PieceZone.BOARD_PATH;
                })
                .toList();

        if (eligibleOpponentPieces.isEmpty()) {
            return new SurpriseOutcome(
                    getName(),
                    "Push Opponent Back triggered, but no opponent has active pieces on the board.",
                    false);
        }

        Optional<Piece> chosen = context.getOpponentPieceSelector()
                .selectOpponentPiece(activePlayer, eligibleOpponentPieces);

        Piece targetPiece = chosen.orElse(eligibleOpponentPieces.get(0));

        int dieRoll = context.getRegularDie().roll();
        int backwardSteps = (dieRoll + 1) / 2; // Half rounded up (1->1, 2->1, 3->2, 4->2, 5->3, 6->3)

        PiecePosition before = state.getPiecePosition(targetPiece);
        PieceMovement.MoveOutcome outcome = context.getPieceMovement()
                .movePieceBackwardWithOutcome(targetPiece, backwardSteps,
                        context.getBoard(), state);
        PiecePosition after = state.getPiecePosition(targetPiece);

        String opponentName = findPlayerName(state, targetPiece.getPlayerColor());
        String stepWord = backwardSteps == 1 ? "step" : "steps";

        String msg;
        if (!outcome.isMoved() || samePosition(before, after)) {
        	msg = "Rolled " + dieRoll + " (" + backwardSteps + " " + stepWord + " back) for "
        	        + opponentName + "'s piece, but the piece could not move backward.";
        } else {
            msg = "Rolled " + dieRoll + "! " + opponentName + "'s piece moved back "
                    + outcome.getActualStepsMoved() + " of " + backwardSteps + " " + stepWord + ".";
        }

     // Report the opponent's new landing only after actual movement.
        if (outcome.isMoved() && !samePosition(before, after)) {
            return new SurpriseOutcome(
                    getName(), msg, false, targetPiece, outcome);
        }

        return new SurpriseOutcome(getName(), msg, false);
    }

    private String findPlayerName(GameState state, String color) {
        return state.getConfiguration().getPlayers().stream()
                .filter(p -> p.getColor().equals(color))
                .map(Player::getName)
                .findFirst()
                .orElse(color);
    }

    private boolean samePosition(PiecePosition a, PiecePosition b) {
        return a.getZone() == b.getZone()
                && a.getPath() == b.getPath()
                && a.getIndex() == b.getIndex();
    }
}