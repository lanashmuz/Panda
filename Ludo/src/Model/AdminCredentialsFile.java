
package Model;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.Properties;

/**
 * Creates and loads administrator credential configuration.
 */
public final class AdminCredentialsFile {

    private AdminCredentialsFile() {
    }

    // Resolves the configuration path for Eclipse and JAR execution.
    public static Path getPath() throws IOException {

        try {
            Path location = Path.of(AdminCredentialsFile.class
                    .getProtectionDomain()
                    .getCodeSource()
                    .getLocation()
                    .toURI())
                    .toAbsolutePath()
                    .normalize();

            Path applicationDirectory = location.getParent();

            return applicationDirectory
                    .resolve("local-config")
                    .resolve("admin.properties");

        } catch (URISyntaxException e) {
            throw new IOException(
                    "Cannot resolve application directory.", e);
        }
    }

    // Creates the initial administrator configuration.
    public static void create(String username, char[] password)
            throws IOException {

        if (username == null || username.isBlank()) {
            throw new IllegalArgumentException(
                    "Username cannot be empty.");
        }

        if (password == null || password.length < 6) {
            throw new IllegalArgumentException(
                    "Password must contain at least 6 characters.");
        }

        byte[] salt = new byte[16];
        new SecureRandom().nextBytes(salt);

        byte[] hash = AdminAuthenticationService
                .hashPassword(password, salt);

        Properties properties = new Properties();

        properties.setProperty("username", username.trim());

        properties.setProperty("salt",
                Base64.getEncoder().encodeToString(salt));

        properties.setProperty("passwordHash",
                Base64.getEncoder().encodeToString(hash));

        Path path = getPath();

        Files.createDirectories(path.getParent());

        try (OutputStream output = Files.newOutputStream(
                path, StandardOpenOption.CREATE_NEW,
                StandardOpenOption.WRITE)) {

            properties.store(output,
                    "Administrator credentials");
        }
    }

    // Loads the administrator authentication service.
    public static AdminAuthenticationService load()
            throws IOException {

        Properties properties = new Properties();

        try (InputStream input = Files.newInputStream(getPath())) {
            properties.load(input);
        }

        try {
            String username = properties.getProperty("username");

            byte[] salt = Base64.getDecoder().decode(
                    properties.getProperty("salt", ""));

            byte[] hash = Base64.getDecoder().decode(
                    properties.getProperty("passwordHash", ""));

            return new AdminAuthenticationService(
                    username, salt, hash);

        } catch (IllegalArgumentException e) {
            throw new IOException(
                    "Invalid administrator configuration.", e);
        }
    }
}
