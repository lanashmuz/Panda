package Controller;

import java.awt.event.WindowAdapter;
import Model.StepsDie;
import java.awt.event.WindowEvent;
import java.util.List;

import Model.BoardCreator;
import Model.GameBoard;
import Model.GameConfiguration;
import Model.GameState;
import Model.PieceMovement;
import Model.Player;
import View.DicePanel;
import View.GameSetupFrame;
import View.BoardPanel;
import View.GameFrame;
import View.GameSidebarPanel;
import Model.GameTimer;
import javax.swing.JFrame;
import View.ExitConfirmation;
import Model.BoostDie;
import Model.Piece;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import Model.Square;
import Model.GameState.PiecePosition;
import Model.GameState.PieceZone;
import Model.ExcelQuestionAdapter;
import Model.QuestionRepository;
import Model.QuestionService;
import javax.swing.SwingUtilities;

public class GameController {

	private final GameSetupFrame setupFrame;
	private TurnManager turnManager;
	private DicePanel dicePanel;
	private GameSidebarPanel sidebarPanel;
	private GameBoard board;
	private GameState gameState;
	private PieceMovement pieceMovement;
	private GameTimer gameTimer;
	// Coordinates educational questions during the game.
	private QuestionController questionController;
	private final StepsDie stepsDie = new StepsDie();
	private final BoostDie boostDie = new BoostDie();

	public GameController(GameSetupFrame setupFrame) {
		this.setupFrame = setupFrame;
		setupFrame.setOnStartGame(this::startGame);
	}

	private void startGame(GameConfiguration configuration) {

	    // Reset the question controller for each new game.
	    this.questionController = null;

	    // Initialize questions only for supported games
	    // that contain question squares.
	    if ("Medium".equalsIgnoreCase(
	            configuration.getDifficulty().trim())) {

	        try {
	            initializeQuestionSystem();

	        } catch (IOException | RuntimeException e) {

	            // Prevent starting a game without a valid question repository.
	            ExitConfirmation.showWarning(
	                    setupFrame,
	                    "Question Repository Error",
	                    "Failed to load the question repository.");

	            return;
	        }
	    }

	    // Each new game has its own timer.
	    this.gameTimer = new GameTimer();
		
		// Each new game has its own timer.
		this.gameTimer = new GameTimer();

		// Create the selected board through Factory Method.
		BoardCreator creator = BoardCreator.forDifficulty(
				configuration.getDifficulty());

		this.board = creator.createBoard(configuration);
		this.gameState = new GameState(configuration, board.getCastles());
		this.pieceMovement = new PieceMovement();

		// Display the board inside the shared game screen.
		BoardPanel boardPanel = new BoardPanel(board);
		boardPanel.setGameState(gameState);

		// Create the dice panel
		this.dicePanel = new DicePanel(this,
				"Medium".equalsIgnoreCase(
						configuration.getDifficulty().trim()));

		// Create the sidebar with player information and dice
		this.sidebarPanel = new GameSidebarPanel(configuration.getPlayers(), dicePanel);

		// Create the general game window
		GameFrame gameFrame = new GameFrame(boardPanel, sidebarPanel);

		gameFrame.setDifficulty(configuration.getDifficulty());

		// Let the controller handle exit confirmation.
		gameFrame.setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);

		// Refresh the clock display every second.
		// GameTimer measures the actual duration independently.
		javax.swing.Timer clockRefresh = new javax.swing.Timer(1000,
				e -> gameFrame.updateElapsedTime(gameTimer.getElapsedSeconds()));

		gameState.clearPendingDiceResult();

		boardPanel.setOnPieceSelected(
				piece -> attemptPieceMove(piece, boardPanel));

		gameFrame.setOnBackToMainMenu(gameFrame::dispose);

		gameFrame.addWindowListener(new WindowAdapter() {

			@Override
			public void windowClosing(WindowEvent e) {
				// Confirm before exiting an active game.
				if (ExitConfirmation.confirmExit(gameFrame, true)) {
					clockRefresh.stop();
					gameTimer.stop();
					System.exit(0);
				}
			}

			@Override
			public void windowClosed(WindowEvent e) {
				// The Back button disposes the frame and returns to Game Setup.
				clockRefresh.stop();
				gameTimer.stop();
				setupFrame.setVisible(true);
			}
		});

		initializeGame(configuration.getPlayers());

		boolean movementSupported = hasMovementSupport();
		dicePanel.setRollEnabled(movementSupported);

		if (movementSupported) {
			sidebarPanel.updateStatus(
					"Game started! "
							+ turnManager.getActivePlayer().getName()
							+ ", roll the dice.");
		} else {
			sidebarPanel.updateStatus("Movement is not available for this difficulty");
		}
		setupFrame.setVisible(false);

		// Start the game timer and its visual refresh.
		gameTimer.start();
		gameFrame.updateElapsedTime(0);
		clockRefresh.start();

