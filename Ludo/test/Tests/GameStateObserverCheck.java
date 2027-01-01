package Tests;

import java.util.ArrayList;
import java.util.List;

import Model.EasyBoard;
import Model.GameBoard;
import Model.GameConfiguration;
import Model.GameEvent;
import Model.GameEvent.Type;
import Model.GameObserver;
import Model.GameState;
import Model.GameState.BoardPathId;
import Model.GameState.PieceZone;
import Model.MediumBoard;
import Model.Piece;
import Model.PieceMovement;
import Model.Player;
import Model.Square;
import Model.SquareType;

public class GameStateObserverCheck {

    private static int passed;

    public static void main(String[] args) {
        run("Easy", BoardPathId.PATH_52);
        run("Medium", BoardPathId.PATH_52);
        run("Medium", BoardPathId.PATH_64);

        System.out.println(
                "ALL GAME STATE OBSERVER CHECKS PASSED: " + passed);
    }

    private static void run(String difficulty, BoardPathId path) {

        Fixture f = suitableFixture(difficulty, path);

        Piece red = f.redPieces.get(0);
        Piece green = f.greenPieces.get(0);

        int target = f.findTarget(false);
        int safe = f.findTarget(true);

        // Test 1: Initial movement and correct event data.
        f.state.setBoardPathPosition(red, path, target - 1);

        check(f.only(Type.PIECE_MOVED, f.red)
                && f.at(red, target - 1),
                "Board movement");

        // Test 2: No notification for an unchanged position.
        f.events.clear();
        f.state.setBoardPathPosition(red, path, target - 1);

        check(f.events.isEmpty(),
                "Unchanged position");

        // Test 3: Enter the home path.
        f.state.setHomePathPosition(red, 0);

        check(f.only(Type.PIECE_MOVED, f.red)
                && f.state.getPiecePosition(red).getZone()
                    == PieceZone.HOME_PATH,
                "Home path movement");

        // Test 4: Return to castle without a capture.
        f.events.clear();

        check(f.movement.returnPieceToCastle(red, f.state)
                && f.only(Type.PIECE_MOVED, f.red)
                && f.state.isInCastle(red),
                "Non-capture return to castle");

        // Test 5: Invalid position must not publish an event.
        f.events.clear();

        boolean rejected = false;

        try {
            f.state.setBoardPathPosition(red, path, -1);
        } catch (IllegalArgumentException e) {
            rejected = true;
        }

        check(rejected && f.events.isEmpty()
                && f.state.isInCastle(red),
                "Invalid position");

        // Test 6: Real capture through PieceMovement.
        f.place(red, target - 1);
        f.place(green, target);
        f.events.clear();

        check(f.move(red) && f.at(red, target)
                && f.state.isInCastle(green)
                && f.events.size() == 2
                && f.matches(0, Type.PIECE_MOVED, f.red)
                && f.matches(1, Type.PIECE_CAPTURED, f.green),
                "Capture notifications");

        // Test 7: A protected opponent must not be captured.
        f.place(red, safe - 1);
        f.place(green, safe);
        f.events.clear();

        check(f.move(red) && f.at(red, safe)
                && f.at(green, safe)
                && f.only(Type.PIECE_MOVED, f.red),
                "Protected square");

        // Test 8: An opposing double block prevents movement.
        f.place(red, target - 1);
        f.place(green, target);
        f.place(f.greenPieces.get(1), target);
        f.events.clear();

        check(!f.move(red) && f.at(red, target - 1)
                && f.events.isEmpty(),
                "Blocked movement");

        // Test 9: Only the final piece triggers a player finished event.
        f.events.clear();

        for (int i = 1; i < f.redPieces.size(); i++) {
            f.state.markPieceFinished(f.redPieces.get(i));
        }

        check(f.events.size() == 3
                && f.events.stream().allMatch(e ->
                        e.getType() == Type.PIECE_MOVED)
                && !f.red.hasFinishedGame(),
                "No premature player finish notification");

        f.events.clear();

        check(f.movement.movePieceDirectToFinish(red, f.state)
                && f.events.size() == 2
                && f.matches(0, Type.PLAYER_FINISHED, f.red)
                && f.matches(1, Type.PIECE_MOVED, f.red)
                && f.red.hasFinishedGame()
                && f.state.getFinishedRanking().equals(List.of(f.red)),
                "Finish and ranking notifications");

        // Verify that repeated completion checks do not publish another event.
        f.events.clear();

        f.state.checkAndMarkPlayerFinished(f.red.getColor());
        f.state.markPieceFinished(red);

        check(f.events.isEmpty()
                && f.state.getFinishedRanking().equals(List.of(f.red)),
                "No duplicate player finish notification");

        // Test 10: Removed observers receive no more events.
        f.state.removeObserver(f.observer);
        f.events.clear();
        f.state.returnToCastle(green);

        check(f.events.isEmpty() && f.state.isInCastle(green),
                "Observer removal");

        System.out.println("Completed: " + difficulty + " / " + path);
    }

    // Medium distributes special squares across both paths randomly.
    // Select a board that contains both required test targets.
    private static Fixture suitableFixture(
            String difficulty, BoardPathId path) {

        for (int attempt = 0; attempt < 100; attempt++) {

            Fixture f = new Fixture(difficulty, path);

            if (f.findTarget(false) >= 0
                    && f.findTarget(true) >= 0) {
                return f;
            }
        }

        throw new AssertionError(
                "No suitable board found for " + path);
    }

    private static class Fixture {

        final Player red = new Player("Red Player", "Red");
        final Player green = new Player("Green Player", "Green");

        final GameBoard board;
        final GameState state;

        final PieceMovement movement = new PieceMovement();

        final BoardPathId path;
        final String difficulty;

        final List<Piece> redPieces;
        final List<Piece> greenPieces;

        final List<GameEvent> events = new ArrayList<>();

        final GameObserver observer = events::add;

        Fixture(String difficulty, BoardPathId path) {

            this.difficulty = difficulty;
            this.path = path;

            GameConfiguration config = new GameConfiguration(
                    List.of(red, green), difficulty);

            board = difficulty.equals("Easy")
                    ? new EasyBoard(config)
                    : new MediumBoard(config);

            state = new GameState(config, board.getCastles());

            redPieces = board.getCastles().get(0).getPieces();
            greenPieces = board.getCastles().get(1).getPieces();

            state.addObserver(observer);
        }

        // Select real squares instead of assuming random placements.
        int findTarget(boolean protectedSquare) {

            List<Square> squares = board.getPath(path);

            for (int i = 1; i < squares.size(); i++) {

                SquareType type = squares.get(i).getType();

                if (squares.get(i - 1).getType() != SquareType.ARROW
                        && (protectedSquare ? type.isProtected()
                                : type == SquareType.REGULAR)) {
                    return i;
                }
            }

            return -1;
        }

        void place(Piece piece, int index) {
            state.setBoardPathPosition(piece, path, index);
        }

        boolean at(Piece piece, int index) {

            var position = state.getPiecePosition(piece);

            return position.getZone() == PieceZone.BOARD_PATH
                    && position.getPath() == path
                    && position.getIndex() == index;
        }

        boolean move(Piece piece) {

            if (difficulty.equals("Easy")) {
                state.setPendingDiceResult(1);
            } else {
                state.setPendingDiceResults(1, 2);
            }

            return movement.movePiece(piece, red, board, state);
        }

        boolean matches(int index, Type type, Player player) {

            GameEvent event = events.get(index);

            return event.getType() == type
                    && event.getPlayer() == player;
        }

        boolean only(Type type, Player player) {

            return events.size() == 1
                    && matches(0, type, player);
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