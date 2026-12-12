
package Tools;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.List;

import javax.crypto.SecretKey;

import Model.Question;
import Model.ExcelQuestionAdapter;
import Model.JsonQuestionAdapter;
import Model.EncryptionService;
import Model.EncryptionKeyFile;

// Development tool for creating the encrypted question bank.
public class QuestionBankInitializer {

    private static final Path KEY_PATH =
            Path.of("local-config", "questions.key");

    private static final Path SEED_PATH =
            Path.of("src", "questions_seed.enc");

    private static final Path ACTIVE_PATH =
            Path.of("data", "questions.enc");

    public static void main(String[] args) throws Exception {

        // Verify that the tool is running from the project directory.
        if (!Files.isDirectory(Path.of("src"))
                || !Files.isRegularFile(Path.of(".classpath"))) {
            throw new IllegalStateException(
                    "Run this tool from the Ludo project directory.");
        }

        // Prevent accidental replacement of existing question banks.
        if (Files.exists(SEED_PATH) || Files.exists(ACTIVE_PATH)) {
            throw new IllegalStateException(
                    "A question bank already exists.");
        }

        // Load the original questions from Excel.
        List<Question> questions = new ArrayList<>();

        try (InputStream input = QuestionBankInitializer.class
                .getResourceAsStream("/question_Panda.xlsx")) {

            if (input == null) {
                throw new IllegalStateException(
                        "Original Excel question bank not found.");
            }

            ExcelQuestionAdapter adapter =
                    new ExcelQuestionAdapter(input);

            questions.addAll(
                    adapter.getQuestionsByDifficulty("Easy"));

            questions.addAll(
                    adapter.getQuestionsByDifficulty("Medium"));

            questions.addAll(
                    adapter.getQuestionsByDifficulty("Hard"));
        }

        if (questions.size() < 30) {
            throw new IllegalStateException(
                    "Insufficient number of questions.");
        }

        System.out.println("Questions loaded: " + questions.size());

        // Convert the questions to JSON in memory.
        String json = JsonQuestionAdapter.toJson(questions);

        // Load an existing key or create a new one.
        SecretKey key;

        if (Files.exists(KEY_PATH)) {

            key = EncryptionKeyFile.loadKey(KEY_PATH);

            System.out.println("Existing encryption key loaded.");

        } else {

            key = EncryptionKeyFile.createKey(KEY_PATH);

            System.out.println("Encryption key created.");
        }

        // Encrypt the JSON question bank.
        byte[] encryptedData =
                EncryptionService.encrypt(json, key);

        // Verify the encrypted data before saving.
        String decrypted =
                EncryptionService.decrypt(encryptedData, key);

        if (!json.equals(decrypted)) {
            throw new IllegalStateException(
                    "Encryption verification failed.");
        }

        // Save the encrypted seed without overwriting existing files.
        Files.write(
                SEED_PATH,
                encryptedData,
                StandardOpenOption.CREATE_NEW,
                StandardOpenOption.WRITE
        );

        System.out.println("PASS: Encryption verified");
        System.out.println("PASS: Encrypted seed created");
        System.out.println("Question bank initialization completed.");
    }
}
