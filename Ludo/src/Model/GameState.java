package Model;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

// manages the current positions of all game pieces
// supports Easy, Medium, and Hard difficulty levels
public class GameState {

	// represents the area where a piece is located
	public enum PieceZone {
		CASTLE, BOARD_PATH, HOME_PATH, FINISHED
	}

	// identifies the different board paths
	public enum BoardPathId {
		PATH_52(52), PATH_64(64), PATH_72(72);

		private final int length;

		BoardPathId(int length) {
			this.length = length;
		}

		public int getLength() {
			return length;
		}
	}

	private final GameConfiguration configuration; // stores the game configuration
	private Integer pendingDiceResult; // Stores the dice result awaiting a legal piece move. Null means no dice result
										// is currently pending.
	private Integer pendingBoostResult;
	private boolean pendingUltraBoost;
	private final Map<Piece, PiecePosition> piecePositions = new HashMap<>(); // maps each piece to its current position
	private final List<Player> finishedRanking = new ArrayList<>();
	private final ObserverSupport observerSupport = new ObserverSupport(); // Manages observers of game state changes
	
	// represents the current position of a piece
	public static class PiecePosition {

		private final PieceZone zone;
		private final BoardPathId path;
		private final int index;

		private PiecePosition(PieceZone zone, BoardPathId path, int index) {

			this.zone = zone;
			this.path = path;
			this.index = index;
		}

		public PieceZone getZone() {
			return zone;
		}

		public BoardPathId getPath() {
			return path;
		}

		public int getIndex() {
			return index;
		}
	}

	// initializes the game state with all pieces in their castles
	public GameState(GameConfiguration configuration, List<Castle> castles) {

		if (configuration == null || castles == null) {
			throw new IllegalArgumentException("Configuration and castles cannot be null");
		}

		this.configuration = configuration;

		for (Castle castle : castles) {

			if (castle == null) {
				throw new IllegalArgumentException("Castle cannot be null");
			}

			for (Piece piece : castle.getPieces()) {

				piecePositions.put(piece, new PiecePosition(PieceZone.CASTLE, null, -1));
			}
		}
	}

	// returns the game configuration
	public GameConfiguration getConfiguration() {
		return configuration;
	}

	// Returns the original Steps Die result.
	public Integer getPendingDiceResult() {
		return pendingDiceResult;
	}

	// Returns the Boost/UltraBoost face, or null when no Boost is stored.
	public Integer getPendingBoostResult() {
		return pendingBoostResult;
	}

	// Registers an observer for game state changes.
	public void addObserver(GameObserver observer) {
	    observerSupport.addObserver(observer);
	}

	// Removes a registered observer.
	public void removeObserver(GameObserver observer) {
	    observerSupport.removeObserver(observer);
	}
	
	// Notifies observers that the game has ended.
	public void publishGameEnded(Player winner) {
	    observerSupport.notifyObservers(
	            new GameEvent(GameEvent.Type.GAME_ENDED, winner));
	}
	
	// Updates a piece position and notifies observers if it changed.
	private void changePiecePosition(Piece piece, PiecePosition newPosition, GameEvent.Type eventType) {

	    PiecePosition previousPosition = getPiecePosition(piece);

	    boolean positionChanged =
	            previousPosition.getZone() != newPosition.getZone()
	            || previousPosition.getPath() != newPosition.getPath()
	            || previousPosition.getIndex() != newPosition.getIndex();

	    piecePositions.put(piece, newPosition);

	    if (newPosition.getZone() == PieceZone.FINISHED) {
	        checkAndMarkPlayerFinished(piece.getPlayerColor());
	    }

	    if (positionChanged) {
	        Player player = configuration.getPlayers().stream()
	                .filter(p -> p.getColor().equals(piece.getPlayerColor()))
	                .findFirst()
	                .orElse(null);

	        observerSupport.notifyObservers(
	                new GameEvent(eventType, player));
	    }
	}
	
	// Returns true when the pending boost roll is from an UltraBoost Die (1-6).
	public boolean isPendingUltraBoost() {
		return pendingUltraBoost;
	}

	// Stores a Steps-only roll and removes any previous Boost.
	public void setPendingDiceResult(int result) {
		if (result < 1 || result > 6) {
			throw new IllegalArgumentException(
					"Steps Die result must be between 1 and 6");
		}

		this.pendingDiceResult = result;
		this.pendingBoostResult = null;
		this.pendingUltraBoost = false;
	}

	// Stores both original results for a regular Medium roll.
	public void setPendingDiceResults(
			int stepsResult, int boostResult) {

		if (stepsResult < 1 || stepsResult > 6) {
			throw new IllegalArgumentException(
					"Steps Die result must be between 1 and 6");
		}

		if (boostResult < 1 || boostResult > 3) {
			throw new IllegalArgumentException(
					"Boost Die result must be between 1 and 3");
		}

		this.pendingDiceResult = stepsResult;
		this.pendingBoostResult = boostResult;
		this.pendingUltraBoost = false;
	}

	// Stores both original results for a special UltraBoost turn (1-6).
	public void setPendingUltraBoostResults(
			int stepsResult, int ultraBoostResult) {

		if (stepsResult < 1 || stepsResult > 6) {
			throw new IllegalArgumentException(
					"Steps Die result must be between 1 and 6");
		}

		if (ultraBoostResult < 1 || ultraBoostResult > 6) {
			throw new IllegalArgumentException(
					"UltraBoost Die result must be between 1 and 6");
		}

		this.pendingDiceResult = stepsResult;
		this.pendingBoostResult = ultraBoostResult;
		this.pendingUltraBoost = true;
	}

