
package ModelTests;

import static org.junit.Assert.*;

import org.junit.Before;
import org.junit.BeforeClass;
import org.junit.Test;

import Model.AdminAuthenticationService;

/**
 * Unit tests for administrator authentication
 * and session management.
 */
public class AdminAuthenticationServiceTest {

    // Test credentials - not real administrator credentials.
    private static final String USERNAME = "testAdmin";
    private static final String PASSWORD = "TestPassword123";
    private static final byte[] SALT = new byte[16];

    private static byte[] passwordHash;
    private AdminAuthenticationService service;

    // Initialize shared test data once.
    @BeforeClass
    public static void initializeHash() {
        passwordHash = AdminAuthenticationService.hashPassword(
                PASSWORD.toCharArray(), SALT);
    }

    // Create a fresh fixture before each test.
    @Before
    public void setUp() {
        service = new AdminAuthenticationService(
                USERNAME, SALT, passwordHash);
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
        assertTrue(service.login(USERNAME, PASSWORD.toCharArray()));
        service.logout();

        assertFalse("Logout should revoke authentication",
                service.isAuthenticated());
    }

    // UT-AUTH-11
    @Test(expected = SecurityException.class)
    public void testUnauthorizedAccess() {
        service.requireAuthenticated();
    }

    // UT-AUTH-12
    @Test
    public void testAuthorizedAccess() {
        assertTrue(service.login(USERNAME, PASSWORD.toCharArray()));
        service.requireAuthenticated();
    }

    // UT-AUTH-13
    @Test
    public void testFailedLoginRevokesAuthentication() {
        assertTrue(service.login(USERNAME, PASSWORD.toCharArray()));

        service.login(USERNAME, "wrongPassword".toCharArray());

        assertFalse("Failed login should revoke authentication",
                service.isAuthenticated());
    }

    // UT-AUTH-14
    @Test(expected = SecurityException.class)
    public void testAccessAfterLogout() {
        assertTrue(service.login(USERNAME, PASSWORD.toCharArray()));
        service.logout();

        service.requireAuthenticated();
    }
}
