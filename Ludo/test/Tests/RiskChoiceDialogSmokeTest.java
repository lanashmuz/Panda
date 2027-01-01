package Tests;

import javax.swing.SwingUtilities;

import View.RiskChoiceDialog;

/**
 * Visual smoke test for the Double Trouble dialog.
 * Verifies risk selection for all question difficulties.
 */
public class RiskChoiceDialogSmokeTest {

    public static void main(String[] args) {

        SwingUtilities.invokeLater(() -> {

            String[] difficulties = {
                    "Easy", "Medium", "Hard"
            };

            int[] baseSteps = {1, 2, 3};

            for (int i = 0; i < difficulties.length; i++) {

                int multiplier = RiskChoiceDialog.choose(
                        null,
                        "Hila",
                        difficulties[i],
                        baseSteps[i]);

                if (multiplier != 1 && multiplier != 2) {
                    throw new AssertionError(
                            "Invalid multiplier: " + multiplier);
                }

                int steps = baseSteps[i] * multiplier;

                System.out.println("------------------------");
                System.out.println("Difficulty: " + difficulties[i]);
                System.out.println("Multiplier: x" + multiplier);
                System.out.println("Correct answer: +" + steps);
                System.out.println("Wrong answer: -" + steps);
            }

            System.out.println("------------------------");
            System.out.println("All risk dialog checks passed.");
        });
    }
}