	// Clears both results after the move or turn ends.
	public void clearPendingDiceResult() {
		this.pendingDiceResult = null;
		this.pendingBoostResult = null;
		this.pendingUltraBoost = false;
	}

	// returns all pieces registered in the game
	public List<Piece> getPieces() {
		return List.copyOf(piecePositions.keySet());
	}

	// Returns all pieces on the given common board path and square.
	public List<Piece> getPiecesAt(BoardPathId path, int index) {

	    return piecePositions.entrySet().stream()
	            .filter(entry ->
	                entry.getValue().getZone() == PieceZone.BOARD_PATH
	                && entry.getValue().getPath() == path
	                && entry.getValue().getIndex() == index)
	            .map(Map.Entry::getKey)
	            .toList();
	}
	
	// returns the current position of a piece
	public PiecePosition getPiecePosition(Piece piece) {

		PiecePosition position = piecePositions.get(piece);

		if (position == null) {
			throw new IllegalArgumentException("Piece does not belong to this game");
		}

		return position;
	}

	// checks whether a piece is currently in its castle
	public boolean isInCastle(Piece piece) {

		return getPiecePosition(piece).getZone() == PieceZone.CASTLE;
	}

	// checks whether a board path is allowed
	// for the selected difficulty level
	private boolean isPathAllowed(BoardPathId path) {

		if (path == null) {
			return false;
		}

		String difficulty = configuration.getDifficulty();

		if (difficulty == null) {
			throw new IllegalStateException("Game difficulty is not defined");
		}

		switch (difficulty.trim().toLowerCase(Locale.ROOT)) {

			case "easy":
				return path == BoardPathId.PATH_52;

			case "medium":
				return path == BoardPathId.PATH_52 || path == BoardPathId.PATH_64;

			case "hard":
				return true;

			default:
				throw new IllegalStateException("Unknown difficulty: " + difficulty);
		}
	}

	// updates a piece's position on a board path
	public void setBoardPathPosition(Piece piece, BoardPathId path, int index) {

		getPiecePosition(piece);

		if (!isPathAllowed(path)) {
			throw new IllegalArgumentException("Board path is not allowed for this difficulty");
		}

		if (index < 0 || index >= path.getLength()) {
			throw new IllegalArgumentException("Invalid board path index");
		}

		changePiecePosition(
		        piece,
		        new PiecePosition(PieceZone.BOARD_PATH, path, index),
		        GameEvent.Type.PIECE_MOVED);
	}

	// updates a piece's position on its home path
	public void setHomePathPosition(Piece piece, int index) {

		getPiecePosition(piece);

		if (index < 0 || index >= HomePath.LENGTH - 1) {
			throw new IllegalArgumentException("Invalid home path index");
		}

		changePiecePosition(
		        piece,
		        new PiecePosition(PieceZone.HOME_PATH, null, index),
		        GameEvent.Type.PIECE_MOVED);
	}

	// returns a piece to its castle
	public void returnToCastle(Piece piece) {

		getPiecePosition(piece);

		changePiecePosition(
		        piece,
		        new PiecePosition(PieceZone.CASTLE, null, -1),
		        GameEvent.Type.PIECE_MOVED);
	}

	// marks a piece as finished and updates player completion if all 4 pieces finished
	public void markPieceFinished(Piece piece) {

		getPiecePosition(piece);

		changePiecePosition(
	            piece,
	            new PiecePosition(PieceZone.FINISHED, null, -1),
	            GameEvent.Type.PIECE_MOVED);
	}

	// Checks whether all pieces of the given color are finished and records ranking.
	public boolean checkAndMarkPlayerFinished(String playerColor) {
		if (playerColor == null) {
			return false;
		}

		long totalPieces = piecePositions.keySet().stream()
				.filter(p -> playerColor.equals(p.getPlayerColor()))
				.count();

		long finishedPieces = piecePositions.entrySet().stream()
				.filter(e -> playerColor.equals(e.getKey().getPlayerColor()))
				.filter(e -> e.getValue().getZone() == PieceZone.FINISHED)
				.count();

		if (totalPieces > 0 && finishedPieces == totalPieces) {
			for (Player player : configuration.getPlayers()) {
				if (playerColor.equals(player.getColor())) {
					if (!player.hasFinishedGame()) {
						player.setFinishedGame(true);
					}
					if (!finishedRanking.contains(player)) {
						finishedRanking.add(player);
						
						// Notify observers when a player finishes for the first time.
					    observerSupport.notifyObservers(
					            new GameEvent(GameEvent.Type.PLAYER_FINISHED, player));
					}
					return true;
				}
			}
		}
		return false;
	}

	// Returns players in the order they completed all 4 pieces.
	public List<Player> getFinishedRanking() {
		return List.copyOf(finishedRanking);
	}
	
	// Returns a captured piece to its castle.
	public void capturePiece(Piece piece) {

	    getPiecePosition(piece);

	    changePiecePosition(
	            piece,
	            new PiecePosition(PieceZone.CASTLE, null, -1),
	            GameEvent.Type.PIECE_CAPTURED);
	}
}