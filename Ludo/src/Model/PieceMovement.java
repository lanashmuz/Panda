package Model;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.ArrayList;
import Model.GameState.BoardPathId;
import Model.GameState.PiecePosition;
import Model.GameState.PieceZone;

// Shared movement engine for forward, backward, captures, double blocks, and special square effects.
public class PieceMovement {

    // Stores one position along the movement path.
    public record MovementStep(
            PieceZone zone, BoardPathId path, int index) {
    }

    public static final class MoveOutcome {

        private final boolean moved;
        private final int actualStepsMoved;
        private final Square landedSquare;
        private final List<Piece> capturedPieces;
        private final List<MovementStep> movementPath;

        public MoveOutcome(
                boolean moved,
                int actualStepsMoved,
                Square landedSquare,
                List<Piece> capturedPieces) {

            this(moved, actualStepsMoved, landedSquare,
                    capturedPieces, List.of());
        }

        public MoveOutcome(
                boolean moved,
                int actualStepsMoved,
                Square landedSquare,
                List<Piece> capturedPieces,
                List<MovementStep> movementPath) {

            this.moved = moved;
            this.actualStepsMoved = actualStepsMoved;
            this.landedSquare = landedSquare;

            this.capturedPieces = capturedPieces == null
                    ? List.of()
                    : List.copyOf(capturedPieces);

            this.movementPath = List.copyOf(movementPath);
        }

        public static MoveOutcome notMoved() {
            return new MoveOutcome(false, 0, null, List.of());
        }

        public boolean isMoved() {
            return moved;
        }

        public int getActualStepsMoved() {
            return actualStepsMoved;
        }

        public Square getLandedSquare() {
            return landedSquare;
        }

        public List<Piece> getCapturedPieces() {
            return capturedPieces;
        }

        public List<MovementStep> getMovementPath() {
            return movementPath;
        }
    }

    public boolean canExitCastle(int diceResult) {
        return diceResult == 6;
    }

    public boolean isValidDiceResult(int diceResult) {
        return diceResult >= 1 && diceResult <= 6;
    }

    public int calculateEasySteps(int diceResult) {
        if (!isValidDiceResult(diceResult)) {
            throw new IllegalArgumentException(
                    "Dice result must be between 1 and 6");
        }
        return diceResult;
    }

    public int calculateMediumSteps(
            int stepsDieResult, int boostDieResult) {
        if (!isValidDiceResult(stepsDieResult)) {
            throw new IllegalArgumentException(
                    "Steps Die result must be between 1 and 6");
        }
        if (boostDieResult < 1 || boostDieResult > 3) {
            throw new IllegalArgumentException(
                    "Boost Die result must be between 1 and 3");
        }
        return stepsDieResult * (boostDieResult - 1);
    }

    public int calculateUltraBoostSteps(
            int stepsDieResult, int ultraBoostDieResult) {
        if (!isValidDiceResult(stepsDieResult)) {
            throw new IllegalArgumentException(
                    "Steps Die result must be between 1 and 6");
        }
        if (ultraBoostDieResult < 1 || ultraBoostDieResult > 6) {
            throw new IllegalArgumentException(
                    "UltraBoost Die result must be between 1 and 6");
        }
        return stepsDieResult * (ultraBoostDieResult - 1);
    }

    public boolean belongsToPlayer(Piece piece, Player player) {
        return piece != null && player != null
                && piece.getPlayerColor().equals(player.getColor());
    }

    public Square findStartSquare(GameBoard board, Piece piece) {
        if (board == null || piece == null) {
            throw new IllegalArgumentException(
                    "Board and piece cannot be null");
        }
<<<<<<< HEAD
        BoardPathId path = getOuterPathId(board);
        return findSquare(board, path, SquareType.START, piece);
=======

        return findSquare(board, getOutermostPath(board), SquareType.START, piece);
    }

    private BoardPathId getOutermostPath(GameBoard board) {
        if (board.getPaths().containsKey(BoardPathId.PATH_72)) {
            return BoardPathId.PATH_72;
        }

        return board.getPaths().containsKey(BoardPathId.PATH_64)
                ? BoardPathId.PATH_64
                : BoardPathId.PATH_52;
>>>>>>> main
    }

