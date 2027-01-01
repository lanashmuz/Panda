package View;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.awt.event.MouseEvent;
import java.util.List;

import javax.swing.SwingUtilities;

import org.junit.Test;

import Model.BoardCreator;
import Model.GameBoard;
import Model.GameConfiguration;
import Model.GameState;
import Model.GameState.BoardPathId;
import Model.Piece;
import Model.PieceMovement;
import Model.Player;

/** Headless interaction checks for hover, exit and phase changes. */
public class MovePreviewInteractionTest {
    @Test public void previewAppearsOnlyForLegalHoverAndDisappearsOnExitOrPhaseChange() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            Player red = new Player("Red player", "Red"), blue = new Player("Blue player", "Blue");
            var config = new GameConfiguration(List.of(red, blue), "Medium");
            GameBoard board = BoardCreator.forDifficulty("Medium").createBoard(config);
            GameState state = new GameState(config, board.getCastles());
            PieceMovement movement = new PieceMovement();
            Piece redPiece = state.getPieces().stream().filter(p -> p.getPlayerColor().equals("Red")).findFirst().orElseThrow();
            Piece bluePiece = state.getPieces().stream().filter(p -> p.getPlayerColor().equals("Blue")).findFirst().orElseThrow();
            state.setBoardPathPosition(redPiece, BoardPathId.PATH_64, 4);
            state.setBoardPathPosition(bluePiece, BoardPathId.PATH_64, 12);
            BoardPanel panel = new BoardPanel(board);
            panel.setGameState(state);
            state.addObserver(panel);
            panel.setSize(680, 680); // 17 cells, 40 px each.
            panel.setMovePreviewProvider(p -> movement.previewMovePath(p, red, board, state));
            hover(panel, 180, 20);
            assertTrue(panel.currentMovePreview().isEmpty()); // no roll
            state.setPendingDiceResults(3, 3);
            hover(panel, 180, 20);
            assertEquals(6, panel.currentMovePreview().size());
            hover(panel, 500, 20);
            assertTrue(panel.currentMovePreview().isEmpty()); // opponent
            hover(panel, 180, 20);
            assertEquals(6, panel.currentMovePreview().size());
            panel.dispatchEvent(new MouseEvent(panel, MouseEvent.MOUSE_EXITED, 0, 0, -1, -1, 0, false));
            assertTrue(panel.currentMovePreview().isEmpty());
            hover(panel, 180, 20);
            panel.beginOpponentSelection(List.of(bluePiece), p -> {});
            assertTrue(panel.currentMovePreview().isEmpty());
            hover(panel, 500, 20);
            assertTrue(panel.currentMovePreview().isEmpty());
            panel.endOpponentSelection();
            hover(panel, 180, 20);
            assertEquals(6, panel.currentMovePreview().size());
            state.clearPendingDiceResult();
            assertTrue(panel.currentMovePreview().isEmpty());
            state.setPendingDiceResults(3, 3);
            hover(panel, 180, 20);
            state.setBoardPathPosition(redPiece, BoardPathId.PATH_64, 5);
            assertTrue(panel.currentMovePreview().isEmpty());
        });
    }

    private static void hover(BoardPanel panel, int x, int y) {
        panel.dispatchEvent(new MouseEvent(panel, MouseEvent.MOUSE_MOVED, 0, 0, x, y, 0, false));
    }
}