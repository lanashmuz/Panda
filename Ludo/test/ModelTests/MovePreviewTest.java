package ModelTests;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.Test;

import Model.BoardCreator;
import Model.GameBoard;
import Model.GameConfiguration;
import Model.GameObserver;
import Model.GameState;
import Model.GameState.BoardPathId;
import Model.GameState.PieceZone;
import Model.Piece;
import Model.PieceMovement;
import Model.PieceMovement.MovementStep;
import Model.Player;

/** A preview must match the real movement engine without changing its state. */
public class MovePreviewTest {
    private static final class Fixture {
        final Player red = new Player("Red player", "Red");
        final Player blue = new Player("Blue player", "Blue");
        final GameBoard board;
        final GameState state;
        final PieceMovement movement = new PieceMovement();
        Fixture(String difficulty) {
            var config = new GameConfiguration(List.of(red, blue), difficulty);
            board = BoardCreator.forDifficulty(difficulty).createBoard(config);
            state = new GameState(config, board.getCastles());
        }
        Piece piece(String color, int index) {
            return state.getPieces().stream().filter(p -> p.getPlayerColor().equals(color))
                    .sorted(java.util.Comparator.comparingInt(Piece::getId)).toList().get(index);
        }
        Map<Piece, MovementStep> positions() {
            Map<Piece, MovementStep> result = new LinkedHashMap<>();
            for (Piece piece : state.getPieces()) {
                var pos = state.getPiecePosition(piece);
                result.put(piece, new MovementStep(pos.getZone(), pos.getPath(), pos.getIndex()));
            }
            return result;
        }
        List<MovementStep> preview(Piece piece) {
            return movement.previewMovePath(piece, red, board, state);
        }
        List<MovementStep> verify(Piece piece) {
            Map<Piece, MovementStep> before = positions();
            Integer dice = state.getPendingDiceResult(), boost = state.getPendingBoostResult();
            boolean ultra = state.isPendingUltraBoost(), finished = red.hasFinishedGame();
            List<Player> ranking = List.copyOf(state.getFinishedRanking());
            AtomicInteger events = new AtomicInteger();
            GameObserver observer = event -> events.incrementAndGet();
            state.addObserver(observer);
            List<MovementStep> path;
            try {
                path = preview(piece);
                assertEquals(before, positions());
                assertEquals(dice, state.getPendingDiceResult());
                assertEquals(boost, state.getPendingBoostResult());
                assertEquals(ultra, state.isPendingUltraBoost());
                assertEquals(finished, red.hasFinishedGame());
                assertEquals(ranking, state.getFinishedRanking());
                assertEquals(0, events.get());
                assertEquals(path, preview(piece));
                assertEquals(0, events.get());
            } finally {
                state.removeObserver(observer);
            }
            var outcome = movement.movePieceWithOutcome(piece, red, board, state);
            assertEquals(path, outcome.getMovementPath());
            assertEquals(!path.isEmpty(), outcome.isMoved());
            return path;
        }
    }

