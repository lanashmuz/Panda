
package Tests;

import java.util.List;

import Model.EasyBoard;
import Model.GameConfiguration;
import Model.GameState;
import Model.GameState.BoardPathId;
import Model.GameState.PieceZone;
import Model.MediumBoard;
import Model.Piece;
import Model.PieceMovement;
import Model.Player;
import Model.SquareType;

public class BackwardMovementCheck {

    private static int passed = 0;

    private static void check(String name, boolean condition) {
        if (!condition) {
            throw new AssertionError("FAILED: " + name);
        }

        System.out.println("PASS: " + name);
        passed++;
    }
    
    private static void testMediumBackwardMovement() {

        Player green = new Player("Player 1", "Green");
        Player blue = new Player("Player 2", "Blue");

        GameConfiguration config =
                new GameConfiguration(List.of(green, blue), "Medium");

        MediumBoard board = new MediumBoard(config);
        GameState state = new GameState(config, board.getCastles());

        PieceMovement movement = new PieceMovement();

        Piece piece = board.getCastles().stream()
                .filter(c -> c.getPlayerColor().equals("Green"))
                .findFirst().orElseThrow().getPieces().get(0);

        List<Piece> opponents = board.getCastles().stream()
                .filter(c -> c.getPlayerColor().equals("Blue"))
                .findFirst().orElseThrow().getPieces();

        BoardPathId outer = BoardPathId.PATH_64;
        BoardPathId inner = BoardPathId.PATH_52;

        int outerLength = board.getPath(outer).size();
        int innerLength = board.getPath(inner).size();

        int start = movement.findStartSquare(board, piece).getIndex();

        int outerArrow = board.getPath(outer).stream()
                .filter(s -> s.getType() == SquareType.ARROW
                        && "Green".equals(s.getPlayerColor()))
                .findFirst().orElseThrow().getIndex();

        int innerArrow = board.getPath(inner).stream()
                .filter(s -> s.getType() == SquareType.ARROW
                        && "Green".equals(s.getPlayerColor()))
                .findFirst().orElseThrow().getIndex();

        int entry = (innerArrow + 1) % innerLength;

        // Test 11: Backward movement on the outer path.
        state.setBoardPathPosition(piece, outer,
                (start + 5) % outerLength);

        check("Medium outer path backward movement",
                movement.movePieceBackward(piece, 3, board, state)
                && state.getPiecePosition(piece).getPath() == outer
                && state.getPiecePosition(piece).getIndex()
                        == (start + 2) % outerLength);

        // Test 12: Backward movement on the inner path.
        state.setBoardPathPosition(piece, inner,
                (entry + 5) % innerLength);

        check("Medium inner path backward movement",
                movement.movePieceBackward(piece, 3, board, state)
                && state.getPiecePosition(piece).getPath() == inner
                && state.getPiecePosition(piece).getIndex()
                        == (entry + 2) % innerLength);

        // Test 13: Transition from inner path to outer path.
        state.setBoardPathPosition(piece, inner, entry);

        check("Medium backward path transition",
                movement.movePieceBackward(piece, 1, board, state)
                && state.getPiecePosition(piece).getPath() == outer
                && state.getPiecePosition(piece).getIndex() == outerArrow);

        // Test 14: Double block at the path transition.
        state.setBoardPathPosition(piece, inner,
                (entry + 1) % innerLength);

        state.setBoardPathPosition(opponents.get(0), outer, outerArrow);
        state.setBoardPathPosition(opponents.get(1), outer, outerArrow);

        check("Medium double block at path transition",
                movement.movePieceBackward(piece, 3, board, state)
                && state.getPiecePosition(piece).getPath() == inner
                && state.getPiecePosition(piece).getIndex() == entry);

        state.returnToCastle(opponents.get(0));
        state.returnToCastle(opponents.get(1));

        // Test 15: Stop at the original starting square.
        state.setBoardPathPosition(piece, outer,
                (start + 2) % outerLength);

        check("Medium stops at own starting square",
                movement.movePieceBackward(piece, 5, board, state)
                && state.getPiecePosition(piece).getPath() == outer
                && state.getPiecePosition(piece).getIndex() == start);
    }
    