    private BoardPathId getOuterPathId(GameBoard board) {
        if (board.getPaths().containsKey(BoardPathId.PATH_72)) {
            return BoardPathId.PATH_72;
        }
        if (board.getPaths().containsKey(BoardPathId.PATH_64)) {
            return BoardPathId.PATH_64;
        }
        return BoardPathId.PATH_52;
    }

    private Square findSquare(
            GameBoard board, BoardPathId path,
            SquareType type, Piece piece) {
        for (Square square : board.getPath(path)) {
            if (square.getType() == type
                    && piece.getPlayerColor().equals(
                            square.getPlayerColor())) {
                return square;
            }
        }
        throw new IllegalStateException(
                "Required square not found: " + type);
    }

    private boolean isDifficulty(GameState state, String expected) {
        String actual = state == null ? null
                : state.getConfiguration().getDifficulty();
        return actual != null
                && expected.equalsIgnoreCase(actual.trim());
    }

    // Checks for two or more pieces of the same opponent on a path square.
    public boolean hasOpposingDoubleBlock(
            Piece piece, BoardPathId path, int index, GameState state) {
        Map<String, Integer> counts = new HashMap<>();
        for (Piece other : state.getPiecesAt(path, index)) {
            if (other.getPlayerColor().equals(piece.getPlayerColor())) {
                continue;
            }
            int count = counts.merge(other.getPlayerColor(), 1, Integer::sum);
            if (count >= 2) {
                return true;
            }
        }
        return false;
    }

    // Checks whether a square is protected from capture.
    public boolean isSafeSquare(Square square) {
        return square == null || square.getType().isProtected();
    }

    private static class MoveTarget {
        private final PieceZone zone;
        private final BoardPathId path;
        private final int index;
        private final int actualStepsMoved;

        private MoveTarget(
                PieceZone zone, BoardPathId path, int index) {
            this(zone, path, index, 0);
        }

        private MoveTarget(
                PieceZone zone, BoardPathId path,
                int index, int actualStepsMoved) {

            this.zone = zone;
            this.path = path;
            this.index = index;
            this.actualStepsMoved = actualStepsMoved;
        }
    }

    // Uses stored roll results without replacing the original Steps.
    private MoveTarget resolvePendingMove(
            Piece piece, Player player,
            GameBoard board, GameState state) {
        if (state == null
                || state.getPendingDiceResult() == null) {
            return null;
        }
        return resolveMove(
                piece, player, state.getPendingDiceResult(),
                state.getPendingBoostResult(), state.isPendingUltraBoost(),
                board, state);
    }

    // Prioritizes full legal moves over partial moves caused by a block.
    private MoveTarget resolveMove(
            Piece piece, Player player,
            int stepsResult, Integer boostResult, boolean ultraBoost,
            GameBoard board, GameState state) {
        MoveTarget fullMove = resolveMoveCandidate(
                piece, player, stepsResult, boostResult, ultraBoost, board, state, false);
        if (fullMove != null) {
            return fullMove;
        }

        MoveTarget partialMove = resolveMoveCandidate(
                piece, player, stepsResult, boostResult, ultraBoost, board, state, true);
        if (partialMove == null) {
            return null;
        }

        for (Piece other : state.getPieces()) {
            if (other != piece && belongsToPlayer(other, player)
                    && resolveMoveCandidate(other, player, stepsResult,
                            boostResult, ultraBoost, board, state, false) != null) {
                return null;
            }
        }
        return partialMove;
    }

