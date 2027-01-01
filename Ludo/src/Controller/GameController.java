package Controller;

import java.awt.SecondaryLoop;
import java.awt.Toolkit;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import javax.swing.JFrame;
import javax.swing.SwingUtilities;

import Model.BoardCreator;
import Model.BoostDie;
import Model.DiceRollOutcome;
import Model.DiceRollStrategy;
import Model.GameBoard;
import Model.GameConfiguration;
import Model.GameResult;
import Model.GameResultCsvWriter;
import Model.GameState;
import Model.GameState.PiecePosition;
import Model.GameTimer;
import Model.Piece;
import Model.PieceMovement;
import Model.PieceMovement.MoveRejection;
import Model.PieceMovement.MovementStep;
import Model.Player;
import Model.QuestionRepository;
import Model.QuestionService;
import Model.Square;
import Model.SquareType;
import Model.StepsDie;
import Model.SurpriseContext;
import Model.SurpriseManager;
import Model.SurpriseOutcome;
import Model.SurpriseStrategy;
import Model.UltraBoostDie;
import View.BoardPanel;
import View.DicePanel;
import View.ExitConfirmation;
import View.GameFrame;
import View.GameResultsDialog;
import View.GameSetupFrame;
import View.GameSidebarPanel;
import View.MoveFeedback;
import View.SurpriseDialog;
import View.WindowManager;

public class GameController {

    private final GameSetupFrame setupFrame;
    private final QuestionRepository questionRepository;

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

    public GameController(
            GameSetupFrame setupFrame,
            QuestionRepository questionRepository) {

        this.setupFrame = setupFrame;

        this.questionRepository =
                Objects.requireNonNull(questionRepository);

        setupFrame.setOnStartGame(this::startGame);
    }

    private void startGame(GameConfiguration configuration) {

        // Reset the question controller for each new game.
        this.questionController = null;

        String difficulty = configuration.getDifficulty().trim();

        boolean medium = "Medium".equalsIgnoreCase(difficulty);
        boolean hard = "Hard".equalsIgnoreCase(difficulty);

        // Initialize the question system for Medium and Hard games.
        if (medium || hard) {

            initializeQuestionSystem();
        }

        // Each new game has its own timer.
        this.gameTimer = new GameTimer();
        this.gameEnded = false;
        this.movementInProgress = false;

        BoardCreator creator =
                BoardCreator.forDifficulty(configuration.getDifficulty());

        this.board = creator.createBoard(configuration);

        this.gameState =
                new GameState(configuration, board.getCastles());

        this.pieceMovement = new PieceMovement();

        BoardPanel boardPanel = new BoardPanel(board);

        boardPanel.setGameState(gameState);

        // Register the board as an observer of game state changes.
        gameState.addObserver(boardPanel);

        this.dicePanel = new DicePanel(this, medium || hard);

        if (hard) {

            this.dicePanel.showUltraBoostCaption();
        }

        this.sidebarPanel = new GameSidebarPanel(
                configuration.getPlayers(), dicePanel);

        this.gameFrame = new GameFrame(boardPanel, sidebarPanel);

        gameFrame.setDifficulty(configuration.getDifficulty());
        gameFrame.setEnvironment(setupFrame.getSelectedEnvironment());
        gameFrame.setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);

        // Keep the timer and window associated with this game.
        final GameTimer currentTimer = gameTimer;
        final GameFrame currentFrame = gameFrame;

        javax.swing.Timer clockRefresh =
                new javax.swing.Timer(
                        1000,
                        e -> currentFrame.updateElapsedTime(
                                currentTimer.getElapsedSeconds()));

        gameState.clearPendingDiceResult();

        boardPanel.setOnPieceSelected(
                piece -> attemptPieceMove(piece, boardPanel));
        boardPanel.setMovePreviewProvider(this::previewNormalMove);

