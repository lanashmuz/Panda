package Tests;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.concurrent.atomic.AtomicInteger;

import Controller.TurnManager;
import Model.GameConfiguration;
import Model.GameState;
import Model.GameState.BoardPathId;
import Model.GameState.PieceZone;
import Model.LoseNextTurnStrategy;
import Model.MediumBoard;
import Model.MoveBackwardThreeStrategy;
import Model.MoveOpponentBackStrategy;
import Model.MoveToFinishStrategy;
import Model.Piece;
import Model.PieceMovement;
import Model.Player;
import Model.ReturnToCastleStrategy;
import Model.SpecialUltraBoostTurnStrategy;
import Model.SurpriseContext;
import Model.SurpriseManager;
import Model.SurpriseOutcome;
import Model.SurpriseStrategy;
import Model.UltraBoostDie;

/**
 * Unit and integration tests for Lana's Surprise mechanism, Strategy pattern,
 * UltraBoostDie, and extended TurnManager.
 */
public class SurpriseAndTurnManagerTest {

    public static void main(String[] args) {
        testUltraBoostDieAndCalculations();
        testAllSixSurpriseStrategies();
        testProbabilityDistributionAndControlledRandom();
        testDoubleBlockStopsBackwardMovement();
        testNoRetriggerWhenPieceDoesNotMove();
        testLoseNextTurnCancelsImmediateExtraTurnOnSix();
        testUltraBoostTurnDoesNotChangeConsecutiveSixes();
        testSurpriseLeadingToGameFinish();
        testOpenClosedExtensibility();

        System.out.println("ALL SURPRISE & TURN MANAGER TESTS PASSED");
    }

    private static void testUltraBoostDieAndCalculations() {
        UltraBoostDie die = new UltraBoostDie(new Random(42));
        boolean[] seen = new boolean[7];

        for (int i = 0; i < 600; i++) {
            int val = die.roll();
            check(val >= 1 && val <= 6, "UltraBoostDie must roll 1..6");
            seen[val] = true;
        }
        for (int face = 1; face <= 6; face++) {
            check(seen[face], "UltraBoostDie never rolled face " + face);
        }

        PieceMovement movement = new PieceMovement();
        check(movement.calculateUltraBoostSteps(4, 1) == 0, "4 * (1 - 1) must be 0");
        check(movement.calculateUltraBoostSteps(5, 6) == 25, "5 * (6 - 1) must be 25");

        System.out.println("PASS: UltraBoostDie & movement calculations");
    }

    private static void testAllSixSurpriseStrategies() {
        Player red = new Player("Alice", "Red");
        Player green = new Player("Bob", "Green");
        GameConfiguration config = new GameConfiguration(List.of(red, green), "Medium");
        MediumBoard board = new MediumBoard(config);
        GameState state = new GameState(config, board.getCastles());
        PieceMovement movement = new PieceMovement();
        TurnManager turnManager = new TurnManager(List.of(red, green));

        Piece redPiece0 = board.getCastles().get(0).getPieces().get(0);
        Piece greenPiece0 = board.getCastles().get(1).getPieces().get(0);

        // 1. MoveToFinishStrategy (10%)
        state.setBoardPathPosition(redPiece0, BoardPathId.PATH_64, 10);
        SurpriseOutcome o1 = new MoveToFinishStrategy().execute(
                new SurpriseContext(board, state, movement, turnManager, red, redPiece0, false, null, null));
        check(o1.isPieceMoved(), "MoveToFinish should mark piece moved");
        check(state.getPiecePosition(redPiece0).getZone() == PieceZone.FINISHED, "Piece should be FINISHED");

        // 2. MoveOpponentBackStrategy (10%) - roll 5 -> ceil(5/2) = 3 steps backward
        state.setBoardPathPosition(redPiece0, BoardPathId.PATH_64, 10);
        state.setBoardPathPosition(greenPiece0, BoardPathId.PATH_64, 22);
        SurpriseOutcome o2 = new MoveOpponentBackStrategy().execute(
                new SurpriseContext(
                        board, state, movement, turnManager, red, redPiece0, false,
                        new FixedDie(5),
                        (p, list) -> Optional.of(greenPiece0)));
        check(!o2.isPieceMoved(), "Triggering piece itself does not move on opponent push");
        check(state.getPiecePosition(greenPiece0).getIndex() == 19,
                "Opponent piece must move back ceil(5/2)=3 steps from 22 to 19");

        // 3. ReturnToCastleStrategy (10%)
        SurpriseOutcome o3 = new ReturnToCastleStrategy().execute(
                new SurpriseContext(board, state, movement, turnManager, red, redPiece0, false, null, null));
        check(o3.isPieceMoved(), "ReturnToCastle should mark piece moved");
        check(state.isInCastle(redPiece0), "Piece must return to castle");

        // 4. MoveBackwardThreeStrategy (30%)
        state.setBoardPathPosition(redPiece0, BoardPathId.PATH_64, 15);
        SurpriseOutcome o4 = new MoveBackwardThreeStrategy().execute(
                new SurpriseContext(board, state, movement, turnManager, red, redPiece0, false, null, null));
        check(o4.isPieceMoved(), "MoveBackwardThree should mark piece moved");
        check(state.getPiecePosition(redPiece0).getIndex() == 12, "Piece must move back 3 steps from 15 to 12");

        // 5. LoseNextTurnStrategy (30%) - without immediate 6
        SurpriseOutcome o5 = new LoseNextTurnStrategy().execute(
                new SurpriseContext(board, state, movement, turnManager, red, redPiece0, false, null, null));
        check(!o5.isPieceMoved(), "LoseNextTurn does not move piece");
        check(turnManager.getPendingSkippedTurns(red) == 1, "Red must have 1 pending skipped turn");

        // 6. SpecialUltraBoostTurnStrategy (10%)
        SurpriseOutcome o6 = new SpecialUltraBoostTurnStrategy().execute(
                new SurpriseContext(board, state, movement, turnManager, red, redPiece0, false, null, null));
        check(!o6.isPieceMoved(), "SpecialUltraBoostTurn does not move piece immediately");
        check(turnManager.isSpecialUltraBoostTurnPending(), "Special UltraBoost turn must be pending");

        System.out.println("PASS: All 6 SurpriseStrategy implementations");
    }

