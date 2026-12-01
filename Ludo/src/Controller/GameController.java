package Controller;

import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import javax.swing.JFrame;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;

import Model.BoardCreator;
import Model.BoostDie;
import Model.ExcelQuestionAdapter;
import Model.GameBoard;
import Model.GameConfiguration;
import Model.GameResult;
import Model.GameResultCsvWriter;
import Model.GameState;
import Model.GameState.PiecePosition;
import Model.GameTimer;
import Model.Piece;
import Model.PieceMovement;
import Model.Player;
import Model.QuestionRepository;
import Model.QuestionService;
import Model.Square;
import Model.SquareType;
import Model.StepsDie;
import Model.SurpriseContext;
import Model.SurpriseManager;
import Model.SurpriseOutcome;
import Model.UltraBoostDie;
import View.BoardPanel;
import View.DicePanel;
import View.ExitConfirmation;
import View.GameFrame;
import View.GameSetupFrame;
import View.GameSidebarPanel;

public class GameController {

	private final GameSetupFrame setupFrame;
	private TurnManager turnManager;
	private DicePanel dicePanel;
	private GameSidebarPanel sidebarPanel;
	private GameFrame gameFrame;
	private GameBoard board;
	private GameState gameState;
	private PieceMovement pieceMovement;
	private GameTimer gameTimer;
	// Coordinates educational questions during the game.
	private QuestionController questionController;
	private boolean gameEnded;

	private final StepsDie stepsDie = new StepsDie();
	private final BoostDie boostDie = new BoostDie();
	private final UltraBoostDie ultraBoostDie = new UltraBoostDie();
	private final SurpriseManager surpriseManager = new SurpriseManager();

	public GameController(GameSetupFrame setupFrame) {
		this.setupFrame = setupFrame;
		setupFrame.setOnStartGame(this::startGame);
	}

	private void startGame(GameConfiguration configuration) {

		// Reset the question controller for each new game.
		this.questionController = null;

		// Initialize questions only for supported games
		// that contain question squares.
		if ("Medium".equalsIgnoreCase(configuration.getDifficulty().trim())) {

			try {
				initializeQuestionSystem();

			} catch (IOException | RuntimeException e) {

				// Prevent starting a game without a valid question repository.
				ExitConfirmation.showWarning(setupFrame, "Question Repository Error",
						"Failed to load the question repository.");

				return;
			}
		}

		// Each new game has its own timer.
		this.gameTimer = new GameTimer();
		this.gameEnded = false;

		BoardCreator creator = BoardCreator.forDifficulty(configuration.getDifficulty());

		this.board = creator.createBoard(configuration);
		this.gameState = new GameState(configuration, board.getCastles());
		this.pieceMovement = new PieceMovement();
		;

		BoardPanel boardPanel = new BoardPanel(board);
		boardPanel.setGameState(gameState);

		this.dicePanel = new DicePanel(this, "Medium".equalsIgnoreCase(configuration.getDifficulty().trim()));

		this.sidebarPanel = new GameSidebarPanel(configuration.getPlayers(), dicePanel);

		this.gameFrame = new GameFrame(boardPanel, sidebarPanel);
		gameFrame.setDifficulty(configuration.getDifficulty());
		gameFrame.setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);

		javax.swing.Timer clockRefresh = new javax.swing.Timer(1000,
				e -> gameFrame.updateElapsedTime(gameTimer.getElapsedSeconds()));

		gameState.clearPendingDiceResult();

		boardPanel.setOnPieceSelected(piece -> attemptPieceMove(piece, boardPanel));

		gameFrame.setOnBackToMainMenu(gameFrame::dispose);

		gameFrame.addWindowListener(new WindowAdapter() {

			@Override
			public void windowClosing(WindowEvent e) {
				if (ExitConfirmation.confirmExit(gameFrame, !gameEnded)) {
					clockRefresh.stop();
					gameTimer.stop();
					System.exit(0);
				}
			}

			@Override
			public void windowClosed(WindowEvent e) {
				clockRefresh.stop();
				gameTimer.stop();
				setupFrame.setVisible(true);
			}
		});

		initializeGame(configuration.getPlayers());

		boolean movementSupported = hasMovementSupport();
		dicePanel.setRollEnabled(movementSupported);

