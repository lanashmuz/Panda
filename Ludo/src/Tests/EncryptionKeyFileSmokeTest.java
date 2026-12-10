
package Tests;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.FileAlreadyExistsException;
import java.util.Arrays;

import javax.crypto.SecretKey;

import Model.EncryptionKeyFile;
import Model.EncryptionService;

public class EncryptionKeyFileSmokeTest {

    public static void main(String[] args) throws Exception {

        // Create an isolated temporary directory for testing.
        Path directory = Files.createTempDirectory("panda-key-test");
        Path keyPath = directory.resolve("questions.key");

        try {

            // Create and save a new encryption key.
            SecretKey originalKey =
                    EncryptionKeyFile.createKey(keyPath);

            if (!Files.exists(keyPath)
                    || Files.size(keyPath) != 32) {
                throw new AssertionError("Key creation failed.");
            }

            System.out.println("PASS: Key file created");

            // Load the saved key.
            SecretKey loadedKey =
                    EncryptionKeyFile.loadKey(keyPath);

            if (!Arrays.equals(
                    originalKey.getEncoded(),
                    loadedKey.getEncoded())) {

                throw new AssertionError("Loaded key is different.");
            }

            System.out.println("PASS: Key loaded correctly");

            // Verify that the loaded key can decrypt existing data.
            String original = "Panda question bank";

            byte[] encrypted =
                    EncryptionService.encrypt(original, originalKey);

            String decrypted =
                    EncryptionService.decrypt(encrypted, loadedKey);

            if (!original.equals(decrypted)) {
                throw new AssertionError("Decryption failed.");
            }

            System.out.println("PASS: Loaded key can decrypt data");

            // Verify that an existing key cannot be overwritten.
            try {

                EncryptionKeyFile.createKey(keyPath);

                throw new AssertionError("Existing key was overwritten.");

            } catch (FileAlreadyExistsException e) {

                System.out.println("PASS: Existing key protected");
            }

            if (!Arrays.equals(
                    originalKey.getEncoded(),
                    EncryptionKeyFile.loadKey(keyPath).getEncoded())) {

                throw new AssertionError("Original key was changed.");
            }

            System.out.println("All key file checks passed.");

        } finally {

            // Remove temporary test files.
            Files.deleteIfExists(keyPath);
            Files.deleteIfExists(directory);
        }
    }
}