    private static void testProbabilityDistributionAndControlledRandom() {
        // Deterministic roll check across all 6 probability buckets:
        // [0.00-0.10), [0.10-0.20), [0.20-0.30), [0.30-0.60), [0.60-0.90), [0.90-1.00)
        double[] sampleRolls = { 0.05, 0.15, 0.25, 0.45, 0.75, 0.95 };
        Class<?>[] expectedClasses = {
                MoveToFinishStrategy.class,
                MoveOpponentBackStrategy.class,
                ReturnToCastleStrategy.class,
                MoveBackwardThreeStrategy.class,
                LoseNextTurnStrategy.class,
                SpecialUltraBoostTurnStrategy.class
        };

        for (int i = 0; i < sampleRolls.length; i++) {
            final double r = sampleRolls[i];
            SurpriseManager deterministic = new SurpriseManager(() -> r);
            SurpriseStrategy selected = deterministic.selectStrategy();
            check(expectedClasses[i].isInstance(selected),
                    "Roll " + r + " selected wrong strategy: " + selected.getClass().getSimpleName());
        }

        // Statistical distribution check over 10,000 trials
        SurpriseManager randomManager = new SurpriseManager(new Random(12345)::nextDouble);
        Map<Class<?>, Integer> counts = new HashMap<>();
        int trials = 10_000;

        for (int i = 0; i < trials; i++) {
            Class<?> clazz = randomManager.selectStrategy().getClass();
            counts.merge(clazz, 1, Integer::sum);
        }

        assertWithinTolerance(counts.getOrDefault(MoveToFinishStrategy.class, 0), trials * 0.10, 150);
        assertWithinTolerance(counts.getOrDefault(MoveOpponentBackStrategy.class, 0), trials * 0.10, 150);
        assertWithinTolerance(counts.getOrDefault(ReturnToCastleStrategy.class, 0), trials * 0.10, 150);
        assertWithinTolerance(counts.getOrDefault(MoveBackwardThreeStrategy.class, 0), trials * 0.30, 220);
        assertWithinTolerance(counts.getOrDefault(LoseNextTurnStrategy.class, 0), trials * 0.30, 220);
        assertWithinTolerance(counts.getOrDefault(SpecialUltraBoostTurnStrategy.class, 0), trials * 0.10, 150);

        System.out.println("PASS: Controlled random & 10,000-trial probability distribution");
    }