    private MoveTarget resolveMoveCandidate(
            Piece piece, Player player,
            int stepsResult, Integer boostResult,
            boolean ultraBoost,
            GameBoard board, GameState state, boolean allowPartial) {

        if (board == null || state == null
                || !belongsToPlayer(piece, player)
                || !isValidDiceResult(stepsResult)
                || !state.getPieces().contains(piece)) {
            return null;
        }

        boolean easy = isDifficulty(state, "Easy");
        boolean medium = isDifficulty(state, "Medium");
<<<<<<< HEAD
        boolean hard = isDifficulty(state, "Hard");
        if (!easy && !medium && !hard) {
            return null;
        }
        if (hard != board.getPaths().containsKey(BoardPathId.PATH_72)) {
            return null;
        }
        if (medium != (!hard && board.getPaths().containsKey(BoardPathId.PATH_64))) {
=======
        BoardPathId startPath = getOutermostPath(board);

        boolean validDifficulty = switch (startPath) {
            case PATH_52 -> easy;
            case PATH_64 -> medium;
            case PATH_72 -> isDifficulty(state, "Hard") && ultraBoost;
        };

        if (!validDifficulty) {
>>>>>>> main
            return null;
        }

        boolean effectiveUltraBoost = ultraBoost || hard;

        if (effectiveUltraBoost) {
            if (boostResult == null || boostResult < 1 || boostResult > 6) {
                return null;
            }
        } else if (medium && (boostResult == null
                || boostResult < 1 || boostResult > 3)) {
            return null;
        }

        PiecePosition position = state.getPiecePosition(piece);

        // Castle exit depends on the original Steps Die only.
        if (position.getZone() == PieceZone.CASTLE) {
            if (!canExitCastle(stepsResult)) {
                return null;
            }
<<<<<<< HEAD
            BoardPathId path = getOuterPathId(board);
            Square start = findStartSquare(board, piece);
            if (hasOpposingDoubleBlock(
                    piece, path, start.getIndex(), state)) {
=======

            Square start = findSquare(board, startPath, SquareType.START, piece);
            if (hasOpposingDoubleBlock(piece, startPath, start.getIndex(), state)) {
>>>>>>> main
                return null;
            }

            return new MoveTarget(
                    PieceZone.BOARD_PATH, startPath, start.getIndex(), 1);
        }

        if (position.getZone() == PieceZone.FINISHED) {
            return null;
        }

        int steps;
        if (position.getZone() == PieceZone.HOME_PATH) {
            steps = stepsResult;
        } else if (effectiveUltraBoost) {
            steps = calculateUltraBoostSteps(stepsResult, boostResult);
        } else if (easy) {
            steps = calculateEasySteps(stepsResult);
        } else {
            steps = calculateMediumSteps(stepsResult, boostResult);
        }

        // Zero steps are not a move and cannot create a new landing.
        if (steps == 0) {
            return null;
        }

        MoveTarget target = new MoveTarget(
                position.getZone(), position.getPath(),
                position.getIndex());

        // Resolve the complete forward route before changing GameState.
        for (int step = 0; step < steps; step++) {
            MoveTarget next = nextStep(target, piece, board);
            if (next == null) {
                return null;
            }
            if (next.zone == PieceZone.BOARD_PATH
                    && hasOpposingDoubleBlock(piece, next.path, next.index, state)) {
                return allowPartial && step > 0
                        ? new MoveTarget(
                                target.zone, target.path, target.index, step)
                        : null;
            }
            target = next;
        }
        return new MoveTarget(
                target.zone, target.path, target.index, steps);
    }

private MoveTarget nextStep(
            MoveTarget current, Piece piece, GameBoard board) {

        if (current.zone == PieceZone.HOME_PATH) {
            int next = current.index + 1;
            return next == HomePath.LENGTH - 1
                    ? new MoveTarget(PieceZone.FINISHED, null, -1)
                    : new MoveTarget(PieceZone.HOME_PATH, null, next);
        }

        if (current.zone != PieceZone.BOARD_PATH) {
            return null;
        }

        Square square = board.getPath(current.path).get(current.index);
        boolean ownArrow = square.getType() == SquareType.ARROW
                && piece.getPlayerColor().equals(square.getPlayerColor());

        if (ownArrow) {
<<<<<<< HEAD
            if (current.path == BoardPathId.PATH_72) {
                Square midArrow = findSquare(
                        board, BoardPathId.PATH_64,
                        SquareType.ARROW, piece);
                int entry = (midArrow.getIndex() + 1)
                        % board.getPath(BoardPathId.PATH_64).size();
                return new MoveTarget(
                        PieceZone.BOARD_PATH,
                        BoardPathId.PATH_64, entry);
            }
            if (current.path == BoardPathId.PATH_64) {
                Square innerArrow = findSquare(
                        board, BoardPathId.PATH_52,
                        SquareType.ARROW, piece);
                int entry = (innerArrow.getIndex() + 1)
                        % board.getPath(BoardPathId.PATH_52).size();
                return new MoveTarget(
                        PieceZone.BOARD_PATH,
                        BoardPathId.PATH_52, entry);
=======
            BoardPathId innerPath = switch (current.path) {
                case PATH_72 -> BoardPathId.PATH_64;
                case PATH_64 -> BoardPathId.PATH_52;
                case PATH_52 -> null;
            };

            if (innerPath == null) {
                return new MoveTarget(PieceZone.HOME_PATH, null, 0);
>>>>>>> main
            }

            int entry = getEntryIndex(board, innerPath, piece);
            return new MoveTarget(PieceZone.BOARD_PATH, innerPath, entry);
        }

        int next = (current.index + 1) % board.getPath(current.path).size();
        return new MoveTarget(PieceZone.BOARD_PATH, current.path, next);
    }
<<<<<<< HEAD
=======

    private int getEntryIndex(GameBoard board, BoardPathId path, Piece piece) {
        Square arrow = findSquare(board, path, SquareType.ARROW, piece);
        return (arrow.getIndex() + 1) % board.getPath(path).size();
    }

>>>>>>> main
    // Resolves one backward step along the board paths.
// Resolves one backward step along the board paths.
    private MoveTarget previousStep(MoveTarget current, Piece piece, GameBoard board) {

        if (current.zone != PieceZone.BOARD_PATH) {
            return null;
        }

<<<<<<< HEAD
        if (current.path == BoardPathId.PATH_64
                && board.getPaths().containsKey(BoardPathId.PATH_72)) {
            Square midArrow = findSquare(
                    board, BoardPathId.PATH_64, SquareType.ARROW, piece);
            int entry = (midArrow.getIndex() + 1)
                    % board.getPath(BoardPathId.PATH_64).size();
            if (current.index == entry) {
                Square outerArrow = findSquare(
                        board, BoardPathId.PATH_72, SquareType.ARROW, piece);
                return new MoveTarget(
                        PieceZone.BOARD_PATH, BoardPathId.PATH_72, outerArrow.getIndex());
            }
        }

        if (current.path == BoardPathId.PATH_52
                && board.getPaths().containsKey(BoardPathId.PATH_64)) {
            Square innerArrow = findSquare(
                    board, BoardPathId.PATH_52, SquareType.ARROW, piece);
            int entry = (innerArrow.getIndex() + 1)
                    % board.getPath(BoardPathId.PATH_52).size();
            if (current.index == entry) {
                Square midArrow = findSquare(
                        board, BoardPathId.PATH_64, SquareType.ARROW, piece);
                return new MoveTarget(
                        PieceZone.BOARD_PATH, BoardPathId.PATH_64, midArrow.getIndex());
            }
        }

        Square square = board.getPath(current.path).get(current.index);
        BoardPathId startPath = getOuterPathId(board);

        if (current.path == startPath
=======
        BoardPathId outerPath = switch (current.path) {
            case PATH_52 -> BoardPathId.PATH_64;
            case PATH_64 -> BoardPathId.PATH_72;
            case PATH_72 -> null;
        };

        if (outerPath != null && board.getPaths().containsKey(outerPath)
                && current.index == getEntryIndex(board, current.path, piece)) {
            Square outerArrow = findSquare(board, outerPath, SquareType.ARROW, piece);
            return new MoveTarget(PieceZone.BOARD_PATH, outerPath, outerArrow.getIndex());
        }

        Square square = board.getPath(current.path).get(current.index);
        if (current.path == getOutermostPath(board)
>>>>>>> main
                && square.getType() == SquareType.START
                && piece.getPlayerColor().equals(square.getPlayerColor())) {
            return null;
        }

        int previous = Math.floorMod(
                current.index - 1, board.getPath(current.path).size());
        return new MoveTarget(PieceZone.BOARD_PATH, current.path, previous);
    }

    private List<Piece> captureOpponentsIfApplicable(
            Piece movingPiece, BoardPathId path, int index,
            GameBoard board, GameState state) {

        Square landedSquare = board.getPath(path).get(index);
        if (isSafeSquare(landedSquare)) {
            return List.of();
        }

        List<Piece> captured = state.getPieces().stream()
                .filter(other -> !other.getPlayerColor().equals(movingPiece.getPlayerColor()))
                .filter(other -> {
                    PiecePosition pos = state.getPiecePosition(other);
                    return pos.getZone() == PieceZone.BOARD_PATH
                            && pos.getPath() == path
                            && pos.getIndex() == index;
                })
                .toList();

        if (captured.size() == 1) {
            state.capturePiece(captured.get(0));
            return captured;
        }

        return List.of();
    }

    // Rebuilds the accepted route using the existing step rules.
    private List<MovementStep> buildMovementPath(
            Piece piece,
            PiecePosition before,
            MoveTarget target,
            int stepsMoved,
            boolean backward,
            GameBoard board) {

        if (before.getZone() == PieceZone.CASTLE) {
            return List.of(new MovementStep(
                    target.zone, target.path, target.index));
        }

        List<MovementStep> path = new ArrayList<>();

        MoveTarget current = new MoveTarget(
                before.getZone(),
                before.getPath(),
                before.getIndex());

        for (int i = 0; i < stepsMoved; i++) {

            current = backward
                    ? previousStep(current, piece, board)
                    : nextStep(current, piece, board);

            path.add(new MovementStep(
                    current.zone,
                    current.path,
                    current.index));
        }

        return path;
    }

    private MoveOutcome applyMoveWithOutcome(
            Piece piece, MoveTarget target, int stepsMoved,
            GameBoard board, GameState state) {

        return applyMoveWithOutcome(
                piece, target, stepsMoved, board, state, false);
    }

    private MoveOutcome applyMoveWithOutcome(
            Piece piece, MoveTarget target, int stepsMoved,
            GameBoard board, GameState state, boolean backward) {

        if (target == null) {
            return MoveOutcome.notMoved();
        }

        PiecePosition before = state.getPiecePosition(piece);

        boolean positionChanged = before.getZone() != target.zone
                || before.getPath() != target.path
                || before.getIndex() != target.index;

        if (!positionChanged) {
            return MoveOutcome.notMoved();
        }

        // Store the route before changing the piece position.
        List<MovementStep> movementPath = buildMovementPath(
                piece, before, target, stepsMoved, backward, board);

        Square landedSquare = null;
        List<Piece> captured = List.of();

        switch (target.zone) {

            case BOARD_PATH:
                state.setBoardPathPosition(
                        piece, target.path, target.index);

                landedSquare = board.getPath(target.path)
                        .get(target.index);

                captured = captureOpponentsIfApplicable(
                        piece, target.path, target.index, board, state);
                break;

            case HOME_PATH:
                state.setHomePathPosition(piece, target.index);
                break;

            case FINISHED:
                state.markPieceFinished(piece);
                break;

            default:
                return MoveOutcome.notMoved();
        }

        return new MoveOutcome(
                true, stepsMoved, landedSquare, captured, movementPath);
    }

    public boolean canMove(
            Piece piece, Player player,
            GameBoard board, GameState state) {
        return resolvePendingMove(piece, player, board, state) != null;
    }

    public boolean movePiece(
            Piece piece, Player player,
            GameBoard board, GameState state) {
        return movePieceWithOutcome(piece, player, board, state).isMoved();
    }

    public MoveOutcome movePieceWithOutcome(
            Piece piece, Player player,
            GameBoard board, GameState state) {
        MoveTarget target = resolvePendingMove(piece, player, board, state);
        if (target == null) {
            return MoveOutcome.notMoved();
        }
        return applyMoveWithOutcome(piece, target, target.actualStepsMoved, board, state);
    }

    /**
     * Shared signed step movement for special squares (Questions and Surprises).
     * Positive steps move forward; negative steps move backward.
     */
    public MoveOutcome movePieceSteps(
            Piece piece, int signedSteps,
            GameBoard board, GameState state) {
        if (piece == null || board == null || state == null || signedSteps == 0) {
            return MoveOutcome.notMoved();
        }
        if (signedSteps > 0) {
            return movePieceForwardExact(piece, signedSteps, board, state);
        }
        return movePieceBackwardWithOutcome(piece, -signedSteps, board, state);
    }

    public MoveOutcome movePieceForwardExact(
            Piece piece, int steps,
            GameBoard board, GameState state) {
        if (piece == null || board == null || state == null
                || steps <= 0
                || !state.getPieces().contains(piece)) {
            return MoveOutcome.notMoved();
        }

        PiecePosition pos = state.getPiecePosition(piece);
        if (pos.getZone() != PieceZone.BOARD_PATH && pos.getZone() != PieceZone.HOME_PATH) {
            return MoveOutcome.notMoved();
        }

        MoveTarget target = new MoveTarget(pos.getZone(), pos.getPath(), pos.getIndex());
        int actualSteps = 0;

        for (int step = 0; step < steps; step++) {

            MoveTarget next = nextStep(target, piece, board);

            if (next == null) {
                return MoveOutcome.notMoved();
            }

            if (next.zone == PieceZone.BOARD_PATH
                    && hasOpposingDoubleBlock(
                            piece, next.path, next.index, state)) {
                break;
            }

            target = next;
            actualSteps++;
        }

        if (actualSteps == 0) {
            return MoveOutcome.notMoved();
        }

        return applyMoveWithOutcome(piece, target, actualSteps, board, state);
    }

    // Resolves backward movement without changing the game state.
    private MoveTarget resolveBackwardMove(
            Piece piece, int steps,
            GameBoard board, GameState state) {

        if (piece == null || board == null || state == null
                || steps <= 0
                || !state.getPieces().contains(piece)) {
            return null;
        }

        PiecePosition pos = state.getPiecePosition(piece);

        if (pos.getZone() != PieceZone.BOARD_PATH) {
            return null;
        }

        MoveTarget current = new MoveTarget(
                pos.getZone(), pos.getPath(), pos.getIndex());

        int actualSteps = 0;

        for (int step = 0; step < steps; step++) {

            MoveTarget candidate = previousStep(current, piece, board);

            if (candidate == null) {
                break;
            }

            if (candidate.zone == PieceZone.BOARD_PATH
                    && hasOpposingDoubleBlock(
                            piece, candidate.path, candidate.index, state)) {
                break;
            }

            current = candidate;
            actualSteps++;
        }

        if (actualSteps == 0) {
            return null;
        }

        return new MoveTarget(
                current.zone, current.path, current.index, actualSteps);
    }

    // Checks whether a piece can move at least one legal step backward.
    public boolean canMoveBackward(
            Piece piece, int steps,
            GameBoard board, GameState state) {

        return resolveBackwardMove(piece, steps, board, state) != null;
    }

    // Executes the resolved backward movement.
    public MoveOutcome movePieceBackwardWithOutcome(
            Piece piece, int steps,
            GameBoard board, GameState state) {

        MoveTarget target = resolveBackwardMove(
                piece, steps, board, state);

        if (target == null) {
            return MoveOutcome.notMoved();
        }

        return applyMoveWithOutcome(
                piece, target, target.actualStepsMoved, board, state, true);
    }

    // Moves a specific piece backward according to the game rules.
    public boolean movePieceBackward(
            Piece piece, int steps,
            GameBoard board, GameState state) {

        return movePieceBackwardWithOutcome(
                piece, steps, board, state).isMoved();
    }

    /**
     * Moves a piece immediately to the Finish home (ignoring Double Blocks).
     */
    public boolean movePieceDirectToFinish(Piece piece, GameState state) {
        if (piece == null || state == null) {
            return false;
        }
        PiecePosition pos = state.getPiecePosition(piece);
        if (pos.getZone() == PieceZone.FINISHED) {
            return false;
        }
        state.markPieceFinished(piece);
        return true;
    }

    /**
     * Returns an active piece back to its starting castle.
     */
    public boolean returnPieceToCastle(Piece piece, GameState state) {
        if (piece == null || state == null) {
            return false;
        }
        PiecePosition pos = state.getPiecePosition(piece);
        if (pos.getZone() == PieceZone.CASTLE || pos.getZone() == PieceZone.FINISHED) {
            return false;
        }
        state.returnToCastle(piece);
        return true;
    }

    // Existing Easy callers and tests keep their current API.
    public boolean canMoveEasy(
            Piece piece, Player player, int diceResult,
            GameBoard board, GameState state) {
        return isDifficulty(state, "Easy")
                && resolveMove(piece, player, diceResult,
                        null, false, board, state) != null;
    }

    public boolean movePieceEasy(
            Piece piece, Player player, int diceResult,
            GameBoard board, GameState state) {
        if (!isDifficulty(state, "Easy")) {
            return false;
        }
        MoveTarget target = resolveMove(
                piece, player, diceResult, null, false, board, state);
        if (target == null) {
            return false;
        }

        return applyMoveWithOutcome(
                piece, target, target.actualStepsMoved,
                board, state).isMoved();
    }
    
}
