
package ModelTests;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.List;

import javax.crypto.AEADBadTagException;
import javax.crypto.SecretKey;

import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import org.junit.BeforeClass;

import Model.EncryptedQuestionRepository;
import Model.EncryptedQuestionStore;
import Model.EncryptionService;
import Model.JsonQuestionAdapter;
import Model.Question;
import Model.AdminAuthenticationService;

public class EncryptedQuestionRepositoryTest {

	@Rule
	public TemporaryFolder folder = new TemporaryFolder();

	private Path activePath;
	private SecretKey key;
	private EncryptedQuestionStore store;
	private EncryptedQuestionRepository repository;
	private static final String TEST_USERNAME = "testAdmin";
	private static final String TEST_PASSWORD = "TestPassword123";
	private static final byte[] TEST_SALT = new byte[16];
	private static byte[] testPasswordHash;
	private AdminAuthenticationService authentication;

	// Prepare an isolated bank containing 30 valid questions.
	@Before
	public void setUp() throws Exception {

		authentication = new AdminAuthenticationService(TEST_USERNAME, TEST_SALT, testPasswordHash);

		assertTrue(authentication.login(TEST_USERNAME, TEST_PASSWORD.toCharArray()));
		
		activePath = folder.getRoot().toPath().resolve("questions.enc");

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

			questions.add(createQuestion(id, "Sample question " + id, difficulty));
		}

