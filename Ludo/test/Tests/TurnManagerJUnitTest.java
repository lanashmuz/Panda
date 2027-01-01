package Tests;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.Before;
import org.junit.Test;

import Controller.TurnManager;
import Model.GameEvent;
import Model.Player;

/**
 * 12 distinct JUnit 4 unit tests targeting a single class: Controller.TurnManager.
 */
public class TurnManagerJUnitTest {

    private Player alice;
    private Player bob;
    private Player charlie;
    private TurnManager turnManager;

    @Before
    public void setUp() {
        alice = new Player("Alice", "Red");
        bob = new Player("Bob", "Green");
        charlie = new Player("Charlie", "Yellow");
        turnManager = new TurnManager(List.of(alice, bob, charlie));
    }

    @Test(expected = IllegalArgumentException.class)
    public void testConstructorRejectsEmptyPlayersList() {
        new TurnManager(List.of());
    }

    @Test
    public void testInitialActivePlayerAndRollPermissions() {
        assertEquals(alice, turnManager.getActivePlayer());
        assertTrue(turnManager.canRollDice(alice));
        assertFalse(turnManager.canRollDice(bob));
        assertFalse(turnManager.canRollDice(null));
    }

    @Test
    public void testRegularRotationCyclesAcrossThreePlayers() {
        assertTrue(turnManager.processDiceRoll(4));
        turnManager.finalizeTurn(4);
        assertEquals(bob, turnManager.getActivePlayer());

        assertTrue(turnManager.processDiceRoll(2));
        turnManager.finalizeTurn(2);
        assertEquals(charlie, turnManager.getActivePlayer());

        assertTrue(turnManager.processDiceRoll(5));
        turnManager.finalizeTurn(5);
        assertEquals(alice, turnManager.getActivePlayer());
    }

    @Test
    public void testRollingSixGrantsImmediateExtraTurnAndIncrementsCounter() {
        assertTrue(turnManager.processDiceRoll(6));
        assertEquals(1, turnManager.getConsecutiveSixes());
        assertTrue(turnManager.hasImmediateExtraTurn(alice, 6));

        turnManager.finalizeTurn(6);
        assertEquals(alice, turnManager.getActivePlayer());
        assertTrue(turnManager.canRollDice(alice));
        assertEquals(1, turnManager.getConsecutiveSixes());
    }

    @Test
    public void testThreeConsecutiveSixesCancelsTurnAndResetsCounter() {
        assertTrue(turnManager.processDiceRoll(6));
        turnManager.finalizeTurn(6);
        assertTrue(turnManager.processDiceRoll(6));
        turnManager.finalizeTurn(6);

        assertFalse(turnManager.processDiceRoll(6));
        assertEquals(bob, turnManager.getActivePlayer());
        assertEquals(0, turnManager.getConsecutiveSixes());
    }

    @Test
    public void testLoseNextTurnCancelsImmediateBonusOnSixWithoutExtraSkip() {
        assertTrue(turnManager.processDiceRoll(6));
        turnManager.applyLoseNextTurn(alice, true);
        turnManager.finalizeTurn(6);

        assertEquals(bob, turnManager.getActivePlayer());
        assertEquals(0, turnManager.getPendingSkippedTurns(alice));
    }

    @Test
    public void testLoseNextTurnSkipsFutureRegularTurnAndPublishesNotice() {
        assertTrue(turnManager.processDiceRoll(3));
        turnManager.applyLoseNextTurn(bob, false);
        assertEquals(1, turnManager.getPendingSkippedTurns(bob));

        turnManager.finalizeTurn(3);
        assertEquals(charlie, turnManager.getActivePlayer());
        assertEquals(0, turnManager.getPendingSkippedTurns(bob));
        assertEquals("Bob's turn was skipped!", turnManager.consumeLastTurnNotice());
        assertNull(turnManager.consumeLastTurnNotice());
    }

    @Test
    public void testSpecialUltraBoostTurnActivatesImmediatelyForRecipient() {
        assertTrue(turnManager.processDiceRoll(4));
        turnManager.grantSpecialUltraBoostTurn(alice);
        assertTrue(turnManager.isSpecialUltraBoostTurnPending());

        turnManager.finalizeTurn(4);
        assertEquals(alice, turnManager.getActivePlayer());
        assertTrue(turnManager.isSpecialUltraBoostTurnActive());
        assertTrue(turnManager.canRollDice(alice));
    }

    @Test
    public void testSpecialUltraBoostRollPreservesRegularConsecutiveSixes() {
        assertTrue(turnManager.processDiceRoll(6)); // 1st regular 6
        turnManager.grantSpecialUltraBoostTurn(alice);
        turnManager.finalizeTurn(6);

        assertTrue(turnManager.isSpecialUltraBoostTurnActive());
        assertTrue(turnManager.processDiceRoll(6)); // Special 6 must not alter counter
        assertEquals(1, turnManager.getConsecutiveSixes());

        turnManager.finalizeTurn(2);
        assertEquals(alice, turnManager.getActivePlayer());
        assertFalse(turnManager.isSpecialUltraBoostTurnActive());
        assertEquals(1, turnManager.getConsecutiveSixes());
    }

    @Test
    public void testFinishedPlayersAreSkippedDuringRotation() {
        bob.setFinishedGame(true);
        assertTrue(turnManager.processDiceRoll(3));
        turnManager.finalizeTurn(3);

        assertEquals(charlie, turnManager.getActivePlayer());
        assertFalse(turnManager.canRollDice(bob));
    }

    @Test
    public void testFinishedRecipientDoesNotReceiveSpecialUltraBoostTurn() {
        assertTrue(turnManager.processDiceRoll(3));
        turnManager.grantSpecialUltraBoostTurn(bob);
        bob.setFinishedGame(true);
        turnManager.finalizeTurn(3);

        assertEquals(charlie, turnManager.getActivePlayer());
        assertFalse(turnManager.isSpecialUltraBoostTurnActive());
    }

    @Test
    public void testObserverNotifiedOnlyWhenActivePlayerChanges() {
        List<Player> notifiedPlayers = new ArrayList<>();
        turnManager.addObserver(event -> {
            if (event.getType() == GameEvent.Type.TURN_CHANGED) {
                notifiedPlayers.add(event.getPlayer());
            }
        });

        // Rolling 6 keeps Alice active -> no TURN_CHANGED event
        assertTrue(turnManager.processDiceRoll(6));
        turnManager.finalizeTurn(6);
        assertTrue(notifiedPlayers.isEmpty());

        // Rolling 2 passes to Bob -> TURN_CHANGED emitted for Bob
        assertTrue(turnManager.processDiceRoll(2));
        turnManager.finalizeTurn(2);
        assertEquals(List.of(bob), notifiedPlayers);
    }
}
