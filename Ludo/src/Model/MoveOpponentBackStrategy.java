package Model;

import java.util.List;
import java.util.Optional;

import Model.GameState.PiecePosition;

//Moves a legal opponent piece backward by half the die result, rounded up.
public class MoveOpponentBackStrategy implements SurpriseStrategy {

    @Override
    public String getName() {
        return "Push Opponent Back";
    }
    
    @Override
    public String getPreview(SurpriseContext context) {
        return "Roll a die, then choose an eligible "
                + "opponent's panda to move back 1-3 steps.";
    }

    @Override
    public SurpriseOutcome execute(SurpriseContext context) {

        GameState state = context.getGameState();
        Player activePlayer = context.getActivePlayer();

        // Roll before selecting a legal opponent piece.
        int dieRoll = context.getRegularDie().roll();
        int backwardSteps = (dieRoll + 1) / 2;

        // Include only opponent pieces that can legally move backward.
        List<Piece> eligibleOpponentPieces = state.getPieces().stream()
                .filter(p -> !p.getPlayerColor().equals(activePlayer.getColor()))
                .filter(p -> context.getPieceMovement().canMoveBackward(
                        p, backwardSteps, context.getBoard(), state))
                .toList();

        // Cancel the effect only when no legal move exists.
        if (eligibleOpponentPieces.isEmpty()) {
            return new SurpriseOutcome(
                    getName(),
                    "Rolled " + dieRoll
                            + ", but no opponent piece can move backward.",
                    false);
        }

        Optional<Piece> chosen = context.getOpponentPieceSelector()
                .selectOpponentPiece(activePlayer, eligibleOpponentPieces);

        // Keep the selected piece within the legal choices.
        Piece targetPiece = chosen.filter(eligibleOpponentPieces::contains)
                .orElse(eligibleOpponentPieces.get(0));

        PiecePosition before = state.getPiecePosition(targetPiece);

        PieceMovement.MoveOutcome outcome = context.getPieceMovement()
                .movePieceBackwardWithOutcome(
                        targetPiece, backwardSteps,
                        context.getBoard(), state);

        PiecePosition after = state.getPiecePosition(targetPiece);

        String opponentName = findPlayerName(
                state, targetPiece.getPlayerColor());

        String stepWord = backwardSteps == 1 ? "step" : "steps";

        String msg;

        if (!outcome.isMoved() || samePosition(before, after)) {

            msg = "Rolled " + dieRoll + " (" + backwardSteps
                    + " " + stepWord + " back) for "
                    + opponentName
                    + "'s piece, but the piece could not move backward.";

        } else {

            msg = "Rolled " + dieRoll + "! "
                    + opponentName + "'s piece moved back "
                    + outcome.getActualStepsMoved()
                    + " of " + backwardSteps + " " + stepWord + ".";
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