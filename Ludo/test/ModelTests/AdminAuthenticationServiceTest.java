package ModelTests;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import java.util.HexFormat;

import org.junit.Before;
import org.junit.Test;

import Model.AdminAuthenticationService;

/** Unit tests for administrator authentication and session management. */
public class AdminAuthenticationServiceTest {

    // Synthetic test credentials, not the application's actual credentials.
    private static final String USERNAME = "testAdmin";
    private static final String PASSWORD = "TestPassword123";
    private static final byte[] SALT = new byte[16];

    // Independent PBKDF2-HMAC-SHA256 test vector
    // (600,000 iterations, 256 bits).
    private static final byte[] EXPECTED_HASH = HexFormat.of().parseHex(
            "b25f008322c834d7c0d50f4f849bf6b21f2794e802f7b3b8a8d72c141a346130");

    private AdminAuthenticationService service;

    @Before
    public void setUp() {
        service = new AdminAuthenticationService(
                USERNAME, SALT, EXPECTED_HASH);
    }

    private void loginAsAdmin() {
        service.login(USERNAME, PASSWORD.toCharArray());
        service.requireAuthenticated();
    }

    // UT-AUTH-01
    @Test
    public void testInitialAuthenticationState() {
        assertFalse("Administrator should not be authenticated initially",
                service.isAuthenticated());
    }

    // UT-AUTH-02
    @Test
    public void testValidCredentials() {
        assertTrue("Valid credentials should be accepted",
                service.login(USERNAME, PASSWORD.toCharArray()));
    }

    // UT-AUTH-03
    @Test
    public void testSuccessfulLoginUpdatesState() {
        service.login(USERNAME, PASSWORD.toCharArray());

        assertTrue("Administrator should be authenticated",
                service.isAuthenticated());
    }

    // UT-AUTH-04
    @Test
    public void testInvalidPassword() {
        assertFalse("Invalid password should be rejected",
                service.login(USERNAME, "wrongPassword".toCharArray()));
    }

    // UT-AUTH-05
    @Test
    public void testInvalidUsername() {
        assertFalse("Invalid username should be rejected",
                service.login("wrongUser", PASSWORD.toCharArray()));
    }

    // UT-AUTH-06
    @Test
    public void testNullUsername() {
        assertFalse("Null username should be rejected",
                service.login(null, PASSWORD.toCharArray()));
    }

    // UT-AUTH-07
    @Test
    public void testNullPassword() {
        assertFalse("Null password should be rejected",
                service.login(USERNAME, null));
    }

    // UT-AUTH-08
    @Test
    public void testEmptyPassword() {
        assertFalse("Empty password should be rejected",
                service.login(USERNAME, new char[0]));
    }

    // UT-AUTH-09
    @Test
    public void testEmptyUsername() {
        assertFalse("Empty username should be rejected",
                service.login("", PASSWORD.toCharArray()));
    }

    // UT-AUTH-10
    @Test
    public void testLogout() {
        loginAsAdmin();
        service.logout();

        assertFalse("Logout should revoke authentication",
                service.isAuthenticated());
    }

    // UT-AUTH-11
    @Test
    public void testUnauthorizedAccess() {
        assertThrows(SecurityException.class,
                service::requireAuthenticated);
    }

    // UT-AUTH-12
    @Test
    public void testAuthorizedAccess() {
        assertTrue("Login is required for this scenario",
                service.login(USERNAME, PASSWORD.toCharArray()));

        // The test fails if this call unexpectedly throws
        // a SecurityException.
        service.requireAuthenticated();
    }

    // UT-AUTH-13
    @Test
    public void testFailedLoginRevokesAuthentication() {
        loginAsAdmin();
        service.login(USERNAME, "wrongPassword".toCharArray());

        assertFalse("Failed login should revoke authentication",
                service.isAuthenticated());
    }

    // UT-AUTH-14
    @Test
    public void testAccessAfterLogout() {
        loginAsAdmin();
        service.logout();

        assertThrows(SecurityException.class,
                service::requireAuthenticated);
    }

    // UT-AUTH-15: Reject a blank username in the authentication configuration.
    @Test
    public void testRejectsBlankConfiguredUsername() {
        assertThrows(IllegalArgumentException.class,
                () -> new AdminAuthenticationService(
                        " ", SALT, EXPECTED_HASH));
    }

    // UT-AUTH-16: A 15-byte salt is immediately below the accepted minimum.
    @Test
    public void testRejectsShortSalt() {
        assertThrows(IllegalArgumentException.class,
                () -> new AdminAuthenticationService(
                        USERNAME, new byte[15], EXPECTED_HASH));
    }

    // UT-AUTH-17: A 31-byte hash violates the required 32-byte length.
    @Test
    public void testRejectsIncorrectHashLength() {
        assertThrows(IllegalArgumentException.class,
                () -> new AdminAuthenticationService(
                        USERNAME, SALT, new byte[31]));
    }

    // UT-AUTH-18: Verify the exact derived hash against an independent test vector.
    @Test
    public void testPasswordHashMatchesKnownVector() {
        byte[] actualHash = AdminAuthenticationService.hashPassword(
                PASSWORD.toCharArray(), SALT);

        assertArrayEquals("Derived password hash must match the expected bytes",
                EXPECTED_HASH, actualHash);
    }
}