package Controller;

import java.util.ArrayDeque;
import java.util.Deque;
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
    private int regularPlayerIndex;

    private final Map<Player, Integer> consecutiveSixes =
            new HashMap<>();

    private boolean waitingForRoll;

    // Special turn and penalty tracking.
    private final Map<Player, Integer> skippedTurnsRemaining =
            new HashMap<>();

    private boolean immediateExtraTurnCanceled;
    private int currentStepsDieResult;

    private final Deque<Player> pendingUltraBoostPlayers =
            new ArrayDeque<>();

    private final Deque<RollRequest> scheduledRolls =
            new ArrayDeque<>();

    private record RollRequest(Player player, boolean special) {}

    private boolean specialUltraBoostTurnActive;
    private String lastTurnNotice;

    private final ObserverSupport observerSupport =
            new ObserverSupport();

    public TurnManager(List<Player> players) {

        if (players == null || players.isEmpty()) {
            throw new IllegalArgumentException(
                    "Players list cannot be empty.");
        }

        this.players = players;
        this.currentPlayerIndex = 0;
        this.regularPlayerIndex = 0;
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

        return waitingForRoll
                && player != null
                && player.equals(getActivePlayer())
                && !player.hasFinishedGame();
    }

    public int getConsecutiveSixes() {

        return consecutiveSixes.getOrDefault(
                getActivePlayer(), 0);
    }

    public boolean isSpecialUltraBoostTurnPending() {
        return !pendingUltraBoostPlayers.isEmpty();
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

    // Cancels a bonus roll or skips a future regular turn.
    public void applyLoseNextTurn(
            Player player, boolean hasImmediateExtraTurn) {

        if (hasImmediateExtraTurn) {

            if (hasNewExtraTurn(player, currentStepsDieResult)) {

                immediateExtraTurnCanceled = true;
                return;
            }

            RollRequest bonus = scheduledRolls.stream()
                    .filter(r -> r.player().equals(player)
                            && !r.special())
                    .findFirst()
                    .orElse(null);

            if (bonus != null) {

                scheduledRolls.removeFirstOccurrence(bonus);
                return;
            }
        }

        skippedTurnsRemaining.merge(
                player, 1, Integer::sum);
    }

    // Grants a special roll to the player who triggered the Surprise.
    public void grantSpecialUltraBoostTurn(Player player) {

        if (player != null
                && players.contains(player)
                && !player.hasFinishedGame()) {

            pendingUltraBoostPlayers.addLast(player);
        }
    }

    // Preserves the existing API for the active player's Surprise.
    public void grantSpecialUltraBoostTurn() {

        grantSpecialUltraBoostTurn(getActivePlayer());
    }

    // Processes dice results and regular consecutive sixes.
    public boolean processDiceRoll(int stepsDieResult) {

        if (!canRollDice(getActivePlayer())) {
            return false;
        }
        
        currentStepsDieResult = stepsDieResult;

        // Special rolls do not change the regular sixes counter.
        if (specialUltraBoostTurnActive) {

            waitingForRoll = false;
            return true;
        }

        if (stepsDieResult == 6) {

            int count = consecutiveSixes.merge(
                    getActivePlayer(), 1, Integer::sum);

            if (count == 3) {

                System.out.println(
                        "Third consecutive six! Turn canceled.");

                Player player = getActivePlayer();

                scheduledRolls.removeIf(
                        r -> r.player().equals(player) && !r.special());

                passTurn();
                return false;
            }

        } else {

            consecutiveSixes.remove(getActivePlayer());
        }

        waitingForRoll = false;

        return true;
    }

 // Checks the bonus earned by the current roll only.
    private boolean hasNewExtraTurn(
            Player player, int stepsDieResult) {

        return player != null
                && player.equals(getActivePlayer())
                && !player.hasFinishedGame()
                && stepsDieResult == 6
                && getConsecutiveSixes() < 3
                && !immediateExtraTurnCanceled;
    }

    // Checks both newly earned and suspended bonus rolls.
    public boolean hasImmediateExtraTurn(
            Player player, int stepsDieResult) {

        if (player == null || player.hasFinishedGame()) {
            return false;
        }

        return hasNewExtraTurn(player, stepsDieResult)
                || scheduledRolls.stream()
                        .anyMatch(r -> r.player().equals(player)
                                && !r.special());
    }

    // Schedules the next rolls after all landing effects.
    public void finalizeTurn(int stepsDieResult) {

        Player previousPlayer = getActivePlayer();

        // Preserve the existing rule for an own special roll.
        if (hasNewExtraTurn(previousPlayer, stepsDieResult)
                && !pendingUltraBoostPlayers.contains(previousPlayer)) {

            scheduledRolls.addFirst(
                    new RollRequest(previousPlayer, false));
        }

        // New surprises run before previously suspended rolls.
        while (!pendingUltraBoostPlayers.isEmpty()) {

            Player recipient =
                    pendingUltraBoostPlayers.removeLast();

            if (!recipient.hasFinishedGame()) {

                scheduledRolls.addFirst(
                        new RollRequest(recipient, true));
            }
        }

        advanceToNextRoll(previousPlayer);
    }

    public void passTurn() {

        Player previousPlayer = getActivePlayer();

        pendingUltraBoostPlayers.clear();

        consecutiveSixes.remove(previousPlayer);

        advanceToNextRoll(previousPlayer);
    }

    // Selects the next scheduled or regular roll.
    private void advanceToNextRoll(Player previousPlayer) {

        immediateExtraTurnCanceled = false;
        currentStepsDieResult = 0;
        specialUltraBoostTurnActive = false;
        waitingForRoll = true;
        lastTurnNotice = null;

        // Completed players must not receive additional rolls.
        scheduledRolls.removeIf(
                r -> r.player().hasFinishedGame());

        if (scheduledRolls.stream()
                .noneMatch(r -> r.player().equals(previousPlayer))) {

            consecutiveSixes.remove(previousPlayer);
        }

        if (!scheduledRolls.isEmpty()) {

            RollRequest next = scheduledRolls.removeFirst();

            currentPlayerIndex =
                    players.indexOf(next.player());

            specialUltraBoostTurnActive = next.special();

        } else {

            advanceRegularRotation();
        }

        // Notify observers only when the active player changes.
        if (!previousPlayer.equals(getActivePlayer())) {

            observerSupport.notifyObservers(
                    new GameEvent(
                            GameEvent.Type.TURN_CHANGED,
                            getActivePlayer()));
        }
    }

    // Resumes the original regular turn rotation.
    private void advanceRegularRotation() {

        consecutiveSixes.clear();

        StringBuilder noticeBuilder = new StringBuilder();

        if (players.stream().allMatch(Player::hasFinishedGame)) {

            waitingForRoll = false;
            return;
        }

        while (true) {

            regularPlayerIndex =
                    (regularPlayerIndex + 1) % players.size();

            currentPlayerIndex = regularPlayerIndex;

            Player candidate = getActivePlayer();

            if (candidate.hasFinishedGame()) {
                continue;
            }

            int skips =
                    skippedTurnsRemaining.getOrDefault(candidate, 0);

            if (skips > 0) {

                if (skips == 1) {

                    skippedTurnsRemaining.remove(candidate);

                } else {

                    skippedTurnsRemaining.put(
                            candidate, skips - 1);
                }

                if (noticeBuilder.length() > 0) {
                    noticeBuilder.append(" ");
                }

                noticeBuilder.append(candidate.getName())
                        .append("'s turn was skipped!");

                continue;
            }

            break;
        }

        lastTurnNotice = noticeBuilder.length() > 0
                ? noticeBuilder.toString()
                : null;
    }

    // Checks whether the active player has a legal move.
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
