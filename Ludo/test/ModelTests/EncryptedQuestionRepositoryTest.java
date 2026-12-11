
package ModelTests;

import static org.junit.Assert.*;

import java.io.ByteArrayInputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import javax.crypto.AEADBadTagException;
import javax.crypto.SecretKey;

import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import Model.Question;
import Model.JsonQuestionAdapter;
import Model.EncryptionService;
import Model.EncryptedQuestionStore;
import Model.EncryptedQuestionRepository;

public class EncryptedQuestionRepositoryTest {

    @Rule
    public TemporaryFolder folder = new TemporaryFolder();

    private Path activePath;
    private SecretKey key;
    private EncryptedQuestionStore store;
    private EncryptedQuestionRepository repository;

    // Prepare an isolated bank containing 30 valid questions.
    @Before
    public void setUp() throws Exception {

        activePath = folder.getRoot().toPath()
                .resolve("questions.enc");

        key = EncryptionService.generateKey();

        store = new EncryptedQuestionStore(activePath, key);

        List<Question> questions = new ArrayList<>();

        for (int i = 1; i <= 30; i++) {

            String difficulty;

            if (i <= 10) {
                difficulty = "Easy";
            } else if (i <= 20) {
                difficulty = "Medium";
            } else {
                difficulty = "Hard";
            }

            String id = String.format("Q%03d", i);

            questions.add(createQuestion(
                    id, "Sample question " + id, difficulty));
        }

        repository = initializeRepository(store, questions);
    }

    // Creates valid sample question data.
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

    // Initializes a repository from an encrypted seed.
    private EncryptedQuestionRepository initializeRepository(
            EncryptedQuestionStore targetStore,
            List<Question> questions) throws Exception {

        String json = JsonQuestionAdapter.toJson(questions);

        byte[] seed = EncryptionService.encrypt(json, key);

        return new EncryptedQuestionRepository(
                targetStore, new ByteArrayInputStream(seed));
    }

    // Reopens the existing bank without using a seed.
    private EncryptedQuestionRepository reopenRepository()
            throws Exception {

        EncryptedQuestionStore reopenedStore =
                new EncryptedQuestionStore(activePath, key);

        return new EncryptedQuestionRepository(
                reopenedStore, null);
    }

    // QD-CRUD-01: Retrieve questions from the bank.
    @Test
    public void testRetrieveQuestions() {

        assertEquals(30, repository.getAllQuestions().size());

        assertTrue(repository.getQuestionById("Q001").isPresent());
        assertFalse(repository.getQuestionById("Q999").isPresent());

        assertEquals(10,
                repository.getQuestionsByDifficulty("Easy").size());

        assertEquals(10,
                repository.getQuestionsByDifficulty("Medium").size());

        assertEquals(10,
                repository.getQuestionsByDifficulty("Hard").size());
    }

    // QD-CRUD-02: Add a question and verify persistence.
    @Test
    public void testAddQuestion() throws Exception {

        Question question = createQuestion(
                "Q031", "New question", "Easy");

        repository.addQuestion(question);

        assertEquals(31, repository.getAllQuestions().size());
        assertTrue(repository.getQuestionById("Q031").isPresent());

        EncryptedQuestionRepository reopened =
                reopenRepository();

        assertEquals(31, reopened.getAllQuestions().size());
        assertTrue(reopened.getQuestionById("Q031").isPresent());
    }

    // QD-CRUD-03: Update a question and verify persistence.
    @Test
    public void testUpdateQuestion() throws Exception {

        Question updatedQuestion = createQuestion(
                "Q001", "Updated question text", "Medium");

        repository.updateQuestion(updatedQuestion);

        EncryptedQuestionRepository reopened =
                reopenRepository();

        Question loaded = reopened.getQuestionById("Q001")
                .orElseThrow();

        assertEquals("Updated question text",
                loaded.getQuestionText());

        assertEquals("Medium", loaded.getDifficulty());
        assertEquals(30, reopened.getAllQuestions().size());
    }

