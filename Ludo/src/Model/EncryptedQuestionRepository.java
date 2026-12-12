
package Model;

import java.io.IOException;
import java.io.InputStream;
import java.security.GeneralSecurityException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

// Manages questions using persistent encrypted storage.
public class EncryptedQuestionRepository implements QuestionRepository {

    private static final int MIN_QUESTIONS = 30;

    private final EncryptedQuestionStore store;
    private volatile List<Question> questions;

 // Loads and validates the question bank during initialization.
    public EncryptedQuestionRepository(
            EncryptedQuestionStore store,
            InputStream seed)
            throws IOException, GeneralSecurityException {

        this.store = store;

        List<Question> loadedQuestions =
                store.loadOrInitialize(seed, this::validateBank);

        this.questions = List.copyOf(loadedQuestions);
    }

    // Returns all questions without exposing the internal list.
    public List<Question> getAllQuestions() {
        return List.copyOf(questions);
    }

    // Finds a question by its unique ID.
    public Optional<Question> getQuestionById(String questionId) {

        return questions.stream()
                .filter(question ->
                        question.getQuestionId().equals(questionId))
                .findFirst();
    }

    // Returns questions matching the requested difficulty.
    @Override
    public List<Question> getQuestionsByDifficulty(String difficulty) {

        if (difficulty == null) {
            return List.of();
        }

        return questions.stream()
                .filter(question ->
                        question.getDifficulty().trim()
                                .equalsIgnoreCase(difficulty.trim()))
                .toList();
    }

    // Adds a new question after validating its data and ID.
    public synchronized void addQuestion(Question question)
            throws IOException, GeneralSecurityException {

        QuestionValidator.validate(question);

        if (getQuestionById(question.getQuestionId()).isPresent()) {
            throw new IllegalArgumentException(
                    "A question with this ID already exists.");
        }

        List<Question> updatedQuestions =
                new ArrayList<>(questions);

        updatedQuestions.add(question);

        saveChanges(updatedQuestions);
    }

    // Updates an existing question while preserving its ID.
    public synchronized void updateQuestion(Question question)
            throws IOException, GeneralSecurityException {

        QuestionValidator.validate(question);

        int index = findQuestionIndex(question.getQuestionId());

        List<Question> updatedQuestions =
                new ArrayList<>(questions);

        updatedQuestions.set(index, question);

        saveChanges(updatedQuestions);
    }

    // Deletes a question while maintaining the minimum bank size.
    public synchronized void deleteQuestion(String questionId)
            throws IOException, GeneralSecurityException {

        int index = findQuestionIndex(questionId);

        if (questions.size() <= MIN_QUESTIONS) {
            throw new IllegalStateException(
                    "The question bank must contain at least 30 questions.");
        }

        List<Question> updatedQuestions =
                new ArrayList<>(questions);

        updatedQuestions.remove(index);

        saveChanges(updatedQuestions);
    }

    // Finds the position of an existing question.
    private int findQuestionIndex(String questionId) {

        for (int i = 0; i < questions.size(); i++) {

            if (questions.get(i).getQuestionId().equals(questionId)) {
                return i;
            }
        }

        throw new IllegalArgumentException(
                "Question not found: " + questionId);
    }

    // Validates the complete question bank.
    private void validateBank(List<Question> bank) {

        if (bank.size() < MIN_QUESTIONS) {
            throw new IllegalStateException(
                    "The question bank must contain at least 30 questions.");
        }

        Set<String> questionIds = new HashSet<>();

        for (Question question : bank) {

            QuestionValidator.validate(question);

            if (!questionIds.add(question.getQuestionId())) {
                throw new IllegalArgumentException(
                        "Duplicate question ID: " + question.getQuestionId());
            }
        }

        // Keep all three difficulty levels available for gameplay.
        for (String difficulty : List.of("Easy", "Medium", "Hard")) {

            boolean exists = bank.stream()
                    .anyMatch(question ->
                            question.getDifficulty().trim()
                                    .equalsIgnoreCase(difficulty));

            if (!exists) {
                throw new IllegalStateException(
                        "No questions available for difficulty: " + difficulty);
            }
        }
    }

    // Persists changes before updating the in-memory question bank.
    private void saveChanges(List<Question> updatedQuestions)
            throws IOException, GeneralSecurityException {

        validateBank(updatedQuestions);

        List<Question> snapshot = List.copyOf(updatedQuestions);

        store.save(questions, snapshot);

        this.questions = snapshot;
    }
}
