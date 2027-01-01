package Tests;

import java.util.List;

import javax.swing.JButton;
import javax.swing.JTextPane;

import Model.BoardCreator;
import Model.GameBoard;
import Model.GameConfiguration;
import Model.GameState;
import Model.Player;
import View.BoardPanel;
import View.DicePanel;
import View.EnvironmentSelector;
import View.GameEnvironment;
import View.GameFrame;
import View.GameSidebarPanel;
import View.SurpriseDialog;

/** Checks real modal dialogs and retained board environment without a full game. */
public final class EnvironmentDialogIntegrationTest {
    public static void main(String[] args) {
        DoubleTroubleIntegrationTest.runOnEdt(() -> {
            List<Player> players = List.of(new Player("Red Panda", "Red"),
                    new Player("Green Panda", "Green"));
            GameConfiguration config = new GameConfiguration(players, "Hard");
            GameBoard board = BoardCreator.forDifficulty("Hard").createBoard(config);
            GameState state = new GameState(config, board.getCastles());
            BoardPanel boardPanel = new BoardPanel(board);
            boardPanel.setGameState(state);
            DicePanel dice = new DicePanel(null, true);
            dice.setRollEnabled(false);
            GameSidebarPanel sidebar = new GameSidebarPanel(players, dice);
            GameFrame frame = new GameFrame(boardPanel, sidebar);
            frame.setDifficulty("Hard");

            try {
                frame.setVisible(true);
                EnvironmentSelector selector = (EnvironmentSelector)
                        DoubleTroubleIntegrationTest.find(frame, c ->
                                c instanceof EnvironmentSelector
                                && "game.environment".equals(c.getName()));
                DoubleTroubleIntegrationTest.check(selector != null,
                        "Gameplay environment selector is missing");
                var environmentField = BoardPanel.class.getDeclaredField("environment");
                environmentField.setAccessible(true);

                for (GameEnvironment environment : GameEnvironment.values()) {
                    selector.setSelectedItem(environment);
                    verifyEnvironment(frame, selector, environment,
                            environmentField.get(boardPanel));

                    DoubleTroubleIntegrationTest.exerciseQuestion(frame, "Medium", 2, 0);
                    verifyEnvironment(frame, selector, environment,
                            environmentField.get(boardPanel));

                    exerciseSurprise(frame);
                    verifyEnvironment(frame, selector, environment,
                            environmentField.get(boardPanel));
                    System.out.println("PASS: " + environment
                            + " / risk, question, surprise, environment retained");
                }
            } finally {
                frame.dispose();
            }
            System.out.println("PASS: All environments and dialogs");
            return null;
        });
    }

    private static void verifyEnvironment(GameFrame frame, EnvironmentSelector selector,
            GameEnvironment expected, Object boardEnvironment) {
        DoubleTroubleIntegrationTest.check(frame.isShowing()
                && selector.getSelectedItem() == expected
                && boardEnvironment == expected, "Environment or game window changed: " + expected);
    }

    private static void exerciseSurprise(GameFrame frame) throws Exception {
        boolean[] picked = {false};
        boolean[] continued = {false};
        DoubleTroubleIntegrationTest.driveDialogs(frame, () -> {
            SurpriseDialog.showMessage(frame, "Surprise! Move Back 3 Steps",
                    "Your panda will move back up to 3 steps.");
            return null;
        }, dialog -> {
            DoubleTroubleIntegrationTest.check(dialog instanceof SurpriseDialog
                    && dialog.isModal(), "Incorrect surprise window");
            if (!picked[0]) {
                JButton gift = (JButton) DoubleTroubleIntegrationTest.find(dialog,
                        c -> c instanceof JButton b && b.isShowing() && b.isEnabled()
                                && "Open blue surprise gift".equals(b.getToolTipText()));
                if (gift != null) {
                    picked[0] = true;
                    gift.doClick(0);
                }
            } else {
                JButton next = (JButton) DoubleTroubleIntegrationTest.find(dialog,
                        c -> c instanceof JButton b && b.isShowing() && b.isEnabled()
                                && "Continue Game".equals(b.getText()));
                if (next != null) {
                    DoubleTroubleIntegrationTest.check(
                            DoubleTroubleIntegrationTest.find(dialog, c ->
                                    c instanceof JTextPane text && text.isShowing()
                                    && text.getText().contains("Move Back 3 Steps")) != null,
                            "Surprise details were not revealed");
                    continued[0] = true;
                    next.doClick(0);
                }
            }
        });
        DoubleTroubleIntegrationTest.check(picked[0] && continued[0],
                "Gift was not opened or surprise did not return to game");
    }
}
