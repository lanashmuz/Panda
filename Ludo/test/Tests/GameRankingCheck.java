package Tests;

import java.util.ArrayList;
import java.util.List;

import Controller.TurnManager;
import Model.BoardCreator;
import Model.GameBoard;
import Model.GameConfiguration;
import Model.GameState;
import Model.GameState.BoardPathId;
import Model.GameState.PieceZone;
import Model.Piece;
import Model.PieceMovement;
import Model.Player;
import Model.Square;
import Model.SquareType;

/** US-07: completion order and turn rotation for Easy and Medium games. */
public class GameRankingCheck {
    private static int passed;

    public static void main(String[] args) {
        for (String difficulty : List.of("Easy", "Medium")) {
            for (int count = 2; count <= 4; count++) {
                checkRanking(difficulty, count);
                checkRegularSix(difficulty, count);
                if (difficulty.equals("Medium")) {
                    checkDirectFinish(count);
                    checkActiveSpecialTurn(difficulty, count);
                }
                System.out.println("PASS: " + difficulty + " / " + count + " players");
            }
        }
        System.out.println("ALL GAME RANKING CHECKS PASSED: " + passed);
    }

    private static void checkRanking(String difficulty, int count) {
        Fixture f = new Fixture(difficulty, count);
        List<Player> expected = new ArrayList<>();
        // Reverse configuration order: rankings must reflect finishing order,
        // not the order in which players joined the game.
        for (int i = count - 1; i >= 1; i--) {
            Player p = f.players.get(i);
            List<Piece> pieces = f.pieces(p);
            for (int j = 0; j < 3; j++) {
                f.finishNormally(p, pieces.get(j));
                check(!p.hasFinishedGame(), "Player ranked before all four pieces finished");
                check(f.state.getFinishedRanking().equals(expected), "Ranking changed prematurely");
            }
            f.finishNormally(p, pieces.get(3));
            expected.add(p);
            check(p.hasFinishedGame(), "Fourth piece did not complete player");
            check(f.state.getFinishedRanking().equals(expected), "Incorrect finishing order");
            f.state.markPieceFinished(pieces.get(3));
            f.state.checkAndMarkPlayerFinished(p.getColor());
            check(f.state.getFinishedRanking().equals(expected), "Duplicate ranking entry");
            check(!f.players.get(0).hasFinishedGame(), "Remaining player marked finished too early");
            for (Piece piece : pieces) {
                f.roll(6);
                check(!f.movement.canMove(piece, p, f.board, f.state), "Finished piece can move");
            }
        }
        check(f.state.getFinishedRanking().size() == count - 1, "Incorrect number of finishers");
        // Only test rotation while the game is still in progress.
        // Overall termination and assigning the last rank are controller responsibilities.
        if (count >= 3) {
            Fixture rotation = new Fixture(difficulty, count);
            Player skipped = rotation.players.get(1);
            rotation.finishAll(skipped);
            TurnManager turns = rotation.turns;
            turns.passTurn();
            check(turns.getActivePlayer() == rotation.players.get(2), "Did not skip completed player");
            for (int j = 3; j < count; j++) {
                turns.passTurn();
                check(turns.getActivePlayer() == rotation.players.get(j), "Turn order changed");
            }
            turns.passTurn();
            check(turns.getActivePlayer() == rotation.players.get(0), "Turn rotation did not wrap");
            check(!turns.canRollDice(skipped), "Completed player can roll during another turn");
        }
    }

    private static void checkRegularSix(String difficulty, int count) {
        Fixture f = new Fixture(difficulty, count);
        Player active = f.players.get(0);
        List<Piece> pieces = f.pieces(active);
        for (int i = 0; i < 3; i++) f.finishNormally(active, pieces.get(i));
        check(f.turns.processDiceRoll(6), "Regular six rejected");
        // Six steps from the player's own inner arrow reach the finish exactly.
        Square arrow = f.board.getPath(BoardPathId.PATH_52).stream()
                .filter(s -> s.getType() == SquareType.ARROW && active.getColor().equals(s.getPlayerColor()))
                .findFirst().orElseThrow();
        f.state.setBoardPathPosition(pieces.get(3), BoardPathId.PATH_52, arrow.getIndex());
        if (difficulty.equals("Medium")) f.state.setPendingDiceResults(6, 2);
        else f.state.setPendingDiceResult(6);
        check(f.movement.movePiece(pieces.get(3), active, f.board, f.state), "Exact six-step finish failed");
        check(active.hasFinishedGame(), "Six-step finish did not complete player");
        check(f.state.getFinishedRanking().equals(List.of(active)), "Six-step finish did not record rank");
        // For 2 players the controller ends the game before finalizeTurn.
        // For 3/4 the game continues and the finisher must not get an extra roll.
        if (count > 2) {
            f.turns.finalizeTurn(6);
            check(f.turns.getActivePlayer() == f.players.get(1), "Finisher received extra roll after six");
            check(!f.turns.canRollDice(active), "Finisher allowed to roll again");
        }
    }

