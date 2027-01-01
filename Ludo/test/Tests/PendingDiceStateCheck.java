package Tests;

import java.util.List;

import Model.GameConfiguration;
import Model.GameState;
import Model.MediumBoard;
import Model.PieceMovement;
import Model.Player;

public class PendingDiceStateCheck {

    public static void main(String[] args) {
        GameConfiguration configuration = new GameConfiguration(
                List.of(new Player("One", "Red"),
                        new Player("Two", "Blue")),
                "Medium");

        MediumBoard board = new MediumBoard(configuration);
        GameState state = new GameState(
                configuration, board.getCastles());
        PieceMovement movement = new PieceMovement();

        check("Initially no pending roll",
                state.getPendingDiceResult() == null
                        && state.getPendingBoostResult() == null);

        state.setPendingDiceResults(6, 3);
        check("Original Steps is 6 while movement is 12",
                state.getPendingDiceResult() == 6
                        && state.getPendingBoostResult() == 3
                        && movement.calculateMediumSteps(
                                state.getPendingDiceResult(),
                                state.getPendingBoostResult()) == 12);

        state.setPendingDiceResults(6, 1);
        check("Original six is preserved with zero movement",
                state.getPendingDiceResult() == 6
                        && state.getPendingBoostResult() == 1
                        && movement.calculateMediumSteps(
                                state.getPendingDiceResult(),
                                state.getPendingBoostResult()) == 0);

        state.clearPendingDiceResult();
        check("Clearing removes both results",
                state.getPendingDiceResult() == null
                        && state.getPendingBoostResult() == null);

        state.setPendingDiceResults(5, 3);
        state.setPendingDiceResult(4);
        check("Steps-only roll removes previous Boost",
                state.getPendingDiceResult() == 4
                        && state.getPendingBoostResult() == null);

        state.setPendingDiceResults(6, 2);
        expectInvalid(state, 0, 2);
        expectInvalid(state, 7, 2);
        expectInvalid(state, 6, 0);
        expectInvalid(state, 6, 4);

        System.out.println("ALL PENDING DICE CHECKS PASSED");
    }

    private static void expectInvalid(
            GameState state, int steps, int boost) {

        try {
            state.setPendingDiceResults(steps, boost);
        } catch (IllegalArgumentException expected) {
            check("Invalid roll preserves both stored results",
                    state.getPendingDiceResult() == 6
                            && state.getPendingBoostResult() == 2);
            return;
        }

        throw new AssertionError("Invalid roll was accepted");
    }

    private static void check(String name, boolean condition) {
        if (!condition) {
            throw new AssertionError("FAILED: " + name);
        }

        System.out.println("PASS: " + name);
    }
}