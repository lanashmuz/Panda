package Model;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.security.CodeSource;
import javax.crypto.SecretKey;

// Creates and initializes the encrypted question repository.
public final class QuestionBankFactory {

    private static final String SEED_RESOURCE =
            "/questions_seed.enc";

    private QuestionBankFactory() {
    }

    // Initializes the repository using the application directory.
    public static EncryptedQuestionRepository create(
            Path applicationDirectory)
            throws IOException, GeneralSecurityException {

        Path keyPath = applicationDirectory
                .resolve("local-config")
                .resolve("questions.key");

        Path activePath = applicationDirectory
                .resolve("data")
                .resolve("questions.enc");

        SecretKey key = EncryptionKeyFile.loadKey(keyPath);

        EncryptedQuestionStore store =
                new EncryptedQuestionStore(activePath, key);

        // Load the seed from the application resources.
        try (InputStream seed = QuestionBankFactory.class
                .getResourceAsStream(SEED_RESOURCE)) {

            return new EncryptedQuestionRepository(store, seed);
        }
    }
    
 // Resolves the application directory from the compiled code location.
    private static Path resolveApplicationDirectory() throws IOException {
        try {
            CodeSource source = QuestionBankFactory.class
                    .getProtectionDomain().getCodeSource();

            if (source == null || source.getLocation() == null) {
                throw new IOException(
                        "Application location is unavailable.");
            }

            Path location = Path.of(source.getLocation().toURI())
                    .toAbsolutePath().normalize();

            // When running from a JAR, use its parent directory.
            if (Files.isRegularFile(location)) {
                return location.getParent();
            }

            // Eclipse compiles the project into the bin directory.
            if (Files.isDirectory(location)
                    && location.getFileName() != null
                    && "bin".equals(location.getFileName().toString())) {
                return location.getParent();
            }

            throw new IOException("Unsupported application location.");

        } catch (URISyntaxException | IllegalArgumentException e) {
            throw new IOException(
                    "Cannot resolve application directory.", e);
        }
    }

    // Initializes the repository relative to the application location.
    public static EncryptedQuestionRepository create()
            throws IOException, GeneralSecurityException {

        return create(resolveApplicationDirectory());
    }
}