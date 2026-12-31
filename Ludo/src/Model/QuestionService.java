
package Model;

import java.util.List;
import java.util.Random;
import java.util.Locale;
// Handles question selection based on difficulty.

public class QuestionService {

	private final QuestionRepository repository;
	private final Random random;

	public QuestionService(QuestionRepository repository) {
		this.repository = repository;
		this.random = new Random();
	}

	public Question getRandomQuestion(String difficulty) {
		List<Question> questions = repository.getQuestionsByDifficulty(difficulty);

		if (questions == null || questions.isEmpty()) {
			throw new IllegalStateException("No questions available for difficulty: " + difficulty);
		}

		return questions.get(random.nextInt(questions.size()));
	}

	// Calculates movement steps using the default multiplier.
	public int calculateMovementSteps(Question question, int selectedAnswerIndex) {
	    return calculateMovementSteps(question, selectedAnswerIndex, 1);
	}

	// Calculates movement steps according to the selected risk multiplier.
	public int calculateMovementSteps(Question question,
	                                  int selectedAnswerIndex,
	                                  int multiplier) {

	    if (multiplier != 1 && multiplier != 2) {
	        throw new IllegalArgumentException(
	                "Multiplier must be either 1 or 2.");
	    }

	    if (question == null) {
	        throw new IllegalArgumentException(
	                "Question cannot be null.");
	    }

	    if (selectedAnswerIndex < 0 ||
	            selectedAnswerIndex >= question.getOptions().size()) {

	        throw new IllegalArgumentException(
	                "Invalid answer index.");
	    }

	    int steps = baseSteps(question) * multiplier;

	    return question.isCorrectAnswer(selectedAnswerIndex)
	            ? steps : -steps;
	}

	// Returns the base number of steps according to question difficulty.
	public int baseSteps(Question question) {

	    if (question == null) {
	        throw new IllegalArgumentException(
	                "Question cannot be null.");
	    }

	    return switch (question.getDifficulty()
	            .trim().toLowerCase(Locale.ROOT)) {

	        case "easy" -> 1;
	        case "medium" -> 2;
	        case "hard" -> 3;

	        default -> throw new IllegalArgumentException(
	                "Invalid question difficulty.");
	    };
	}

}
