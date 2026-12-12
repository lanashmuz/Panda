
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
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.nio.channels.OverlappingFileLockException;
import java.nio.file.StandardOpenOption;

// Manages persistent storage of the encrypted question bank.
public class EncryptedQuestionStore {
	
	private static final Object JVM_LOCK = new Object();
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

 // Loads and validates the bank while holding an exclusive lock.
    List<Question> loadOrInitialize(
            InputStream seed,
            Consumer<List<Question>> validator)
            throws IOException, GeneralSecurityException {

        synchronized (JVM_LOCK) {

            try (FileChannel channel = openLockChannel();
                    FileLock lock = acquireLock(channel)) {

                if (!Files.notExists(activePath)) {

                    List<Question> questions =
                            decode(Files.readAllBytes(activePath));

                    validator.accept(questions);

                    return questions;
                }

                if (seed == null) {
                    throw new IOException(
                            "Question bank seed not found.");
                }

                byte[] encryptedSeed = seed.readAllBytes();

                List<Question> questions = decode(encryptedSeed);

                validator.accept(questions);

                writeEncryptedFile(encryptedSeed, false);

                return questions;
            }
        }
    }

 // Saves only if the stored bank matches the expected snapshot.
    public void save(
            List<Question> expectedQuestions,
            List<Question> updatedQuestions)
            throws IOException, GeneralSecurityException {

        synchronized (JVM_LOCK) {

            try (FileChannel channel = openLockChannel();
                    FileLock lock = acquireLock(channel)) {

                // Verify the current encrypted bank.
                List<Question> current =
                        decode(Files.readAllBytes(activePath));

                // Prevent overwriting changes made by another instance.
                if (!JsonQuestionAdapter.toJson(current).equals(
                        JsonQuestionAdapter.toJson(expectedQuestions))) {

                    throw new IOException(
                            "Question bank changed in another instance. "
                            + "Restart the application and try again.");
                }

                String json = JsonQuestionAdapter.toJson(
                        List.copyOf(updatedQuestions));

                new JsonQuestionAdapter(json);

                byte[] encryptedData =
                        EncryptionService.encrypt(json, key);

                writeEncryptedFile(encryptedData, true);
            }
        }
    }
    
 // Opens a separate file used for database locking.
    private FileChannel openLockChannel() throws IOException {

        Files.createDirectories(activePath.getParent());

        Path lockPath = activePath.resolveSibling(
                activePath.getFileName().toString() + ".lock");

        return FileChannel.open(
                lockPath,
                StandardOpenOption.CREATE,
                StandardOpenOption.WRITE);
    }

    // Attempts to acquire an exclusive database lock.
    private FileLock acquireLock(FileChannel channel)
            throws IOException {

        try {

            FileLock lock = channel.tryLock();

            if (lock == null) {
                throw new IOException(
                        "Question bank is busy. Try again.");
            }

            return lock;

        } catch (OverlappingFileLockException e) {

            throw new IOException(
                    "Question bank is busy. Try again.", e);
        }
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
