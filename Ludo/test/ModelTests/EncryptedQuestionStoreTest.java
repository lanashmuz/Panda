
package ModelTests;

import static org.junit.Assert.*;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import javax.crypto.SecretKey;
import javax.crypto.AEADBadTagException;

import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import Model.Question;
import Model.JsonQuestionAdapter;
import Model.EncryptionService;
import Model.EncryptedQuestionStore;

public class EncryptedQuestionStoreTest {

    @Rule
    public TemporaryFolder folder = new TemporaryFolder();

    private Path activePath;
    private SecretKey key;
    private EncryptedQuestionStore store;
    private List<Question> questions;
    private byte[] seed;

    @Before
    public void setUp() throws Exception {

        activePath = folder.getRoot().toPath()
                .resolve("data")
                .resolve("questions.enc");

        key = EncryptionService.generateKey();

        store = new EncryptedQuestionStore(activePath, key);

        questions = List.of(
                createQuestion("Q001"),
                createQuestion("Q002")
        );

        seed = EncryptionService.encrypt(
                JsonQuestionAdapter.toJson(questions), key);
    }

    // Creates sample question data for testing.
    private Question createQuestion(String id) {

        return new Question(
                id,
                "Sample question " + id,
                List.of("A", "B", "C", "D"),
                0,
                "Sample explanation",
                "Easy",
                "Testing",
                "Test source"
        );
    }

    @Test
    public void testFirstInitialization() throws Exception {

        List<Question> loaded = store.loadOrInitialize(
                new ByteArrayInputStream(seed));

        assertTrue(Files.exists(activePath));

        assertEquals(
                JsonQuestionAdapter.toJson(questions),
                JsonQuestionAdapter.toJson(loaded));

        assertArrayEquals(seed, Files.readAllBytes(activePath));
    }

    @Test
    public void testSaveAndReload() throws Exception {

        store.loadOrInitialize(new ByteArrayInputStream(seed));

        List<Question> updated = List.of(
                createQuestion("Q001"),
                createQuestion("Q002"),
                createQuestion("Q003")
        );

        store.save(questions, updated);

        EncryptedQuestionStore reopenedStore =
                new EncryptedQuestionStore(activePath, key);

        List<Question> loaded =
                reopenedStore.loadOrInitialize(
                        new ByteArrayInputStream(seed));

        assertEquals(
                JsonQuestionAdapter.toJson(updated),
                JsonQuestionAdapter.toJson(loaded));
    }

    @Test
    public void testWrongKeyDoesNotOverwriteBank()
            throws Exception {

        store.loadOrInitialize(new ByteArrayInputStream(seed));

        byte[] original = Files.readAllBytes(activePath);

        SecretKey wrongKey = EncryptionService.generateKey();

        EncryptedQuestionStore wrongStore =
                new EncryptedQuestionStore(activePath, wrongKey);

        assertThrows(AEADBadTagException.class,
                () -> wrongStore.loadOrInitialize(
                        new ByteArrayInputStream(seed)));

        assertArrayEquals(original, Files.readAllBytes(activePath));
    }

    @Test
    public void testCorruptedBankIsNotReplaced()
            throws Exception {

        store.loadOrInitialize(new ByteArrayInputStream(seed));

        byte[] corrupted = Files.readAllBytes(activePath);

        corrupted[corrupted.length - 1] ^= 1;

        Files.write(activePath, corrupted);

        assertThrows(AEADBadTagException.class,
                () -> store.loadOrInitialize(
                        new ByteArrayInputStream(seed)));

        assertArrayEquals(corrupted, Files.readAllBytes(activePath));
    }

    @Test
    public void testMissingSeed() {

        assertThrows(IOException.class,
                () -> store.loadOrInitialize(null));

        assertFalse(Files.exists(activePath));
    }
    
 // Reject initialization when the storage directory is blocked.
    @Test
    public void testBlockedStorageDirectory() throws Exception {

        Files.writeString(activePath.getParent(),
                "Blocked directory");

        assertThrows(IOException.class,
                () -> store.loadOrInitialize(
                        new ByteArrayInputStream(seed)));

        assertFalse(Files.exists(activePath));

        assertEquals("Blocked directory",
                Files.readString(activePath.getParent()));
    }
}
