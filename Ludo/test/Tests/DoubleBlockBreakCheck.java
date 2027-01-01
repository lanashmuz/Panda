package Tests;

import java.util.List;

import Controller.TurnManager;
import Model.EasyBoard;
import Model.GameBoard;
import Model.GameConfiguration;
import Model.GameState;
import Model.GameState.BoardPathId;
import Model.MediumBoard;
import Model.Piece;
import Model.PieceMovement;
import Model.Player;
import Model.Square;
import Model.SquareType;

/** Regression checks for breaking a Double Block (US-06). */
public class DoubleBlockBreakCheck {
    private static int passed;

    public static void main(String[] args) {
        run("Easy", BoardPathId.PATH_52);
        run("Medium", BoardPathId.PATH_52);
        run("Medium", BoardPathId.PATH_64);
        System.out.println("ALL DOUBLE BLOCK BREAK CHECKS PASSED: " + passed);
    }

    private static void run(String difficulty, BoardPathId path) {
        twoPieces(difficulty, path);
        threePieces(difficulty, path);
        protectedSquare(difficulty, path);
        mandatoryMove(difficulty, path);
        System.out.println("PASS: " + difficulty + " / " + path);
    }

    private static class Fixture {
        final Player green = new Player("Green player", "Green");
        final Player blue = new Player("Blue player", "Blue");
        final GameConfiguration config;
        final GameBoard board;
        final GameState state;
        final PieceMovement movement = new PieceMovement();
        final List<Piece> g, b;
        final BoardPathId path;
        final String difficulty;

        Fixture(String difficulty, BoardPathId path) {
            this.difficulty = difficulty;
            this.path = path;
            config = new GameConfiguration(List.of(green, blue), difficulty);
            board = difficulty.equals("Easy") ? new EasyBoard(config) : new MediumBoard(config);
            state = new GameState(config, board.getCastles());
            g = board.getCastles().get(0).getPieces();
            b = board.getCastles().get(1).getPieces();
        }
        void place(Piece piece, int index) {
            state.setBoardPathPosition(piece, path, index);
        }
        void roll(int steps) {
            if (difficulty.equals("Easy")) state.setPendingDiceResult(steps);
            else state.setPendingDiceResults(steps, 2);
        }
        boolean at(Piece piece, int index) {
            var pos = state.getPiecePosition(piece);
            return pos.getZone() == GameState.PieceZone.BOARD_PATH
                    && pos.getPath() == path && pos.getIndex() == index;
        }
        boolean blocked(Piece piece, int index) {
            return movement.hasOpposingDoubleBlock(piece, path, index, state);
        }
        boolean move(Piece piece, Player player) {
            return movement.movePiece(piece, player, board, state);
        }
    }

    // Sheet1, rows 30 and 36: two pieces -> one; crossing becomes legal.
    private static void twoPieces(String difficulty, BoardPathId path) {
        Fixture f = new Fixture(difficulty, path);
        f.place(f.g.get(0), 5); f.place(f.g.get(1), 5);
        f.place(f.b.get(0), 4);
        f.roll(3);
        check("Two pieces block the opponent", f.blocked(f.b.get(0), 5));
        check("Opponent cannot cross before removal", !f.movement.canMove(f.b.get(0), f.blue, f.board, f.state));
        f.roll(1);
        check("One blocking piece can move", f.move(f.g.get(0), f.green) && f.at(f.g.get(0), 6));
        check("One piece remains; block removed", f.state.getPiecesAt(path, 5).size() == 1 && !f.blocked(f.b.get(0), 5));
        f.roll(3);
        check("Opponent can now cross", f.move(f.b.get(0), f.blue) && f.at(f.b.get(0), 7));
    }

    // Sheet1, row 36: three pieces -> two -> one.
    private static void threePieces(String difficulty, BoardPathId path) {
        Fixture f = new Fixture(difficulty, path);
        for (int i = 0; i < 3; i++) f.place(f.g.get(i), 5);
        f.place(f.b.get(0), 4);
        f.roll(1);
        check("One of three pieces moves", f.move(f.g.get(0), f.green));
        check("Two pieces remain; block persists", f.state.getPiecesAt(path, 5).size() == 2 && f.blocked(f.b.get(0), 5));
        check("Opponent still cannot enter", !f.movement.canMove(f.b.get(0), f.blue, f.board, f.state));
        check("Second blocking piece moves", f.move(f.g.get(1), f.green));
        check("Last piece no longer blocks", !f.blocked(f.b.get(0), 5));
    }

    // Sheet1, rows 30 and 84: a piece on a Safe Square is not trapped.
    private static void protectedSquare(String difficulty, BoardPathId path) {
        Fixture f = null;
        int safe = -1;
        // Safe squares are randomly placed; choose a suitable real Safe Square.
        for (int attempt = 0; attempt < 100 && safe < 0; attempt++) {
            f = new Fixture(difficulty, path);
            List<Square> squares = f.board.getPath(path);
            for (int i = 2; i < squares.size() - 2; i++) {
                if (squares.get(i).getType() == SquareType.SAFE
                        && squares.get(i - 1).getType() != SquareType.ARROW) {
                    safe = i; break;
                }
            }
        }
        if (safe < 0) throw new AssertionError("Could not find a suitable Safe Square");
        f.place(f.g.get(0), safe);
        f.place(f.b.get(0), safe);
        f.place(f.g.get(1), safe - 1);
        f.roll(1);
        check("Own piece joins occupied Safe Square", f.move(f.g.get(1), f.green) && f.at(f.g.get(1), safe));
        check("Opponent remains protected; block exists", f.at(f.b.get(0), safe) && f.blocked(f.b.get(0), safe));
        f.place(f.b.get(1), safe - 1);
        check("Another opponent cannot enter", !f.movement.canMove(f.b.get(1), f.blue, f.board, f.state));
        check("Opponent already on square can leave", f.move(f.b.get(0), f.blue) && f.at(f.b.get(0), safe + 1));
        check("Green block still exists after opponent leaves", f.state.getPiecesAt(path, safe).size() == 2 && f.blocked(f.b.get(0), safe));
    }

    // Sheet1, rows 62 and 86: the only legal move is from the block.
    private static void mandatoryMove(String difficulty, BoardPathId path) {
        Fixture f = new Fixture(difficulty, path);
        f.place(f.g.get(0), 5); f.place(f.g.get(1), 5);
        TurnManager turns = new TurnManager(f.config.getPlayers());
        check("Active player can roll", turns.canRollDice(f.green));
        check("Roll of 3 accepted", turns.processDiceRoll(3));
        f.roll(3);
        check("Turn has a legal move", turns.hasLegalMove(f.green, f.board, f.state, f.movement));
        check("Only block pieces can move", f.movement.canMove(f.g.get(0), f.green, f.board, f.state)
                && f.movement.canMove(f.g.get(1), f.green, f.board, f.state)
                && !f.movement.canMove(f.g.get(2), f.green, f.board, f.state)
                && !f.movement.canMove(f.g.get(3), f.green, f.board, f.state));
        check("Cannot roll again while move is pending", !turns.canRollDice(f.green));
        check("Legal move breaks the block", f.move(f.g.get(0), f.green) && !f.blocked(f.b.get(0), 5));
        f.state.clearPendingDiceResult();
        turns.finalizeTurn(3);
        check("Turn passes after move", turns.getActivePlayer().equals(f.blue));
    }

    private static void check(String name, boolean condition) {
        if (!condition) throw new AssertionError("FAILED: " + name);
        passed++;
        System.out.println("PASS: " + name);
    }
}
