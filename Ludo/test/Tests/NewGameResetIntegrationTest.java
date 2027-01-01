package Tests;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.Arrays;

import javax.swing.JButton;

import Controller.GameController;
import Controller.TurnManager;
import Model.GameConfiguration;
import Model.GameState;
import Model.GameTimer;
import Model.Player;
import View.DicePanel;
import View.GameFrame;
import View.GameSetupFrame;

/** Reuses the real controller for Hard -> Easy -> Medium -> Hard in isolation. */
public final class NewGameResetIntegrationTest {
    public static void main(String[] args) throws Exception {
        if (args.length == 1 && "--child".equals(args[0])) {
            DoubleTroubleIntegrationTest.runOnEdt(() -> {
                exerciseReset();
                return null;
            });
            return;
        }

        // Use an isolated working directory so even a failed test cannot touch real history.
        Path temp = Files.createTempDirectory("panda-new-game-check-");
        Path java = Path.of(System.getProperty("java.home"), "bin",
                System.getProperty("os.name").startsWith("Windows") ? "java.exe" : "java");
        String classpath = Arrays.stream(System.getProperty("java.class.path")
                .split(Pattern.quote(File.pathSeparator)))
                .map(entry -> Path.of(entry).toAbsolutePath().normalize().toString())
                .collect(Collectors.joining(File.pathSeparator));
        Process child = null;
        try {
            child = new ProcessBuilder(java.toString(), "-cp", classpath,
                    NewGameResetIntegrationTest.class.getName(), "--child")
                    .directory(temp.toFile()).inheritIO().start();
            if (!child.waitFor(140, TimeUnit.SECONDS)) {
                child.destroyForcibly();
                child.waitFor();
                throw new AssertionError("New game reset test timed out");
            }
            DoubleTroubleIntegrationTest.check(child.exitValue() == 0,
                    "New game reset test failed in child JVM");
        } finally {
            if (child != null && child.isAlive()) {
                child.destroyForcibly();
                child.waitFor();
            }
            try (var paths = Files.walk(temp)) {
                for (Path path : paths.sorted(Comparator.reverseOrder()).toList()) {
                    Files.deleteIfExists(path);
                }
            }
        }
    }