    private static void checkDirectFinish(int count) {
        Fixture f = new Fixture("Medium", count);
        Player p = f.players.get(0);
        List<Piece> pieces = f.pieces(p);
        for (int i = 0; i < 3; i++) f.finishNormally(p, pieces.get(i));
        for (BoardPathId path : List.of(BoardPathId.PATH_52, BoardPathId.PATH_64)) {
            var square = f.board.getPath(path).stream().filter(s -> s.getType() == SquareType.SURPRISE).findFirst();
            if (square.isPresent()) {
                f.state.setBoardPathPosition(pieces.get(3), path, square.get().getIndex());
                break;
            }
        }
        check(f.state.getPiecePosition(pieces.get(3)).getZone() == PieceZone.BOARD_PATH, "Surprise fixture missing");
        check(f.movement.movePieceDirectToFinish(pieces.get(3), f.state), "Direct finish failed");
        check(p.hasFinishedGame(), "Direct finish did not complete player");
        check(f.state.getFinishedRanking().equals(List.of(p)), "Direct finish did not record rank");
    }

    private static void checkActiveSpecialTurn(String difficulty, int count) {
        Fixture f = new Fixture(difficulty, count);
        Player active = f.players.get(0);
        List<Piece> pieces = f.pieces(active);
        for (int i = 0; i < 3; i++) f.finishNormally(active, pieces.get(i));
        // UltraBoost is a Medium surprise; only exercise it in Medium.
        f.turns.grantSpecialUltraBoostTurn();
        f.turns.finalizeTurn(2);
        check(f.turns.isSpecialUltraBoostTurnActive(), "Special turn not activated");
        check(f.turns.processDiceRoll(1), "Special roll rejected");
        f.state.setHomePathPosition(pieces.get(3), 4);
        f.state.setPendingUltraBoostResults(1, 6);
        check(f.movement.movePiece(pieces.get(3), active, f.board, f.state), "Special turn finish failed");
        check(active.hasFinishedGame(), "Special turn did not complete player");
        if (count > 2) {
            f.turns.finalizeTurn(1);
            check(f.turns.getActivePlayer() == f.players.get(1), "Special turn did not pass after finish");
            check(!f.turns.isSpecialUltraBoostTurnActive(), "Special turn stayed active");
            check(!f.turns.canRollDice(active), "Completed special-turn player can roll");
        }
    }

    private static class Fixture {
        final List<Player> players;
        final String difficulty;
        final GameBoard board;
        final GameState state;
        final PieceMovement movement = new PieceMovement();
        final TurnManager turns;

        Fixture(String difficulty, int count) {
            this.difficulty = difficulty;
            players = List.of(new Player("Alice", "Red"), new Player("Bob", "Green"),
                    new Player("Charlie", "Yellow"), new Player("Dana", "Blue")).subList(0, count);
            GameConfiguration config = new GameConfiguration(players, difficulty);
            board = BoardCreator.forDifficulty(difficulty).createBoard(config);
            state = new GameState(config, board.getCastles());
            turns = new TurnManager(players);
        }

        List<Piece> pieces(Player p) {
            return board.getCastles().stream().filter(c -> c.getPlayerColor().equals(p.getColor()))
                    .findFirst().orElseThrow().getPieces();
        }

        void roll(int steps) {
            if (difficulty.equals("Medium")) state.setPendingDiceResults(steps, 3);
            else state.setPendingDiceResult(steps);
        }

        void finishNormally(Player p, Piece piece) {
            state.setHomePathPosition(piece, 4);
            roll(2);
            check(!movement.movePiece(piece, p, board, state), "Overshoot accepted");
            check(state.getPiecePosition(piece).getZone() == PieceZone.HOME_PATH, "Overshoot moved piece");
            roll(1);
            check(movement.movePiece(piece, p, board, state), "Exact finish failed");
            check(state.getPiecePosition(piece).getZone() == PieceZone.FINISHED, "Piece not finished");
        }

        void finishAll(Player p) {
            for (Piece piece : pieces(p)) finishNormally(p, piece);
        }
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
        passed++;
    }
}
