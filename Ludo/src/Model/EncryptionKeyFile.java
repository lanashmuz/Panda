
package Model;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.security.GeneralSecurityException;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

// Manages the external AES encryption key file.
public final class EncryptionKeyFile {

    private static final int KEY_LENGTH = 32;
    private static final String ALGORITHM = "AES";

    private EncryptionKeyFile() {
    }

    // Creates and saves a new key without overwriting an existing key.
    public static SecretKey createKey(Path path)
            throws IOException, GeneralSecurityException {

        Files.createDirectories(path.toAbsolutePath().getParent());

        SecretKey key = EncryptionService.generateKey();

        Files.write(
                path,
                key.getEncoded(),
                StandardOpenOption.CREATE_NEW,
                StandardOpenOption.WRITE
        );

        return key;
    }

    // Loads and validates an existing AES-256 key.
    public static SecretKey loadKey(Path path)
            throws IOException {

        byte[] keyBytes = Files.readAllBytes(path);

        if (keyBytes.length != KEY_LENGTH) {
            throw new IOException("Invalid encryption key length.");
        }

        return new SecretKeySpec(keyBytes, ALGORITHM);
    }
}
