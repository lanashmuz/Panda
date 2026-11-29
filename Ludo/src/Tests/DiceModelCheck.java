package Tests;

import Model.BoostDie;
import Model.Die;
import Model.StepsDie;
import Model.PieceMovement;

public class DiceModelCheck {

    public static void main(String[] args) {
        checkDie("StepsDie", new StepsDie(), 6);
        checkDie("BoostDie", new BoostDie(), 3);
        checkMediumCalculations();

        System.out.println("ALL DICE MODEL CHECKS PASSED");
    }

    private static void checkDie(
            String name, Die die, int maximum) {

        for (int i = 0; i < 3000; i++) {
            int result = die.roll();

            if (result < 1 || result > maximum) {
                throw new AssertionError(
                        name + " returned an invalid result: " + result);
            }
        }

        System.out.println(
                "PASS: " + name + " / 3000 valid rolls");
    }

    private static void checkMediumCalculations() {
        PieceMovement movement = new PieceMovement();

        int[][] expected = {
                { 0, 1, 2 },
                { 0, 2, 4 },
                { 0, 3, 6 },
                { 0, 4, 8 },
                { 0, 5, 10 },
                { 0, 6, 12 }
        };

        for (int steps = 1; steps <= 6; steps++) {
            for (int boost = 1; boost <= 3; boost++) {
                int actual = movement.calculateMediumSteps(
                        steps, boost);

                if (actual != expected[steps - 1][boost - 1]) {
                    throw new AssertionError(
                            "Wrong movement for Steps="
                                    + steps + ", Boost=" + boost);
                }
            }
        }

        expectInvalid(movement, 0, 1);
        expectInvalid(movement, 7, 1);
        expectInvalid(movement, 1, 0);
        expectInvalid(movement, 1, 4);

        System.out.println(
                "PASS: 18 Medium calculations and 4 invalid inputs");
    }

    private static void expectInvalid(
            PieceMovement movement, int steps, int boost) {

        try {
            movement.calculateMediumSteps(steps, boost);
        } catch (IllegalArgumentException expected) {
            return;
        }

        throw new AssertionError(
                "Invalid dice results were accepted: "
                        + steps + ", " + boost);
    }
}
