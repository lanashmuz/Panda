package Model;

import java.util.HashMap;
import java.util.Map;
import java.util.List;

import Model.GameState.BoardPathId;
import Model.GameState.PiecePosition;
import Model.GameState.PieceZone;

// Forward movement for Easy and Medium, including captures and double blocks.
public class PieceMovement {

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

    public boolean belongsToPlayer(Piece piece, Player player) {
        return piece != null && player != null
                && piece.getPlayerColor().equals(player.getColor());
    }

    public Square findStartSquare(GameBoard board, Piece piece) {
        if (board == null || piece == null) {
            throw new IllegalArgumentException(
                    "Board and piece cannot be null");
        }
        BoardPathId path = board.getPaths().containsKey(
                BoardPathId.PATH_64)
                ? BoardPathId.PATH_64 : BoardPathId.PATH_52;
        return findSquare(board, path, SquareType.START, piece);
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
    private boolean hasOpposingDoubleBlock(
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

    // Captures a single opponent on an unprotected landing square.
    private void resolveCapture(Piece movingPiece, Square landingSquare,
            BoardPathId path, GameState state) {
        if (landingSquare.getType().isProtected()) {
            return;
        }
        List<Piece> opponents = state.getPiecesAt(path, landingSquare.getIndex())
                .stream()
                .filter(other -> !other.getPlayerColor().equals(movingPiece.getPlayerColor()))
                .toList();
        if (opponents.size() == 1) {
            state.returnToCastle(opponents.get(0));
        }
    }

    private static class MoveTarget {
        private final PieceZone zone;
        private final BoardPathId path;
        private final int index;

        private MoveTarget(
                PieceZone zone, BoardPathId path, int index) {
            this.zone = zone;
            this.path = path;
            this.index = index;
        }
    }

    // Uses both stored results without replacing the original Steps.
    private MoveTarget resolvePendingMove(
            Piece piece, Player player,
            GameBoard board, GameState state) {
        if (state == null
                || state.getPendingDiceResult() == null) {
            return null;
        }
        return resolveMove(
                piece, player, state.getPendingDiceResult(),
                state.getPendingBoostResult(), board, state);
    }

    // Prioritizes full legal moves over partial moves caused by a block.
    private MoveTarget resolveMove(
            Piece piece, Player player,
            int stepsResult, Integer boostResult,
            GameBoard board, GameState state) {
        MoveTarget fullMove = resolveMoveCandidate(
                piece, player, stepsResult, boostResult, board, state, false);
        if (fullMove != null) {
            return fullMove;
        }

        MoveTarget partialMove = resolveMoveCandidate(
                piece, player, stepsResult, boostResult, board, state, true);
        if (partialMove == null) {
            return null;
        }

        for (Piece other : state.getPieces()) {
            if (other != piece && belongsToPlayer(other, player)
                    && resolveMoveCandidate(other, player, stepsResult,
                            boostResult, board, state, false) != null) {
                return null;
            }
        }
        return partialMove;
    }

    private MoveTarget resolveMoveCandidate(
            Piece piece, Player player,
            int stepsResult, Integer boostResult,
            GameBoard board, GameState state, boolean allowPartial) {

        if (board == null || state == null
                || !belongsToPlayer(piece, player)
                || !isValidDiceResult(stepsResult)
                || !state.getPieces().contains(piece)) {
            return null;
        }

        boolean easy = isDifficulty(state, "Easy");
        boolean medium = isDifficulty(state, "Medium");
        if (!easy && !medium) {
            return null;
        }
        if (medium != board.getPaths().containsKey(
                BoardPathId.PATH_64)) {
            return null;
        }
        if (medium && (boostResult == null
                || boostResult < 1 || boostResult > 3)) {
            return null;
        }

        PiecePosition position = state.getPiecePosition(piece);

        // Castle exit depends on the original Steps Die only.
        if (position.getZone() == PieceZone.CASTLE) {
            if (!canExitCastle(stepsResult)) {
                return null;
            }
            BoardPathId path = medium
                    ? BoardPathId.PATH_64 : BoardPathId.PATH_52;
            Square start = findStartSquare(board, piece);
            if (hasOpposingDoubleBlock(
                    piece, path, start.getIndex(), state)) {
                return null;
            }
            return new MoveTarget(
                    PieceZone.BOARD_PATH, path, start.getIndex());
        }

        if (position.getZone() == PieceZone.FINISHED) {
            return null;
        }

        int steps = easy
                || position.getZone() == PieceZone.HOME_PATH
                ? stepsResult
                : calculateMediumSteps(stepsResult, boostResult);

        // Zero steps are not a move and cannot create a new landing.
        if (steps == 0) {
            return null;
        }

        MoveTarget target = new MoveTarget(
                position.getZone(), position.getPath(),
                position.getIndex());

        // Resolve the complete route before changing GameState.
        for (int step = 0; step < steps; step++) {
            MoveTarget next = nextStep(target, piece, board);
            if (next == null) {
                return null;
            }
            if (next.zone == PieceZone.BOARD_PATH
                    && hasOpposingDoubleBlock(piece, next.path, next.index, state)) {
                return allowPartial && step > 0 ? target : null;
            }
            target = next;
        }
        return target;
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

        Square square = board.getPath(current.path)
                .get(current.index);

        boolean ownArrow = square.getType() == SquareType.ARROW
                && piece.getPlayerColor().equals(
                        square.getPlayerColor());

        if (ownArrow) {
            if (current.path == BoardPathId.PATH_64) {
                Square innerArrow = findSquare(
                        board, BoardPathId.PATH_52,
                        SquareType.ARROW, piece);
                int entry = (innerArrow.getIndex() + 1)
                        % board.getPath(BoardPathId.PATH_52).size();
                return new MoveTarget(
                        PieceZone.BOARD_PATH,
                        BoardPathId.PATH_52, entry);
            }
            return new MoveTarget(PieceZone.HOME_PATH, null, 0);
        }

        int next = (current.index + 1)
                % board.getPath(current.path).size();
        return new MoveTarget(
                PieceZone.BOARD_PATH, current.path, next);
    }
    
    // Resolves one backward step along the board paths.
    private MoveTarget previousStep(
            MoveTarget current, Piece piece, GameBoard board) {

        if (current.zone != PieceZone.BOARD_PATH) {
            return null;
        }

        Square square = board.getPath(current.path)
                .get(current.index);

        BoardPathId startPath = board.getPaths()
                .containsKey(BoardPathId.PATH_64)
                ? BoardPathId.PATH_64
                : BoardPathId.PATH_52;

        if (current.path == startPath
                && square.getType() == SquareType.START
                && piece.getPlayerColor().equals(
                        square.getPlayerColor())) {

            return null;
        }
        // Reverses the transition from the outer path
        // to the inner path in Medium mode.
        if (current.path == BoardPathId.PATH_52
                && board.getPaths().containsKey(BoardPathId.PATH_64)) {

            Square innerArrow = findSquare(
                    board, BoardPathId.PATH_52,
                    SquareType.ARROW, piece);

            int entry = (innerArrow.getIndex() + 1)
                    % board.getPath(BoardPathId.PATH_52).size();

            if (current.index == entry) {

                Square outerArrow = findSquare(
                        board, BoardPathId.PATH_64,
                        SquareType.ARROW, piece);

                return new MoveTarget(
                        PieceZone.BOARD_PATH,
                        BoardPathId.PATH_64,
                        outerArrow.getIndex());
            }
        }

        int previous = Math.floorMod(
                current.index - 1,
                board.getPath(current.path).size());

        return new MoveTarget(
                PieceZone.BOARD_PATH,
                current.path,
                previous);
    }
    
 // Moves a specific piece backward according to the game rules.
    public boolean movePieceBackward(
            Piece piece, int steps,
            GameBoard board, GameState state) {

        if (piece == null || board == null || state == null
                || steps <= 0
                || !state.getPieces().contains(piece)) {
            return false;
        }

        PiecePosition position = state.getPiecePosition(piece);

        if (position.getZone() != PieceZone.BOARD_PATH) {
            return false;
        }

        MoveTarget target = new MoveTarget(
                position.getZone(),
                position.getPath(),
                position.getIndex());

        int movedSteps = 0;

        for (int step = 0; step < steps; step++) {

            MoveTarget previous = previousStep(
                    target, piece, board);

            // Stops when backward movement is not possible.
            if (previous == null) {
                break;
            }

            // Stops immediately before an opponent's double block.
            if (hasOpposingDoubleBlock(
                    piece, previous.path,
                    previous.index, state)) {
                break;
            }

            target = previous;
            movedSteps++;
        }

        // No movement occurred.
        if (movedSteps == 0) {
            return false;
        }

        return applyMove(piece, target, board, state);
    }
    
    private boolean applyMove(
            Piece piece, MoveTarget target, GameBoard board, GameState state) {
        if (target == null) {
            return false;
        }
        switch (target.zone) {
            case BOARD_PATH:
                state.setBoardPathPosition(
                        piece, target.path, target.index);
                Square landingSquare = board.getPath(target.path).get(target.index);
                resolveCapture(piece, landingSquare, target.path, state);
                break;
            case HOME_PATH:
                state.setHomePathPosition(piece, target.index);
                break;
            case FINISHED:
                state.markPieceFinished(piece);
                break;
            default:
                return false;
        }
        return true;
    }

    public boolean canMove(
            Piece piece, Player player,
            GameBoard board, GameState state) {
        return resolvePendingMove(piece, player, board, state) != null;
    }

    public boolean movePiece(
            Piece piece, Player player,
            GameBoard board, GameState state) {
        return applyMove(piece,
                resolvePendingMove(piece, player, board, state), board, state);
    }

    // Existing Easy callers and tests keep their current API.
    public boolean canMoveEasy(
            Piece piece, Player player, int diceResult,
            GameBoard board, GameState state) {
        return isDifficulty(state, "Easy")
                && resolveMove(piece, player, diceResult,
                        null, board, state) != null;
    }

    public boolean movePieceEasy(
            Piece piece, Player player, int diceResult,
            GameBoard board, GameState state) {
        return isDifficulty(state, "Easy")
                && applyMove(piece, resolveMove(
                        piece, player, diceResult,
                        null, board, state), board, state);
    }
}