    private static void exerciseReset() throws Exception {
        Path history = GameController.resolveHistoryPath();
        DoubleTroubleIntegrationTest.check(!Files.exists(history), "Expected isolated history");
        GameSetupFrame setup = new GameSetupFrame();
        GameController controller = new GameController(setup, difficulty -> List.of());
        GameState previousState = null;
        TurnManager previousTurns = null;
        GameTimer previousClock = null;
        GameFrame previousFrame = null;
        DicePanel previousDice = null;
        String[] modes = {"Hard", "Easy", "Medium", "Hard"};
        try {
            for (int i = 0; i < modes.length; i++) {
                String mode = modes[i];
                int playerCount = 2 + i % 3;
                String[] colors = {"Red", "Green", "Yellow", "Blue"};
                java.util.ArrayList<Player> players = new java.util.ArrayList<>();
                for (int j = 0; j < playerCount; j++) {
                    players.add(new Player("Game " + i + " Player " + j, colors[j]));
                }
                var start = GameController.class.getDeclaredMethod("startGame",
                        GameConfiguration.class);
                start.setAccessible(true);
                start.invoke(controller, new GameConfiguration(players, mode));

                GameFrame frame = (GameFrame) field(controller, "gameFrame");
                GameState state = (GameState) field(controller, "gameState");
                TurnManager turns = controller.getTurnManager();
                GameTimer clock = (GameTimer) field(controller, "gameTimer");
                DicePanel dice = (DicePanel) field(controller, "dicePanel");

                check(frame.isShowing() && frame != previousFrame, "Stale game frame");
                check(state != previousState && turns != previousTurns
                        && clock != previousClock && dice != previousDice, "Old game objects reused");
                check(previousClock == null || !previousClock.isRunning(), "Old clock still running");
                check(state.getConfiguration().getDifficulty().equals(mode)
                        && state.getPieces().size() == playerCount * 4, "Wrong new board/players");
                check(state.getPieces().stream().allMatch(state::isInCastle)
                        && state.getFinishedRanking().isEmpty(), "Old positions or ranking retained");
                check(state.getPendingDiceResult() == null && state.getPendingBoostResult() == null
                        && !state.isPendingUltraBoost(), "Pending dice leaked into new game");
                check(turns.getActivePlayer() == players.get(0)
                        && turns.canRollDice(players.get(0)) && turns.getConsecutiveSixes() == 0
                        && !turns.isSpecialUltraBoostTurnActive()
                        && !turns.isSpecialUltraBoostTurnPending(), "Old turn state retained");
                for (Player player : players) {
                    check(!player.hasFinishedGame() && turns.getPendingSkippedTurns(player) == 0,
                            "Old player state retained");
                }
                JButton roll = (JButton) field(dice, "rollButton");
                check(roll.isEnabled() && !dice.isRollAnimating()
                        && clock.isRunning(),
                        "New game input/timer did not reset");
                check(!(Boolean) field(controller, "gameEnded")
                        && !(Boolean) field(controller, "movementInProgress"), "Old game locks retained");
                Object questionController = field(controller, "questionController");
                check(mode.equals("Easy") ? questionController == null : questionController != null,
                        "Question controller did not reset with difficulty");
                System.out.println("PASS: fresh " + mode + " game / " + playerCount + " players");

                // Deliberately dirty the real model before leaving, without relying on random rolls.
                state.markPieceFinished(state.getPieces().get(0));
                turns.passTurn();
                check(turns.processDiceRoll(6), "Could not set up a pending roll");
                if (mode.equals("Hard")) {
                    state.setPendingUltraBoostResults(6, 4);
                    turns.grantSpecialUltraBoostTurn();
                    check(state.isPendingUltraBoost() && turns.isSpecialUltraBoostTurnPending(),
                            "Could not set up dirty Ultra Boost state");
                } else if (mode.equals("Medium")) {
                    state.setPendingDiceResults(6, 2);
                } else {
                    state.setPendingDiceResult(6);
                }
                turns.applyLoseNextTurn(players.get(0), false);
                check(state.getPendingDiceResult() == 6 && turns.getConsecutiveSixes() == 1
                        && turns.getPendingSkippedTurns(players.get(0)) == 1,
                        "Dirty-state precondition failed");

                JButton back = (JButton) DoubleTroubleIntegrationTest.find(frame,
                        c -> c instanceof JButton b && b.getText() != null && b.getText().contains("Back to Game Setup"));
                check(back != null, "Back to Game Setup button missing");
                boolean[] confirmed = {false};
                DoubleTroubleIntegrationTest.driveDialogs(frame, () -> {
                    back.doClick(0);
                    return null;
                }, dialog -> {
                    JButton leave = (JButton) DoubleTroubleIntegrationTest.find(dialog,
                            c -> c instanceof JButton b && "Leave Game".equals(b.getText()));
                    check(leave != null && leave.isShowing() && leave.isEnabled(),
                            "Leave confirmation button not available");
                    confirmed[0] = true;
                    leave.doClick(0);
                });
                check(confirmed[0] && !frame.isDisplayable() && !clock.isRunning()
                        && setup.isVisible(), "Old game did not close cleanly");
                check(!Files.exists(history), "Leaving an unfinished game wrote history");

                previousState = state;
                previousTurns = turns;
                previousClock = clock;
                previousFrame = frame;
                previousDice = dice;
            }
            System.out.println("PASS: all game resets; no unfinished game history written");
        } finally {
            setup.dispose();
        }
    }

    private static Object field(Object target, String name) throws Exception {
        var field = target.getClass().getDeclaredField(name);
        field.setAccessible(true);
        return field.get(target);
    }

    private static void check(boolean condition, String message) {
        DoubleTroubleIntegrationTest.check(condition, message);
    }
}
