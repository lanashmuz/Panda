
package Tests;

import java.util.Arrays;

import javax.crypto.AEADBadTagException;
import javax.crypto.SecretKey;

import Model.EncryptionService;

public class EncryptionServiceSmokeTest {

    public static void main(String[] args) throws Exception {

        String original = "Panda question bank";

        // Generate a random encryption key for testing.
        SecretKey key = EncryptionService.generateKey();

        // Test encryption and decryption.
        byte[] encrypted = EncryptionService.encrypt(original, key);

        String decrypted = EncryptionService.decrypt(encrypted, key);

        if (!original.equals(decrypted)) {
            throw new AssertionError("Decryption failed.");
        }

        System.out.println("PASS: Encryption and decryption");

        // Verify that repeated encryption produces different results.
        byte[] secondEncryption =
                EncryptionService.encrypt(original, key);

        if (Arrays.equals(encrypted, secondEncryption)) {
            throw new AssertionError("IV uniqueness test failed.");
        }

        System.out.println("PASS: Fresh IV for each encryption");

        // Verify that an incorrect key cannot decrypt the data.
        SecretKey wrongKey = EncryptionService.generateKey();

        try {
            EncryptionService.decrypt(encrypted, wrongKey);

            throw new AssertionError("Incorrect key was accepted.");

        } catch (AEADBadTagException e) {
            System.out.println("PASS: Incorrect key rejected");
        }

        // Verify that modified encrypted data is rejected.
        byte[] modified = encrypted.clone();
        modified[modified.length - 1] ^= 1;

        try {
            EncryptionService.decrypt(modified, key);

            throw new AssertionError("Modified data was accepted.");

        } catch (AEADBadTagException e) {
            System.out.println("PASS: Modified data rejected");
        }

        System.out.println("All encryption checks passed.");
    }
}
