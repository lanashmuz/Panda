package Tools;

import java.nio.file.Files;
import java.nio.file.Path;

import Model.EncryptedQuestionRepository;
import Model.Question;
import Model.QuestionBankFactory;
import Model.QuestionService;
import Model.AdminAuthenticationService;

public class QuestionBankFactoryCheck {

    public static void main(String[] args) throws Exception {

        String username = "testAdmin";
        char[] password = "TestPassword123".toCharArray();

        byte[] salt = new byte[16];

        byte[] passwordHash =
                AdminAuthenticationService.hashPassword(password, salt);

        AdminAuthenticationService authentication =
                new AdminAuthenticationService(
                        username, salt, passwordHash);

        if (!authentication.login(username, password)) {
            throw new AssertionError(
                    "Test administrator login failed.");
        }

        Path originalKey = Path.of(
                "local-config", "questions.key").toAbsolutePath();

        Path testDirectory =
                Files.createTempDirectory("question-bank-check-");

        Path configDirectory =
                testDirectory.resolve("local-config");

        Path testKey =
                configDirectory.resolve("questions.key");

        Path activePath =
                testDirectory.resolve("data").resolve("questions.enc");

        try {

            // Prepare an isolated application directory.
            Files.createDirectories(configDirectory);
            Files.copy(originalKey, testKey);

            // Initialize the repository using the real seed.
            EncryptedQuestionRepository repository =
                    QuestionBankFactory.create(
                            testDirectory, authentication);

            verify(Files.exists(activePath),
                    "Active question bank created");

            verify(repository.getAllQuestions().size() == 40,
                    "Total questions: 40");

            verify(repository.getQuestionsByDifficulty("Easy").size() == 13,
                    "Easy questions: 13");

            verify(repository.getQuestionsByDifficulty("Medium").size() == 14,
                    "Medium questions: 14");

            verify(repository.getQuestionsByDifficulty("Hard").size() == 13,
                    "Hard questions: 13");

            // Verify question selection and scoring using
            // the encrypted repository.
            QuestionService service = new QuestionService(repository);

            String[] difficulties = { "Easy", "Medium", "Hard" };

            for (int i = 0; i < difficulties.length; i++) {

                String difficulty = difficulties[i];
                int expectedSteps = i + 1;

                for (int j = 0; j < 30; j++) {

                    Question selected =
                            service.getRandomQuestion(difficulty);

                    if (!selected.getDifficulty()
                            .equalsIgnoreCase(difficulty)
                            || !repository
                                    .getQuestionsByDifficulty(difficulty)
                                    .contains(selected)) {

                        throw new AssertionError(
                                "Incorrect question selection.");
                    }

                    int correctIndex =
                            selected.getCorrectAnswerIndex();

                    int wrongIndex = (correctIndex + 1) % 4;

                    if (service.calculateMovementSteps(
                            selected, correctIndex) != expectedSteps
                            || service.calculateMovementSteps(
                                    selected, wrongIndex) != -expectedSteps) {

                        throw new AssertionError(
                                "Incorrect movement calculation.");
                    }
                }

                System.out.println(
                        "PASS: Question selection and scoring - "
                                + difficulty);
            }

            // Verify that the existing bank can be reopened.
            EncryptedQuestionRepository reopened =
                    QuestionBankFactory.create(
                            testDirectory, authentication);

            verify(reopened.getAllQuestions().size() == 40,
                    "Existing question bank reopened successfully");

            System.out.println(
                    "All question bank initialization checks passed.");

        } finally {

            // Remove temporary files, including the copied key.
            Files.deleteIfExists(activePath);

            Files.deleteIfExists(
                    activePath.resolveSibling("questions.enc.lock"));

            Files.deleteIfExists(testDirectory.resolve("data"));
            Files.deleteIfExists(testKey);
            Files.deleteIfExists(configDirectory);
            Files.deleteIfExists(testDirectory);
        }
    }

    private static void verify(boolean condition, String description) {

        if (!condition) {
            throw new AssertionError("FAIL: " + description);
        }

        System.out.println("PASS: " + description);
    }
}