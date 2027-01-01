package Tests;

import java.util.List;

import Controller.TurnManager;
import Model.BoardCreator;
import Model.BoostDie;
import Model.DiceRollOutcome;
import Model.DiceRollStrategy;
import Model.EasyDiceRollStrategy;
import Model.GameBoard;
import Model.GameConfiguration;
import Model.GameState;
import Model.MediumDiceRollStrategy;
import Model.PieceMovement;
import Model.Player;
import Model.StepsDie;
import Model.UltraBoostDiceRollStrategy;
import Model.UltraBoostDie;

/**
 * Regression tests for DiceRollStrategy selection and TurnManager behavior
 * across Easy, Medium, and Hard modes.
 */
public class DiceStrategyAndTurnRegressionTest {

    private static int passed = 0;

    public static void main(String[] args) {
        testStrategySelection();
        testEasyStrategyAndTurnRegression();
        testMediumStrategyAndTurnRegression();
        testHardAndSpecialUltraBoostStrategy();
        System.out.println("ALL DICE STRATEGY & TURN REGRESSION CHECKS PASSED: " + passed);
    }

    private static void testStrategySelection() {
        check("Easy selects EasyDiceRollStrategy",
                DiceRollStrategy.forTurn("Easy", false) instanceof EasyDiceRollStrategy);
        check("Medium selects MediumDiceRollStrategy",
                DiceRollStrategy.forTurn("Medium", false) instanceof MediumDiceRollStrategy);
        check("Hard selects UltraBoostDiceRollStrategy",
                DiceRollStrategy.forTurn("Hard", false) instanceof UltraBoostDiceRollStrategy);
        check("Special UltraBoost overrides Medium with UltraBoostDiceRollStrategy",
                DiceRollStrategy.forTurn("Medium", true) instanceof UltraBoostDiceRollStrategy);
        check("Special UltraBoost overrides Easy with UltraBoostDiceRollStrategy",
                DiceRollStrategy.forTurn("Easy", true) instanceof UltraBoostDiceRollStrategy);
    }

    private static void testEasyStrategyAndTurnRegression() {
        Player p1 = new Player("Alice", "Red");
        Player p2 = new Player("Bob", "Green");
        GameConfiguration config = new GameConfiguration(List.of(p1, p2), "Easy");
        GameBoard board = BoardCreator.forDifficulty("Easy").createBoard(config);
        GameState state = new GameState(config, board.getCastles());
        PieceMovement movement = new PieceMovement();
        TurnManager turns = new TurnManager(List.of(p1, p2));

        DiceRollStrategy strategy = DiceRollStrategy.forTurn("Easy", false);
        DiceRollOutcome outcome = strategy.roll(
                fixedSteps(5), fixedBoost(3), fixedUltra(6), movement);
        strategy.applyToState(outcome, state);

        check("Easy outcome has no boost and sharedSteps == steps",
                outcome.stepsResult() == 5
                        && outcome.boostResult() == null
                        && outcome.sharedSteps() == 5
                        && !outcome.ultraBoost());
        check("Easy GameState stores Steps only",
                Integer.valueOf(5).equals(state.getPendingDiceResult())
                        && state.getPendingBoostResult() == null
                        && !state.isPendingUltraBoost());

        // Regression: no legal move on 5 passes turn in Easy
        check("Easy roll of 5 accepted", turns.processDiceRoll(5));
        check("No legal move in Easy with all pieces in castle on 5",
                !turns.hasLegalMove(p1, board, state, movement));
        turns.finalizeTurn(5);
        check("Easy turn passes to player 2 after non-6", turns.getActivePlayer() == p2);

        // Regression: three consecutive sixes cancels turn in Easy
        check("Easy 1st six", turns.processDiceRoll(6));
        turns.finalizeTurn(6);
        check("Easy 2nd six", turns.processDiceRoll(6));
        turns.finalizeTurn(6);
        check("Easy 3rd six canceled and passes back to player 1",
                !turns.processDiceRoll(6) && turns.getActivePlayer() == p1);
    }

