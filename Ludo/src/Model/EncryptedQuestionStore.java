
package Model;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.GeneralSecurityException;
import java.util.List;
import java.util.function.Consumer;
import javax.crypto.SecretKey;

// Manages persistent storage of the encrypted question bank.
public class EncryptedQuestionStore {

    private final Path activePath;
    private final SecretKey key;

    public EncryptedQuestionStore(Path activePath, SecretKey key) {

        this.activePath = activePath.toAbsolutePath().normalize();
        this.key = key;
    }

 // Loads the bank using the default storage-level validation.
    public List<Question> loadOrInitialize(InputStream seed)
            throws IOException, GeneralSecurityException {

        return loadOrInitialize(seed, questions -> {});
    }

    // Validates the loaded bank before creating the active file.
    List<Question> loadOrInitialize(
            InputStream seed,
            Consumer<List<Question>> validator)
            throws IOException, GeneralSecurityException {

        if (!Files.notExists(activePath)) {

            List<Question> questions =
                    decode(Files.readAllBytes(activePath));

            validator.accept(questions);

            return questions;
        }

        if (seed == null) {
            throw new IOException("Question bank seed not found.");
        }

        byte[] encryptedSeed = seed.readAllBytes();

        List<Question> questions = decode(encryptedSeed);

        validator.accept(questions);

        writeEncryptedFile(encryptedSeed, false);

        return questions;
    }

    // Saves updated questions in encrypted form.
    public void save(List<Question> questions)
            throws IOException, GeneralSecurityException {

        // Verify the existing bank before replacing it.
        decode(Files.readAllBytes(activePath));

        String json = JsonQuestionAdapter.toJson(
                List.copyOf(questions));

        // Validate the serialized question data.
        new JsonQuestionAdapter(json);

        byte[] encryptedData =
                EncryptionService.encrypt(json, key);

        writeEncryptedFile(encryptedData, true);
    }

    // Decrypts stored data and converts it into Question objects.
    private List<Question> decode(byte[] encryptedData)
            throws GeneralSecurityException {

        String json =
                EncryptionService.decrypt(encryptedData, key);

        JsonQuestionAdapter adapter =
                new JsonQuestionAdapter(json);

        return adapter.getAllQuestions();
    }

    // Writes encrypted data through a temporary file.
    private void writeEncryptedFile(
            byte[] encryptedData, boolean replaceExisting)
            throws IOException {

        Path directory = activePath.getParent();

        Files.createDirectories(directory);

        Path temporaryFile = Files.createTempFile(
                directory,
                activePath.getFileName().toString() + ".",
                ".tmp");

        try {

            Files.write(temporaryFile, encryptedData);

            if (replaceExisting) {

                Files.move(
                        temporaryFile,
                        activePath,
                        StandardCopyOption.ATOMIC_MOVE,
                        StandardCopyOption.REPLACE_EXISTING);

            } else {

                Files.move(temporaryFile, activePath);
            }

        } finally {

            Files.deleteIfExists(temporaryFile);
        }
    }
}