    @Test public void noRollWrongPlayerAndCastleWithoutSixAreNotPreviewed() {
        Fixture f = new Fixture("Easy");
        Piece red = f.piece("Red", 0), blue = f.piece("Blue", 0);
        assertTrue(f.preview(red).isEmpty());
        f.state.setPendingDiceResult(5);
        assertTrue(f.preview(red).isEmpty());
        f.state.setPendingDiceResult(6);
        assertTrue(f.preview(blue).isEmpty());
        assertTrue(f.state.isInCastle(red));
        assertTrue(f.state.isInCastle(blue));
    }
    @Test public void castleExitMatchesRealStartSquare() {
        Fixture f = new Fixture("Easy");
        Piece red = f.piece("Red", 0);
        f.state.setPendingDiceResult(6);
        int start = f.movement.findStartSquare(f.board, red).getIndex();
        assertEquals(List.of(new MovementStep(PieceZone.BOARD_PATH, BoardPathId.PATH_52, start)),
                f.verify(red));
    }
    @Test public void regularMovePreviewDoesNotCaptureBeforeActualMove() {
        Fixture f = new Fixture("Easy");
        Piece red = f.piece("Red", 0), blue = f.piece("Blue", 0);
        f.state.setBoardPathPosition(red, BoardPathId.PATH_52, 1);
        f.state.setBoardPathPosition(blue, BoardPathId.PATH_52, 4);
        f.state.setPendingDiceResult(3);
        assertEquals(3, f.verify(red).size());
        assertTrue(f.state.isInCastle(blue));
    }
    @Test public void boostAndUltraBoostPreviewUseActualRoute() {
        Fixture m = new Fixture("Medium");
        Piece p = m.piece("Red", 0);
        m.state.setBoardPathPosition(p, BoardPathId.PATH_64, 10);
        m.state.setPendingDiceResults(5, 3);
        assertEquals(10, m.verify(p).size());
        Fixture h = new Fixture("Hard");
        p = h.piece("Red", 0);
        h.state.setBoardPathPosition(p, BoardPathId.PATH_72, 64);
        h.state.setPendingUltraBoostResults(3, 2);
        List<MovementStep> route = h.verify(p);
        assertEquals(3, route.size());
        assertEquals(new MovementStep(PieceZone.BOARD_PATH, BoardPathId.PATH_64, 59),
                route.get(route.size() - 1));
    }
    @Test public void zeroBoostIsNotAPathMoveButAllowsCastleExitOnSix() {
        Fixture f = new Fixture("Medium");
        Piece red = f.piece("Red", 0);
        f.state.setBoardPathPosition(red, BoardPathId.PATH_64, 8);
        f.state.setPendingDiceResults(6, 1);
        assertTrue(f.verify(red).isEmpty());
        Piece castle = f.piece("Red", 1);
        assertEquals(1, f.verify(castle).size());
    }
    @Test public void homeLaneExactFinishAndOvershoot() {
        Fixture f = new Fixture("Easy");
        Piece red = f.piece("Red", 0);
        f.state.setHomePathPosition(red, 3);
        f.state.setPendingDiceResult(3);
        assertTrue(f.verify(red).isEmpty());
        f.state.setPendingDiceResult(2);
        assertEquals(List.of(new MovementStep(PieceZone.HOME_PATH, null, 4),
                new MovementStep(PieceZone.FINISHED, null, -1)), f.verify(red));
        assertTrue(f.preview(red).isEmpty());
    }
    @Test public void doubleBlockPreviewEndsAtActualPartialDestination() {
        Fixture f = new Fixture("Easy");
        Piece red = f.piece("Red", 0);
        f.state.setBoardPathPosition(red, BoardPathId.PATH_52, 5);
        f.state.setBoardPathPosition(f.piece("Blue", 0), BoardPathId.PATH_52, 8);
        f.state.setBoardPathPosition(f.piece("Blue", 1), BoardPathId.PATH_52, 8);
        f.state.setPendingDiceResult(4);
        assertEquals(List.of(new MovementStep(PieceZone.BOARD_PATH, BoardPathId.PATH_52, 6),
                new MovementStep(PieceZone.BOARD_PATH, BoardPathId.PATH_52, 7)), f.verify(red));
    }
    @Test public void partialMoveNotPreviewedWhenAnotherPieceCanMoveFullDistance() {
        Fixture f = new Fixture("Easy");
        Piece red = f.piece("Red", 0);
        f.state.setBoardPathPosition(red, BoardPathId.PATH_52, 5);
        f.state.setBoardPathPosition(f.piece("Red", 1), BoardPathId.PATH_52, 15);
        f.state.setBoardPathPosition(f.piece("Blue", 0), BoardPathId.PATH_52, 8);
        f.state.setBoardPathPosition(f.piece("Blue", 1), BoardPathId.PATH_52, 8);
        f.state.setPendingDiceResult(4);
        assertTrue(f.verify(red).isEmpty());
    }
}