		repository = initializeRepository(store, questions);
	}

	// Creates valid sample question data.
	private Question createQuestion(String id, String text, String difficulty) {

		return new Question(id, text, List.of("A", "B", "C", "D"), 0, "Sample explanation", difficulty, "Testing",
				"Course material");
	}

	// Initializes a repository from an encrypted seed.
	private EncryptedQuestionRepository initializeRepository(EncryptedQuestionStore targetStore,
			List<Question> questions) throws Exception {

		String json = JsonQuestionAdapter.toJson(questions);

		byte[] seed = EncryptionService.encrypt(json, key);

		return new EncryptedQuestionRepository(targetStore, new ByteArrayInputStream(seed), authentication);
	}

	// Reopens the existing bank without using a seed.
	private EncryptedQuestionRepository reopenRepository() throws Exception {

		EncryptedQuestionStore reopenedStore = new EncryptedQuestionStore(activePath, key);

		return new EncryptedQuestionRepository(reopenedStore, null, authentication);
	}
	
	@BeforeClass
	public static void prepareAuthentication() {

	    testPasswordHash =
	            AdminAuthenticationService.hashPassword(
	                    TEST_PASSWORD.toCharArray(),
	                    TEST_SALT);
	}
	

	// QD-CRUD-01: Retrieve questions from the bank.
	@Test
	public void testRetrieveQuestions() {

		assertEquals(30, repository.getAllQuestions().size());

		assertTrue(repository.getQuestionById("Q001").isPresent());
		assertFalse(repository.getQuestionById("Q999").isPresent());

		assertEquals(10, repository.getQuestionsByDifficulty("Easy").size());

		assertEquals(10, repository.getQuestionsByDifficulty("Medium").size());

		assertEquals(10, repository.getQuestionsByDifficulty("Hard").size());
	}

	// QD-CRUD-02: Add a question and verify persistence.
	@Test
	public void testAddQuestion() throws Exception {

		Question question = createQuestion("Q031", "New question", "Easy");

		repository.addQuestion(question);

		assertEquals(31, repository.getAllQuestions().size());
		assertTrue(repository.getQuestionById("Q031").isPresent());

		EncryptedQuestionRepository reopened = reopenRepository();

		assertEquals(31, reopened.getAllQuestions().size());
		assertTrue(reopened.getQuestionById("Q031").isPresent());
	}

	// QD-CRUD-03: Update a question and verify persistence.
	@Test
	public void testUpdateQuestion() throws Exception {

	    Question updatedQuestion =
	            createQuestion("Q001", "Updated question text", "Medium");

	    repository.updateQuestion(updatedQuestion);

	    // Verify the updated question before reopening.
	    Question current =
	            repository.getQuestionById("Q001").orElseThrow();

	    assertEquals("Updated question text", current.getQuestionText());
	    assertEquals("Medium", current.getDifficulty());
	    assertEquals(30, repository.getAllQuestions().size());

	    // Verify that the persistent question bank exists.
	    assertTrue(Files.isRegularFile(activePath));

	    // Reopen the repository without using a seed.
	    EncryptedQuestionRepository reopened = reopenRepository();

	    Question loaded =
	            reopened.getQuestionById("Q001").orElseThrow();

	    // Verify that all question fields were preserved.
	    assertEquals(updatedQuestion.getQuestionId(),
	            loaded.getQuestionId());

	    assertEquals(updatedQuestion.getQuestionText(),
	            loaded.getQuestionText());

	    assertEquals(updatedQuestion.getOptions(),
	            loaded.getOptions());

	    assertEquals(updatedQuestion.getCorrectAnswerIndex(),
	            loaded.getCorrectAnswerIndex());

	    assertEquals(updatedQuestion.getExplanation(),
	            loaded.getExplanation());

	    assertEquals(updatedQuestion.getDifficulty(),
	            loaded.getDifficulty());

	    assertEquals(updatedQuestion.getTopic(),
	            loaded.getTopic());

	    assertEquals(updatedQuestion.getSource(),
	            loaded.getSource());

	    assertEquals(30, reopened.getAllQuestions().size());
	}

	// QD-CRUD-04: Delete a question when 30 questions remain.
	@Test
	public void testDeleteQuestion() throws Exception {

		repository.addQuestion(createQuestion("Q031", "New question", "Easy"));

		repository.deleteQuestion("Q031");

		assertEquals(30, repository.getAllQuestions().size());
		assertFalse(repository.getQuestionById("Q031").isPresent());

		EncryptedQuestionRepository reopened = reopenRepository();

		assertEquals(30, reopened.getAllQuestions().size());
		assertFalse(reopened.getQuestionById("Q031").isPresent());
	}

	// QD-CRUD-05: Reject a duplicate question ID.
	@Test
	public void testDuplicateQuestionId() {

		Question duplicate = createQuestion("Q001", "Duplicate question", "Easy");

		assertThrows(IllegalArgumentException.class, () -> repository.addQuestion(duplicate));

		assertEquals(30, repository.getAllQuestions().size());
	}

	// QD-CRUD-06: Prevent deletion below the minimum bank size.
	@Test
	public void testMinimumQuestionCount() throws Exception {

	    IllegalStateException exception =
	            assertThrows(IllegalStateException.class,
	                    () -> repository.deleteQuestion("Q001"));

	    assertEquals(
	            "The question bank must contain at least 30 questions.",
	            exception.getMessage());

	    assertEquals(30, repository.getAllQuestions().size());

	    assertTrue(repository.getQuestionById("Q001").isPresent());

	    EncryptedQuestionRepository reopened = reopenRepository();

	    assertEquals(30, reopened.getAllQuestions().size());

	    assertTrue(reopened.getQuestionById("Q001").isPresent());
	}

	// QD-CRUD-07: Reject updates to nonexistent questions.
	@Test
	public void testUpdateNonexistentQuestion() {

		Question missing = createQuestion("Q999", "Missing question", "Easy");

		assertThrows(IllegalArgumentException.class, () -> repository.updateQuestion(missing));

		assertEquals(30, repository.getAllQuestions().size());
	}

	// QD-CRUD-08: Reject deletion of a nonexistent question.
	@Test
	public void testDeleteNonexistentQuestion() {

	    IllegalArgumentException exception =
	            assertThrows(IllegalArgumentException.class,
	                    () -> repository.deleteQuestion("Q999"));

	    assertEquals("Question not found: Q999",
	            exception.getMessage());

	    assertEquals(30, repository.getAllQuestions().size());
	}

	// QD-CRUD-09: Preserve all three difficulty levels.
	@Test
	public void testDeleteLastQuestionOfDifficulty() throws Exception {

		List<Question> questions = new ArrayList<>();

		for (int i = 1; i <= 29; i++) {
			questions.add(createQuestion("Q" + i, "Sample question", "Easy"));
		}

		questions.add(createQuestion("Q30", "Medium question", "Medium"));

		questions.add(createQuestion("Q31", "Hard question", "Hard"));

		Path specialPath = folder.getRoot().toPath().resolve("special_bank.enc");

		EncryptedQuestionStore specialStore = new EncryptedQuestionStore(specialPath, key);

		EncryptedQuestionRepository specialRepository = initializeRepository(specialStore, questions);

		assertThrows(IllegalStateException.class, () -> specialRepository.deleteQuestion("Q31"));

		assertEquals(31, specialRepository.getAllQuestions().size());

		assertTrue(specialRepository.getQuestionById("Q31").isPresent());
	}

	// QD-CRUD-10: Preserve memory when persistence fails.
	@Test
	public void testFailedSaveDoesNotChangeMemory() throws Exception {

		byte[] corrupted = Files.readAllBytes(activePath);

		corrupted[corrupted.length - 1] ^= 1;

		Files.write(activePath, corrupted);

		Question question = createQuestion("Q031", "New question", "Easy");

		assertThrows(AEADBadTagException.class, () -> repository.addQuestion(question));

		assertEquals(30, repository.getAllQuestions().size());
		assertFalse(repository.getQuestionById("Q031").isPresent());

		assertArrayEquals(corrupted, Files.readAllBytes(activePath));
	}

	// QD-CRUD-11: Reject an invalid seed before creating the active bank.
	@Test
	public void testInvalidSeedDoesNotCreateActiveBank() throws Exception {

		List<Question> invalidBank = new ArrayList<>(repository.getAllQuestions());

		invalidBank.remove(0);

		Path invalidPath = folder.getRoot().toPath().resolve("invalid_bank.enc");

		EncryptedQuestionStore invalidStore = new EncryptedQuestionStore(invalidPath, key);

		assertThrows(IllegalStateException.class, () -> initializeRepository(invalidStore, invalidBank));

		assertFalse(Files.exists(invalidPath));
	}

	// QD-CRUD-12: Prevent stale repositories from overwriting changes.
	@Test
	public void testStaleRepositoryCannotOverwriteChanges() throws Exception {

		EncryptedQuestionRepository second = reopenRepository();

		repository.addQuestion(createQuestion("Q031", "First change", "Easy"));

		byte[] saved = Files.readAllBytes(activePath);

		assertThrows(IOException.class, () -> second.addQuestion(createQuestion("Q032", "Second change", "Medium")));

		assertArrayEquals(saved, Files.readAllBytes(activePath));

		assertEquals(30, second.getAllQuestions().size());

		// Reload the latest bank before retrying.
		EncryptedQuestionRepository refreshed = reopenRepository();

		assertTrue(refreshed.getQuestionById("Q031").isPresent());

		refreshed.addQuestion(createQuestion("Q032", "Second change", "Medium"));

		EncryptedQuestionRepository result = reopenRepository();

		assertEquals(32, result.getAllQuestions().size());

		assertTrue(result.getQuestionById("Q031").isPresent());
		assertTrue(result.getQuestionById("Q032").isPresent());
	}

	// QD-CRUD-13: Prevent writes while the bank is locked.
	@Test
	public void testLockedBankCannotBeModified() throws Exception {

		Path lockPath = activePath.resolveSibling("questions.enc.lock");

		byte[] saved = Files.readAllBytes(activePath);

		try (FileChannel channel = FileChannel.open(lockPath, StandardOpenOption.WRITE);
				FileLock lock = channel.lock()) {

			assertThrows(IOException.class,
					() -> repository.addQuestion(createQuestion("Q031", "Blocked change", "Easy")));

			assertArrayEquals(saved, Files.readAllBytes(activePath));

			assertEquals(30, repository.getAllQuestions().size());
		}

		// Verify that writing succeeds after releasing the lock.
		repository.addQuestion(createQuestion("Q031", "Allowed change", "Easy"));

		assertEquals(31, reopenRepository().getAllQuestions().size());
	}
}
