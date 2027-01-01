package Tests;

import java.lang.reflect.Method;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import javax.swing.SwingUtilities;

import Model.EasyBoard;
import Model.GameBoard;
import Model.GameConfiguration;
import Model.GameEvent;
import Model.GameEvent.Type;
import Model.GameState;
import Model.GameState.BoardPathId;
import Model.GameState.PieceZone;
import Model.MediumBoard;
import Model.Piece;
import Model.PieceMovement.MovementStep;
import Model.Player;
import View.BoardPanel;

public class BoardObserverCheck {

    private static int passed;

    public static void main(String[] args) throws Exception {
        run("Easy", BoardPathId.PATH_52);
        run("Medium", BoardPathId.PATH_52);
        run("Medium", BoardPathId.PATH_64);
        System.out.println("ALL BOARD OBSERVER CHECKS PASSED: " + passed);
    }

    private static void run(String difficulty, BoardPathId path)
            throws Exception {

        CompletableFuture<Void> animationDone = new CompletableFuture<>();

        SwingUtilities.invokeAndWait(() -> {
            Player red = new Player("Red Player", "Red");
            Player green = new Player("Green Player", "Green");

            GameConfiguration config = new GameConfiguration(
                    List.of(red, green), difficulty);

            GameBoard board = difficulty.equals("Easy")
                    ? new EasyBoard(config) : new MediumBoard(config);

            GameState state = new GameState(config, board.getCastles());

            TrackingBoard panel = new TrackingBoard(board);
            panel.setGameState(state);
            state.addObserver(panel);

            Piece piece = board.getCastles().get(0).getPieces().get(0);
            Piece opponent = board.getCastles().get(1).getPieces().get(0);

            // Test 1: Model changes request a board repaint.
            panel.repaintCount = 0;
            state.setBoardPathPosition(piece, path, 1);

            check(panel.repaintCount == 1, "Movement repaint");

            // Test 2: An identical position does not request a repaint.
            panel.repaintCount = 0;
            state.setBoardPathPosition(piece, path, 1);

            check(panel.repaintCount == 0, "Unchanged position");

            // Test 3: Capture notifications request a repaint.
            state.setBoardPathPosition(opponent, path, 3);
            panel.repaintCount = 0;
            state.capturePiece(opponent);

            check(panel.repaintCount == 1 && state.isInCastle(opponent),
                    "Capture repaint");

            // Test 4: Turn changes refresh the board to invalidate move previews.
            panel.repaintCount = 0;
            panel.update(new GameEvent(Type.TURN_CHANGED, green));

            check(panel.repaintCount == 1, "Turn change refreshes board");

            // Test 5: Unregistered boards receive no notifications.
            state.removeObserver(panel);
            panel.repaintCount = 0;
            state.setBoardPathPosition(piece, path, 2);

            check(panel.repaintCount == 0, "Observer removal");

            // Test 6: Re-register and receive exactly one notification.
            state.addObserver(panel);
            state.addObserver(panel);
            panel.repaintCount = 0;
            state.setBoardPathPosition(piece, path, 1);

            check(panel.repaintCount == 1, "Observer re-registration");

            // Save visual positions before moving and capturing.
            state.setBoardPathPosition(opponent, path, 3);

            Map<Piece, MovementStep> before = panel.capturePiecePositions();

            MovementStep start = new MovementStep(
                    PieceZone.BOARD_PATH, path, 1);

            MovementStep middle = new MovementStep(
                    PieceZone.BOARD_PATH, path, 2);

            MovementStep end = new MovementStep(
                    PieceZone.BOARD_PATH, path, 3);

            state.setBoardPathPosition(piece, path, 3);
            state.capturePiece(opponent);

            // Test 7: Animation uses the old positions initially.
            panel.animateMovement(piece, List.of(middle, end), before, () -> {
                try {

                    // Test 8: Final display matches the updated model.
                    check(!panel.isAnimating()
                            && displayed(panel, piece).equals(end)
                            && displayed(panel, opponent).zone() == PieceZone.CASTLE,
                            "Animation final positions");

                    state.removeObserver(panel);
                    animationDone.complete(null);

                } catch (Throwable error) {
                    animationDone.completeExceptionally(error);
                }
            });

            check(panel.isAnimating()
                    && displayed(panel, piece).equals(start)
                    && displayed(panel, opponent).equals(end),
                    "Animation initial positions");
        });

        // Wait outside the EDT so that the Swing timer can run.
        animationDone.get(5, TimeUnit.SECONDS);

        System.out.println("Completed: " + difficulty + " / " + path);
    }

    // Inspect the actual position used by the board for rendering.
    private static MovementStep displayed(BoardPanel panel, Piece piece) {

        try {
            Method method = BoardPanel.class.getDeclaredMethod(
                    "getDisplayedPosition", Piece.class);

            method.setAccessible(true);

            return (MovementStep) method.invoke(panel, piece);

        } catch (ReflectiveOperationException e) {
            throw new AssertionError("Cannot inspect displayed position", e);
        }
    }

    // Count repaint requests without changing production code.
    private static class TrackingBoard extends BoardPanel {

        int repaintCount;

        TrackingBoard(GameBoard board) {
            super(board);
        }

        @Override
        public void repaint() {
            repaintCount++;
            super.repaint();
        }
    }

    private static void check(boolean condition, String message) {

        if (!condition) {
            throw new AssertionError("FAIL: " + message);
        }

        passed++;
        System.out.println("PASS: " + message);
    }
}
