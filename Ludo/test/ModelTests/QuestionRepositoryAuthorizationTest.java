package ModelTests;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;

import java.io.ByteArrayInputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Optional;

import javax.crypto.SecretKey;

import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import Model.AdminAuthenticationService;
import Model.EncryptedQuestionRepository;
import Model.EncryptedQuestionStore;
import Model.EncryptionService;
import Model.JsonQuestionAdapter;
import Model.Question;

/** Authorization tests using a fresh, temporary encrypted question bank. */
public class QuestionRepositoryAuthorizationTest {

    private static final String TEST_USERNAME = "testAdmin";
    private static final String TEST_PASSWORD = "TestPassword123";
    private static final byte[] TEST_SALT = new byte[16];

    private static final byte[] TEST_PASSWORD_HASH = HexFormat.of().parseHex(
            "b25f008322c834d7c0d50f4f849bf6b21f2794e802f7b3b8a8d72c141a346130");

    @Rule
    public TemporaryFolder folder = new TemporaryFolder();

    private AdminAuthenticationService authentication;
    private EncryptedQuestionRepository repository;
    private EncryptedQuestionStore store;
    private Path activePath;
    private List<String> initialQuestionIds;

    @Before
    public void setUp() throws Exception {

        authentication = new AdminAuthenticationService(
                TEST_USERNAME, TEST_SALT, TEST_PASSWORD_HASH);

        activePath = folder.getRoot().toPath().resolve("questions.enc");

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

            String id = String.format(java.util.Locale.ROOT, "Q%03d", i);

            questions.add(createQuestion(
                    id, "Sample question " + id, difficulty));
        }

        initialQuestionIds = questions.stream()
                .map(Question::getQuestionId)
                .toList();

        String json = JsonQuestionAdapter.toJson(questions);
        byte[] seed = EncryptionService.encrypt(json, key);

