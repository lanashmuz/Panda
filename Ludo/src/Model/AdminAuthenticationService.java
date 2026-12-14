
package Model;

import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.Arrays;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

// Manages administrator authentication and session state.
public final class AdminAuthenticationService {

    private static final int ITERATIONS = 600_000;
    private static final int KEY_LENGTH = 256;
    private static final String ALGORITHM = "PBKDF2WithHmacSHA256";

    private final String adminUsername;
    private final byte[] salt;
    private final byte[] passwordHash;

    private boolean authenticated;

    public AdminAuthenticationService(String adminUsername,
            byte[] salt, byte[] passwordHash) {

        if (adminUsername == null || adminUsername.isBlank()) {
            throw new IllegalArgumentException("Invalid admin username.");
        }

        if (salt == null || salt.length < 16) {
            throw new IllegalArgumentException("Invalid salt.");
        }

        if (passwordHash == null || passwordHash.length != 32) {
            throw new IllegalArgumentException("Invalid password hash.");
        }

        this.adminUsername = adminUsername;
        this.salt = salt.clone();
        this.passwordHash = passwordHash.clone();
        this.authenticated = false;
    }

    // Authenticates the administrator using the supplied credentials.
    public boolean login(String username, char[] password) {

        authenticated = false;

        if (username == null || password == null
                || password.length == 0) {
            return false;
        }

        if (!adminUsername.equals(username)) {
            return false;
        }

        byte[] enteredHash = hashPassword(password, salt);

        try {
            authenticated = MessageDigest.isEqual(
                    passwordHash, enteredHash);

            return authenticated;

        } finally {
            Arrays.fill(enteredHash, (byte) 0);
        }
    }

    // Returns the current authentication state.
    public boolean isAuthenticated() {
        return authenticated;
    }

    // Revokes administrator access.
    public void logout() {
        authenticated = false;
    }

    // Prevents unauthorized administration operations.
    public void requireAuthenticated() {

        if (!authenticated) {
            throw new SecurityException(
                    "Administrator authentication is required.");
        }
    }

    // Derives a secure password hash using PBKDF2.
    public static byte[] hashPassword(char[] password, byte[] salt) {

        PBEKeySpec spec = new PBEKeySpec(
                password, salt, ITERATIONS, KEY_LENGTH);

        try {
            SecretKeyFactory factory =
                    SecretKeyFactory.getInstance(ALGORITHM);

            return factory.generateSecret(spec).getEncoded();

        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(
                    "Password verification failed.", e);

        } finally {
            spec.clearPassword();
        }
    }
}
