
package Controller;

import java.awt.Window;
import java.util.Objects;

import Model.Question;
import Model.QuestionService;
import Model.Square;
import View.QuestionDialog;
import View.RiskChoiceDialog;

/**
 * Coordinates question presentation, answer validation, and movement feedback.
 */
public class QuestionController {

	private final QuestionService questionService;

	/**
	 * Creates a controller with the provided question service.
	 *
	 * @param questionService service responsible for question logic
	 */
	public QuestionController(QuestionService questionService) {
		this.questionService = Objects.requireNonNull(questionService);
	}

	/**
	 * Presents a question without a specific player.
	 *
	 * @param owner      parent window of the question dialog
	 * @param difficulty difficulty of the question tile
	 * @return positive steps for a correct answer, negative for an incorrect answer
	 */
	public int askQuestion(Window owner, String difficulty) {
		return askQuestion(owner, difficulty, null);
	}

	/**
	 * Presents a question to a specific player and returns
	 * the resulting movement adjustment.
	 *
	 * @param owner      parent window of the question dialog
	 * @param difficulty difficulty of the question tile
	 * @param playerName name of the player answering the question
	 * @return positive steps for a correct answer, negative for an incorrect answer
	 */
	public int askQuestion(
			Window owner,
			String difficulty,
			String playerName) {

		Question question = questionService.getRandomQuestion(difficulty);

		// Let the player choose the risk multiplier
		// before revealing the question.
		int multiplier = RiskChoiceDialog.choose(
		        owner,
		        playerName,
		        question.getDifficulty(),
		        questionService.baseSteps(question));

		// Display the question with the selected risk multiplier.
		QuestionDialog dialog = new QuestionDialog(
		        owner,
		        question,
		        playerName,
		        multiplier);

		dialog.setOnAnswerSelected(index -> dialog.showAnswerFeedback(
				question.isCorrectAnswer(index),
				question.getCorrectAnswerIndex()));

		try {
			dialog.setVisible(true);

			int selectedIndex = dialog.getSelectedAnswerIndex();

			if (selectedIndex == -1) {
				throw new IllegalStateException(
						"Question closed without an answer.");
			}

			// Apply the selected multiplier to the answer movement.
			return questionService.calculateMovementSteps(
			        question,
			        selectedIndex,
			        multiplier);

		} finally {
			dialog.dispose();
		}
	}

	/**
	 * Handles a question triggered by a board square.
	 *
	 * @param owner  parent window of the question dialog
	 * @param square the question square
	 * @return the resulting movement adjustment
	 * @throws IllegalArgumentException if the square is not a question square
	 */
	public int askQuestion(Window owner, Square square) {
		return askQuestion(owner, square, null);
	}

	/**
	 * Handles a question triggered by a board square
	 * for a specific player.
	 *
	 * @param owner      parent window of the question dialog
	 * @param square     the question square
	 * @param playerName name of the player answering the question
	 * @return the resulting movement adjustment
	 * @throws IllegalArgumentException if the square is not a question square
	 */
	public int askQuestion(Window owner, Square square, String playerName) {

		if (square == null || !square.getType().isQuestionSquare()) {
			throw new IllegalArgumentException("Square must be a question square.");
		}

		return askQuestion(owner, square.getType().getQuestionDifficulty(), playerName);
	}
}
