package Tests;

import static Model.GameState.BoardPathId.PATH_52;
import static Model.GameState.BoardPathId.PATH_64;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;

import Controller.GameController;
import Model.BoostDie;
import Model.GameBoard;
import Model.GameConfiguration;
import Model.GameState;
import Model.LoseNextTurnStrategy;
import Model.MediumBoard;
import Model.MoveBackwardThreeStrategy;
import Model.MoveOpponentBackStrategy;
import Model.MoveToFinishStrategy;
import Model.Piece;
import Model.PieceMovement;
import Model.Player;
import Model.ReturnToCastleStrategy;
import Model.SpecialUltraBoostTurnStrategy;
import Model.Square;
import Model.SquareType;
import Model.StepsDie;
import Model.SurpriseManager;
import Model.SurpriseStrategy;
import View.BoardPanel;
import View.DicePanel;
import View.GameFrame;
import View.GameSetupFrame;
import View.GameSidebarPanel;

/**
 * Manual visual test for all six surprise effects.
 * Uses the real game controller, board and animations.
 */
public class SurpriseVisualTest {

    // Create a predictable Medium board with one surprise square.
    static class TestBoard extends GameBoard {

        TestBoard(GameConfiguration config) {
            super(config);

            MediumBoard source = new MediumBoard(config);

            for (var path : List.of(PATH_52, PATH_64)) {

                List<Square> squares = createRegularPath(path);

                // Preserve the original starts and arrows.
                for (Square square : source.getPath(path)) {

                    if (square.getType() == SquareType.START ||
                            square.getType() == SquareType.ARROW) {

                        squares.set(square.getIndex(), square);
                    }
                }

                // Place a surprise at a fixed position.
                if (path == PATH_64) {

                    squares.set(6,
                            new Square(6, SquareType.SURPRISE, null));
                }

                registerPath(path, squares);
            }
        }
    }

    public static void main(String[] args) {

        SwingUtilities.invokeLater(() -> {

            try {
                runTest();

            } catch (Exception e) {

                e.printStackTrace();

                JOptionPane.showMessageDialog(
                        null, e.toString());
            }
        });
    }

    static void runTest() throws Exception {

        // Available surprise strategies.
        List<SurpriseStrategy> effects = List.of(
                new MoveBackwardThreeStrategy(),
                new MoveOpponentBackStrategy(),
                new MoveToFinishStrategy(),
                new ReturnToCastleStrategy(),
                new LoseNextTurnStrategy(),
                new SpecialUltraBoostTurnStrategy()
        );

        String[] names = effects.stream()
                .map(SurpriseStrategy::getName)
                .toArray(String[]::new);

        // Let the tester choose the surprise.
        Object choice = JOptionPane.showInputDialog(
                null,
                "Select a surprise",
                "Surprise test",
                JOptionPane.PLAIN_MESSAGE,
                null,
                names,
                names[0]);

        if (choice == null) return;

        SurpriseStrategy selected =
                effects.get(List.of(names).indexOf(choice));

        // Create players and game configuration.
        Player red = new Player("Red", "Red");

        List<Player> players = List.of(
                red,
                new Player("Green", "Green"));

        GameConfiguration config =
                new GameConfiguration(players, "Medium");

        GameBoard board = new TestBoard(config);

        GameState state =
                new GameState(config, board.getCastles());

        // Place the red panda three steps before the surprise.
        Piece panda = board.getCastles()
                .get(0).getPieces().get(0);

        Piece opponent = board.getCastles()
                .get(1).getPieces().get(0);

        state.setBoardPathPosition(panda, PATH_64, 3);
        state.setBoardPathPosition(opponent, PATH_64, 21);

        // Create the real controller and game components.
        GameSetupFrame setup = new GameSetupFrame();

        GameController controller =
                new GameController(setup, d -> List.of());

        setup.dispose();

        BoardPanel panel = new BoardPanel(board);

        panel.setGameState(state);
        state.addObserver(panel);

        DicePanel dice = new DicePanel(controller, true);

        GameSidebarPanel sidebar =
                new GameSidebarPanel(players, dice);

        GameFrame frame = new GameFrame(panel, sidebar);

        frame.setDifficulty("Medium");
        frame.setOnBackToMainMenu(frame::dispose);

        // Inject the test configuration.
        set(controller, "board", board);
        set(controller, "gameState", state);
        set(controller, "pieceMovement", new PieceMovement());
        set(controller, "dicePanel", dice);
        set(controller, "sidebarPanel", sidebar);
        set(controller, "gameFrame", frame);

        // Fix the dice results to guarantee three steps.
        set(controller, "stepsDie", new StepsDie() {

            @Override
            public int roll() {
                return 3;
            }
        });

        set(controller, "boostDie", new BoostDie() {

            @Override
            public int roll() {
                return 2;
            }
        });

        // Force the selected surprise.
        set(controller, "surpriseManager", new SurpriseManager() {

            @Override
            public SurpriseStrategy selectStrategy() {
                return selected;
            }
        });

        // Access the real movement method.
        Method move = GameController.class.getDeclaredMethod(
                "attemptPieceMove",
                Piece.class,
                BoardPanel.class);

        move.setAccessible(true);

        // Initialize and display the game.
        controller.initializeGame(players);

        frame.setVisible(true);

        // Automatically roll the dice.
        controller.attemptDiceRoll(red);

        sidebar.updateStatus(
                "Click the red panda on the outer path.");

        // Allow the tester to initiate the movement.
        panel.setOnPieceSelected(piece -> {

            if (piece != panda ||
                    state.getPendingDiceResult() == null) {

                return;
            }

            try {

                move.invoke(controller, panda, panel);

            } catch (ReflectiveOperationException e) {

                throw new IllegalStateException(e);
            }
        });
    }

    // Inject private controller fields for testing purposes.
    static void set(
            GameController controller,
            String name,
            Object value)
            throws ReflectiveOperationException {

        Field field =
                GameController.class.getDeclaredField(name);

        field.setAccessible(true);
        field.set(controller, value);
    }
}