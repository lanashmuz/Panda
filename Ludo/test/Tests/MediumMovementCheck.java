package Tests;

import java.util.ArrayList;
import java.util.List;

import Model.GameBoard;
import Model.GameConfiguration;
import Model.GameState;
import Model.GameState.BoardPathId;
import Model.GameState.PieceZone;
import Model.MediumBoard;
import Model.Piece;
import Model.PieceMovement;
import Model.Player;

public class MediumMovementCheck {

    private static int passed;

    public static void main(String[] args) {
        String[] colors = { "Red", "Green", "Yellow", "Blue" };
        int[] starts = { 0, 16, 32, 48 };
        int[] outerArrows = { 57, 9, 25, 41 };
        int[] innerEntries = { 51, 12, 25, 38 };
        int[] afterSixSteps = { 2, 15, 28, 41 };

        for (int count = 2; count <= 4; count++) {
            List<Player> players = new ArrayList<>();
            for (int i = 0; i < count; i++) {
                players.add(new Player("Player " + i, colors[i]));
            }
            GameConfiguration config =
                    new GameConfiguration(players, "Medium");
            GameBoard board = new MediumBoard(config);
            GameState state =
                    new GameState(config, board.getCastles());
            PieceMovement movement = new PieceMovement();

            for (int i = 0; i < count; i++) {
                Player player = players.get(i);
                Piece piece = board.getCastles().get(i)
                        .getPieces().get(0);

                state.clearPendingDiceResult();
                check(!movement.canMove(piece, player, board, state));

                state.setPendingDiceResults(6, 1);
                check(!movement.canMove(piece,
                        players.get((i + 1) % count), board, state));
                check(movement.canMove(piece, player, board, state));
                check(state.isInCastle(piece));
                check(movement.movePiece(piece, player, board, state));
                check(at(state, piece, PieceZone.BOARD_PATH,
                        BoardPathId.PATH_64, starts[i]));

                state.setPendingDiceResults(4, 1);
                check(!movement.movePiece(piece, player, board, state));
                check(at(state, piece, PieceZone.BOARD_PATH,
                        BoardPathId.PATH_64, starts[i]));

                state.setBoardPathPosition(piece,
                        BoardPathId.PATH_64, outerArrows[i] - 1);
                state.setPendingDiceResults(1, 2);
                check(movement.movePiece(piece, player, board, state));
                check(at(state, piece, PieceZone.BOARD_PATH,
                        BoardPathId.PATH_64, outerArrows[i]));

                state.setPendingDiceResults(6, 1);
                check(!movement.movePiece(piece, player, board, state));
                check(at(state, piece, PieceZone.BOARD_PATH,
                        BoardPathId.PATH_64, outerArrows[i]));

                state.setPendingDiceResults(1, 2);
                check(movement.movePiece(piece, player, board, state));
                check(at(state, piece, PieceZone.BOARD_PATH,
                        BoardPathId.PATH_52, innerEntries[i]));

                state.setBoardPathPosition(piece,
                        BoardPathId.PATH_64, outerArrows[i] - 2);
                state.setPendingDiceResults(3, 3);
                check(movement.movePiece(piece, player, board, state));
                check(at(state, piece, PieceZone.BOARD_PATH,
                        BoardPathId.PATH_52, afterSixSteps[i]));

                state.setPendingDiceResults(5, 1);
                check(!movement.movePiece(piece, player, board, state));
                check(at(state, piece, PieceZone.BOARD_PATH,
                        BoardPathId.PATH_52, afterSixSteps[i]));

                int foreignArrow = outerArrows[(i + 1) % 4];
                state.setBoardPathPosition(piece,
                        BoardPathId.PATH_64, foreignArrow - 1);
                state.setPendingDiceResults(3, 2);
                check(movement.movePiece(piece, player, board, state));
                check(at(state, piece, PieceZone.BOARD_PATH,
                        BoardPathId.PATH_64, (foreignArrow + 2) % 64));

                state.setBoardPathPosition(piece,
                        BoardPathId.PATH_52, innerEntries[i] - 2);
                state.setPendingDiceResults(2, 2);
                check(movement.movePiece(piece, player, board, state));
                check(at(state, piece, PieceZone.HOME_PATH, null, 0));

                state.setPendingDiceResults(3, 1);
                check(movement.movePiece(piece, player, board, state));
                check(at(state, piece, PieceZone.HOME_PATH, null, 3));

                state.setHomePathPosition(piece, 4);
                state.setPendingDiceResults(2, 3);
                check(!movement.movePiece(piece, player, board, state));
                check(at(state, piece, PieceZone.HOME_PATH, null, 4));

                state.setPendingDiceResults(1, 1);
                check(movement.movePiece(piece, player, board, state));
                check(state.getPiecePosition(piece).getZone()
                        == PieceZone.FINISHED);
                check(!movement.movePiece(piece, player, board, state));
            }

            Piece entering = board.getCastles().get(0).getPieces().get(0);
            Piece blocker1 = board.getCastles().get(1).getPieces().get(1);
            Piece blocker2 = board.getCastles().get(1).getPieces().get(2);

            state.returnToCastle(entering);
            state.setBoardPathPosition(blocker1, BoardPathId.PATH_64, 0);
            state.setBoardPathPosition(blocker2, BoardPathId.PATH_64, 0);
            state.setPendingDiceResults(6, 1);

            check(!movement.canMove(
                    entering, players.get(0), board, state));

            state.setBoardPathPosition(blocker2, BoardPathId.PATH_52, 0);

            check(movement.canMove(
                    entering, players.get(0), board, state));

            System.out.println("PASS: Medium / " + count + " players");
        }

        System.out.println(
                "ALL MEDIUM MOVEMENT CHECKS PASSED: " + passed);
    }

    private static boolean at(
            GameState state, Piece piece, PieceZone zone,
            BoardPathId path, int index) {
        var position = state.getPiecePosition(piece);
        return position.getZone() == zone
                && position.getPath() == path
                && position.getIndex() == index;
    }

    private static void check(boolean condition) {
        passed++;
        if (!condition) {
            throw new AssertionError("FAILED check " + passed);
        }
    }
}