    private static void testDoubleBlockStopsBackwardMovement() {
        Player red = new Player("Alice", "Red");
        Player green = new Player("Bob", "Green");
        GameConfiguration config = new GameConfiguration(List.of(red, green), "Medium");
        MediumBoard board = new MediumBoard(config);
        GameState state = new GameState(config, board.getCastles());
        PieceMovement movement = new PieceMovement();

        Piece redPiece = board.getCastles().get(0).getPieces().get(0);
        Piece blocker1 = board.getCastles().get(1).getPieces().get(0);
        Piece blocker2 = board.getCastles().get(1).getPieces().get(1);

        // Red at index 10; Green double block at index 8 (2 steps behind Red)
        state.setBoardPathPosition(redPiece, BoardPathId.PATH_64, 10);
        state.setBoardPathPosition(blocker1, BoardPathId.PATH_64, 8);
        state.setBoardPathPosition(blocker2, BoardPathId.PATH_64, 8);

        PieceMovement.MoveOutcome outcome = movement.movePieceBackwardWithOutcome(redPiece, 3, board, state);
        check(outcome.isMoved(), "Red should move 1 step before hitting the block");
        check(outcome.getActualStepsMoved() == 1, "Red should only move 1 step back");
        check(state.getPiecePosition(redPiece).getIndex() == 9,
                "Red must stop on square 9 immediately preceding Double Block at 8");

        // Now place Double Block immediately behind Red at index 8 -> 0 steps moved
        PieceMovement.MoveOutcome blockedImmediately = movement.movePieceBackwardWithOutcome(redPiece, 3, board, state);
        check(!blockedImmediately.isMoved(), "Piece immediately in front of Double Block cannot move back");
        check(state.getPiecePosition(redPiece).getIndex() == 9, "Piece must remain at square 9");

        System.out.println("PASS: Double Block stops backward movement on preceding square");
    }

    private static void testNoRetriggerWhenPieceDoesNotMove() {
        Player red = new Player("Alice", "Red");
        Player green = new Player("Bob", "Green");
        GameConfiguration config = new GameConfiguration(List.of(red, green), "Medium");
        MediumBoard board = new MediumBoard(config);
        GameState state = new GameState(config, board.getCastles());
        PieceMovement movement = new PieceMovement();

        Piece redPiece = board.getCastles().get(0).getPieces().get(0);
        state.setBoardPathPosition(redPiece, BoardPathId.PATH_64, 5);

        // Boost = 1 gives 0 steps -> movePieceWithOutcome must return isMoved() ==
        // false
        state.setPendingDiceResults(4, 1);
        PieceMovement.MoveOutcome outcome = movement.movePieceWithOutcome(redPiece, red, board, state);
        check(!outcome.isMoved(), "Zero-step roll must not count as a move");
        check(outcome.getLandedSquare() == null, "Zero-step roll must not report a new square landing");

        System.out.println("PASS: No re-trigger when piece does not move");
    }

    private static void testLoseNextTurnCancelsImmediateExtraTurnOnSix() {
        Player red = new Player("Alice", "Red");
        Player green = new Player("Bob", "Green");
        TurnManager turnManager = new TurnManager(List.of(red, green));

        // Red rolls 6 -> entitled to immediate extra turn
        check(turnManager.processDiceRoll(6), "First 6 is valid");
        check(turnManager.getConsecutiveSixes() == 1, "Consecutive sixes = 1");

        // Red lands on Surprise and gets LoseNextTurn with hasImmediateExtraTurn = true
        turnManager.applyLoseNextTurn(red, true);
        turnManager.finalizeTurn(6);

        // Immediate extra roll is canceled: turn passes to Green, and Red has no extra
        // queued skip
        check(turnManager.getActivePlayer().equals(green),
                "Immediate extra turn on 6 must be canceled and turn passed to Green");
        check(turnManager.getPendingSkippedTurns(red) == 0,
                "Canceling the immediate bonus turn satisfies the penalty without double-skipping");

        System.out.println("PASS: LoseNextTurn cancels immediate extra turn on 6");
    }