		gameFrame.setVisible(true);
	}
	
	/**
	 * Initializes the question system using the Excel question repository.
	 *
	 * @throws IOException if the question file cannot be read
	 */
	private void initializeQuestionSystem() throws IOException {

	    Path filePath = Path.of("..", "question_Panda.xlsx");

	    // Load questions through the repository interface.
	    QuestionRepository repository = new ExcelQuestionAdapter(
	            Files.newInputStream(filePath));

	    // Create the service responsible for question logic.
	    QuestionService service = new QuestionService(repository);

	    // Create the controller responsible for question presentation.
	    this.questionController = new QuestionController(service);
	}
	
	public void initializeGame(List<Player> players) {
		this.turnManager = new TurnManager(players);
		refreshActivePlayerUI();
	}

	public void attemptDiceRoll(Player playerRequestingRoll) {
		if (!hasMovementSupport() || turnManager == null
				|| playerRequestingRoll == null
				|| !turnManager.canRollDice(playerRequestingRoll)) {
			return;
		}

		dicePanel.setRollEnabled(false);
		Player rollingPlayer = turnManager.getActivePlayer();

		int stepsResult = stepsDie.roll();

		boolean medium = "Medium".equalsIgnoreCase(
				gameState.getConfiguration().getDifficulty().trim());

		Integer boostResult = medium ? boostDie.roll() : null;

		int sharedSteps = boostResult == null
				? pieceMovement.calculateEasySteps(stepsResult)
				: pieceMovement.calculateMediumSteps(
						stepsResult, boostResult);

		dicePanel.updateDiceResults(
				stepsResult, boostResult, sharedSteps);

		if (!turnManager.processDiceRoll(stepsResult)) {
			gameState.clearPendingDiceResult();
			dicePanel.showRollCancelled();
			refreshActivePlayerUI();

			sidebarPanel.updateStatus(
					rollingPlayer.getName() + " rolled three 6s! Turn lost. "
							+ turnManager.getActivePlayer().getName()
							+ "'s turn.");

			dicePanel.setRollEnabled(true);
			return;
		}

		// Store both original results before checking legal moves.
		if (boostResult == null) {
			gameState.setPendingDiceResult(stepsResult);
		} else {
			gameState.setPendingDiceResults(stepsResult, boostResult);
		}

		if (turnManager.hasLegalMove(
				rollingPlayer, board, gameState, pieceMovement)) {

			sidebarPanel.updateStatus(
					rollingPlayer.getName()
							+ ", select an eligible piece to move.");
			return;
		}

		gameState.clearPendingDiceResult();
		turnManager.finalizeTurn(stepsResult);
		refreshActivePlayerUI();

		sidebarPanel.updateStatus(stepsResult == 6
				? rollingPlayer.getName()
						+ " has no legal move. Roll again!"
				: rollingPlayer.getName() + " has no legal move. "
						+ turnManager.getActivePlayer().getName()
						+ "'s turn.");

		dicePanel.setRollEnabled(true);
	}

	private void attemptPieceMove(Piece piece, BoardPanel boardPanel) {
		if (gameState.getPendingDiceResult() == null) {
			return;
		}

		Player activePlayer = turnManager.getActivePlayer();
		int usedStepsResult = gameState.getPendingDiceResult();

		if (!pieceMovement.movePiece(
				piece, activePlayer, board, gameState)) {
			return;
		}

		gameState.clearPendingDiceResult();
		boardPanel.repaint();
		
		// Check whether the moved piece landed on a question square.
		Square questionSquare = getLandedQuestionSquare(piece);

		// Present a question to the active player before ending the turn.
		if (questionSquare != null && questionController != null) {

		    questionController.askQuestion(
		            SwingUtilities.getWindowAncestor(boardPanel),
		            questionSquare,
		            activePlayer.getName());
		}
		
		// Extra rolls depend on Steps, not the calculated movement.
		turnManager.finalizeTurn(usedStepsResult);
		refreshActivePlayerUI();

		sidebarPanel.updateStatus(usedStepsResult == 6
				? activePlayer.getName() + " rolled 6! Roll again."
				: activePlayer.getName() + " moved a piece. "
						+ turnManager.getActivePlayer().getName()
						+ "'s turn.");

		dicePanel.setRollEnabled(true);
	}
	
	// Returns the question square the piece landed on, if one exists.
	private Square getLandedQuestionSquare(Piece piece) {

	    PiecePosition position = gameState.getPiecePosition(piece);

	    // Question squares exist only on the shared board paths.
	    if (position.getZone() != PieceZone.BOARD_PATH) {
	        return null;
	    }

	    // Retrieve the square from the piece's current path and index.
	    Square square = board.getPath(position.getPath())
	            .get(position.getIndex());

	    // Return the square only if it triggers a question.
	    if (square.getType().isQuestionSquare()) {
	        return square;
	    }

	    return null;
	}
	// Helper to safely re-enable dice from controller if needed
	private void boardFrameSetDiceRollEnabled(boolean enabled) {
		if (dicePanel != null) {
			dicePanel.setRollEnabled(enabled);
		}
	}

	public void refreshActivePlayerUI() {

		if (turnManager == null) {
			return;
		}

		Player activePlayer = turnManager.getActivePlayer();

		if (dicePanel != null) {
			dicePanel.updateActivePlayerDisplay(activePlayer.getName());
		}

		if (sidebarPanel != null) {
			sidebarPanel.updateActivePlayer(activePlayer);
		}
	}

	/** Keeps dice inactive for board previews until their movement is supported. */
	private boolean hasMovementSupport() {
		if (gameState == null) {
			return false;
		}

		String difficulty = gameState.getConfiguration().getDifficulty();

		return difficulty != null
				&& ("Easy".equalsIgnoreCase(difficulty.trim())
						|| "Medium".equalsIgnoreCase(difficulty.trim()));
	}

	public TurnManager getTurnManager() {
		return turnManager;
	}
}