    // QD-CRUD-04: Delete a question when 30 questions remain.
    @Test
    public void testDeleteQuestion() throws Exception {

        repository.addQuestion(createQuestion(
                "Q031", "New question", "Easy"));

        repository.deleteQuestion("Q031");

        assertEquals(30, repository.getAllQuestions().size());
        assertFalse(repository.getQuestionById("Q031").isPresent());

        EncryptedQuestionRepository reopened =
                reopenRepository();

        assertEquals(30, reopened.getAllQuestions().size());
        assertFalse(reopened.getQuestionById("Q031").isPresent());
    }

    // QD-CRUD-05: Reject a duplicate question ID.
    @Test
    public void testDuplicateQuestionId() {

        Question duplicate = createQuestion(
                "Q001", "Duplicate question", "Easy");

        assertThrows(IllegalArgumentException.class,
                () -> repository.addQuestion(duplicate));

        assertEquals(30, repository.getAllQuestions().size());
    }

    // QD-CRUD-06: Prevent deletion below the minimum bank size.
    @Test
    public void testMinimumQuestionCount() {

        assertThrows(IllegalStateException.class,
                () -> repository.deleteQuestion("Q001"));

        assertEquals(30, repository.getAllQuestions().size());
        assertTrue(repository.getQuestionById("Q001").isPresent());
    }

    // QD-CRUD-07: Reject updates to nonexistent questions.
    @Test
    public void testUpdateNonexistentQuestion() {

        Question missing = createQuestion(
                "Q999", "Missing question", "Easy");

        assertThrows(IllegalArgumentException.class,
                () -> repository.updateQuestion(missing));

        assertEquals(30, repository.getAllQuestions().size());
    }

    // QD-CRUD-08: Reject deletion of a nonexistent question.
    @Test
    public void testDeleteNonexistentQuestion() {

        assertThrows(IllegalArgumentException.class,
                () -> repository.deleteQuestion("Q999"));

        assertEquals(30, repository.getAllQuestions().size());
    }

    // QD-CRUD-09: Preserve all three difficulty levels.
    @Test
    public void testDeleteLastQuestionOfDifficulty()
            throws Exception {

        List<Question> questions = new ArrayList<>();

        for (int i = 1; i <= 29; i++) {
            questions.add(createQuestion(
                    "Q" + i, "Sample question", "Easy"));
        }

        questions.add(createQuestion(
                "Q30", "Medium question", "Medium"));

        questions.add(createQuestion(
                "Q31", "Hard question", "Hard"));

        Path specialPath = folder.getRoot().toPath()
                .resolve("special_bank.enc");

        EncryptedQuestionStore specialStore =
                new EncryptedQuestionStore(specialPath, key);

        EncryptedQuestionRepository specialRepository =
                initializeRepository(specialStore, questions);

        assertThrows(IllegalStateException.class,
                () -> specialRepository.deleteQuestion("Q31"));

        assertEquals(31,
                specialRepository.getAllQuestions().size());

        assertTrue(
                specialRepository.getQuestionById("Q31").isPresent());
    }

    // QD-CRUD-10: Preserve memory when persistence fails.
    @Test
    public void testFailedSaveDoesNotChangeMemory()
            throws Exception {

        byte[] corrupted = Files.readAllBytes(activePath);

        corrupted[corrupted.length - 1] ^= 1;

        Files.write(activePath, corrupted);

        Question question = createQuestion(
                "Q031", "New question", "Easy");

        assertThrows(AEADBadTagException.class,
                () -> repository.addQuestion(question));

        assertEquals(30, repository.getAllQuestions().size());
        assertFalse(repository.getQuestionById("Q031").isPresent());

        assertArrayEquals(
                corrupted, Files.readAllBytes(activePath));
    }
    
 // QD-CRUD-11: Reject an invalid seed before creating the active bank.
    @Test
    public void testInvalidSeedDoesNotCreateActiveBank()
            throws Exception {

        List<Question> invalidBank =
                new ArrayList<>(repository.getAllQuestions());

        invalidBank.remove(0);

        Path invalidPath = folder.getRoot().toPath()
                .resolve("invalid_bank.enc");

        EncryptedQuestionStore invalidStore =
                new EncryptedQuestionStore(invalidPath, key);

        assertThrows(IllegalStateException.class,
                () -> initializeRepository(invalidStore, invalidBank));

        assertFalse(Files.exists(invalidPath));
    }
}
