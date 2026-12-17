package Tests;

import java.util.ArrayList;
import java.util.List;

import Controller.TurnManager;
import Model.GameEvent;
import Model.Player;

public class ChainedTurnAcceptanceCheck {

    private static int passed;

    public static void main(String[] args) {
        testImmediateOpponentRoll();
        testSpecialSix();
        testSuspendedBonus();
        testTwoBonusRolls();
        testOpponentPenalty();
        testFinishedPlayers();

        System.out.println("All chained turn checks passed: " + passed);
    }

    private static void testImmediateOpponentRoll() {

        Fixture f = new Fixture();
        f.startOpponentSpecial(6);

        check("Green gets immediate UltraBoost",
                f.active(f.green, true));

        check("Red cannot roll during Green's turn",
                !f.turns.canRollDice(f.red));

        f.play(3);

        check("Red resumes regular bonus",
                f.active(f.red, false));

        check("Red keeps one regular six",
                f.turns.getConsecutiveSixes() == 1);

        check("Observer receives Green then Red",
                f.events.equals(List.of(f.green, f.red)));

        f.play(6);

        check("Red keeps two regular sixes",
                f.turns.getConsecutiveSixes() == 2);

        check("Third regular six is canceled",
                !f.turns.processDiceRoll(6));

        check("Green gets next regular turn",
                f.active(f.green, false));
    }

    private static void testSpecialSix() {

        Fixture f = new Fixture();
        f.startOpponentSpecial(6);

        f.play(6);

        check("Special six grants Green a bonus",
                f.active(f.green, false));

        check("Special six does not count",
                f.turns.getConsecutiveSixes() == 0);

        f.play(2);

        check("Red resumes after Green's bonus",
                f.active(f.red, false));

        check("Red's six counter is preserved",
                f.turns.getConsecutiveSixes() == 1);

        f.play(2);

        check("Green still has regular turn",
                f.active(f.green, false));
    }

    private static void testSuspendedBonus() {

        Fixture f = new Fixture();
        f.startNestedSpecial();

        check("Nested UltraBoost belongs to Red",
                f.active(f.red, true));

        f.roll(2);

        check("Red's suspended bonus is detected",
                f.turns.hasImmediateExtraTurn(f.red, 2));

        f.penalty(f.red, 2);

        check("Suspended bonus is canceled",
                !f.turns.hasImmediateExtraTurn(f.red, 2));

        f.turns.finalizeTurn(2);

        check("Red receives no canceled bonus",
                f.active(f.green, false));

        check("Red has no additional skip",
                f.turns.getPendingSkippedTurns(f.red) == 0);

        f = new Fixture();
        f.startNestedSpecial();
        f.play(2);

        check("Without penalty Red resumes bonus",
                f.active(f.red, false));

        check("Red's counter survives nested special",
                f.turns.getConsecutiveSixes() == 1);

        f.play(2);

        check("No duplicate suspended bonus",
                f.active(f.green, false));
    }

    private static void testTwoBonusRolls() {

        Fixture f = new Fixture();
        f.startNestedSpecial();

        f.roll(6);
        f.penalty(f.red, 6);

        check("One penalty leaves older bonus",
                f.turns.hasImmediateExtraTurn(f.red, 6));

        f.turns.finalizeTurn(6);

        check("Older bonus is played once",
                f.active(f.red, false));

        f.play(2);

        check("No duplicate after penalty",
                f.active(f.green, false));
    }

    private static void testOpponentPenalty() {

        Fixture f = new Fixture();
        f.startOpponentSpecial(6);

        f.roll(6);
        f.penalty(f.red, 6);
        f.turns.finalizeTurn(6);

        check("Red's penalty preserves Green's bonus",
                f.active(f.green, false));

        f.play(2);

        check("Original rotation resumes",
                f.active(f.green, false));

        check("Red is not penalized twice",
                f.turns.getPendingSkippedTurns(f.red) == 0);

        f = new Fixture();
        f.roll(3);
        f.penalty(f.green, 3);
        f.turns.finalizeTurn(3);

        check("Without bonus Green skips regular turn",
                f.active(f.yellow, false));
    }

    private static void testFinishedPlayers() {

        Fixture f = new Fixture();

        f.roll(3);
        f.turns.grantSpecialUltraBoostTurn(f.green);
        f.green.setFinishedGame(true);
        f.turns.finalizeTurn(3);

        check("Finished recipient is skipped",
                f.active(f.yellow, false));

        f = new Fixture();

        f.roll(6);
        f.turns.grantSpecialUltraBoostTurn(f.green);
        f.red.setFinishedGame(true);
        f.turns.finalizeTurn(6);

        check("Finished Red does not cancel Green's special",
                f.active(f.green, true));

        f.play(2);

        check("Finished Red receives no bonus",
                f.active(f.green, false));
    }

    private static void check(String name, boolean condition) {

        if (!condition) {
            throw new AssertionError("FAILED: " + name);
        }

        passed++;
        System.out.println("PASS: " + name);
    }

    private static class Fixture {

        final Player red = new Player("Red", "Red");
        final Player green = new Player("Green", "Green");
        final Player yellow = new Player("Yellow", "Yellow");

        final TurnManager turns =
                new TurnManager(List.of(red, green, yellow));

        final List<Player> events = new ArrayList<>();

        Fixture() {

            turns.addObserver(event -> {

                if (event.getType() == GameEvent.Type.TURN_CHANGED) {
                    events.add(event.getPlayer());
                }
            });
        }

        void roll(int result) {

            if (!turns.processDiceRoll(result)) {
                throw new AssertionError(
                        "Unexpected rejected roll: " + result);
            }
        }

        void play(int result) {

            roll(result);
            turns.finalizeTurn(result);
        }

        void penalty(Player player, int result) {

            turns.applyLoseNextTurn(
                    player,
                    turns.hasImmediateExtraTurn(player, result));
        }

        boolean active(Player player, boolean special) {

            return turns.getActivePlayer() == player
                    && turns.isSpecialUltraBoostTurnActive() == special
                    && turns.canRollDice(player);
        }

        // Suspend Red's turn for Green's special roll.
        void startOpponentSpecial(int result) {

            roll(result);
            turns.grantSpecialUltraBoostTurn(green);
            turns.finalizeTurn(result);
        }

        // Simulate Green triggering a second special roll for Red.
        void startNestedSpecial() {

            startOpponentSpecial(6);
            roll(3);
            turns.grantSpecialUltraBoostTurn(red);
            turns.finalizeTurn(3);
        }
    }
}
