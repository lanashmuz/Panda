package Tests;

import Model.Die;
import Model.PieceMovement;
import Model.StepsDie;
import Model.UltraBoostDie;

/**
 * Verifies FR 8.2-8.4: both Hard dice (StepsDie and UltraBoostDie) produce
 * equally probable values from 1 to 6, and shared-path movement equals
 * Steps * (UltraBoost - 1).
 */
public class HardDiceDistributionTest {

    private static final int TRIALS = 60_000;
    private static final double EXPECTED_PER_FACE = TRIALS / 6.0;
    // Standard deviation for Bin(60000, 1/6) is ~91.3; +/- 600 is > 6.5 sigma.
    private static final int TOLERANCE = 600;

    public static void main(String[] args) {
        verifyUniformSixSidedDie("StepsDie", new StepsDie());
        verifyUniformSixSidedDie("UltraBoostDie", new UltraBoostDie());
        verifyAllUltraBoostCombinations();
        System.out.println("ALL HARD DICE DISTRIBUTION CHECKS PASSED");
    }

    private static void verifyUniformSixSidedDie(String name, Die die) {
        int[] counts = new int[7];

        for (int i = 0; i < TRIALS; i++) {
            int value = die.roll();
            if (value < 1 || value > 6) {
                throw new AssertionError(name + " rolled out-of-range value: " + value);
            }
            counts[value]++;
        }

        for (int face = 1; face <= 6; face++) {
            if (Math.abs(counts[face] - EXPECTED_PER_FACE) > TOLERANCE) {
                throw new AssertionError(
                        name + " face " + face + " count " + counts[face]
                                + " deviated from expected " + EXPECTED_PER_FACE);
            }
        }

        System.out.println("PASS: " + name + " uniform across 1..6 (" + TRIALS + " rolls)");
    }

    private static void verifyAllUltraBoostCombinations() {
        PieceMovement movement = new PieceMovement();

        for (int steps = 1; steps <= 6; steps++) {
            for (int ultra = 1; ultra <= 6; ultra++) {
                int expected = steps * (ultra - 1);
                int actual = movement.calculateUltraBoostSteps(steps, ultra);
                if (actual != expected) {
                    throw new AssertionError(
                            "Expected " + expected + " for Steps=" + steps
                                    + ", UltraBoost=" + ultra + " but got " + actual);
                }
            }
        }

        System.out.println("PASS: All 36 UltraBoost movement combinations verified");
    }
}