        gameFrame.setOnBackToMainMenu(() -> {

            // Keep the existing input lock during dice and movement animations.
            if (movementInProgress || dicePanel.isRollAnimating()) {
                return;
            }

            if (!gameEnded && !ExitConfirmation.confirmLeaveGame(currentFrame)) {
                return;
            }

            // Leaving an unfinished game never calls the history save path.
            clockRefresh.stop();
            currentTimer.stop();
            WindowManager.switchTo(currentFrame, setupFrame);
            currentFrame.dispose();
        });

        initializeGame(configuration.getPlayers());

        // Keep references to the observers of this game.
        final TurnManager currentTurns = turnManager;
        final DicePanel currentDicePanel = dicePanel;
        final GameSidebarPanel currentSidebarPanel = sidebarPanel;
        final GameState currentState = gameState;

        gameFrame.addWindowListener(new WindowAdapter() {

            @Override
            public void windowClosing(WindowEvent e) {

                if (movementInProgress
                        || currentDicePanel.isRollAnimating()) {

                    return;
                }

                if (ExitConfirmation.confirmExit(gameFrame, !gameEnded)) {

                    clockRefresh.stop();
                    currentTimer.stop();

                    System.exit(0);
                }
            }

            @Override
            public void windowClosed(WindowEvent e) {

                clockRefresh.stop();
                currentTimer.stop();

                // Unregister observers when the game window closes.
                currentTurns.removeObserver(currentDicePanel);
                currentTurns.removeObserver(currentSidebarPanel);

                currentState.removeObserver(boardPanel);
                currentState.removeObserver(currentDicePanel);
                currentState.removeObserver(currentSidebarPanel);
            }
        });

        boolean movementSupported = hasMovementSupport();

        dicePanel.setRollEnabled(movementSupported);

        if (movementSupported) {

            sidebarPanel.updateStatus(
                    "Game started! "
                            + turnManager.getActivePlayer().getName()
                            + ", roll the dice.");

        } else {

            sidebarPanel.updateStatus(
                    "Movement is not available for this difficulty");
        }

        gameTimer.start();
        gameFrame.updateElapsedTime(0);
        clockRefresh.start();

