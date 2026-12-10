package ModelTests;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.List;

import org.junit.Before;
import org.junit.Test;

import Model.GameConfiguration;
import Model.GameState;
import Model.GameState.BoardPathId;
import Model.GameState.PieceZone;
import Model.HardBoard;
import Model.Piece;
import Model.PieceMovement;
import Model.Player;

public class HardMovementTest {

    private Player red;
    private HardBoard board;
    private GameState state;
    private Piece redPiece;
    private final PieceMovement movement = new PieceMovement();

    @Before
    public void setUp() {
        red = new Player("Player 1", "Red");
        Player green = new Player("Player 2", "Green");
        GameConfiguration configuration = new GameConfiguration(
                List.of(red, green), "Hard");

        board = new HardBoard(configuration);
        state = new GameState(configuration, board.getCastles());
        redPiece = board.getCastles().get(0).getPieces().get(0);
    }

    @Test
    public void leavesCastleOnSixEvenWithZeroMultiplier() {
        state.setPendingUltraBoostResults(6, 1);

        assertTrue(movement.movePiece(redPiece, red, board, state));
        assertPosition(BoardPathId.PATH_72, 0);
    }

    @Test
    public void usesRemainingStepsAfterEnteringAnInnerPath() {
        state.setBoardPathPosition(redPiece, BoardPathId.PATH_72, 64);
        state.setPendingUltraBoostResults(3, 2);
        assertTrue(movement.movePiece(redPiece, red, board, state));
        assertPosition(BoardPathId.PATH_64, 59);

        state.setBoardPathPosition(redPiece, BoardPathId.PATH_64, 56);
        assertTrue(movement.movePiece(redPiece, red, board, state));
        assertPosition(BoardPathId.PATH_52, 0);
    }

    @Test
    public void passesAnArrowOfAnotherColorOnTheSamePath() {
        state.setBoardPathPosition(redPiece, BoardPathId.PATH_72, 10);
        state.setPendingUltraBoostResults(2, 2);

        assertTrue(movement.movePiece(redPiece, red, board, state));
        assertPosition(BoardPathId.PATH_72, 12);
    }

    @Test
    public void crossesBothPathTransitionsBackward() {
        state.setBoardPathPosition(redPiece, BoardPathId.PATH_52, 51);
        assertTrue(movement.movePieceBackward(redPiece, 1, board, state));
        assertPosition(BoardPathId.PATH_64, 57);

        state.setBoardPathPosition(redPiece, BoardPathId.PATH_64, 58);
        assertTrue(movement.movePieceBackward(redPiece, 1, board, state));
        assertPosition(BoardPathId.PATH_72, 65);
    }

    @Test
    public void stopsAtOwnStartingSquareWhenMovingBackward() {
        state.setBoardPathPosition(redPiece, BoardPathId.PATH_72, 2);

        assertTrue(movement.movePieceBackward(redPiece, 4, board, state));
        assertPosition(BoardPathId.PATH_72, 0);
    }

    private void assertPosition(BoardPathId path, int index) {
        GameState.PiecePosition position = state.getPiecePosition(redPiece);
        assertEquals(PieceZone.BOARD_PATH, position.getZone());
        assertEquals(path, position.getPath());
        assertEquals(index, position.getIndex());
    }
}
