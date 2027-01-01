package Tests;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * Runs the project's automated regression, integration and JUnit checks.
 * Each test class runs in a separate JVM with assertions and a timeout.
 * Run from the Ludo project in Eclipse with a graphical desktop available.
 */
public final class AllTestsRunner {

    private static final long TIMEOUT_SECONDS = 180;

    // Existing regression checks.
    private static final String[] REGRESSION_TESTS = {
        "Tests.ObserverCheck",
        "Tests.TurnObserverCheck",
        "Tests.TurnUIObserverCheck",
        "Tests.GameStateObserverCheck",
        "Tests.BoardObserverCheck",
        "Tests.GameRankingCheck",
        "Tests.GameCompletionIntegrationCheck",
        "Tests.GameEndDialogSmokeTest",
        "Tests.PieceMovementSmokeTest",
        "Tests.BackwardMovementCheck",
        "Tests.DoubleBlockBreakCheck",
        "Tests.DiceModelCheck",
        "Tests.MediumMovementCheck",
        "Tests.QuestionCaptureSmokeTest",
        "Tests.QuestionMovementSmokeTest",
        "Tests.SurpriseAndTurnManagerTest",
        "Tests.GameResultCsvReaderTest",
        "Tests.GameHistoryFrameTest",
        "Tests.HardHistoryIntegrationCheck",
        "Tests.HardSurpriseAndTurnIntegrationTest",
        "Tests.HistoryAutoCreationIntegrationTest",
        "Tests.HardDiceDistributionTest",
        "Tests.HardZeroStepRegressionTest",
        "Tests.DiceStrategyAndTurnRegressionTest",
        "Tests.HistoryRestartRetrievalTest",
        "Tests.UltraBoostDisplayRegressionCheck",
        "Tests.HistoryCsvValidationRegressionCheck",
        "Tests.QuestionIdRegressionCheck",
        "Tests.LeaveGameConfirmationRegressionCheck",
        "Tests.GameHistoryUiRegressionCheck"
    };

    // Additional automated checks that do not require manual input.
    private static final String[] ADDITIONAL_TESTS = {
        "Tests.BoardModelCheck",
        "Tests.MediumBoardModelCheck",
        "Tests.PendingDiceStateCheck",
        "Tests.ChainedTurnAcceptanceCheck",
        "Tests.ChainedSurpriseIntegrationCheck",
        "Tests.MoveOpponentBackAcceptanceCheck",
        "Tests.QuestionSmokeTest",
        "Tests.QuestionServiceSmokeTest",
        "Tests.QuestionSquarePlacementSmokeTest",
        "Tests.QuestionSquareTypeSmokeTest",
        "Tests.GameResultSmokeTest",
        "Tests.GameResultCsvWriterSmokeTest",
        "Tests.GameResultIdSmokeTest",
        "Tests.HistorySaveWarningCheck",
        "Tests.EncryptionKeyFileSmokeTest",
        "Tests.EncryptionServiceSmokeTest",
        "Tests.ExcelInvalidDataTest",
        "Tools.QuestionBankProcessCheck",
        "Tests.DoubleTroubleIntegrationTest",
        "Tests.EnvironmentDialogIntegrationTest",
        "Tests.NewGameResetIntegrationTest"
    };

    // Legacy data-import checks require the original Excel file.
    private static final String[] EXCEL_TESTS = {
        "Tests.ExcelConnectionSmokeTest",
        "Tests.ExcelQuestionAdapterSmokeTest",
        "Tests.JsonQuestionAdapterSmokeTest"
    };

    // All JUnit 4 test classes in the current project.
    private static final String[] JUNIT_TESTS = {
        "ModelTests.AdminAuthenticationServiceTest",
        "ModelTests.EncryptedQuestionRepositoryTest",
        "ModelTests.EncryptedQuestionStoreTest",
        "ModelTests.HardBoardTest",
        "ModelTests.HardMovementTest",
        "ModelTests.MovePreviewTest",
        "ModelTests.QuestionBankFactoryTest",
        "ModelTests.QuestionRepositoryAuthorizationTest",
        "ModelTests.QuestionValidatorTest",
        "Tests.HardUltraBoostAndTurnTest",
        "Tests.TurnManagerJUnitTest",
        "View.ColorblindAccessibilityTest",
        "View.EnvironmentSelectorTest",
        "View.HowToPlayTest",
        "View.MovePreviewInteractionTest",
        "View.PandaCustomizationTest",
        "View.QuestionSubmissionTest",
        "View.ReducedMotionTest",
        "View.SidebarLayoutTest",
        "View.TextSizeAccessibilityTest"
    };

