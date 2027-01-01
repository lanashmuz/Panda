package Tests;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.util.List;

import org.junit.Before;
import org.junit.Test;

import Controller.TurnManager;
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

public class HardUltraBoostAndTurnTest {

    private Player red;
    private Player green;
    private GameConfiguration hardConfig;
    private GameBoard hardBoard;
    private GameState hardState;
    private PieceMovement movement;

    @Before
    public void setUp() {
        red = new Player("Alice", "Red");
        green = new Player("Bob", "Green");
        hardConfig = new GameConfiguration(List.of(red, green), "Hard");

        // Self-contained Hard board fixture with PATH_72, PATH_64, PATH_52
        hardBoard = new GameBoard(hardConfig) {
            {
                List<Square> p72 = createRegularPath(BoardPathId.PATH_72);
                p72.set(0, new Square(0, SquareType.START, "Red"));
                p72.set(18, new Square(18, SquareType.START, "Green"));
                p72.set(65, new Square(65, SquareType.ARROW, "Red"));
                p72.set(10, new Square(10, SquareType.SURPRISE, null));
                registerPath(BoardPathId.PATH_72, p72);

                List<Square> p64 = createRegularPath(BoardPathId.PATH_64);
                p64.set(57, new Square(57, SquareType.ARROW, "Red"));
                registerPath(BoardPathId.PATH_64, p64);

                List<Square> p52 = createRegularPath(BoardPathId.PATH_52);
                p52.set(50, new Square(50, SquareType.ARROW, "Red"));
                registerPath(BoardPathId.PATH_52, p52);
            }
        };

        hardState = new GameState(hardConfig, hardBoard.getCastles());
        movement = new PieceMovement();
    }

    private Piece redPiece(int idx) {
        return hardBoard.getCastles().get(0).getPieces().get(idx);
    }

    @Test
    public void testUltraBoostFormulaBoundaries() {
        assertEquals(0, movement.calculateUltraBoostSteps(1, 1));
        assertEquals(0, movement.calculateUltraBoostSteps(6, 1));
        assertEquals(25, movement.calculateUltraBoostSteps(5, 6));
        assertEquals(30, movement.calculateUltraBoostSteps(6, 6));
    }

    @Test(expected = IllegalArgumentException.class)
    public void testUltraBoostRejectsOutOfRangeDie() {
        movement.calculateUltraBoostSteps(4, 7);
    }

    @Test
    public void testHardCastleExitOnSixWithZeroMultiplier() {
        Piece p = redPiece(0);
        hardState.setPendingUltraBoostResults(6, 1); // 6 * (1 - 1) = 0 shared steps, but Steps == 6
        assertTrue(movement.canMove(p, red, hardBoard, hardState));
        assertTrue(movement.movePiece(p, red, hardBoard, hardState));
        assertEquals(PieceZone.BOARD_PATH, hardState.getPiecePosition(p).getZone());
        assertEquals(BoardPathId.PATH_72, hardState.getPiecePosition(p).getPath());
        assertEquals(0, hardState.getPiecePosition(p).getIndex());
    }

    @Test
    public void testHardCastleExitBlockedWithoutSix() {
        Piece p = redPiece(0);
        hardState.setPendingUltraBoostResults(5, 6); // 25 steps, but Steps != 6
        assertFalse(movement.canMove(p, red, hardBoard, hardState));
    }

    @Test
    public void testZeroMultiplierOnBoardDoesNotMoveOrRetriggerSquare() {
        Piece p = redPiece(0);
        hardState.setBoardPathPosition(p, BoardPathId.PATH_72, 10); // SURPRISE square
        hardState.setPendingUltraBoostResults(4, 1); // 4 * 0 = 0
        assertFalse(movement.canMove(p, red, hardBoard, hardState));
        PieceMovement.MoveOutcome outcome = movement.movePieceWithOutcome(p, red, hardBoard, hardState);
        assertFalse(outcome.isMoved());
        assertNull(outcome.getLandedSquare());
    }

    @Test
    public void testHardSharedPathFullMultiplierMovement() {
        Piece p = redPiece(0);
        hardState.setBoardPathPosition(p, BoardPathId.PATH_72, 1);
        hardState.setPendingUltraBoostResults(4, 5); // 4 * 4 = 16 steps
        assertTrue(movement.movePiece(p, red, hardBoard, hardState));
        assertEquals(17, hardState.getPiecePosition(p).getIndex());
    }

    @Test
    public void testHomePathIgnoresUltraBoostMultiplier() {
        Piece p = redPiece(0);
        hardState.setHomePathPosition(p, 1);
        hardState.setPendingUltraBoostResults(3, 6); // Would be 15 if multiplied, must move 3
        assertTrue(movement.movePiece(p, red, hardBoard, hardState));
        assertEquals(PieceZone.HOME_PATH, hardState.getPiecePosition(p).getZone());
        assertEquals(4, hardState.getPiecePosition(p).getIndex());
    }

    @Test
    public void testHomePathExactFinishWithUltraBoostPending() {
        Piece p = redPiece(0);
        hardState.setHomePathPosition(p, 3);
        hardState.setPendingUltraBoostResults(2, 1); // Multiplier is 0, Steps is 2 -> reaches finish (index 5)
        assertTrue(movement.movePiece(p, red, hardBoard, hardState));
        assertEquals(PieceZone.FINISHED, hardState.getPiecePosition(p).getZone());
    }

    @Test
    public void testThreeConsecutiveSixesInHardCancelsTurn() {
        TurnManager tm = new TurnManager(List.of(red, green));
        assertTrue(tm.processDiceRoll(6));
        tm.finalizeTurn(6);
        assertEquals(red, tm.getActivePlayer());

        assertTrue(tm.processDiceRoll(6));
        tm.finalizeTurn(6);
        assertEquals(red, tm.getActivePlayer());

        assertFalse(tm.processDiceRoll(6));
        assertEquals(green, tm.getActivePlayer());
        assertEquals(0, tm.getConsecutiveSixes());
    }

    @Test
    public void testSpecialUltraBoostTurnDoesNotAffectRegularSixCounter() {
        TurnManager tm = new TurnManager(List.of(red, green));
        assertTrue(tm.processDiceRoll(6)); // 1st regular 6
        tm.grantSpecialUltraBoostTurn(red);
        tm.finalizeTurn(6);

        assertTrue(tm.isSpecialUltraBoostTurnActive());
        assertTrue(tm.processDiceRoll(6)); // Special 6
        tm.finalizeTurn(6);

        assertFalse(tm.isSpecialUltraBoostTurnActive());
        assertEquals(1, tm.getConsecutiveSixes());
    }

    @Test
    public void testNoLegalMoveOnSixStillGrantsExtraRoll() {
        TurnManager tm = new TurnManager(List.of(red, green));
        assertTrue(tm.processDiceRoll(6));
        tm.finalizeTurn(6);
        assertEquals(red, tm.getActivePlayer());
        assertTrue(tm.canRollDice(red));
    }

    @Test
    public void testNoLegalMoveOnNonSixPassesTurn() {
        TurnManager tm = new TurnManager(List.of(red, green));
        assertTrue(tm.processDiceRoll(4));
        tm.finalizeTurn(4);
        assertEquals(green, tm.getActivePlayer());
    }
}