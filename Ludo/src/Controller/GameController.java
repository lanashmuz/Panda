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
import javax.swing.SwingUtilities;
import java.util.Map;
import Model.PieceMovement.MovementStep;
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
import java.awt.SecondaryLoop;
import java.awt.Toolkit;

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
	private boolean movementInProgress;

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
		this.movementInProgress = false;

		BoardCreator creator = BoardCreator.forDifficulty(configuration.getDifficulty());

		this.board = creator.createBoard(configuration);
		this.gameState = new GameState(configuration, board.getCastles());
		this.pieceMovement = new PieceMovement();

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

		gameFrame.setOnBackToMainMenu(() -> {
			if (!movementInProgress) {
				gameFrame.dispose();
			}
		});

		gameFrame.addWindowListener(new WindowAdapter() {

			@Override
			public void windowClosing(WindowEvent e) {
				if (movementInProgress) {
					return;
				}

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
		if (gameEnded || movementInProgress || !hasMovementSupport() || turnManager == null
				|| playerRequestingRoll == null || !turnManager.canRollDice(playerRequestingRoll)) {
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

	    if (gameEnded || movementInProgress
	            || gameState.getPendingDiceResult() == null) {
	        return;
	    }

	    Player activePlayer = turnManager.getActivePlayer();
	    int usedStepsResult = gameState.getPendingDiceResult();
	    boolean wasSpecialUltraBoost =
	            turnManager.isSpecialUltraBoostTurnActive();

	    // Save piece positions before applying the move.
	    Map<Piece, MovementStep> previousPositions =
	            boardPanel.capturePiecePositions();

	    PieceMovement.MoveOutcome moveOutcome =
	            pieceMovement.movePieceWithOutcome(
	                    piece, activePlayer, board, gameState);

	    // Do not trigger any square effects if the piece did not move.
	    if (!moveOutcome.isMoved()) {
	        return;
	    }

	    gameState.clearPendingDiceResult();

	    movementInProgress = true;
	    dicePanel.setRollEnabled(false);

	    // Continue the game only after the animation finishes.
	    boardPanel.animateMovement(
	            piece,
	            moveOutcome.getMovementPath(),
	            previousPositions,
	            () -> processLanding(
	                    piece, boardPanel, activePlayer,
	                    usedStepsResult, wasSpecialUltraBoost,
	                    moveOutcome));
	}

	private void processLanding(
	        Piece piece,
	        BoardPanel boardPanel,
	        Player activePlayer,
	        int usedStepsResult,
	        boolean wasSpecialUltraBoost,
	        PieceMovement.MoveOutcome moveOutcome) {

	    processLandingChain(
	            boardPanel, activePlayer,
	            usedStepsResult, wasSpecialUltraBoost,
	            piece, activePlayer,
	            moveOutcome.getLandedSquare(), "");
	}

	// Continues special square effects after each movement.
	private void processLandingChain(
	        BoardPanel boardPanel,
	        Player activePlayer,
	        int usedStepsResult,
	        boolean wasSpecialUltraBoost,
	        Piece landingPiece,
	        Player landingPlayer,
	        Square landedSquare,
	        String surpriseStatusNote) {

	    if (checkAndHandleGameEnd(boardPanel)) {
	        movementInProgress = false;
	        return;
	    }

	    // Handle question squares.
	    if (landedSquare != null
	            && landedSquare.getType().isQuestionSquare()
	            && questionController != null) {

	        int questionSteps = questionController.askQuestion(
	                SwingUtilities.getWindowAncestor(boardPanel),
	                landedSquare, landingPlayer.getName());

	        // Save positions before applying the answer movement.
	        Map<Piece, MovementStep> previousPositions =
	                boardPanel.capturePiecePositions();

	        PieceMovement.MoveOutcome questionOutcome =
	                pieceMovement.movePieceSteps(
	                        landingPiece, questionSteps,
	                        board, gameState);

	        boardPanel.animateMovement(
	                landingPiece,
	                questionOutcome.getMovementPath(),
	                previousPositions,
	                () -> {

	                    int actualSteps =
	                            questionOutcome.getActualStepsMoved();

	                    if (actualSteps < Math.abs(questionSteps)) {

	                        ExitConfirmation.showMessage(
	                                gameFrame,
	                                "Question Movement",
	                                actualSteps == 0
	                                        ? "Your piece could not move."
	                                        : "Your piece moved only "
	                                                + actualSteps
	                                                + (actualSteps == 1
	                                                        ? " step."
	                                                        : " steps."));
	                    }

	                    Square nextLanding = questionOutcome.isMoved()
	                            ? questionOutcome.getLandedSquare()
	                            : null;

	                    processLandingChain(
	                            boardPanel, activePlayer,
	                            usedStepsResult, wasSpecialUltraBoost,
	                            landingPiece, landingPlayer,
	                            nextLanding, surpriseStatusNote);
	                });

	        return;
	    }

	    // Handle surprise squares.
	    if (landedSquare != null
	            && landedSquare.getType() == SquareType.SURPRISE
	            && landingPlayer == activePlayer) {

	        boolean hasImmediateExtraTurn =
	                !wasSpecialUltraBoost
	                && usedStepsResult == 6
	                && turnManager.getConsecutiveSixes() < 3
	                && !activePlayer.hasFinishedGame();

	        SurpriseContext context = new SurpriseContext(
	                board, gameState, pieceMovement, turnManager,
	                landingPlayer, landingPiece,
	                hasImmediateExtraTurn, stepsDie,
	                (player, pieces) ->
	                promptOpponentPieceSelection(
	                        player, pieces, boardPanel));

	        // Save positions before executing the surprise.
	        Map<Piece, MovementStep> previousPositions =
	                boardPanel.capturePiecePositions();

	        SurpriseOutcome surpriseOutcome =
	                surpriseManager.triggerRandomSurprise(context);

	        String updatedStatusNote = surpriseStatusNote
	                + " [" + surpriseOutcome.getSurpriseName()
	                + ": " + surpriseOutcome.getMessage() + "]";

	        Piece opponentPiece =
	                surpriseOutcome.getMovedOpponentPiece();

	        PieceMovement.MoveOutcome opponentOutcome =
	                surpriseOutcome.getOpponentMoveOutcome();

	        Piece animatedPiece;
	        Player animatedPlayer;
	        Square nextLanding;
	        List<MovementStep> movementPath;

	        // Handle movement of an opponent piece.
	        if (opponentPiece != null
	                && opponentOutcome != null
	                && opponentOutcome.isMoved()) {

	            animatedPiece = opponentPiece;

	            animatedPlayer = gameState.getConfiguration()
	                    .getPlayers().stream()
	                    .filter(p -> p.getColor()
	                            .equals(opponentPiece.getPlayerColor()))
	                    .findFirst()
	                    .orElseThrow();

	            nextLanding = opponentOutcome.getLandedSquare();
	            movementPath = opponentOutcome.getMovementPath();

	        } else {

	            // Handle movement of the triggering piece.
	            animatedPiece = landingPiece;
	            animatedPlayer = landingPlayer;

	            PieceMovement.MoveOutcome triggeringOutcome =
	                    surpriseOutcome.getTriggeringMoveOutcome();

	            movementPath = triggeringOutcome == null
	                    ? List.of()
	                    : triggeringOutcome.getMovementPath();

	            PiecePosition position =
	                    gameState.getPiecePosition(landingPiece);

	            nextLanding = surpriseOutcome.isPieceMoved()
	                    && position.getZone()
	                            == GameState.PieceZone.BOARD_PATH
	                    ? board.getPath(position.getPath())
	                            .get(position.getIndex())
	                    : null;
	        }

	        // Continue only after the surprise animation finishes.
	        boardPanel.animateMovement(
	                animatedPiece,
	                movementPath,
	                previousPositions,
	                () -> {

	                    ExitConfirmation.showMessage(
	                            gameFrame,
	                            "Surprise! "
	                                    + surpriseOutcome.getSurpriseName(),
	                            surpriseOutcome.getMessage());

	                    processLandingChain(
	                            boardPanel, activePlayer,
	                            usedStepsResult, wasSpecialUltraBoost,
	                            animatedPiece, animatedPlayer,
	                            nextLanding, updatedStatusNote);
	                });

	        return;
	    }

	    // Finalize the turn after all landing effects are complete.
	    turnManager.finalizeTurn(usedStepsResult);
	    refreshActivePlayerUI();

	    String skipNote =
	            formatTurnNotice(turnManager.consumeLastTurnNotice());

	    Player nextPlayer = turnManager.getActivePlayer();

	    if (turnManager.isSpecialUltraBoostTurnActive()) {

	        sidebarPanel.updateStatus(
	                activePlayer.getName()
	                + " triggered a Special UltraBoost Turn! Roll Steps + UltraBoost dice!");

	    } else if (nextPlayer.equals(activePlayer)) {

	        sidebarPanel.updateStatus(
	                activePlayer.getName()
	                + " rolled 6! Roll again." + surpriseStatusNote);

	    } else {

	        sidebarPanel.updateStatus(
	                activePlayer.getName()
	                + " moved a piece." + surpriseStatusNote
	                + skipNote + " " + nextPlayer.getName() + "'s turn.");
	    }

	    movementInProgress = false;
	    dicePanel.setRollEnabled(true);
	}
	
	private Optional<Piece> promptOpponentPieceSelection(
	        Player activePlayer,
	        List<Piece> eligiblePieces,
	        BoardPanel boardPanel) {

	    if (eligiblePieces.isEmpty()) {
	        return Optional.empty();
	    }

	    ExitConfirmation.showMessage(
	            gameFrame,
	            "Surprise! Push Opponent Back",
	            activePlayer.getName()
	                    + ", click a highlighted opponent's panda "
	                    + "on the board to move it backward.");

	    sidebarPanel.updateStatus(
	            activePlayer.getName()
	                    + ", select a highlighted opponent's panda.");

	    Piece[] selected = { null };

	    // Wait for a board selection without freezing the UI.
	    SecondaryLoop loop = Toolkit.getDefaultToolkit()
	            .getSystemEventQueue()
	            .createSecondaryLoop();

	    boardPanel.beginOpponentSelection(
	            eligiblePieces,
	            piece -> {

	                if (selected[0] == null
	                        && eligiblePieces.contains(piece)) {

	                    selected[0] = piece;
	                    loop.exit();
	                }
	            });

	    try {
	        loop.enter();
	    } finally {
	        boardPanel.endOpponentSelection();
	    }

	    return Optional.ofNullable(selected[0]);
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

		long durationSeconds = gameTimer != null
		        ? gameTimer.getElapsedSeconds() : 0;

		long hours = durationSeconds / 3600;
		long minutes = (durationSeconds % 3600) / 60;
		long seconds = durationSeconds % 60;

		String formattedDuration = String.format(
		        "%02d:%02d:%02d", hours, minutes, seconds);

		StringBuilder summary = new StringBuilder("Game Over!\n\n");

		summary.append("Difficulty: ")
		        .append(gameState.getConfiguration().getDifficulty())
		        .append("\n");

		summary.append("Game Duration: ")
		        .append(formattedDuration)
		        .append("\n\n");

		summary.append("Final Rankings:\n");

		for (int i = 0; i < rankedNames.size(); i++) {
		    summary.append(i + 1)
		            .append(". ")
		            .append(rankedNames.get(i))
		            .append("\n");
		}

		sidebarPanel.updateStatus("Game Over! Winner: " + rankedNames.get(0));

		ExitConfirmation.showMessage(
		        gameFrame, "Game Finished!", summary.toString().trim());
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
