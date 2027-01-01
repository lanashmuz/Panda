package View;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.awt.Component;
import java.awt.Container;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import javax.swing.JButton;
import javax.swing.SwingUtilities;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import Model.BoardCreator;
import Model.GameBoard;
import Model.GameConfiguration;
import Model.GameState;
import Model.GameState.BoardPathId;
import Model.Piece;
import Model.Player;

/** Presentation-only accessibility checks; leave gameplay rules unchanged. */
public class ReducedMotionTest {
    private AccessibilitySettings previous;
    private boolean previousMute;

    @Before public void rememberPreferences() {
        previous = AccessibilitySettings.load();
        previousMute = GameSoundEffects.isMuted();
        GameSoundEffects.setMuted(true);
    }

    @After public void restorePreferences() throws Exception {
        try {
            if (previous != null) previous.save();
        } finally {
            GameSoundEffects.setMuted(previousMute);
        }
    }

    private void setReducedMotion(boolean enabled) throws Exception {
        new AccessibilitySettings(previous.isColorblindFriendly(), previous.isHighContrast(),
                enabled, previous.getTextSize()).save();
    }

    @Test public void preferenceAppliesAndRestoresWithoutChangingOtherOptions() throws Exception {
        for (boolean enabled : new boolean[] {true, false}) {
            setReducedMotion(enabled);
            AccessibilitySettings loaded = AccessibilitySettings.load();
            assertEquals(enabled, AccessibilitySettings.isReducedMotionEnabled());
            assertEquals(enabled, loaded.isReducedMotion());
            assertEquals(previous.isColorblindFriendly(), loaded.isColorblindFriendly());
            assertEquals(previous.isHighContrast(), loaded.isHighContrast());
            assertEquals(previous.getTextSize(), loaded.getTextSize());
        }
    }

    @Test public void easyMediumAndHardRollsCompleteExactlyOnceWithoutAnimation() throws Exception {
        setReducedMotion(true);
        SwingUtilities.invokeAndWait(() -> {
            DicePanel panel = new DicePanel(null, false);
            AtomicInteger completions = new AtomicInteger();
            panel.animateRoll(6, null, false, completions::incrementAndGet);
            assertFalse(panel.isRollAnimating());
            assertEquals(1, completions.get());
            panel.animateRoll(5, 3, false, completions::incrementAndGet);
            assertFalse(panel.isRollAnimating());
            assertEquals(2, completions.get());
            panel.animateRoll(4, 6, true, completions::incrementAndGet);
            assertFalse(panel.isRollAnimating());
            assertEquals(3, completions.get());
        });
    }

    @Test public void enablingReducedMotionDuringARollCompletesItOnce() throws Exception {
        setReducedMotion(false);
        CountDownLatch completed = new CountDownLatch(1);
        AtomicInteger completions = new AtomicInteger();
        DicePanel[] panel = new DicePanel[1];
        SwingUtilities.invokeAndWait(() -> {
            panel[0] = new DicePanel(null);
            panel[0].animateRoll(4, null, false, () -> {
                completions.incrementAndGet();
                completed.countDown();
            });
            assertTrue(panel[0].isRollAnimating());
        });
        setReducedMotion(true);
        assertTrue(completed.await(3, TimeUnit.SECONDS));
        SwingUtilities.invokeAndWait(() -> {
            assertFalse(panel[0].isRollAnimating());
            assertEquals(1, completions.get());
        });
    }

    @Test public void boardUsesFinalModelPositionAndCompletesOnce() throws Exception {
        setReducedMotion(true);
        SwingUtilities.invokeAndWait(() -> {
            var config = new GameConfiguration(List.of(
                    new Player("Red player", "Red"), new Player("Blue player", "Blue")), "Medium");
            GameBoard board = BoardCreator.forDifficulty("Medium").createBoard(config);
            GameState state = new GameState(config, board.getCastles());
            Piece piece = state.getPieces().stream()
                    .filter(p -> p.getPlayerColor().equals("Red")).findFirst().orElseThrow();
            state.setBoardPathPosition(piece, BoardPathId.PATH_64, 4);
            BoardPanel panel = new BoardPanel(board);
            panel.setGameState(state);
            var before = panel.capturePiecePositions();
            state.setBoardPathPosition(piece, BoardPathId.PATH_64, 5);
            var destination = panel.capturePiecePositions().get(piece);
            AtomicInteger completions = new AtomicInteger();
            panel.animateMovement(piece, List.of(destination), before, completions::incrementAndGet);
            assertFalse(panel.isAnimating());
            assertEquals(1, completions.get());
            assertEquals(destination, panel.capturePiecePositions().get(piece));
            assertEquals(5, state.getPiecePosition(piece).getIndex());
        });
    }

