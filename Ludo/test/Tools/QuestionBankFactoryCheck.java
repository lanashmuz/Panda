package Tools;

import java.nio.file.Files;
import java.nio.file.Path;

import Model.EncryptedQuestionRepository;
import Model.QuestionBankFactory;

public class QuestionBankFactoryCheck {

    public static void main(String[] args) throws Exception {

        Path originalKey = Path.of(
                "local-config", "questions.key")
                .toAbsolutePath();

        Path testDirectory =
                Files.createTempDirectory("question-bank-check-");

        Path configDirectory =
                testDirectory.resolve("local-config");

        Path testKey =
                configDirectory.resolve("questions.key");

        Path activePath =
                testDirectory.resolve("data")
                        .resolve("questions.enc");

        try {

            // Prepare an isolated application directory.
            Files.createDirectories(configDirectory);
            Files.copy(originalKey, testKey);

            // Initialize the repository using the real seed.
            EncryptedQuestionRepository repository =
                    QuestionBankFactory.create(testDirectory);

            verify(Files.exists(activePath),
                    "Active question bank created");

            verify(repository.getAllQuestions().size() == 30,
                    "Total questions: 30");

            verify(repository.getQuestionsByDifficulty("Easy")
                    .size() == 10,
                    "Easy questions: 10");

            verify(repository.getQuestionsByDifficulty("Medium")
                    .size() == 10,
                    "Medium questions: 10");

            verify(repository.getQuestionsByDifficulty("Hard")
                    .size() == 10,
                    "Hard questions: 10");

            // Verify that the existing bank can be reopened.
            EncryptedQuestionRepository reopened =
                    QuestionBankFactory.create(testDirectory);

            verify(reopened.getAllQuestions().size() == 30,
                    "Existing question bank reopened successfully");

            System.out.println(
                    "All question bank initialization checks passed.");

        } finally {

            // Remove temporary files, including the copied key.
            Files.deleteIfExists(activePath);
            Files.deleteIfExists(testDirectory.resolve("data"));
            Files.deleteIfExists(testKey);
            Files.deleteIfExists(configDirectory);
            Files.deleteIfExists(testDirectory);
        }
    }

    private static void verify(
            boolean condition, String description) {

        if (!condition) {
            throw new AssertionError("FAIL: " + description);
        }

        System.out.println("PASS: " + description);
    }
}