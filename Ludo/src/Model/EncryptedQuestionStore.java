
package Model;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.GeneralSecurityException;
import java.util.List;

import javax.crypto.SecretKey;

// Manages persistent storage of the encrypted question bank.
public class EncryptedQuestionStore {

    private final Path activePath;
    private final SecretKey key;

    public EncryptedQuestionStore(Path activePath, SecretKey key) {

        this.activePath = activePath.toAbsolutePath().normalize();
        this.key = key;
    }

    // Loads the active bank or initializes it from the seed.
    public List<Question> loadOrInitialize(InputStream seed)
            throws IOException, GeneralSecurityException {

        // Load the existing bank without overwriting it.
        if (!Files.notExists(activePath)) {
            return decode(Files.readAllBytes(activePath));
        }

        // A seed is required for first-time initialization.
        if (seed == null) {
            throw new IOException("Question bank seed not found.");
        }

        byte[] encryptedSeed = seed.readAllBytes();

        // Verify the seed before creating the active bank.
        List<Question> questions = decode(encryptedSeed);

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
