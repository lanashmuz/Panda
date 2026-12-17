package Tests;

import java.util.ArrayList;
import java.util.List;

import Controller.TurnManager;
import Model.GameEvent;
import Model.GameObserver;
import Model.Player;

public class TurnObserverCheck {

    private static int passed;

    public static void main(String[] args) {

        Fixture f = new Fixture();

        // Test 1: Regular turn change.
        f.turns.processDiceRoll(3);
        f.turns.finalizeTurn(3);

        check(f.receivedOnly(f.green),
                "Regular turn change");

        // Test 2: Multiple observers.
        f = new Fixture();

        List<GameEvent> second = new ArrayList<>();

        f.turns.addObserver(second::add);
        f.turns.passTurn();

        check(f.receivedOnly(f.green)
                && second.size() == 1
                && second.get(0) == f.events.get(0),
                "Multiple observers");

        // Test 3: Extra roll after six.
        f = new Fixture();

        f.turns.processDiceRoll(6);
        f.turns.finalizeTurn(6);

        check(f.events.isEmpty()
                && f.turns.getActivePlayer() == f.red
                && f.turns.canRollDice(f.red),
                "Extra roll after six");

        // Test 4: Third consecutive six.
        f = new Fixture();

        for (int i = 0; i < 2; i++) {
            f.turns.processDiceRoll(6);
            f.turns.finalizeTurn(6);
        }

        boolean accepted = f.turns.processDiceRoll(6);

        check(!accepted && f.receivedOnly(f.green),
                "Third consecutive six");

        // Test 5: Skip a finished player.
        f = new Fixture();

        f.green.setFinishedGame(true);
        f.turns.passTurn();

        check(f.receivedOnly(f.blue),
                "Skip finished player");

        // Test 6: Skip a penalized player.
        f = new Fixture();

        f.turns.applyLoseNextTurn(f.green, false);
        f.turns.passTurn();

        check(f.receivedOnly(f.blue),
                "Skip penalized player");

        // Test 7: Start a special UltraBoost turn.
        f = new Fixture();

        f.turns.processDiceRoll(3);
        f.turns.grantSpecialUltraBoostTurn();
        f.turns.finalizeTurn(3);

        check(f.events.isEmpty()
                && f.turns.getActivePlayer() == f.red
                && f.turns.isSpecialUltraBoostTurnActive(),
                "Special turn starts without player change");

        // Test 8: Special turn with a roll of six.
        f.turns.processDiceRoll(6);
        f.turns.finalizeTurn(6);

        check(f.events.isEmpty()
                && f.turns.getActivePlayer() == f.red
                && f.turns.canRollDice(f.red),
                "Special six keeps same player");

        // Test 9: Remove an observer.
        f = new Fixture();

        f.turns.removeObserver(f.observer);
        f.turns.passTurn();

        check(f.events.isEmpty()
                && f.turns.getActivePlayer() == f.green,
                "Removed observer receives no event");

        // Test 10: Active player remains unchanged.
        f = new Fixture();

        f.turns.applyLoseNextTurn(f.green, false);
        f.turns.applyLoseNextTurn(f.blue, false);
        f.turns.passTurn();

        check(f.events.isEmpty()
                && f.turns.getActivePlayer() == f.red,
                "No event when rotation returns to same player");

        System.out.println(
                "\nALL TURN OBSERVER CHECKS PASSED: " + passed);
    }

    // Creates an independent environment for each test.
    private static class Fixture {

        final Player red = new Player("Red Player", "Red");
        final Player green = new Player("Green Player", "Green");
        final Player blue = new Player("Blue Player", "Blue");

        final TurnManager turns =
                new TurnManager(List.of(red, green, blue));

        final List<GameEvent> events = new ArrayList<>();

        final GameObserver observer = events::add;

        Fixture() {
            turns.addObserver(observer);
        }

        // Verifies that exactly one correct event was received.
        boolean receivedOnly(Player expected) {

            return events.size() == 1
                    && events.get(0).getType()
                        == GameEvent.Type.TURN_CHANGED
                    && events.get(0).getPlayer() == expected
                    && turns.getActivePlayer() == expected;
        }
    }

    // Checks a test condition and reports its result.
    private static void check(boolean condition, String message) {

        if (!condition) {
            throw new AssertionError("FAIL: " + message);
        }

        passed++;
        System.out.println("PASS: " + message);
    }
}