        WindowManager.switchTo(setupFrame, gameFrame);
    }

    // Initializes the question system using the shared repository.
    private void initializeQuestionSystem() {

        QuestionService service =
                new QuestionService(questionRepository);

        this.questionController = new QuestionController(service);
    }

    public void initializeGame(List<Player> players) {

        this.turnManager = new TurnManager(players);

        if (dicePanel != null) {

            turnManager.addObserver(dicePanel);

            if (gameState != null) {

                gameState.addObserver(dicePanel);
            }
        }

        if (sidebarPanel != null) {

            turnManager.addObserver(sidebarPanel);

            if (gameState != null) {

                gameState.addObserver(sidebarPanel);
            }
        }

        initializeActivePlayerUI();
    }

    // Synchronous entry point retained for gameplay integration checks.
    public void attemptDiceRoll(Player playerRequestingRoll) {

        attemptDiceRoll(playerRequestingRoll, false);
    }

    // The normal UI reveals the result through the dice animation.
    public void attemptAnimatedDiceRoll(Player playerRequestingRoll) {

        attemptDiceRoll(playerRequestingRoll, true);
    }

    private void attemptDiceRoll(
            Player playerRequestingRoll,
            boolean animate) {

        if (gameEnded
                || movementInProgress
                || dicePanel == null
                || dicePanel.isRollAnimating()
                || !hasMovementSupport()
                || turnManager == null
                || playerRequestingRoll == null
                || !turnManager.canRollDice(playerRequestingRoll)) {

            return;
        }

        dicePanel.setRollEnabled(false);

        Player rollingPlayer = turnManager.getActivePlayer();

        String difficulty =
                gameState.getConfiguration().getDifficulty().trim();

        // Select the appropriate dice strategy for the current turn.
        DiceRollStrategy diceStrategy = DiceRollStrategy.forTurn(
                difficulty,
                turnManager.isSpecialUltraBoostTurnActive());

        // Generate the actual roll result once.
        DiceRollOutcome rollOutcome = diceStrategy.roll(
                stepsDie,
                boostDie,
                ultraBoostDie,
                pieceMovement);

        if (animate) {

            sidebarPanel.updateStatus(
                    rollingPlayer.getName()
                            + " is rolling the dice...");

            // Prevent applying an old roll to a new game.
            DicePanel currentDicePanel = dicePanel;

            TurnManager currentTurns = turnManager;

            GameState currentState = gameState;

            dicePanel.animateRoll(
                    rollOutcome.stepsResult(),
                    rollOutcome.boostResult(),
                    rollOutcome.ultraBoost(),
                    () -> {

                        if (!gameEnded
                                && dicePanel == currentDicePanel
                                && turnManager == currentTurns
                                && gameState == currentState
                                && currentTurns.canRollDice(rollingPlayer)) {

                            completeDiceRoll(
                                    rollingPlayer,
                                    diceStrategy,
                                    rollOutcome);
                        }
                    });

        } else {

            completeDiceRoll(
                    rollingPlayer,
                    diceStrategy,
                    rollOutcome);
        }
    }

    private void completeDiceRoll(
            Player rollingPlayer,
            DiceRollStrategy diceStrategy,
            DiceRollOutcome rollOutcome) {

        int stepsResult = rollOutcome.stepsResult();

        // Display the actual dice results.
        if (rollOutcome.ultraBoost()) {

            dicePanel.updateUltraBoostResults(
                    stepsResult,
                    rollOutcome.boostResult(),
                    rollOutcome.sharedSteps());

        } else {

            dicePanel.updateDiceResults(
                    stepsResult,
                    rollOutcome.boostResult(),
                    rollOutcome.sharedSteps());
        }

        // Handle a cancelled turn after three consecutive sixes.
        if (!turnManager.processDiceRoll(stepsResult)) {

            gameState.clearPendingDiceResult();

            dicePanel.showRollCancelled();
            syncDiceDisplayForCurrentTurn();

            String skipNote = formatTurnNotice(
                    turnManager.consumeLastTurnNotice());

            sidebarPanel.updateStatus(
                    rollingPlayer.getName()
                            + " rolled three 6s! Turn lost."
                            + skipNote
                            + " "
                            + turnManager.getActivePlayer().getName()
                            + "'s turn.");

            dicePanel.setRollEnabled(true);

            return;
        }

        // Apply the roll to the game state using the selected strategy.
        diceStrategy.applyToState(rollOutcome, gameState);

        if (turnManager.hasLegalMove(
                rollingPlayer,
                board,
                gameState,
                pieceMovement)) {

            // Green feedback when at least one legal move is available.
            sidebarPanel.showSuccess(
                    "Move Available",
                    rollingPlayer.getName()
                            + ", select an eligible piece to move.");

            return;
        }

        // Read the reasons before clearing the pending roll.
        EnumSet<MoveRejection> reasons =
                EnumSet.noneOf(MoveRejection.class);

        for (Piece piece : gameState.getPieces()) {

            MoveRejection reason =
                    pieceMovement.getMoveRejection(
                            piece,
                            rollingPlayer,
                            board,
                            gameState);

            if (reason != MoveRejection.NOT_YOUR_PIECE
                    && reason != MoveRejection.NONE) {

                reasons.add(reason);
            }
        }

        String reasonDetail =
                MoveFeedback.forNoLegalMove(reasons);

        gameState.clearPendingDiceResult();

        turnManager.finalizeTurn(stepsResult);
        syncDiceDisplayForCurrentTurn();

        String skipNote = formatTurnNotice(
                turnManager.consumeLastTurnNotice());

        boolean rollsAgain =
                stepsResult == 6
                        && turnManager.getActivePlayer()
                                .equals(rollingPlayer);

        String nextTurn = rollsAgain
                ? "Roll again!"
                : (skipNote + " "
                        + turnManager.getActivePlayer().getName()
                        + "'s turn.").trim();

        // Orange feedback when no legal move is available.
        sidebarPanel.showNoLegalMove(
                rollingPlayer.getName()
                        + " cannot move"
                        + reasonDetail
                        + ".\n"
                        + nextTurn);

        dicePanel.setRollEnabled(true);
    }

    /** Allows a preview only in the same normal-move phase as piece selection. */
    private List<MovementStep> previewNormalMove(Piece piece) {
        if (gameEnded || movementInProgress
                || dicePanel == null || dicePanel.isRollAnimating()
                || turnManager == null || gameState == null
                || pieceMovement == null || !hasMovementSupport()) {
            return List.of();
        }
        return pieceMovement.previewMovePath(piece, turnManager.getActivePlayer(),
                board, gameState);
    }

    private void attemptPieceMove(
            Piece piece,
            BoardPanel boardPanel) {

        if (gameEnded
                || movementInProgress
                || dicePanel.isRollAnimating()) {

            return;
        }

        Player activePlayer = turnManager.getActivePlayer();

        // Guide the player if the dice have not been rolled yet.
        if (gameState.getPendingDiceResult() == null) {

            if (turnManager.canRollDice(activePlayer)) {

                sidebarPanel.updateStatus(
                        activePlayer.getName()
                                + ": "
                                + MoveFeedback.forSelection(
                                        MoveRejection.ROLL_REQUIRED));
            }

            return;
        }

        int usedStepsResult = gameState.getPendingDiceResult();

        boolean wasSpecialUltraBoost =
                turnManager.isSpecialUltraBoostTurnActive();

        // Save piece positions before applying the move.
        Map<Piece, MovementStep> previousPositions =
                boardPanel.capturePiecePositions();

        PieceMovement.MoveOutcome moveOutcome =
                pieceMovement.movePieceWithOutcome(
                        piece,
                        activePlayer,
                        board,
                        gameState);

        // Do not trigger any square effects if the piece did not move.
        if (!moveOutcome.isMoved()) {

            MoveRejection reason =
                    pieceMovement.getMoveRejection(
                            piece,
                            activePlayer,
                            board,
                            gameState);

            sidebarPanel.showInvalidMove(
                    activePlayer.getName()
                            + ": "
                            + MoveFeedback.forSelection(reason));

            return;
        }

        gameState.clearPendingDiceResult();

        // Green feedback while a valid piece movement is performed.
        sidebarPanel.showSuccess(
                "Valid Move",
                activePlayer.getName()
                        + " is moving a piece...");

        movementInProgress = true;

        dicePanel.setRollEnabled(false);

        // Continue the game only after the animation finishes.
        boardPanel.animateMovement(
                piece,
                moveOutcome.getMovementPath(),
                previousPositions,
                () -> processLanding(
                        piece,
                        boardPanel,
                        activePlayer,
                        usedStepsResult,
                        wasSpecialUltraBoost,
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
                boardPanel,
                activePlayer,
                usedStepsResult,
                wasSpecialUltraBoost,
                piece,
                activePlayer,
                moveOutcome.getLandedSquare(),
                "");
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

        if (checkAndHandleGameEnd()) {

            movementInProgress = false;

            return;
        }

        // Handle question squares.
        if (landedSquare != null
                && landedSquare.getType().isQuestionSquare()
                && questionController != null) {

            int questionSteps = questionController.askQuestion(
                    SwingUtilities.getWindowAncestor(boardPanel),
                    landedSquare,
                    landingPlayer.getName());

            // Save positions before applying the answer movement.
            Map<Piece, MovementStep> previousPositions =
                    boardPanel.capturePiecePositions();

            PieceMovement.MoveOutcome questionOutcome =
                    pieceMovement.movePieceSteps(
                            landingPiece,
                            questionSteps,
                            board,
                            gameState);

            boardPanel.animateMovement(
                    landingPiece,
                    questionOutcome.getMovementPath(),
                    previousPositions,
                    () -> {

                        int actualSteps =
                                questionOutcome.getActualStepsMoved();

                        String stepWord =
                                actualSteps == 1
                                        ? " step"
                                        : " steps";

                        String direction =
                                questionSteps > 0
                                        ? "forward"
                                        : "back";

                        String movementMessage = actualSteps == 0
                                ? "Your piece stays in place (0 steps)."
                                : "Your piece moved " + direction + " "
                                        + actualSteps + stepWord + ".";

                        if (actualSteps < Math.abs(questionSteps)) {

                            int requestedSteps =
                                    Math.abs(questionSteps);

                            movementMessage += "\nThe answer allowed "
                                    + requestedSteps
                                    + (requestedSteps == 1
                                            ? " step"
                                            : " steps")
                                    + ", but the movement rules limited the move.";
                        }

                        ExitConfirmation.showMessage(
                                gameFrame,
                                "Question Movement",
                                movementMessage);

                        Square nextLanding = questionOutcome.isMoved()
                                ? questionOutcome.getLandedSquare()
                                : null;

                        processLandingChain(
                                boardPanel,
                                activePlayer,
                                usedStepsResult,
                                wasSpecialUltraBoost,
                                landingPiece,
                                landingPlayer,
                                nextLanding,
                                surpriseStatusNote);
                    });

            return;
        }

        // Handle surprise squares.
        if (landedSquare != null
                && landedSquare.getType() == SquareType.SURPRISE) {

            boolean hasImmediateExtraTurn =
                    turnManager.hasImmediateExtraTurn(
                            landingPlayer,
                            usedStepsResult);

            SurpriseContext context = new SurpriseContext(
                    board,
                    gameState,
                    pieceMovement,
                    turnManager,
                    landingPlayer,
                    landingPiece,
                    hasImmediateExtraTurn,
                    stepsDie,
                    (player, pieces) -> promptOpponentPieceSelection(
                            player,
                            pieces,
                            boardPanel));

            // Select a surprise without executing it.
            SurpriseStrategy surprise =
                    surpriseManager.selectStrategy();

            // Reveal the surprise before applying its effect.
            SurpriseDialog.showMessage(
                    gameFrame,
                    "Surprise! " + surprise.getName(),
                    surprise.getPreview(context));

            // Save positions before executing the surprise.
            Map<Piece, MovementStep> previousPositions =
                    boardPanel.capturePiecePositions();

            // Execute the selected surprise after the dialog closes.
            SurpriseOutcome surpriseOutcome =
                    surprise.execute(context);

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
                    () -> processLandingChain(
                            boardPanel,
                            activePlayer,
                            usedStepsResult,
                            wasSpecialUltraBoost,
                            animatedPiece,
                            animatedPlayer,
                            nextLanding,
                            updatedStatusNote));

            return;
        }

        // Finalize the turn after all landing effects are complete.
        turnManager.finalizeTurn(usedStepsResult);
        syncDiceDisplayForCurrentTurn();

        String skipNote = formatTurnNotice(
                turnManager.consumeLastTurnNotice());

        Player nextPlayer = turnManager.getActivePlayer();

        // Green feedback after successfully completing the move.
        if (turnManager.isSpecialUltraBoostTurnActive()) {

            sidebarPanel.showSuccess(
                    "Move Completed",
                    nextPlayer.getName()
                            + ", roll Steps + UltraBoost dice for your special turn!"
                            + surpriseStatusNote);

        } else if (nextPlayer.equals(activePlayer)) {

            sidebarPanel.showSuccess(
                    "Move Completed",
                    nextPlayer.getName()
                            + ", roll again!"
                            + surpriseStatusNote);

        } else {

            sidebarPanel.showSuccess(
                    "Move Completed",
                    activePlayer.getName()
                            + " moved a piece."
                            + surpriseStatusNote
                            + skipNote
                            + " "
                            + nextPlayer.getName()
                            + "'s turn.");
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

    private boolean checkAndHandleGameEnd() {

        // Prevent processing and saving an already completed game.
        if (gameEnded) {

            return true;
        }

        List<Player> allPlayers =
                gameState.getConfiguration().getPlayers();

        List<Player> finished =
                gameState.getFinishedRanking();

        if (finished.size() < allPlayers.size() - 1) {

            return false;
        }

        gameEnded = true;

        if (gameTimer != null && gameTimer.isRunning()) {

            gameTimer.stop();
        }

        // Preserve finishing order and player colors.
        List<Player> rankedPlayers = new ArrayList<>(finished);

        for (Player p : allPlayers) {

            boolean alreadyRanked = finished.stream()
                    .anyMatch(f -> f.getColor().equals(p.getColor()));

            if (!alreadyRanked) {

                p.setFinishedGame(true);

                rankedPlayers.add(p);
            }
        }

        List<String> rankedNames = rankedPlayers.stream()
                .map(Player::getName)
                .toList();

        boolean historySaved =
                saveCompletedGameResult(rankedNames);

        long durationSeconds = gameTimer != null
                ? gameTimer.getElapsedSeconds()
                : 0;

        String formattedDuration = String.format(
                "%02d:%02d:%02d",
                durationSeconds / 3600,
                (durationSeconds % 3600) / 60,
                durationSeconds % 60);

        // Notify existing observers that the game has ended.
        gameState.publishGameEnded(finished.get(0));

        boolean backToSetup = GameResultsDialog.showResults(
                gameFrame,
                rankedPlayers,
                gameState.getConfiguration().getDifficulty(),
                formattedDuration,
                historySaved);

        if (backToSetup) {

            WindowManager.switchTo(gameFrame, setupFrame);

            gameFrame.dispose();
        }

        return true;
    }

    // Saves the completed game and reports whether saving succeeded.
    private boolean saveCompletedGameResult(List<String> rankedNames) {

        try {

            GameResultCsvWriter writer =
                    new GameResultCsvWriter(resolveHistoryPath());

            long nextId = writer.getNextGameId();

            GameResult result = new GameResult(
                    nextId,
                    gameState.getConfiguration().getDifficulty(),
                    LocalDateTime.now(),
                    rankedNames,
                    gameTimer != null
                            ? gameTimer.getElapsedSeconds()
                            : 0);

            writer.append(result);

            return true;

        } catch (IOException ex) {

            System.err.println(
                    "Could not save game history: "
                            + ex.getMessage());

            return false;
        }
    }

    // Resolves the history file path next to the JAR or in the working directory.
    // The file does not need to exist before completing a game.
    public static Path resolveHistoryPath() {

        Path directory = Path.of("").toAbsolutePath();

        String classPath =
                System.getProperty("java.class.path", "");

        // Locate the executable JAR.
        if (!classPath.isBlank()
                && !classPath.contains(java.io.File.pathSeparator)) {

            Path location = Path.of(classPath)
                    .toAbsolutePath()
                    .normalize();

            if (Files.isRegularFile(location)
                    && location.toString()
                            .toLowerCase(java.util.Locale.ROOT)
                            .endsWith(".jar")) {

                directory = location.getParent();
            }
        }

        return directory.resolve("data").resolve("game-history.csv");
    }

    private String formatTurnNotice(String notice) {

        return notice == null || notice.isBlank()
                ? ""
                : " (" + notice + ")";
    }

    // A special turn can begin or end without changing the active player.
    private void syncDiceDisplayForCurrentTurn() {
        if (gameState == null || turnManager == null || dicePanel == null) {
            return;
        }

        String difficulty = gameState.getConfiguration().getDifficulty().trim();
        boolean ultra = "Hard".equalsIgnoreCase(difficulty)
                || turnManager.isSpecialUltraBoostTurnActive();

        dicePanel.setUltraBoostTurnDisplay(ultra);
    }

    private void initializeActivePlayerUI() {

        if (turnManager == null) {

            return;
        }

        Player activePlayer = turnManager.getActivePlayer();

        if (dicePanel != null) {

            dicePanel.updateActivePlayerDisplay(
                    activePlayer.getName());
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

        String difficulty =
                gameState.getConfiguration().getDifficulty();

        if (difficulty == null) {

            return false;
        }

        String mode = difficulty.trim();

        return "Easy".equalsIgnoreCase(mode)
                || "Medium".equalsIgnoreCase(mode)
                || "Hard".equalsIgnoreCase(mode);
    }

    public TurnManager getTurnManager() {

        return turnManager;
    }
}