    @Test public void guideDiceAndTrackShowTheFinalResultImmediately() throws Exception {
        setReducedMotion(true);
        SwingUtilities.invokeAndWait(() -> {
            var demo = new HowToPlayDialog.DicePractice();
            for (var level : HowToPlayDialog.Level.values()) {
                demo.level.setSelectedItem(level);
                int boost = level == HowToPlayDialog.Level.EASY ? 0 : level.multiplierFaces;
                var result = HowToPlayDialog.exampleRoll(level, 5, boost);
                demo.startRoll(result);
                assertFalse(demo.isRolling());
                assertFalse(demo.track.isRunning());
                assertEquals(5, demo.dice.stepsFace());
                assertEquals(boost, demo.dice.boostFace());
                assertEquals(result.sharedSteps(), demo.track.position(), .001);
                assertTrue(demo.roll.isEnabled());
            }
        });
    }

    @Test public void guideStillShowsCaptureSafeSquareAndBlockedOutcomes() throws Exception {
        setReducedMotion(true);
        SwingUtilities.invokeAndWait(() -> {
            var practice = new HowToPlayDialog.SquarePractice();
            for (var scenario : HowToPlayDialog.Scenario.values()) {
                practice.scenarios.setSelectedItem(scenario);
                practice.startScenario();
                assertFalse(practice.isRunning());
                assertEquals(scenario == HowToPlayDialog.Scenario.BLOCK ? 0.0 : 3.0,
                        practice.bluePosition(), .001);
                assertEquals(scenario == HowToPlayDialog.Scenario.CAPTURE ? 1.0 : 0.0,
                        practice.capturePosition(), .001);
                assertTrue(practice.tryMove.isEnabled());
            }
        });
    }

    @Test public void podiumRevealsAllRanksWithoutConfetti() throws Exception {
        setReducedMotion(true);
        SwingUtilities.invokeAndWait(() -> {
            var panel = (GameResultsDialog.ResultsPanel) GameResultsDialog.createContent(
                    List.of(new Player("A", "Red"), new Player("B", "Blue")),
                    "Easy", "00:01:00", true, () -> {}, () -> {});
            panel.startAnimation();
            assertTrue(panel.isRevealed(0));
            assertTrue(panel.isRevealed(1));
            assertFalse(panel.isCelebrating());
            assertTrue(findButton(panel, "View Final Board").isVisible());
            assertTrue(findButton(panel, "Back to Game Setup").isVisible());
            panel.stopAnimation();
        });
    }

    @Test public void surpriseStillRequiresAChoiceAndRevealsImmediately() throws Exception {
        setReducedMotion(true);
        SwingUtilities.invokeAndWait(() -> {
            AtomicInteger revealed = new AtomicInteger(), continued = new AtomicInteger();
            var panel = new SurpriseDialog.RevealPanel("Surprise!", "Practice",
                    continued::incrementAndGet, revealed::incrementAndGet);
            assertFalse(panel.isRevealed());
            assertFalse(findButton(panel, "Continue Game").isVisible());
            findButton(panel, "Open blue surprise gift").doClick(0);
            assertTrue(panel.isRevealed());
            assertEquals(1, revealed.get());
            assertTrue(findButton(panel, "Continue Game").isVisible());
            findButton(panel, "Continue Game").doClick(0);
            assertEquals(1, continued.get());
            panel.stopAnimation();
        });
    }

    private static JButton findButton(Container root, String name) {
        for (Component child : root.getComponents()) {
            if (child instanceof JButton button && (name.equals(button.getText())
                    || name.equals(button.getAccessibleContext().getAccessibleName()))) return button;
            if (child instanceof Container nested) {
                JButton found = findButton(nested, name);
                if (found != null) return found;
            }
        }
        return null;
    }
}
