package Tools;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import javax.crypto.SecretKey;

import Model.Question;
import Model.ExcelQuestionAdapter;
import Model.JsonQuestionAdapter;
import Model.EncryptionService;
import Model.EncryptionKeyFile;
import Model.QuestionValidator;

// Development tool for preparing an encrypted seed candidate.
public class QuestionBankInitializer {

    public static void main(String[] args) throws Exception {

        // Verify the project working directory.
        if (!Files.isDirectory(Path.of("src"))
                || !Files.isRegularFile(Path.of(".classpath"))) {
            throw new IllegalStateException(
                    "Run this tool from the Ludo project directory.");
        }

        int expectedTotal = args.length == 0
                ? 30 : Integer.parseInt(args[0]);

        if (expectedTotal != 30 && expectedTotal != 40) {
            throw new IllegalArgumentException(
                    "Expected count must be 30 or 40.");
        }

        // Load all questions from the external Excel file.
        List<Question> questions;

        try (InputStream input = Files.newInputStream(
                Path.of("..", "question_Panda.xlsx"))) {

            questions = new ExcelQuestionAdapter(input)
                    .getAllQuestions();
        }

        // Validate each question and prevent duplicate IDs.
        Set<String> ids = new HashSet<>();

        for (Question question : questions) {

            QuestionValidator.validate(question);

            if (!ids.add(question.getQuestionId())) {
                throw new IllegalArgumentException(
                        "Duplicate question ID.");
            }
        }

        // Validate the expected bank size.
        if (questions.size() != expectedTotal) {
            throw new IllegalStateException(
                    "Incorrect question count.");
        }

        verifyDifficulty(questions, "Easy",
                expectedTotal == 30 ? 10 : 13);

        verifyDifficulty(questions, "Medium",
                expectedTotal == 30 ? 10 : 13);

        verifyDifficulty(questions, "Hard",
                expectedTotal == 30 ? 10 : 14);

        // Use only the existing encryption key.
        SecretKey key = EncryptionKeyFile.loadKey(
                Path.of("local-config", "questions.key"));

        // Ensure every existing seed question is preserved.
        String previousJson = EncryptionService.decrypt(
                Files.readAllBytes(
                        Path.of("src", "questions_seed.enc")),
                key);

        for (Question previous :
                new JsonQuestionAdapter(previousJson)
                        .getAllQuestions()) {

            boolean preserved = questions.stream()
                    .anyMatch(current ->
                            JsonQuestionAdapter.toJson(
                                    List.of(current)).equals(
                            JsonQuestionAdapter.toJson(
                                    List.of(previous))));

            if (!preserved) {
                throw new IllegalStateException(
                        "An existing question was changed or removed.");
            }
        }

        // Encrypt the validated question bank.
        String json = JsonQuestionAdapter.toJson(questions);

        byte[] encrypted =
                EncryptionService.encrypt(json, key);

        // Verify encryption and JSON conversion.
        String restored = JsonQuestionAdapter.toJson(
                new JsonQuestionAdapter(
                        EncryptionService.decrypt(encrypted, key))
                        .getAllQuestions());

        if (!json.equals(restored)) {
            throw new IllegalStateException(
                    "Seed verification failed.");
        }

        // Never overwrite the original seed or active database.
        Path candidate = Path.of("local-config",
                "questions_seed_" + expectedTotal + ".enc");

        Files.write(candidate, encrypted,
                StandardOpenOption.CREATE_NEW,
                StandardOpenOption.WRITE);

        System.out.println("PASS: " + expectedTotal
                + " questions validated");

        System.out.println(
                "PASS: Existing questions preserved");

        System.out.println(
                "PASS: Encryption and JSON round trip verified");

        System.out.println("Candidate created: " + candidate);
    }

    // Verifies the expected number of questions per difficulty.
    private static void verifyDifficulty(
            List<Question> questions,
            String difficulty,
            int expected) {

        long count = questions.stream()
                .filter(question -> question.getDifficulty()
                        .trim().equalsIgnoreCase(difficulty))
                .count();

        if (count != expected) {
            throw new IllegalStateException(
                    "Incorrect count for " + difficulty);
        }

        System.out.println(
                "PASS: " + difficulty + " - " + count);
    }
}