package Tests;

import java.io.ByteArrayInputStream;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

import javax.crypto.SecretKey;

import Controller.AdminController;
import Model.AdminAuthenticationService;
import Model.EncryptedQuestionRepository;
import Model.EncryptedQuestionStore;
import Model.EncryptionService;
import Model.JsonQuestionAdapter;
import Model.Question;

// Checks the actual AdminController ID generator using an isolated encrypted bank.
// Does not read, replace or use the production seed, database or encryption key.
public class QuestionIdRegressionCheck {

    private static final String USER = "testAdmin";
    private static final String PASSWORD = "TestPassword123";

    public static void main(String[] args) throws Exception {

        Path directory = Files.createTempDirectory("panda-question-id-");

        try {
            Path activePath = directory.resolve("questions.enc");
            SecretKey key = EncryptionService.generateKey();

            byte[] salt = new byte[16];
            byte[] hash = AdminAuthenticationService.hashPassword(PASSWORD.toCharArray(), salt);
            AdminAuthenticationService auth = new AdminAuthenticationService(USER, salt, hash);
            check(auth.login(USER, PASSWORD.toCharArray()), "Test login failed");

            List<Question> seedQuestions = new ArrayList<>();

            // Match the current bank: Q01 through Q40.
            for (int i = 1; i <= 40; i++) {
                String difficulty = i <= 13 ? "Easy" : i <= 27 ? "Medium" : "Hard";
                seedQuestions.add(question(String.format(Locale.ROOT, "Q%02d", i),
                        "Sample question " + i, difficulty));
            }

            // The generator must not depend on the record order.
            Collections.reverse(seedQuestions);

            byte[] seed = EncryptionService.encrypt(
                    JsonQuestionAdapter.toJson(seedQuestions), key);

            EncryptedQuestionStore store = new EncryptedQuestionStore(activePath, key);
            EncryptedQuestionRepository repository = new EncryptedQuestionRepository(
                    store, new ByteArrayInputStream(seed), auth);

            AdminController controller = new AdminController(null, repository, auth);

            byte[] before = Files.readAllBytes(activePath);
            expectId(controller, "Q41", "40 existing questions");
            expectId(controller, "Q41", "Repeated allocation without saving");
            check(Arrays.equals(before, Files.readAllBytes(activePath))
                    && repository.getAllQuestions().size() == 40,
                    "ID preview changed storage");
            System.out.println("PASS: allocating/cancelling without saving leaves database unchanged");

            repository.deleteQuestion("Q15");
            expectId(controller, "Q41", "Gap is not filled");

            repository.addQuestion(question(nextId(controller), "First new question", "Easy"));
            expectId(controller, "Q42", "Next ID after addition");
            check(repository.getQuestionById("Q41").isPresent(), "Q41 not stored");

            EncryptedQuestionRepository reopened = new EncryptedQuestionRepository(store, null, auth);
            controller = new AdminController(null, reopened, auth);
            expectId(controller, "Q42", "Reopen encrypted bank");

            reopened.updateQuestion(question("Q41", "Edited original question", "Medium"));
            check(reopened.getQuestionById("Q41").orElseThrow().getQuestionText()
                    .equals("Edited original question"), "Editing failed");
            expectId(controller, "Q42", "Editing preserves ID");

            // Legacy IDs are still considered numerically.
            reopened.addQuestion(question("Q042", "Legacy padded ID", "Easy"));
            expectId(controller, "Q43", "Legacy padding handled");
            reopened.addQuestion(question("Q99", "Two-digit limit", "Hard"));
            expectId(controller, "Q100", "Transition from Q99 to Q100");

            reopened.addQuestion(question(nextId(controller), "Three-digit ID", "Easy"));
            expectId(controller, "Q101", "Three-digit sequence");

            // Removing a non-highest ID must not change the next ID.
            reopened.deleteQuestion("Q41");
            expectId(controller, "Q101", "Deleted lower ID is not reused");

            // Legacy numeric IDs with lowercase prefix or more leading zeros
            // still influence the maximum; unrelated nonnumeric IDs do not.
            reopened.addQuestion(question("q00120", "Legacy lowercase ID", "Easy"));
            reopened.addQuestion(question("CUSTOM-999", "Nonnumeric ID", "Medium"));
            expectId(controller, "Q121", "Mixed legacy ID formats");

            // The design is deliberately based on current IDs, not a persistent counter.
            reopened.deleteQuestion("q00120");
            expectId(controller, "Q101", "Highest currently existing ID is used");

            // Repository-level duplicate protection remains in force.
            before = Files.readAllBytes(activePath);
            try {
                reopened.addQuestion(question("Q100", "Duplicate question", "Easy"));
                throw new AssertionError("Duplicate ID was allowed");
            } catch (IllegalArgumentException expected) {
                check(Arrays.equals(before, Files.readAllBytes(activePath)),
                        "Duplicate attempt changed storage");
                System.out.println("PASS: duplicate ID rejected; encrypted file unchanged");
            }

            // Authentication is still enforced by repository.getAllQuestions().
            auth.logout();
            try {
                nextId(controller);
                throw new AssertionError("Unauthorized allocation allowed");
            } catch (SecurityException expected) {
                System.out.println("PASS: unauthorized ID allocation rejected");
            }
            check(Arrays.equals(before, Files.readAllBytes(activePath)),
                    "Unauthorized attempt changed storage");

            // Reopen the same encrypted file with authorized access.
            check(auth.login(USER, PASSWORD.toCharArray()), "Test re-login failed");
            EncryptedQuestionRepository finalRepository =
                    new EncryptedQuestionRepository(store, null, auth);
            expectId(new AdminController(null, finalRepository, auth),
                    "Q101", "Encrypted bank reopened after edits");
            check(finalRepository.getQuestionById("Q100").isPresent(),
                    "Previously saved question lost");
            check(finalRepository.getQuestionById("Q15").isEmpty(),
                    "Deleted question unexpectedly returned");
            auth.logout();

            System.out.println("\nQUESTION ID REGRESSION PASSED");

        } finally {
            try (var paths = Files.walk(directory)) {
                for (Path path : paths.sorted(Comparator.reverseOrder()).toList()) {
                    Files.deleteIfExists(path);
                }
            }
        }

        System.out.println("Temporary database removed; production files untouched.");
    }

    private static Question question(String id, String text, String difficulty) {
        return new Question(id, text, List.of("A", "B", "C", "D"), 0,
                "Sample explanation", difficulty, "Testing", "Course material");
    }

    private static String nextId(AdminController controller) throws Exception {
        Method method = AdminController.class.getDeclaredMethod("generateQuestionId");
        method.setAccessible(true);
        try {
            return (String) method.invoke(controller);
        } catch (InvocationTargetException e) {
            if (e.getCause() instanceof SecurityException security) {
                throw security;
            }
            throw e;
        }
    }

    private static void expectId(AdminController controller, String expected, String name)
            throws Exception {
        String actual = nextId(controller);
        check(expected.equals(actual), name + ": expected " + expected + ", got " + actual);
        System.out.println("PASS: " + name + " -> " + actual);
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}