package Controller;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import Model.GameBoard;
import Model.GameState;
import Model.PieceMovement;
import Model.Player;
import Model.GameEvent;
import Model.GameObserver;
import Model.ObserverSupport;

public class TurnManager {

    private final List<Player> players;
    private int currentPlayerIndex;
    private int consecutiveSixes;
    private boolean waitingForRoll;

    // Special turn & penalty tracking
    private final Map<Player, Integer> skippedTurnsRemaining = new HashMap<>();
    private boolean immediateExtraTurnCanceled;
    private boolean specialUltraBoostTurnPending;
    private boolean specialUltraBoostTurnActive;
    private String lastTurnNotice;
    private final ObserverSupport observerSupport = new ObserverSupport(); // Manages observers of turn changes

    public TurnManager(List<Player> players) {
        if (players == null || players.isEmpty()) {
            throw new IllegalArgumentException("Players list cannot be empty.");
        }
        this.players = players;
        this.currentPlayerIndex = 0;
        this.consecutiveSixes = 0;
        this.waitingForRoll = true;
    }

    public Player getActivePlayer() {
        return players.get(currentPlayerIndex);
    }

    // Registers an observer for turn changes.
    public void addObserver(GameObserver observer) {
        observerSupport.addObserver(observer);
    }

    // Removes an observer from turn notifications.
    public void removeObserver(GameObserver observer) {
        observerSupport.removeObserver(observer);
    }
    
    public boolean canRollDice(Player player) {
        return waitingForRoll && player.equals(getActivePlayer());
    }

    public int getConsecutiveSixes() {
        return consecutiveSixes;
    }

    public boolean isSpecialUltraBoostTurnPending() {
        return specialUltraBoostTurnPending;
    }

    public boolean isSpecialUltraBoostTurnActive() {
        return specialUltraBoostTurnActive;
    }

    public int getPendingSkippedTurns(Player player) {
        return skippedTurnsRemaining.getOrDefault(player, 0);
    }

    public String consumeLastTurnNotice() {
        String notice = lastTurnNotice;
        lastTurnNotice = null;
        return notice;
    }

    /**
     * Applies the "Lose Next Turn" surprise penalty.
     * If the player was entitled to an immediate extra roll (from rolling 6),
     * that immediate extra roll is canceled; otherwise, their next scheduled
     * turn in rotation is marked to be skipped.
     */
    public void applyLoseNextTurn(Player player, boolean hasImmediateExtraTurn) {
        if (hasImmediateExtraTurn && player.equals(getActivePlayer())) {
            this.immediateExtraTurnCanceled = true;
        } else {
            skippedTurnsRemaining.merge(player, 1, Integer::sum);
        }
    }

    /**
     * Grants a special extra turn with Steps + UltraBoost dice (1-6).
     */
    public void grantSpecialUltraBoostTurn() {
        this.specialUltraBoostTurnPending = true;
        this.immediateExtraTurnCanceled = false;
    }

    // Process the dice result and check consecutive sixes
    public boolean processDiceRoll(int stepsDieResult) {
        if (!waitingForRoll) {
            return false;
        }

        // Special rolls do not change the regular sixes counter.
        if (specialUltraBoostTurnActive) {
            waitingForRoll = false;
            return true;
        }

        if (stepsDieResult == 6) {
            consecutiveSixes++;

            if (consecutiveSixes == 3) {
                System.out.println("Third consecutive six! Turn canceled.");
                passTurn();
                return false;
            }
        } else {
            consecutiveSixes = 0;
        }

        waitingForRoll = false;
        return true;
    }

    public void finalizeTurn(int stepsDieResult) {
        if (specialUltraBoostTurnPending) {
            specialUltraBoostTurnPending = false;
            specialUltraBoostTurnActive = true;
            waitingForRoll = true;

            System.out.println(
                    "Special UltraBoost turn granted to "
                            + getActivePlayer().getName());

            return;
        }

        // The special roll has finished; preserve the regular sixes counter.
        specialUltraBoostTurnActive = false;

        if (immediateExtraTurnCanceled) {
            immediateExtraTurnCanceled = false;

            System.out.println(
                    "Immediate extra turn canceled due to Surprise penalty.");

            passTurn();
            return;
        }

        if (stepsDieResult == 6
                && consecutiveSixes < 3
                && !getActivePlayer().hasFinishedGame()) {

            System.out.println(
                    "Rolled a 6! "
                            + getActivePlayer().getName()
                            + " gets another roll.");

            waitingForRoll = true;
        } else {
            passTurn();
        }
    }

    public void passTurn() {
    	Player previousPlayer = getActivePlayer();
        consecutiveSixes = 0;
        immediateExtraTurnCanceled = false;
        specialUltraBoostTurnPending = false;
        specialUltraBoostTurnActive = false;
        waitingForRoll = true;

        StringBuilder noticeBuilder = new StringBuilder();
        int visited = 0;
        int maxIterations = players.size() * 4;

        while (visited < maxIterations) {
            currentPlayerIndex = (currentPlayerIndex + 1) % players.size();
            visited++;

            Player candidate = getActivePlayer();
            if (candidate.hasFinishedGame()) {
                continue;
            }

            int skips = skippedTurnsRemaining.getOrDefault(candidate, 0);
            if (skips > 0) {
                if (skips == 1) {
                    skippedTurnsRemaining.remove(candidate);
                } else {
                    skippedTurnsRemaining.put(candidate, skips - 1);
                }
                if (noticeBuilder.length() > 0) {
                    noticeBuilder.append(" ");
                }
                noticeBuilder.append(candidate.getName()).append("'s turn was skipped!");
                System.out.println(candidate.getName() + "'s turn skipped due to Surprise.");
                continue;
            }

            break;
        }

        lastTurnNotice = noticeBuilder.length() > 0 ? noticeBuilder.toString() : null;
        System.out.println("Turn passed. Active player is now: " + getActivePlayer().getName());
        // Notify observers only when the active player changes.
        Player newPlayer = getActivePlayer();

        if (!previousPlayer.equals(newPlayer)) {
            observerSupport.notifyObservers(
                new GameEvent(GameEvent.Type.TURN_CHANGED, newPlayer)
            );
        }
    }

    // Checks the pending roll for Easy, Medium, and UltraBoost turns.
    public boolean hasLegalMove(
            Player activePlayer,
            GameBoard board,
            GameState gameState,
            PieceMovement pieceMovement) {

        return gameState.getPieces().stream()
                .anyMatch(piece -> pieceMovement.canMove(
                        piece, activePlayer, board, gameState));
    }
}