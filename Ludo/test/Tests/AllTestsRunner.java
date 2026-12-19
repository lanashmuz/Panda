package Tests;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

// Runs the automated Observer and related regression tests.
public class AllTestsRunner {

    public static void main(String[] args) throws Exception {

    	String[] tests = {
    			
                "ObserverCheck",
                "TurnObserverCheck",
                "TurnUIObserverCheck",
                "GameStateObserverCheck",
                "BoardObserverCheck",
                "GameRankingCheck",
                "GameCompletionIntegrationCheck",
                "GameEndDialogSmokeTest",
                "PieceMovementSmokeTest",
                "BackwardMovementCheck",
                "DoubleBlockBreakCheck",
                "DiceModelCheck",
                "MediumMovementCheck",
                "QuestionCaptureSmokeTest",
                "QuestionMovementSmokeTest",
                "SurpriseAndTurnManagerTest",
                "GameResultCsvReaderTest",
                "GameHistoryFrameTest",
                "HardHistoryIntegrationCheck",
                "HardSurpriseAndTurnIntegrationTest",
                "HistoryAutoCreationIntegrationTest",
                "HardDiceDistributionTest",
                "HardZeroStepRegressionTest",
                "DiceStrategyAndTurnRegressionTest",
                "HistoryRestartRetrievalTest",
                "UltraBoostDisplayRegressionCheck",
                "HistoryCsvValidationRegressionCheck",
                "QuestionIdRegressionCheck",
                "LeaveGameConfirmationRegressionCheck",
                "GameHistoryUiRegressionCheck"
            };

        String java = Path.of(
                System.getProperty("java.home"), "bin",
                System.getProperty("os.name").startsWith("Windows")
                        ? "java.exe" : "java").toString();

        String classpath = System.getProperty("java.class.path");

        List<String> failed = new ArrayList<>();

        for (String test : tests) {

            System.out.println("\n=== RUNNING: " + test + " ===");

            List<String> command = new ArrayList<>(List.of(
                    java, "-ea", "-cp", classpath, "Tests." + test));

            // Close the game-end dialogs automatically.
            if (test.equals("GameEndDialogSmokeTest")) {
                command.add("--auto");
            }

            Process process = new ProcessBuilder(command)
                    .inheritIO().start();

            // Prevent a stuck test from blocking the remaining tests.
            if (!process.waitFor(180, TimeUnit.SECONDS)) {

                process.descendants().forEach(
                        child -> child.destroyForcibly());

                process.destroyForcibly();
                process.waitFor();

                failed.add(test + " (timeout)");

            } else if (process.exitValue() != 0) {

                failed.add(test);

            } else {

                System.out.println("PASSED: " + test);
            }
        }

        // Display the final test summary.
        System.out.println("\n=== FINAL TEST SUMMARY ===");

        System.out.println("Passed: "
                + (tests.length - failed.size()) + "/" + tests.length);

        System.out.println("Failed: " + failed.size());

        if (!failed.isEmpty()) {

            failed.forEach(System.out::println);

            throw new AssertionError("Some test classes failed.");
        }

        System.out.println("ALL SELECTED TEST CLASSES PASSED");
    }
}