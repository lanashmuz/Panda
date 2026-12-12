package Tests;

import java.lang.reflect.Field;
import java.util.List;
import java.util.Map;

import javax.swing.JLabel;
import javax.swing.SwingUtilities;

import Controller.GameController;
import Controller.TurnManager;
import Model.Player;
import View.DicePanel;
import View.GameSetupFrame;
import View.GameSidebarPanel;

public class TurnUIObserverCheck {

    private static int passed;

    public static void main(String[] args) throws Exception {

        SwingUtilities.invokeAndWait(() -> {

            for (boolean medium : new boolean[] {false, true}) {
                for (int count = 2; count <= 4; count++) {
                    runScenario(medium, count);
                }
            }
        });

        System.out.println(
                "ALL TURN UI CHECKS PASSED: " + passed);
    }

    private static void runScenario(boolean medium, int count) {

        List<Player> players = List.of(
                new Player("Red Player", "Red"),
                new Player("Green Player", "Green"),
                new Player("Blue Player", "Blue"),
                new Player("Yellow Player", "Yellow")
        ).subList(0, count);

        GameSetupFrame setup = new GameSetupFrame();

        try {
        	GameController controller = new GameController(
        	        setup, questionDifficulty -> java.util.List.of());
            DicePanel dice = new DicePanel(controller, medium);

            GameSidebarPanel sidebar =
                    new GameSidebarPanel(players, dice);

            // Connect the real UI components to the controller.
            field(controller, "dicePanel").set(controller, dice);
            field(controller, "sidebarPanel").set(controller, sidebar);

            controller.initializeGame(players);

            TurnManager turns = controller.getTurnManager();

            String scenario =
                    (medium ? "Medium" : "Easy") + " / " + count;

            Player first = players.get(0);
            Player second = players.get(1);

            // Test 1: Initial active player.
            checkUI(dice, sidebar, first,
                    scenario + " - initial player");

            // Test 2: Automatic UI update after a turn change.
            turns.passTurn();

            checkUI(dice, sidebar, second,
                    scenario + " - turn change");

            // Test 3: Extra roll keeps the same active player.
            turns.processDiceRoll(6);
            turns.finalizeTurn(6);

            checkUI(dice, sidebar, second,
                    scenario + " - extra roll");

            // Test 4: Remove one observer.
            turns.removeObserver(dice);
            turns.passTurn();

            Player next = turns.getActivePlayer();

            check(diceText(dice).equals(
                    "Active Player: " + second.getName())
                    && highlightedOnly(sidebar, next),
                    scenario + " - independent observer removal");

            // Test 5: Register the observer again.
            turns.addObserver(dice);
            turns.passTurn();

            checkUI(dice, sidebar, turns.getActivePlayer(),
                    scenario + " - observer registration again");

        } catch (ReflectiveOperationException e) {
            throw new AssertionError("Cannot inspect UI", e);

        } finally {
            setup.dispose();
        }
    }

    // Reads the active player name from DicePanel.
    private static String diceText(DicePanel dice)
            throws ReflectiveOperationException {

        JLabel label = (JLabel)
                field(dice, "activePlayerLabel").get(dice);

        return label.getText();
    }

    // Verifies that only the expected player is highlighted.
    private static boolean highlightedOnly(
            GameSidebarPanel sidebar, Player expected)
            throws ReflectiveOperationException {

        Map<?, ?> rows = (Map<?, ?>)
                field(sidebar, "playerRows").get(sidebar);

        if (!rows.containsKey(expected)) {
            return false;
        }

        for (Map.Entry<?, ?> row : rows.entrySet()) {

            boolean active = field(row.getValue(), "active")
                    .getBoolean(row.getValue());

            if (active != (row.getKey() == expected)) {
                return false;
            }
        }

        return true;
    }

    // Checks that both UI components display the correct player.
    private static void checkUI(
            DicePanel dice,
            GameSidebarPanel sidebar,
            Player expected,
            String message)
            throws ReflectiveOperationException {

        check(diceText(dice).equals(
                "Active Player: " + expected.getName())
                && highlightedOnly(sidebar, expected),
                message);
    }

    // Provides access to private fields for testing.
    private static Field field(Object object, String name)
            throws NoSuchFieldException {

        Field result = object.getClass().getDeclaredField(name);
        result.setAccessible(true);

        return result;
    }

    private static void check(boolean condition, String message) {

        if (!condition) {
            throw new AssertionError("FAIL: " + message);
        }

        passed++;
        System.out.println("PASS: " + message);
    }
}