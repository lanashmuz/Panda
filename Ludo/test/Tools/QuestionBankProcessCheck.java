package Tools;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.TimeUnit;

import javax.crypto.spec.SecretKeySpec;

import Model.EncryptedQuestionStore;
import Model.EncryptionService;
import Model.JsonQuestionAdapter;
import Model.Question;

public class QuestionBankProcessCheck {

    // Test-only key and synthetic questions.
    private static final SecretKeySpec TEST_KEY =
            new SecretKeySpec(new byte[32], "AES");

    private static final List<Question> ORIGINAL = List.of(
            createQuestion("TEST-1"));

    private static final List<Question> UPDATED = List.of(
            createQuestion("TEST-1"),
            createQuestion("TEST-2"));

    public static void main(String[] args) throws Exception {

        // Execute the write operation in a separate JVM.
        if (args.length == 2) {

            EncryptedQuestionStore store =
                    new EncryptedQuestionStore(
                            Path.of(args[0]), TEST_KEY);

            boolean expectBlocked = args[1].equals("blocked");

            try {
                store.save(ORIGINAL, UPDATED);

                if (expectBlocked) {
                    throw new AssertionError(
                            "Write succeeded while locked.");
                }

            } catch (IOException e) {

                if (!expectBlocked || e.getMessage() == null
                        || !e.getMessage().contains("busy")) {
                    throw e;
                }
            }

            return;
        }

        Path directory =
                Files.createTempDirectory("question-process-check-");

        Path activePath = directory.resolve("questions.enc");

        try {

            EncryptedQuestionStore store =
                    new EncryptedQuestionStore(activePath, TEST_KEY);

            byte[] seed = EncryptionService.encrypt(
                    JsonQuestionAdapter.toJson(ORIGINAL), TEST_KEY);

            store.loadOrInitialize(new ByteArrayInputStream(seed));

            byte[] originalBytes = Files.readAllBytes(activePath);

            Path lockPath =
                    directory.resolve("questions.enc.lock");

            // Hold the lock while another JVM attempts to write.
            try (FileChannel channel = FileChannel.open(
                    lockPath, StandardOpenOption.WRITE);
                    FileLock lock = channel.lock()) {

                runChild(activePath, "blocked");

                if (!java.util.Arrays.equals(originalBytes,
                        Files.readAllBytes(activePath))) {

                    throw new AssertionError(
                            "Locked bank was modified.");
                }

                System.out.println(
                        "PASS: Cross-process write blocked");

                System.out.println(
                        "PASS: Original bank preserved");
            }

            // Verify that writing works after releasing the lock.
            runChild(activePath, "allowed");

            List<Question> saved = store.loadOrInitialize(null);

            if (saved.size() != 2) {
                throw new AssertionError(
                        "Updated questions were not saved.");
            }

            System.out.println(
                    "PASS: Write allowed after lock release");

            System.out.println(
                    "PASS: Updated bank persisted");

            System.out.println(
                    "All cross-process checks passed.");

        } finally {

            List<Path> paths;

            try (var stream = Files.walk(directory)) {
                paths = stream.sorted(
                        Comparator.reverseOrder()).toList();
            }

            for (Path path : paths) {
                Files.deleteIfExists(path);
            }
        }
    }

    private static void runChild(Path path, String mode)
            throws Exception {

        String javaExecutable = Path.of(
                System.getProperty("java.home"),
                "bin", "java.exe").toString();

        Process process = new ProcessBuilder(
                javaExecutable,
                "-cp",
                System.getProperty("java.class.path"),
                QuestionBankProcessCheck.class.getName(),
                path.toString(),
                mode)
                .inheritIO()
                .start();

        if (!process.waitFor(15, TimeUnit.SECONDS)) {
            process.destroyForcibly();
            process.waitFor();
            throw new IOException("Child process timed out.");
        }

        if (process.exitValue() != 0) {
            throw new AssertionError("Child process failed.");
        }
    }

    private static Question createQuestion(String id) {

        return new Question(
                id,
                "Temporary test question",
                List.of("One", "Two", "Three", "Four"),
                0,
                "Test explanation",
                "Easy",
                "Testing",
                "Integration test");
    }
}