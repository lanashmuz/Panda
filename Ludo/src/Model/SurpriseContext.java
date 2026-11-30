package Model;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

import Controller.TurnManager;

/**
 * Encapsulates all game dependencies needed by a {@link SurpriseStrategy}
 * without coupling Model classes to Swing UI dialogs.
 */
public final class SurpriseContext {

    @FunctionalInterface
    public interface OpponentPieceSelector {
        Optional<Piece> selectOpponentPiece(Player activePlayer, List<Piece> eligibleOpponentPieces);
    }

    private final GameBoard board;
    private final GameState gameState;
    private final PieceMovement pieceMovement;
    private final TurnManager turnManager;
    private final Player activePlayer;
    private final Piece triggeringPiece;
    private final boolean immediateExtraTurnEntitled;
    private final Die regularDie;
    private final OpponentPieceSelector opponentPieceSelector;

    public SurpriseContext(
            GameBoard board,
            GameState gameState,
            PieceMovement pieceMovement,
            TurnManager turnManager,
            Player activePlayer,
            Piece triggeringPiece,
            boolean immediateExtraTurnEntitled,
            Die regularDie,
            OpponentPieceSelector opponentPieceSelector) {

        this.board = Objects.requireNonNull(board, "Board cannot be null");
        this.gameState = Objects.requireNonNull(gameState, "GameState cannot be null");
        this.pieceMovement = Objects.requireNonNull(pieceMovement, "PieceMovement cannot be null");
        this.turnManager = Objects.requireNonNull(turnManager, "TurnManager cannot be null");
        this.activePlayer = Objects.requireNonNull(activePlayer, "Active player cannot be null");
        this.triggeringPiece = Objects.requireNonNull(triggeringPiece, "Triggering piece cannot be null");
        this.immediateExtraTurnEntitled = immediateExtraTurnEntitled;
        this.regularDie = regularDie != null ? regularDie : new StepsDie();
        this.opponentPieceSelector = opponentPieceSelector != null
                ? opponentPieceSelector
                : (player, pieces) -> pieces.isEmpty() ? Optional.empty() : Optional.of(pieces.get(0));
    }

    public GameBoard getBoard() {
        return board;
    }

    public GameState getGameState() {
        return gameState;
    }

    public PieceMovement getPieceMovement() {
        return pieceMovement;
    }

    public TurnManager getTurnManager() {
        return turnManager;
    }

    public Player getActivePlayer() {
        return activePlayer;
    }

    public Piece getTriggeringPiece() {
        return triggeringPiece;
    }

    public boolean isImmediateExtraTurnEntitled() {
        return immediateExtraTurnEntitled;
    }

    public Die getRegularDie() {
        return regularDie;
    }

    public OpponentPieceSelector getOpponentPieceSelector() {
        return opponentPieceSelector;
    }
}