    private AllTestsRunner() {
    }

    public static void main(String[] args) throws InterruptedException {
        String java = Path.of(System.getProperty("java.home"), "bin",
                System.getProperty("os.name").startsWith("Windows")
                        ? "java.exe" : "java").toString();
        String classpath = System.getProperty("java.class.path");

        List<String> passed = new ArrayList<>();
        List<String> failed = new ArrayList<>();
        List<String> skipped = new ArrayList<>();

        System.out.println("=== PANDA AUTOMATED TEST SUITE ===");
        System.out.println("Working directory: " + Path.of("").toAbsolutePath());

        System.out.println("\n=== REGRESSION TESTS ===");
        runGroup(REGRESSION_TESTS, false, java, classpath, passed, failed);

        System.out.println("\n=== ADDITIONAL AUTOMATED TESTS ===");
        runGroup(ADDITIONAL_TESTS, false, java, classpath, passed, failed);

        System.out.println("\n=== JUNIT TESTS ===");
        runGroup(JUNIT_TESTS, true, java, classpath, passed, failed);

        System.out.println("\n=== EXCEL IMPORT TESTS ===");
        if (Files.isRegularFile(Path.of("..", "question_Panda.xlsx"))) {
            runGroup(EXCEL_TESTS, false, java, classpath, passed, failed);
        } else {
            for (String test : EXCEL_TESTS) {
                skip(test, "Original Excel file not found", skipped);
            }
        }

        System.out.println("\n=== REAL QUESTION BANK CHECK ===");
        String bankCheck = "Tools.QuestionBankFactoryCheck";
        if (Files.isRegularFile(Path.of("local-config", "questions.key"))) {
            runTest(bankCheck, false, java, classpath, passed, failed);
        } else {
            skip(bankCheck, "Local encryption key not available", skipped);
        }

        int executed = passed.size() + failed.size();
        System.out.println("\n=== FINAL TEST SUMMARY ===");
        System.out.println("Passed: " + passed.size() + "/" + executed);
        System.out.println("Failed: " + failed.size());
        System.out.println("Skipped: " + skipped.size());
        System.out.println("Total selected: " + (executed + skipped.size()));

        if (!failed.isEmpty()) {
            System.out.println("\nFailed checks:");
            failed.forEach(System.out::println);
        }

        if (!skipped.isEmpty()) {
            System.out.println("\nSkipped checks:");
            skipped.forEach(System.out::println);
        }

        if (!failed.isEmpty()) {
            throw new AssertionError("Some test classes failed.");
        }

        if (skipped.isEmpty()) {
            System.out.println("ALL SELECTED TEST CLASSES PASSED");
        } else {
            System.out.println("ALL EXECUTED TEST CLASSES PASSED (SOME SKIPPED)");
        }
    }

    private static void runGroup(String[] tests, boolean junit,
            String java, String classpath, List<String> passed,
            List<String> failed) throws InterruptedException {
        for (String test : tests) {
            runTest(test, junit, java, classpath, passed, failed);
        }
    }

    private static void runTest(String test, boolean junit, String java,
            String classpath, List<String> passed, List<String> failed)
            throws InterruptedException {

        System.out.println("\n=== RUNNING: " + test + " ===");

        List<String> command = new ArrayList<>(List.of(
                java, "-ea", "-cp", classpath));

        if (junit) {
            command.add("org.junit.runner.JUnitCore");
        }
        command.add(test);

        // Close the game-end dialogs automatically.
        if (test.equals("Tests.GameEndDialogSmokeTest")) {
            command.add("--auto");
        }

        Process process;
        try {
            process = new ProcessBuilder(command).inheritIO().start();
        } catch (IOException e) {
            failed.add(test + " (could not start: " + e.getMessage() + ")");
            return;
        }

        try {
            if (!process.waitFor(TIMEOUT_SECONDS, TimeUnit.SECONDS)) {
                stopProcess(process);
                failed.add(test + " (timeout)");
            } else if (process.exitValue() != 0) {
                failed.add(test + " (exit code " + process.exitValue() + ")");
            } else {
                passed.add(test);
                System.out.println("PASSED: " + test);
            }
        } catch (InterruptedException e) {
            stopProcess(process);
            throw e;
        }
    }

    // Stop a stuck test and its child processes before continuing.
    private static void stopProcess(Process process) throws InterruptedException {
        process.descendants().forEach(ProcessHandle::destroyForcibly);
        process.destroyForcibly();
        process.waitFor();
    }

    private static void skip(String test, String reason, List<String> skipped) {
        String message = test + " (" + reason + ")";
        skipped.add(message);
        System.out.println("SKIPPED: " + message);
    }
}