		if (movementSupported) {
			sidebarPanel.updateStatus("Game started! " + turnManager.getActivePlayer().getName() + ", roll the dice.");
		} else {
			sidebarPanel.updateStatus("Movement is not available for this difficulty");
		}
		setupFrame.setVisible(false);

		gameTimer.start();
		gameFrame.updateElapsedTime(0);
		clockRefresh.start();

		gameFrame.setVisible(true);
	}

	// Initializes the question system using the Excel question repository.
	private void initializeQuestionSystem() throws IOException {

		Path filePath = Path.of("..", "question_Panda.xlsx");

		// Load questions through the repository interface.
		QuestionRepository repository = new ExcelQuestionAdapter(Files.newInputStream(filePath));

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
		if (gameEnded || !hasMovementSupport() || turnManager == null || playerRequestingRoll == null
				|| !turnManager.canRollDice(playerRequestingRoll)) {
			return;
		}

		dicePanel.setRollEnabled(false);
		Player rollingPlayer = turnManager.getActivePlayer();

		int stepsResult = stepsDie.roll();
		boolean isUltraBoostTurn = turnManager.isSpecialUltraBoostTurnActive();

		boolean medium = "Medium".equalsIgnoreCase(gameState.getConfiguration().getDifficulty().trim());

		Integer boostResult;
		int sharedSteps;

		if (isUltraBoostTurn) {
			boostResult = ultraBoostDie.roll();
			sharedSteps = pieceMovement.calculateUltraBoostSteps(stepsResult, boostResult);
			dicePanel.updateUltraBoostResults(stepsResult, boostResult, sharedSteps);
		} else if (medium) {
			boostResult = boostDie.roll();
			sharedSteps = pieceMovement.calculateMediumSteps(stepsResult, boostResult);
			dicePanel.updateDiceResults(stepsResult, boostResult, sharedSteps);
		} else {
			boostResult = null;
			sharedSteps = pieceMovement.calculateEasySteps(stepsResult);
			dicePanel.updateDiceResults(stepsResult, null, sharedSteps);
		}

		if (!turnManager.processDiceRoll(stepsResult)) {
			gameState.clearPendingDiceResult();
			dicePanel.showRollCancelled();
			refreshActivePlayerUI();

			String skipNote = formatTurnNotice(turnManager.consumeLastTurnNotice());
			sidebarPanel.updateStatus(rollingPlayer.getName() + " rolled three 6s! Turn lost." + skipNote + " "
					+ turnManager.getActivePlayer().getName() + "'s turn.");

			dicePanel.setRollEnabled(true);
			return;
		}

		if (isUltraBoostTurn) {
			gameState.setPendingUltraBoostResults(stepsResult, boostResult);
		} else if (boostResult == null) {
			gameState.setPendingDiceResult(stepsResult);
		} else {
			gameState.setPendingDiceResults(stepsResult, boostResult);
		}

		if (turnManager.hasLegalMove(rollingPlayer, board, gameState, pieceMovement)) {

			sidebarPanel.updateStatus(rollingPlayer.getName() + ", select an eligible piece to move.");
			return;
		}

		gameState.clearPendingDiceResult();
		turnManager.finalizeTurn(stepsResult);
		refreshActivePlayerUI();

		String skipNote = formatTurnNotice(turnManager.consumeLastTurnNotice());
		boolean rollsAgain = !isUltraBoostTurn && stepsResult == 6
				&& turnManager.getActivePlayer().equals(rollingPlayer);

		sidebarPanel.updateStatus(rollsAgain ? rollingPlayer.getName() + " has no legal move. Roll again!"
				: rollingPlayer.getName() + " has no legal move." + skipNote + " "
						+ turnManager.getActivePlayer().getName() + "'s turn.");

		dicePanel.setRollEnabled(true);
	}

	private void attemptPieceMove(Piece piece, BoardPanel boardPanel) {

		if (gameEnded || gameState.getPendingDiceResult() == null) {
			return;
		}

		Player activePlayer = turnManager.getActivePlayer();
		int usedStepsResult = gameState.getPendingDiceResult();
		boolean wasSpecialUltraBoost = turnManager.isSpecialUltraBoostTurnActive();

		PieceMovement.MoveOutcome moveOutcome = pieceMovement.movePieceWithOutcome(piece, activePlayer, board,
				gameState);

		// Do not trigger any square effects if the piece did not move.
		if (!moveOutcome.isMoved()) {
			return;
		}

		gameState.clearPendingDiceResult();
		boardPanel.repaint();

		if (checkAndHandleGameEnd(boardPanel)) {
			return;
		}

		String surpriseStatusNote = "";
		Square landedSquare = moveOutcome.getLandedSquare();

		// Track the piece and player involved in each landing.
		Piece landingPiece = piece;
		Player landingPlayer = activePlayer;

		// Process special squares until no further movement occurs.
		while (landedSquare != null) {

			if (landedSquare.getType().isQuestionSquare() && questionController != null) {

				// Present a question and apply the answer movement.
				int questionSteps = questionController.askQuestion(SwingUtilities.getWindowAncestor(boardPanel),
						landedSquare, landingPlayer.getName());

				PieceMovement.MoveOutcome questionOutcome = pieceMovement.movePieceSteps(landingPiece, questionSteps,
						board, gameState);

				boardPanel.repaint();

				// Report movement restrictions.
				int actualSteps = questionOutcome.getActualStepsMoved();

				if (actualSteps < Math.abs(questionSteps)) {
					ExitConfirmation.showMessage(gameFrame, "Question Movement", actualSteps == 0
							? "Your piece could not move."
							: "Your piece moved only " + actualSteps + (actualSteps == 1 ? " step." : " steps."));
				}

				// Stop processing if the game has ended.
				if (checkAndHandleGameEnd(boardPanel)) {
					return;
				}

				// Stop the chain if the piece did not move.
				if (!questionOutcome.isMoved()) {
					break;
				}

				// Process the new landing square.
				landedSquare = questionOutcome.getLandedSquare();

			} else if (landedSquare.getType() == SquareType.SURPRISE) {

				// Temporarily stop opponent surprise chains until turn rules are agreed.
				if (landingPlayer != activePlayer) {
					break;
				}

				boolean hasImmediateExtraTurn = !wasSpecialUltraBoost && usedStepsResult == 6
						&& turnManager.getConsecutiveSixes() < 3 && !activePlayer.hasFinishedGame();

				SurpriseContext context = new SurpriseContext(board, gameState, pieceMovement, turnManager,
						landingPlayer, landingPiece, hasImmediateExtraTurn, stepsDie,
						this::promptOpponentPieceSelection);

				SurpriseOutcome surpriseOutcome = surpriseManager.triggerRandomSurprise(context);

				boardPanel.repaint();

				ExitConfirmation.showMessage(gameFrame, "Surprise! " + surpriseOutcome.getSurpriseName(),
						surpriseOutcome.getMessage());

				surpriseStatusNote += " [" + surpriseOutcome.getSurpriseName() + ": " + surpriseOutcome.getMessage()
						+ "]";

				// Stop processing if the game has ended.
				if (checkAndHandleGameEnd(boardPanel)) {
					return;
				}

				// Continue processing if an opponent piece moved.
				Piece opponentPiece = surpriseOutcome.getMovedOpponentPiece();

				PieceMovement.MoveOutcome opponentOutcome = surpriseOutcome.getOpponentMoveOutcome();

				if (opponentPiece != null && opponentOutcome != null && opponentOutcome.isMoved()) {

					landingPiece = opponentPiece;

					// Find the owner of the moved piece by its color.
					landingPlayer = gameState.getConfiguration().getPlayers().stream()
							.filter(p -> p.getColor().equals(opponentPiece.getPlayerColor())).findFirst().orElseThrow();

					landedSquare = opponentOutcome.getLandedSquare();

					continue;
				}

				// Stop the chain if the triggering piece did not move.
				if (!surpriseOutcome.isPieceMoved()) {
					break;
				}

				// Retrieve the new position after the surprise.
				PiecePosition position = gameState.getPiecePosition(landingPiece);

				// Special squares exist only on shared board paths.
				if (position.getZone() != GameState.PieceZone.BOARD_PATH) {
					break;
				}

				landedSquare = board.getPath(position.getPath()).get(position.getIndex());

			} else {

				// Regular squares do not trigger additional events.
				break;
			}
		}

		turnManager.finalizeTurn(usedStepsResult);
		refreshActivePlayerUI();

		String skipNote = formatTurnNotice(turnManager.consumeLastTurnNotice());

		Player nextPlayer = turnManager.getActivePlayer();

		if (turnManager.isSpecialUltraBoostTurnActive()) {
			sidebarPanel.updateStatus(
					activePlayer.getName() + " triggered a Special UltraBoost Turn! Roll Steps + UltraBoost dice!");

		} else if (nextPlayer.equals(activePlayer)) {
			sidebarPanel.updateStatus(activePlayer.getName() + " rolled 6! Roll again." + surpriseStatusNote);

		} else {
			sidebarPanel.updateStatus(activePlayer.getName() + " moved a piece." + surpriseStatusNote + skipNote + " "
					+ nextPlayer.getName() + "'s turn.");
		}

		dicePanel.setRollEnabled(true);
	}

	private Optional<Piece> promptOpponentPieceSelection(Player activePlayer, List<Piece> eligiblePieces) {

		if (eligiblePieces.isEmpty()) {
			return Optional.empty();
		}

		String[] labels = new String[eligiblePieces.size()];
		for (int i = 0; i < eligiblePieces.size(); i++) {
			Piece candidate = eligiblePieces.get(i);
			PiecePosition pos = gameState.getPiecePosition(candidate);
			String ownerName = gameState.getConfiguration().getPlayers().stream()
					.filter(p -> p.getColor().equals(candidate.getPlayerColor())).map(Player::getName).findFirst()
					.orElse(candidate.getPlayerColor());

			labels[i] = ownerName + " (" + candidate.getPlayerColor() + ") - Panda #" + (candidate.getId() + 1) + " ["
					+ pos.getZone() + " #" + pos.getIndex() + "]";
		}

		Object choice = JOptionPane.showInputDialog(gameFrame,
				activePlayer.getName() + ", select an opponent's piece to push backward:",
				"Surprise: Push Opponent Back", JOptionPane.QUESTION_MESSAGE, null, labels, labels[0]);

		if (choice != null) {
			for (int i = 0; i < labels.length; i++) {
				if (labels[i].equals(choice)) {
					return Optional.of(eligiblePieces.get(i));
				}
			}
		}

		return Optional.of(eligiblePieces.get(0));
	}

	private boolean checkAndHandleGameEnd(BoardPanel boardPanel) {
		// Prevent processing and saving an already completed game.
		if (gameEnded) {
			return true;
		}
		List<Player> allPlayers = gameState.getConfiguration().getPlayers();
		List<Player> finished = gameState.getFinishedRanking();

		if (finished.size() < allPlayers.size() - 1) {
			return false;
		}

		gameEnded = true;
		if (gameTimer != null && gameTimer.isRunning()) {
			gameTimer.stop();
		}
		if (dicePanel != null) {
			dicePanel.setRollEnabled(false);
		}

		// Add players according to their finishing order.
		List<String> rankedNames = new ArrayList<>();

		for (Player p : finished) {
			rankedNames.add(p.getName());
		}

		// Add the remaining player using their unique color.
		for (Player p : allPlayers) {

			boolean alreadyRanked = finished.stream().anyMatch(f -> f.getColor().equals(p.getColor()));

			if (!alreadyRanked) {
				p.setFinishedGame(true);
				rankedNames.add(p.getName());
			}
		}

		saveCompletedGameResult(rankedNames);
		boardPanel.repaint();

		StringBuilder summary = new StringBuilder("Game Over! Final Rankings:\n");
		for (int i = 0; i < rankedNames.size(); i++) {
			summary.append(i + 1).append(". ").append(rankedNames.get(i)).append("\n");
		}

		sidebarPanel.updateStatus("Game Over! Winner: " + rankedNames.get(0));
		ExitConfirmation.showMessage(gameFrame, "Game Finished!", summary.toString().trim());
		return true;
	}

	private void saveCompletedGameResult(List<String> rankedNames) {
		try {
			GameResultCsvWriter writer = new GameResultCsvWriter(Path.of("game-history.csv"));
			long nextId = writer.getNextGameId();
			GameResult result = new GameResult(nextId, gameState.getConfiguration().getDifficulty(),
					LocalDateTime.now(), rankedNames, gameTimer != null ? gameTimer.getElapsedSeconds() : 0);
			writer.append(result);
		} catch (IOException ex) {
			System.err.println("Could not save game history: " + ex.getMessage());
		}
	}

	private String formatTurnNotice(String notice) {
		return notice == null || notice.isBlank() ? "" : " (" + notice + ")";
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
				&& ("Easy".equalsIgnoreCase(difficulty.trim()) || "Medium".equalsIgnoreCase(difficulty.trim()));
	}

	public TurnManager getTurnManager() {
		return turnManager;
	}

}
