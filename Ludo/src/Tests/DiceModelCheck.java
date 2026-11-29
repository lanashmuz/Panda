package Tests;

import Model.BoostDie;
import Model.Die;
import Model.StepsDie;

public class DiceModelCheck {

    public static void main(String[] args) {
        checkDie("StepsDie", new StepsDie(), 6);
        checkDie("BoostDie", new BoostDie(), 3);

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
}