    private static void testUltraBoostTurnDoesNotChangeConsecutiveSixes() {
        Player red = new Player("Alice", "Red");
        Player green = new Player("Bob", "Green");
        TurnManager turnManager = new TurnManager(List.of(red, green));

        check(turnManager.processDiceRoll(6), "First regular six is valid");
        turnManager.grantSpecialUltraBoostTurn();
        turnManager.finalizeTurn(6);
        check(turnManager.isSpecialUltraBoostTurnActive(),
                "Special roll is active");

        check(turnManager.processDiceRoll(6), "Special six is valid");
        turnManager.finalizeTurn(6);

        check(turnManager.getActivePlayer().equals(red),
                "Special six must grant another roll to the same player");
        check(turnManager.canRollDice(red), "Player can roll again");
        check(!turnManager.isSpecialUltraBoostTurnActive(),
                "The next roll uses the normal dice for the game difficulty");
        check(turnManager.getConsecutiveSixes() == 1,
                "Special six must neither increment nor reset the regular counter");

        check(turnManager.processDiceRoll(6), "Second regular six is valid");
        check(turnManager.getConsecutiveSixes() == 2,
                "Regular counter is two");
        turnManager.finalizeTurn(6);

        check(!turnManager.processDiceRoll(6),
                "Third regular six is canceled");
        check(turnManager.getActivePlayer().equals(green),
                "The turn passes after the third regular six");

        TurnManager penaltyTurns = new TurnManager(List.of(red, green));
        check(penaltyTurns.processDiceRoll(1), "Regular setup roll is valid");
        penaltyTurns.grantSpecialUltraBoostTurn();
        penaltyTurns.finalizeTurn(1);
        check(penaltyTurns.processDiceRoll(6),
                "Special six before penalty is valid");
        penaltyTurns.applyLoseNextTurn(red, true);
        penaltyTurns.finalizeTurn(6);

        check(penaltyTurns.getActivePlayer().equals(green),
                "Lose Next Turn cancels the bonus roll from a special six");
        check(penaltyTurns.getPendingSkippedTurns(red) == 0,
                "Canceling the bonus must not also skip a future turn");

        System.out.println(
                "PASS: Special six, regular-six sequence, and penalty cancellation");
    }

    private static void testSurpriseLeadingToGameFinish() {
        Player red = new Player("Alice", "Red");
        Player green = new Player("Bob", "Green");
        GameConfiguration config = new GameConfiguration(List.of(red, green), "Medium");
        MediumBoard board = new MediumBoard(config);
        GameState state = new GameState(config, board.getCastles());
        PieceMovement movement = new PieceMovement();
        TurnManager turnManager = new TurnManager(List.of(red, green));

        List<Piece> redPieces = board.getCastles().get(0).getPieces();
        // Mark first 3 pieces finished
        for (int i = 0; i < 3; i++) {
            state.markPieceFinished(redPieces.get(i));
        }
        check(!red.hasFinishedGame(), "Player should not be finished with only 3 pieces");

        // 4th piece lands on Surprise -> MoveToFinishStrategy completes the player!
        state.setBoardPathPosition(redPieces.get(3), BoardPathId.PATH_64, 14);
        new MoveToFinishStrategy().execute(
                new SurpriseContext(board, state, movement, turnManager, red, redPieces.get(3), false, null, null));

        check(red.hasFinishedGame(), "Player must be marked finished when 4th piece reaches Finish via Surprise");
        check(state.getFinishedRanking().size() == 1 && state.getFinishedRanking().get(0).equals(red),
                "Finished ranking must record Alice in 1st place");

        System.out.println("PASS: Surprise MoveToFinish completes player & records ranking");
    }

    private static void testOpenClosedExtensibility() {
        AtomicInteger customCalls = new AtomicInteger(0);
        SurpriseManager manager = new SurpriseManager(() -> 0.99);

        manager.registerStrategy(0.50, new SurpriseStrategy() {
            @Override
            public String getName() {
                return "Custom Bonus";
            }

            @Override
            public SurpriseOutcome execute(SurpriseContext context) {
                customCalls.incrementAndGet();
                return new SurpriseOutcome(getName(), "Custom effect!", false);
            }
        });

        Player red = new Player("Alice", "Red");
        Player green = new Player("Bob", "Green");
        GameConfiguration config = new GameConfiguration(List.of(red, green), "Medium");
        MediumBoard board = new MediumBoard(config);
        GameState state = new GameState(config, board.getCastles());

        SurpriseOutcome outcome = manager.triggerRandomSurprise(
                new SurpriseContext(
                        board, state, new PieceMovement(),
                        new TurnManager(List.of(red, green)),
                        red, board.getCastles().get(0).getPieces().get(0),
                        false, null, null));

        check(customCalls.get() == 1 && "Custom Bonus".equals(outcome.getSurpriseName()),
                "New strategy registered and executed without modifying existing strategies");

        System.out.println("PASS: Open/Closed Principle extensibility verified");
    }

    private static void assertWithinTolerance(int actual, double expected, double tolerance) {
        if (Math.abs(actual - expected) > tolerance) {
            throw new AssertionError("Expected ~" + expected + " (+/- " + tolerance + "), got " + actual);
        }
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError("FAILED: " + message);
        }
    }

    private static final class FixedDie extends Model.Die {
        private final int value;

        FixedDie(int value) {
            super(6);
            this.value = value;
        }

        @Override
        public int roll() {
            return value;
        }
    }
}