    private static void testMediumStrategyAndTurnRegression() {
        Player p1 = new Player("Alice", "Red");
        Player p2 = new Player("Bob", "Green");
        GameConfiguration config = new GameConfiguration(List.of(p1, p2), "Medium");
        GameBoard board = BoardCreator.forDifficulty("Medium").createBoard(config);
        GameState state = new GameState(config, board.getCastles());
        PieceMovement movement = new PieceMovement();
        TurnManager turns = new TurnManager(List.of(p1, p2));

        DiceRollStrategy strategy = DiceRollStrategy.forTurn("Medium", false);
        DiceRollOutcome outcome = strategy.roll(
                fixedSteps(4), fixedBoost(3), fixedUltra(6), movement);
        strategy.applyToState(outcome, state);

        check("Medium outcome computes 4 * (3 - 1) = 8 without UltraBoost flag",
                outcome.stepsResult() == 4
                        && Integer.valueOf(3).equals(outcome.boostResult())
                        && outcome.sharedSteps() == 8
                        && !outcome.ultraBoost());
        check("Medium GameState stores Steps=4, Boost=3, ultraBoost=false",
                Integer.valueOf(4).equals(state.getPendingDiceResult())
                        && Integer.valueOf(3).equals(state.getPendingBoostResult())
                        && !state.isPendingUltraBoost());

        // Regression: special UltraBoost turn in Medium preserves regular six counter
        check("Medium regular 6 recorded", turns.processDiceRoll(6));
        turns.grantSpecialUltraBoostTurn(p1);
        turns.finalizeTurn(6);
        check("Medium activates special UltraBoost turn",
                turns.isSpecialUltraBoostTurnActive() && turns.getActivePlayer() == p1);
        check("Special UltraBoost roll uses UltraBoostDiceRollStrategy",
                DiceRollStrategy.forTurn("Medium", turns.isSpecialUltraBoostTurnActive())
                        instanceof UltraBoostDiceRollStrategy);
        check("Special UltraBoost 6 does not change consecutive sixes",
                turns.processDiceRoll(6) && turns.getConsecutiveSixes() == 1);
    }

    private static void testHardAndSpecialUltraBoostStrategy() {
        Player p1 = new Player("Alice", "Red");
        Player p2 = new Player("Bob", "Green");
        GameConfiguration config = new GameConfiguration(List.of(p1, p2), "Hard");
        GameBoard board = BoardCreator.forDifficulty("Hard").createBoard(config);
        GameState state = new GameState(config, board.getCastles());
        PieceMovement movement = new PieceMovement();

        DiceRollStrategy strategy = DiceRollStrategy.forTurn("Hard", false);
        DiceRollOutcome outcome = strategy.roll(
                fixedSteps(5), fixedBoost(2), fixedUltra(6), movement);
        strategy.applyToState(outcome, state);

        check("Hard outcome computes 5 * (6 - 1) = 25 with ultraBoost=true",
                outcome.stepsResult() == 5
                        && Integer.valueOf(6).equals(outcome.boostResult())
                        && outcome.sharedSteps() == 25
                        && outcome.ultraBoost());
        check("Hard GameState stores Steps=5, UltraBoost=6, ultraBoost=true",
                Integer.valueOf(5).equals(state.getPendingDiceResult())
                        && Integer.valueOf(6).equals(state.getPendingBoostResult())
                        && state.isPendingUltraBoost());
    }

    private static StepsDie fixedSteps(int value) {
        return new StepsDie() {
            @Override
            public int roll() {
                return value;
            }
        };
    }

    private static BoostDie fixedBoost(int value) {
        return new BoostDie() {
            @Override
            public int roll() {
                return value;
            }
        };
    }

    private static UltraBoostDie fixedUltra(int value) {
        return new UltraBoostDie() {
            @Override
            public int roll() {
                return value;
            }
        };
    }

    private static void check(String label, boolean cond) {
        if (!cond) {
            throw new AssertionError("FAILED: " + label);
        }
        passed++;
        System.out.println("PASS: " + label);
    }
}