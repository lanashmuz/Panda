
package ModelTests;

import static org.junit.Assert.*;

import java.io.ByteArrayInputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import javax.crypto.SecretKey;

import org.junit.Before;
import org.junit.BeforeClass;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import Model.AdminAuthenticationService;
import Model.EncryptedQuestionRepository;
import Model.EncryptedQuestionStore;
import Model.EncryptionService;
import Model.JsonQuestionAdapter;
import Model.Question;

public class QuestionRepositoryAuthorizationTest {

    private static final String TEST_USERNAME = "testAdmin";
    private static final String TEST_PASSWORD = "TestPassword123";

    private static final byte[] TEST_SALT = new byte[16];
    private static byte[] testPasswordHash;

    @Rule
    public TemporaryFolder folder = new TemporaryFolder();

    private AdminAuthenticationService authentication;
    private EncryptedQuestionRepository repository;
    private EncryptedQuestionStore store;
    private Path activePath;

    @BeforeClass
    public static void prepareAuthentication() {

        testPasswordHash =
                AdminAuthenticationService.hashPassword(
                        TEST_PASSWORD.toCharArray(),
                        TEST_SALT);
    }

    @Before
    public void setUp() throws Exception {

        authentication = new AdminAuthenticationService(
                TEST_USERNAME,
                TEST_SALT,
                testPasswordHash);

        activePath = folder.getRoot().toPath()
                .resolve("questions.enc");

        SecretKey key = EncryptionService.generateKey();

        store = new EncryptedQuestionStore(activePath, key);

        List<Question> questions = new ArrayList<>();

        for (int i = 1; i <= 31; i++) {

            String difficulty;

            if (i <= 11) {
                difficulty = "Easy";
            } else if (i <= 21) {
                difficulty = "Medium";
            } else {
                difficulty = "Hard";
            }

            String id = String.format("Q%03d", i);

            questions.add(createQuestion(
                    id,
                    "Sample question " + id,
                    difficulty));
        }

        String json = JsonQuestionAdapter.toJson(questions);

        byte[] seed = EncryptionService.encrypt(json, key);

        repository = new EncryptedQuestionRepository(
                store,
                new ByteArrayInputStream(seed),
                authentication);
    }

    private Question createQuestion(
            String id, String text, String difficulty) {

        return new Question(
                id,
                text,
                List.of("A", "B", "C", "D"),
                0,
                "Sample explanation",
                difficulty,
                "Testing",
                "Course material");
    }

    private void loginAsAdmin() {

        assertTrue(authentication.login(
                TEST_USERNAME,
                TEST_PASSWORD.toCharArray()));
    }

    // AUTH-REP-01: Reject unauthorized access to all questions.
    @Test
    public void testUnauthorizedGetAllQuestions() {

        assertThrows(SecurityException.class,
                () -> repository.getAllQuestions());
    }

    // AUTH-REP-02: Reject unauthorized question lookup.
    @Test
    public void testUnauthorizedGetQuestionById() {

        assertThrows(SecurityException.class,
                () -> repository.getQuestionById("Q001"));
    }

    // AUTH-REP-03: Reject unauthorized question creation.
    @Test
    public void testUnauthorizedAddQuestion() {

        Question question = createQuestion(
                "Q032", "New question", "Easy");

        assertThrows(SecurityException.class,
                () -> repository.addQuestion(question));
    }

    // AUTH-REP-04: Reject unauthorized question updates.
    @Test
    public void testUnauthorizedUpdateQuestion() {

        Question question = createQuestion(
                "Q001", "Updated question", "Easy");

        assertThrows(SecurityException.class,
                () -> repository.updateQuestion(question));
    }

    // AUTH-REP-05: Reject unauthorized question deletion.
    @Test
    public void testUnauthorizedDeleteQuestion() {

        assertThrows(SecurityException.class,
                () -> repository.deleteQuestion("Q001"));
    }

    // AUTH-REP-06: Allow gameplay without administrator login.
    @Test
    public void testGameplayWithoutAuthentication() {

        assertFalse(authentication.isAuthenticated());

        assertEquals(11,
                repository.getQuestionsByDifficulty("Easy").size());

        assertEquals(10,
                repository.getQuestionsByDifficulty("Medium").size());

        assertEquals(10,
                repository.getQuestionsByDifficulty("Hard").size());
    }

    // AUTH-REP-07: Reject management operations after logout.
    @Test
    public void testAuthorizationAfterLogout() {

        loginAsAdmin();

        assertEquals(31, repository.getAllQuestions().size());

        authentication.logout();

        Question question = createQuestion(
                "Q032", "New question", "Easy");

        assertThrows(SecurityException.class,
                () -> repository.addQuestion(question));
    }

    // AUTH-REP-08: Reject management without an authentication service.
    @Test
    public void testRepositoryWithoutAuthenticationService()
            throws Exception {

        EncryptedQuestionRepository unprotectedRepository =
                new EncryptedQuestionRepository(store, null);

        assertThrows(SecurityException.class,
                () -> unprotectedRepository.getAllQuestions());

        assertThrows(SecurityException.class,
                () -> unprotectedRepository.getQuestionById("Q001"));

        assertThrows(SecurityException.class,
                () -> unprotectedRepository.addQuestion(
                        createQuestion("Q032", "New question", "Easy")));

        assertThrows(SecurityException.class,
                () -> unprotectedRepository.updateQuestion(
                        createQuestion("Q001", "Updated question", "Easy")));

        assertThrows(SecurityException.class,
                () -> unprotectedRepository.deleteQuestion("Q001"));

        assertEquals(11,
                unprotectedRepository
                        .getQuestionsByDifficulty("Easy").size());
    }

    // AUTH-REP-09: Preserve data after an unauthorized operation.
    @Test
    public void testUnauthorizedOperationDoesNotChangeData()
            throws Exception {

        byte[] originalData = Files.readAllBytes(activePath);

        Question question = createQuestion(
                "Q032", "Unauthorized question", "Easy");

        assertThrows(SecurityException.class,
                () -> repository.addQuestion(question));

        assertArrayEquals(
                originalData,
                Files.readAllBytes(activePath));

        loginAsAdmin();

        assertEquals(31, repository.getAllQuestions().size());

        assertFalse(
                repository.getQuestionById("Q032").isPresent());
    }

    // AUTH-REP-10: Allow question management after login.
    @Test
    public void testAuthorizedQuestionManagement()
            throws Exception {

        loginAsAdmin();

        Question question = createQuestion(
                "Q032", "New question", "Easy");

        repository.addQuestion(question);

        assertTrue(
                repository.getQuestionById("Q032").isPresent());

        Question updated = createQuestion(
                "Q032", "Updated question", "Medium");

        repository.updateQuestion(updated);

        assertEquals(
                "Updated question",
                repository.getQuestionById("Q032")
                        .get().getQuestionText());

        repository.deleteQuestion("Q032");

        assertFalse(
                repository.getQuestionById("Q032").isPresent());

        assertEquals(31, repository.getAllQuestions().size());
    }
}
