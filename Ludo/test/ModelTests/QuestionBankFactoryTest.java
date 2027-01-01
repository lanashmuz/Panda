package ModelTests;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertThrows;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import Model.QuestionBankFactory;

public class QuestionBankFactoryTest {

	@Rule
	public TemporaryFolder folder = new TemporaryFolder();

	// Reject initialization when the encryption key is missing.
	@Test
	public void testMissingEncryptionKey() {

		Path applicationDirectory = folder.getRoot().toPath();

		assertThrows(NoSuchFileException.class, () -> QuestionBankFactory.create(applicationDirectory));

		assertFalse(Files.exists(applicationDirectory.resolve("data").resolve("questions.enc")));
	}

	// Reject initialization when the key length is invalid.
	@Test
	public void testInvalidEncryptionKeyLength() throws Exception {

	    Path applicationDirectory = folder.getRoot().toPath();

	    Path keyPath = applicationDirectory.resolve("local-config")
	            .resolve("questions.key");

	    Files.createDirectories(keyPath.getParent());
	    Files.write(keyPath, new byte[16]);

	    IOException exception =
	            assertThrows(IOException.class,
	                    () -> QuestionBankFactory.create(applicationDirectory));

	    assertEquals("Invalid encryption key length.",
	            exception.getMessage());

	    assertFalse(Files.exists(applicationDirectory.resolve("data")
	            .resolve("questions.enc")));
	}
}