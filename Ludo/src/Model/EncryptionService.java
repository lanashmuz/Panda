
package Model;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Arrays;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

// Provides AES-GCM encryption and decryption for question data.
public final class EncryptionService {

    private static final String ALGORITHM = "AES";
    private static final String TRANSFORMATION = "AES/GCM/NoPadding";

    private static final int KEY_SIZE = 256;
    private static final int IV_LENGTH = 12;
    private static final int TAG_LENGTH = 128;

    private static final SecureRandom secureRandom = new SecureRandom();

    private EncryptionService() {
    }

    // Generates a new random AES-256 encryption key.
    public static SecretKey generateKey()
            throws GeneralSecurityException {

        KeyGenerator generator = KeyGenerator.getInstance(ALGORITHM);
        generator.init(KEY_SIZE, secureRandom);

        return generator.generateKey();
    }

    // Encrypts text and stores the IV alongside the encrypted data.
    public static byte[] encrypt(String plaintext, SecretKey key)
            throws GeneralSecurityException {

        // Generate a fresh IV for each encryption operation.
        byte[] iv = new byte[IV_LENGTH];
        secureRandom.nextBytes(iv);

        Cipher cipher = Cipher.getInstance(TRANSFORMATION);

        GCMParameterSpec spec = new GCMParameterSpec(TAG_LENGTH, iv);

        cipher.init(Cipher.ENCRYPT_MODE, key, spec);

        byte[] encryptedData = cipher.doFinal(
                plaintext.getBytes(StandardCharsets.UTF_8));

        // Combine the IV and encrypted data into a single byte array.
        return ByteBuffer.allocate(iv.length + encryptedData.length)
                .put(iv)
                .put(encryptedData)
                .array();
    }

    // Decrypts data and verifies its integrity.
    public static String decrypt(byte[] encryptedData, SecretKey key)
            throws GeneralSecurityException {

        if (encryptedData == null
                || encryptedData.length < IV_LENGTH + TAG_LENGTH / 8) {
            throw new IllegalArgumentException("Invalid encrypted data.");
        }

        // Extract the IV and encrypted content.
        byte[] iv = Arrays.copyOfRange(
                encryptedData, 0, IV_LENGTH);

        byte[] ciphertext = Arrays.copyOfRange(
                encryptedData, IV_LENGTH, encryptedData.length);

        Cipher cipher = Cipher.getInstance(TRANSFORMATION);

        GCMParameterSpec spec = new GCMParameterSpec(TAG_LENGTH, iv);

        cipher.init(Cipher.DECRYPT_MODE, key, spec);

        byte[] decryptedData = cipher.doFinal(ciphertext);

        return new String(decryptedData, StandardCharsets.UTF_8);
    }
}