        repository = new EncryptedQuestionRepository(
                store,
                new ByteArrayInputStream(seed),
                authentication);
    }

    private Question createQuestion(String id, String text, String difficulty) {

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

        authentication.login(
                TEST_USERNAME,
                TEST_PASSWORD.toCharArray());

        authentication.requireAuthenticated();
    }

    private EncryptedQuestionRepository repositoryWithoutAuthentication()
            throws Exception {

        return new EncryptedQuestionRepository(store, null);
    }

    // AUTH-REP-01: Reject unauthorized access to all questions.
    @Test
    public void testUnauthorizedGetAllQuestions() {

        assertThrows(SecurityException.class,
                repository::getAllQuestions);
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

    // AUTH-REP-06: Gameplay can retrieve Easy questions without administrator login.
    @Test
    public void testEasyGameplayWithoutAuthentication() {

        assertEquals(11,
                repository.getQuestionsByDifficulty("Easy").size());
    }

    // AUTH-REP-07: Logout revokes question-management permissions.
    @Test
    public void testAuthorizationAfterLogout() {

        loginAsAdmin();
        authentication.logout();

        Question question = createQuestion(
                "Q032", "New question", "Easy");

        assertThrows(SecurityException.class,
                () -> repository.addQuestion(question));
    }

    // AUTH-REP-08: Reject listing questions without an authentication service.
    @Test
    public void testGetAllWithoutAuthenticationService()
            throws Exception {

        EncryptedQuestionRepository unsecured =
                repositoryWithoutAuthentication();

        assertThrows(SecurityException.class,
                unsecured::getAllQuestions);
    }

    // AUTH-REP-09: An unauthorized add must leave the encrypted file unchanged.
    @Test
    public void testUnauthorizedOperationDoesNotChangeData()
            throws Exception {

        byte[] originalData = Files.readAllBytes(activePath);

        Question question = createQuestion(
                "Q032", "Unauthorized question", "Easy");

        assertThrows(SecurityException.class,
                () -> repository.addQuestion(question));

        assertArrayEquals(
                "The persisted bank must remain unchanged",
                originalData,
                Files.readAllBytes(activePath));
    }

    // AUTH-REP-10: An authenticated administrator can add a question.
    @Test
    public void testAuthorizedAddQuestion() throws Exception {

        loginAsAdmin();

        repository.addQuestion(createQuestion(
                "Q032", "New question", "Easy"));

        assertEquals("New question",
                repository.getQuestionById("Q032")
                        .orElseThrow().getQuestionText());
    }

    // AUTH-REP-11: Gameplay can retrieve Medium questions without administrator login.
    @Test
    public void testMediumGameplayWithoutAuthentication() {

        assertEquals(10,
                repository.getQuestionsByDifficulty("Medium").size());
    }

    // AUTH-REP-12: Gameplay can retrieve Hard questions without administrator login.
    @Test
    public void testHardGameplayWithoutAuthentication() {

        assertEquals(10,
                repository.getQuestionsByDifficulty("Hard").size());
    }

    // AUTH-REP-13: Reject lookup without an authentication service.
    @Test
    public void testLookupWithoutAuthenticationService()
            throws Exception {

        EncryptedQuestionRepository unsecured =
                repositoryWithoutAuthentication();

        assertThrows(SecurityException.class,
                () -> unsecured.getQuestionById("Q001"));
    }

    // AUTH-REP-14: Reject adding a question without an authentication service.
    @Test
    public void testAddWithoutAuthenticationService()
            throws Exception {

        EncryptedQuestionRepository unsecured =
                repositoryWithoutAuthentication();

        Question question = createQuestion(
                "Q032", "New question", "Easy");

        assertThrows(SecurityException.class,
                () -> unsecured.addQuestion(question));
    }

    // AUTH-REP-15: Reject editing a question without an authentication service.
    @Test
    public void testUpdateWithoutAuthenticationService()
            throws Exception {

        EncryptedQuestionRepository unsecured =
                repositoryWithoutAuthentication();

        Question question = createQuestion(
                "Q001", "Updated question", "Easy");

        assertThrows(SecurityException.class,
                () -> unsecured.updateQuestion(question));
    }

    // AUTH-REP-16: Reject deletion without an authentication service.
    @Test
    public void testDeleteWithoutAuthenticationService()
            throws Exception {

        EncryptedQuestionRepository unsecured =
                repositoryWithoutAuthentication();

        assertThrows(SecurityException.class,
                () -> unsecured.deleteQuestion("Q001"));
    }

    // AUTH-REP-17: Gameplay remains available without an authentication service.
    @Test
    public void testGameplayWithoutAuthenticationService()
            throws Exception {

        EncryptedQuestionRepository unsecured =
                repositoryWithoutAuthentication();

        assertEquals(11,
                unsecured.getQuestionsByDifficulty("Easy").size());
    }

    // AUTH-REP-18: An unauthorized add must leave the in-memory question IDs unchanged.
    @Test
    public void testUnauthorizedAddPreservesQuestionIds() {

        Question question = createQuestion(
                "Q032", "Unauthorized question", "Easy");

        assertThrows(SecurityException.class,
                () -> repository.addQuestion(question));

        loginAsAdmin();

        List<String> actualIds = repository.getAllQuestions()
                .stream()
                .map(Question::getQuestionId)
                .toList();

        assertEquals(initialQuestionIds, actualIds);
    }

    // AUTH-REP-19: An authenticated administrator can update an existing question.
    @Test
    public void testAuthorizedUpdateQuestion() throws Exception {

        loginAsAdmin();

        repository.updateQuestion(createQuestion(
                "Q001", "Updated question", "Medium"));

        assertEquals("Updated question",
                repository.getQuestionById("Q001")
                        .orElseThrow().getQuestionText());
    }

    // AUTH-REP-20: An authenticated administrator can delete an existing question.
    @Test
    public void testAuthorizedDeleteQuestion() throws Exception {

        loginAsAdmin();

        repository.deleteQuestion("Q001");

        assertEquals(Optional.empty(),
                repository.getQuestionById("Q001"));

        assertEquals(30,
                repository.getAllQuestions().size());
    }
}