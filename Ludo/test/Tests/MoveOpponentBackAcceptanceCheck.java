package Tests;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import Controller.TurnManager;
import Model.Die;
import Model.GameConfiguration;
import Model.GameEvent;
import Model.GameState;
import Model.GameState.BoardPathId;
import Model.MediumBoard;
import Model.MoveOpponentBackStrategy;
import Model.Piece;
import Model.PieceMovement;
import Model.Player;
import Model.SurpriseContext;
import Model.SurpriseOutcome;

public class MoveOpponentBackAcceptanceCheck {

    private static int passed = 0;
    private static final BoardPathId PATH = BoardPathId.PATH_64;

    public static void main(String[] args) {
        testLegalSelection();
        testNoLegalOpponent();
        testPartialMovement();
        testInvalidSelection();

        System.out.println("All OI-05 checks passed: " + passed);
    }

    private static void testLegalSelection() {

        Fixture f = new Fixture();

        Piece atStart = f.piece("Green", 0);
        Piece blocked = f.piece("Green", 1);
        Piece legal = f.piece("Yellow", 0);
        Piece home = f.piece("Yellow", 1);
        Piece finished = f.piece("Yellow", 2);

        f.place(atStart, 0);
        f.place(blocked, 4);
        f.place(legal, 5);

        f.state.setHomePathPosition(home, 0);
        f.state.markPieceFinished(finished);

        // Put a double block immediately behind the green piece.
        int blockIndex = f.index(blocked) - 1;

        f.state.setBoardPathPosition(
                f.piece("Red", 1), PATH, blockIndex);
        f.state.setBoardPathPosition(
                f.piece("Red", 2), PATH, blockIndex);

        int legalBefore = f.index(legal);
        int blockedBefore = f.index(blocked);

        List<GameEvent> events = new ArrayList<>();
        f.state.addObserver(events::add);

        check("Start square prevents backward movement",
                !f.canMove(atStart));

        check("Double block prevents backward movement",
                !f.canMove(blocked));

        check("Legal opponent can move",
                f.canMove(legal));

        check("Home piece is excluded",
                !f.canMove(home));

        check("Finished piece is excluded",
                !f.canMove(finished));

        check("Castle piece is excluded",
                !f.canMove(f.piece("Yellow", 3)));

        check("Legality check preserves position",
                f.index(legal) == legalBefore);

        check("Legality check publishes no events",
                events.isEmpty());

        SurpriseOutcome result = f.execute((player, choices) -> {

            check("Die is rolled before selection",
                    f.rolls == 1);

            check("Only legal opponent is offered",
                    choices.equals(List.of(legal)));

            check("Selection occurs before movement",
                    events.isEmpty());

            return Optional.of(legal);
        });

        check("Legal opponent is moved",
                result.getMovedOpponentPiece() == legal);

        check("Roll 5 moves three steps",
                result.getOpponentMoveOutcome() != null
                && result.getOpponentMoveOutcome()
                        .getActualStepsMoved() == 3
                && f.index(legal)
                        == Math.floorMod(legalBefore - 3, 64));

        check("Blocked opponent stays in place",
                f.index(blocked) == blockedBefore);
    }

    private static void testNoLegalOpponent() {

        Fixture f = new Fixture();

        Piece green = f.piece("Green", 0);
        f.place(green, 0);

        List<GameEvent> events = new ArrayList<>();
        f.state.addObserver(events::add);

        SurpriseOutcome result = f.execute((player, choices) -> {
            throw new AssertionError(
                    "Selection must not open without legal pieces");
        });

        check("No legal move cancels the effect",
                result.getMovedOpponentPiece() == null
                && result.getOpponentMoveOutcome() == null);

        check("Cancelled effect publishes no events",
                events.isEmpty());
    }

    private static void testPartialMovement() {

        Fixture f = new Fixture();

        Piece green = f.piece("Green", 0);
        f.place(green, 4);

        int before = f.index(green);

        f.state.setBoardPathPosition(
                f.piece("Red", 1), PATH, before - 2);
        f.state.setBoardPathPosition(
                f.piece("Red", 2), PATH, before - 2);

        check("Partial movement is legal",
                f.canMove(green));

        SurpriseOutcome result = f.execute((player, choices) -> {

            check("Partially movable piece is offered",
                    choices.equals(List.of(green)));

            return Optional.of(green);
        });

        check("Piece stops before double block",
                result.getOpponentMoveOutcome() != null
                && result.getOpponentMoveOutcome()
                        .getActualStepsMoved() == 1
                && f.index(green) == before - 1);
    }

    private static void testInvalidSelection() {

        Fixture f = new Fixture();

        Piece green = f.piece("Green", 0);
        Piece yellow = f.piece("Yellow", 0);

        f.place(green, 0);
        f.place(yellow, 5);

        // An invalid selection must not bypass the legal choices.
        SurpriseOutcome result = f.execute(
                (player, choices) -> Optional.of(green));

        check("Invalid selection falls back to legal piece",
                result.getMovedOpponentPiece() == yellow);
    }

    private static void check(String name, boolean condition) {

        if (!condition) {
            throw new AssertionError("FAILED: " + name);
        }

        passed++;
        System.out.println("PASS: " + name);
    }

    private static class Fixture {

        final Player red = new Player("Player 1", "Red");
        final Player green = new Player("Player 2", "Green");
        final Player yellow = new Player("Player 3", "Yellow");

        final List<Player> players =
                List.of(red, green, yellow);

        final GameConfiguration config =
                new GameConfiguration(players, "Medium");

        final MediumBoard board = new MediumBoard(config);

        final GameState state =
                new GameState(config, board.getCastles());

        final PieceMovement movement = new PieceMovement();

        final TurnManager turns = new TurnManager(players);

        int rolls = 0;

        Piece piece(String color, int index) {

            return board.getCastles().stream()
                    .filter(c -> color.equals(c.getPlayerColor()))
                    .findFirst().orElseThrow()
                    .getPieces().get(index);
        }

        void place(Piece piece, int offset) {

            int start =
                    movement.findStartSquare(board, piece).getIndex();

            state.setBoardPathPosition(
                    piece, PATH, Math.floorMod(start + offset, 64));
        }

        int index(Piece piece) {
            return state.getPiecePosition(piece).getIndex();
        }

        boolean canMove(Piece piece) {
            return movement.canMoveBackward(piece, 3, board, state);
        }

        SurpriseOutcome execute(
                SurpriseContext.OpponentPieceSelector selector) {

            // A fixed roll makes each test reproducible.
            Die die = new Die(6) {

                @Override
                public int roll() {
                    rolls++;
                    return 5;
                }
            };

            return new MoveOpponentBackStrategy().execute(
                    new SurpriseContext(
                            board, state, movement, turns,
                            red, piece("Red", 0),
                            false, die, selector));
        }
    }
}