    public static void main(String[] args) {

        Player green = new Player("Player 1", "Green");
        Player blue = new Player("Player 2", "Blue");

        GameConfiguration config =
                new GameConfiguration(List.of(green, blue), "Easy");

        EasyBoard board = new EasyBoard(config);
        GameState state = new GameState(config, board.getCastles());

        PieceMovement movement = new PieceMovement();

        List<Piece> greenPieces = board.getCastles().stream()
                .filter(c -> c.getPlayerColor().equals("Green"))
                .findFirst().orElseThrow().getPieces();

        List<Piece> bluePieces = board.getCastles().stream()
                .filter(c -> c.getPlayerColor().equals("Blue"))
                .findFirst().orElseThrow().getPieces();

        Piece piece = greenPieces.get(0);
        Piece alternative = greenPieces.get(1);

        Piece opponent1 = bluePieces.get(0);
        Piece opponent2 = bluePieces.get(1);

        BoardPathId path = BoardPathId.PATH_52;

        // Test 1: Regular backward movement.
        state.setBoardPathPosition(piece, path, 15);

        check("Regular backward movement",
                movement.movePieceBackward(piece, 3, board, state)
                && state.getPiecePosition(piece).getIndex() == 12);

        // Test 2: Stop before a double block.
        state.setBoardPathPosition(piece, path, 15);
        state.setBoardPathPosition(opponent1, path, 12);
        state.setBoardPathPosition(opponent2, path, 12);

        check("Stops before double block",
                movement.movePieceBackward(piece, 5, board, state)
                && state.getPiecePosition(piece).getIndex() == 13);

        // Test 3: Double block immediately behind the piece.
        check("Adjacent double block prevents movement",
                !movement.movePieceBackward(piece, 3, board, state)
                && state.getPiecePosition(piece).getIndex() == 13);

        // Test 4: Alternative piece must not move.
        state.setBoardPathPosition(alternative, path, 20);

        check("No alternative piece movement",
                !movement.movePieceBackward(piece, 3, board, state)
                && state.getPiecePosition(piece).getIndex() == 13
                && state.getPiecePosition(alternative).getIndex() == 20);

        // Remove the double block.
        state.returnToCastle(opponent1);
        state.returnToCastle(opponent2);

        // Test 5: Stop at the starting square.
        int start = movement.findStartSquare(board, piece).getIndex();

        state.setBoardPathPosition(piece, path, (start + 2) % 52);

        check("Stops at own starting square",
                movement.movePieceBackward(piece, 5, board, state)
                && state.getPiecePosition(piece).getIndex() == start);

        // Test 6: Cannot move backward from own start.
        check("Cannot move beyond starting square",
                !movement.movePieceBackward(piece, 2, board, state)
                && state.getPiecePosition(piece).getIndex() == start);

        // Test 7: Capture on an unprotected square.
        int regularIndex = board.getPath(path).stream()
                .filter(s -> s.getType() == SquareType.REGULAR
                        && s.getIndex() > 0
                        && s.getIndex() < 49)
                .findFirst().orElseThrow().getIndex();

        state.setBoardPathPosition(piece, path, regularIndex + 1);
        state.setBoardPathPosition(opponent1, path, regularIndex);

        check("Backward movement captures opponent",
                movement.movePieceBackward(piece, 1, board, state)
                && state.getPiecePosition(piece).getIndex() == regularIndex
                && state.isInCastle(opponent1));

        // Test 8: No capture on a protected square.
        state.setBoardPathPosition(piece, path, (start + 1) % 52);
        state.setBoardPathPosition(opponent1, path, start);

        check("Protected square prevents capture",
                movement.movePieceBackward(piece, 1, board, state)
                && state.getPiecePosition(piece).getIndex() == start
                && !state.isInCastle(opponent1)
                && state.getPiecePosition(opponent1).getIndex() == start);

        // Test 9: Piece in castle cannot move backward.
        state.returnToCastle(piece);

        check("Castle piece cannot move backward",
                !movement.movePieceBackward(piece, 3, board, state)
                && state.isInCastle(piece));

        // Test 10: Finished piece cannot move backward.
        state.markPieceFinished(piece);

        check("Finished piece cannot move backward",
                !movement.movePieceBackward(piece, 3, board, state)
                && state.getPiecePosition(piece).getZone()
                        == PieceZone.FINISHED);

        testMediumBackwardMovement();
        
        System.out.println("\nAll " + passed + " tests passed!");
    }
}
