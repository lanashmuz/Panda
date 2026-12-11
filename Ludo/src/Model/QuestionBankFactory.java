package Model;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Path;
import java.security.GeneralSecurityException;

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
}