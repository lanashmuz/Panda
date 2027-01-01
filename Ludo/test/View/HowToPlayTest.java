package View;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertTrue;

import java.awt.Component;
import java.awt.Container;
import java.awt.Rectangle;
import java.util.Arrays;
import java.util.concurrent.atomic.AtomicInteger;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import Model.SurpriseManager;

public class HowToPlayTest {
    private AccessibilitySettings previous;

    @Before public void useAnimatedMode() throws Exception {
        previous = AccessibilitySettings.load();
        new AccessibilitySettings(previous.isColorblindFriendly(), previous.isHighContrast(),
                false, previous.getTextSize()).save();
    }

    @After public void restorePreferences() throws Exception {
        if (previous != null) previous.save();
    }

    private static <T extends Component> T find(Container root, Class<T> type) {
        for (Component c : root.getComponents()) {
            if (type.isInstance(c)) return type.cast(c);
            if (c instanceof Container nested) {
                T found = find(nested, type);
                if (found != null) return found;
            }
        }
        return null;
    }

    private static JButton button(Container root, String caption) {
        for (Component c : root.getComponents()) {
            if (c instanceof JButton b && caption.equals(b.getText())) return b;
            if (c instanceof Container nested) {
                JButton found = button(nested, caption);
                if (found != null) return found;
            }
        }
        return null;
    }

    @Test public void mainMenuGuideOpensOnlyGuideCallback() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            AtomicInteger guide = new AtomicInteger(), other = new AtomicInteger();
            var menu = new StartScreenFrame.StartMenuPanel(null, other::incrementAndGet,
                    other::incrementAndGet, other::incrementAndGet,
                    guide::incrementAndGet, other::incrementAndGet);
            JButton guideButton = button(menu, "HOW TO PLAY");
            assertNotNull(guideButton);
            guideButton.doClick();
            assertEquals(1, guide.get());
            assertEquals(0, other.get());
        });
    }

    @Test public void allEightTopicsAreReachableInOrderAndBackwards() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            var panel = new HowToPlayDialog.GuidePanel(() -> {});
            var topics = HowToPlayDialog.Topic.values();
            assertEquals(8, topics.length);
            assertFalse(panel.previousButton().isEnabled());
            for (int i = 0; i < topics.length; i++) {
                assertEquals(topics[i], panel.activeTopic());
                assertTrue(panel.topicButton(topics[i]).isSelected());
                if (i < topics.length - 1) panel.nextButton().doClick();
            }
            assertFalse(panel.nextButton().isEnabled());
            for (int i = topics.length - 1; i > 0; i--) {
                panel.previousButton().doClick();
                assertEquals(topics[i - 1], panel.activeTopic());
            }
        });
    }

    @Test public void directNavigationAndReturnToMenuWork() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            AtomicInteger closed = new AtomicInteger();
            var panel = new HowToPlayDialog.GuidePanel(closed::incrementAndGet);
            panel.topicButton(HowToPlayDialog.Topic.QUESTIONS).doClick();
            assertEquals(HowToPlayDialog.Topic.QUESTIONS, panel.activeTopic());
            assertNotNull(find(panel, HowToPlayDialog.QuestionPractice.class));
            button(panel, "Back to main menu").doClick();
            assertEquals(1, closed.get());
        });
    }

    @Test public void environmentGalleryShowsEveryRealEnvironment() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            JPanel gallery = HowToPlayDialog.environmentGallery();
            assertEquals(GameEnvironment.values().length, gallery.getComponentCount());
            for (int i = 0; i < GameEnvironment.values().length; i++) {
                JPanel tile = (JPanel) gallery.getComponent(i);
                JLabel label = find(tile, JLabel.class);
                assertNotNull(label);
                assertEquals(GameEnvironment.values()[i].toString(), label.getText());
            }
        });
    }

    @Test public void practiceSelectorsRemainUsableAtMaximumTextSizeAndHighContrast() throws Exception {
        new AccessibilitySettings(true, true, false, AccessibilitySettings.TextSize.EXTRA_LARGE).save();
        SwingUtilities.invokeAndWait(() -> {
            var panel = new HowToPlayDialog.GuidePanel(() -> {});
            panel.setSize(1080, 680);
            panel.showTopic(HowToPlayDialog.Topic.MOVEMENT);
            var dice = find(panel, HowToPlayDialog.DicePractice.class);
            assertNotNull(dice);
            assertEquals(3, dice.level.getItemCount());
            dice.level.setSelectedItem(HowToPlayDialog.Level.HARD);
            assertEquals(2, dice.dice.diceCount());
            var renderer = dice.level.getRenderer();
            Component cell = renderer.getListCellRendererComponent(
                    new JList<HowToPlayDialog.Level>(), HowToPlayDialog.Level.HARD, 2, true, false);
            assertEquals(java.awt.Color.BLACK, cell.getForeground());
            assertEquals(java.awt.Color.YELLOW, cell.getBackground());
            panel.showTopic(HowToPlayDialog.Topic.SQUARES);
            var squares = find(panel, HowToPlayDialog.SquarePractice.class);
            assertNotNull(squares);
            squares.scenarios.setSelectedItem(HowToPlayDialog.Scenario.BLOCK);
            squares.tryMove.doClick();
            assertEquals(HowToPlayDialog.scenarioOutcome(HowToPlayDialog.Scenario.BLOCK), squares.feedback.getText());
        });
    }

    @Test public void movementExamplesMatchAllThreeDiceFormulas() {
        for (var level : HowToPlayDialog.Level.values()) {
            for (int steps = 1; steps <= 6; steps++) {
                for (int boost = 1; boost <= Math.max(1, level.multiplierFaces); boost++) {
                    var roll = HowToPlayDialog.exampleRoll(level, steps, boost);
                    assertEquals(level == HowToPlayDialog.Level.EASY ? steps : steps * (boost - 1),
                            roll.sharedSteps());
                    assertEquals(steps == 6, roll.castleExitAvailable());
                }
            }
        }
    }

    @Test public void leavingDicePageStopsAnimationAndReopeningResetsIt() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            var panel = new HowToPlayDialog.GuidePanel(() -> {});
            panel.showTopic(HowToPlayDialog.Topic.MOVEMENT);
            var track = find(panel, HowToPlayDialog.DiceTrack.class);
            assertNotNull(track);
            track.animate(30);
            assertEquals(30, track.target());
            assertTrue(track.isRunning());
            panel.showTopic(HowToPlayDialog.Topic.SQUARES);
            assertFalse(track.isRunning());
            panel.showTopic(HowToPlayDialog.Topic.MOVEMENT);
            var newTrack = find(panel, HowToPlayDialog.DiceTrack.class);
            assertNotSame(track, newTrack);
            assertEquals(0, newTrack.target());
            newTrack.animate(0);
            assertFalse(newTrack.isRunning());
        });
    }

    @Test public void diceAreRevealedBeforePandaMovesAndUseCorrectFaces() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            var demo = new HowToPlayDialog.DicePractice();
            for (var level : HowToPlayDialog.Level.values()) {
                demo.level.setSelectedItem(level);
                assertEquals(level == HowToPlayDialog.Level.EASY ? 1 : 2, demo.dice.diceCount());
                int boost = level == HowToPlayDialog.Level.EASY ? 0 : level.multiplierFaces;
                var result = HowToPlayDialog.exampleRoll(level, 5, boost);
                demo.startRoll(result);
                assertTrue(demo.isRolling());
                assertFalse(demo.track.isRunning());
                assertFalse(demo.roll.isEnabled());
                for (int i=0;i<12;i++) demo.advanceRollFrame();
                assertFalse(demo.isRolling());
                assertEquals(5, demo.dice.stepsFace());
                assertEquals(boost, demo.dice.boostFace());
                assertEquals(result.sharedSteps(), demo.track.target());
                assertTrue(demo.track.isRunning());
                for (int i=0;i<result.sharedSteps()*5;i++) demo.track.advanceFrame();
                assertEquals(result.sharedSteps(), demo.track.position(),0.001);
                assertTrue(demo.roll.isEnabled());
                assertFalse(demo.track.isRunning());
            }
        });
    }

    @Test public void changingLevelCancelsPendingRollAndResetsBothDiceAndPath() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            var demo = new HowToPlayDialog.DicePractice();
            demo.level.setSelectedItem(HowToPlayDialog.Level.HARD);
            demo.startRoll(HowToPlayDialog.exampleRoll(HowToPlayDialog.Level.HARD,6,6));
            demo.level.setSelectedItem(HowToPlayDialog.Level.MEDIUM);
            assertFalse(demo.isRolling());
            assertFalse(demo.track.isRunning());
            assertEquals(0,demo.dice.stepsFace());
            assertEquals(0,demo.dice.boostFace());
            assertEquals(0,demo.track.target());
            assertTrue(demo.roll.isEnabled());
            demo.startRoll(HowToPlayDialog.exampleRoll(HowToPlayDialog.Level.MEDIUM,6,1));
            for(int i=0;i<12;i++)demo.advanceRollFrame();
            assertEquals(0,demo.track.target());
            assertTrue(demo.roll.isEnabled());
            assertFalse(demo.track.isRunning());
        });
    }

    @Test public void squarePracticeReportsCaptureProtectionAndBlockade() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            var practice = new HowToPlayDialog.SquarePractice();
            practice.setSize(750,practice.getPreferredSize().height);
            practice.doLayout();
            Rectangle stable = practice.art.getBounds();
            for (var scenario : HowToPlayDialog.Scenario.values()) {
                practice.scenarios.setSelectedItem(scenario);
                practice.tryMove.doClick();
                for(int i=0;i<45;i++)practice.advanceFrame();
                practice.doLayout();
                assertEquals(stable,practice.art.getBounds());
                assertEquals(HowToPlayDialog.scenarioOutcome(scenario), practice.feedback.getText());
                assertEquals(scenario==HowToPlayDialog.Scenario.BLOCK?0:3,practice.bluePosition(),.001);
                assertEquals(scenario==HowToPlayDialog.Scenario.CAPTURE?1:0,practice.capturePosition(),.001);
                assertFalse(practice.isRunning());
                practice.reset.doClick();
                assertEquals(0,practice.bluePosition(),.001);
                assertEquals(0,practice.capturePosition(),.001);
            }
        });
    }

    @Test public void leavingSquareOrDicePageStopsAllAnimations() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            var panel=new HowToPlayDialog.GuidePanel(()->{});
            panel.showTopic(HowToPlayDialog.Topic.MOVEMENT);
            var dice=find(panel,HowToPlayDialog.DicePractice.class);
            dice.startRoll(HowToPlayDialog.exampleRoll(HowToPlayDialog.Level.EASY,6,0));
            assertTrue(dice.isRolling());
            panel.showTopic(HowToPlayDialog.Topic.SQUARES);
            assertFalse(dice.isRolling());
            var square=find(panel,HowToPlayDialog.SquarePractice.class);
            square.tryMove.doClick();
            assertTrue(square.isRunning());
            panel.showTopic(HowToPlayDialog.Topic.QUESTIONS);
            assertFalse(square.isRunning());
        });
    }

    @Test public void practiceQuestionWorksWithoutRepositoryAndLocksUntilRetry() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            var practice = new HowToPlayDialog.QuestionPractice();
            assertEquals(4, practice.answers.length);
            assertFalse(practice.submit.isEnabled());
            for (int i = 0; i < 4; i++) {
                practice.answers[(i+1)%4].doClick();
                practice.answers[i].doClick();
                assertEquals(i,practice.selectedAnswer());
                assertFalse(practice.isSubmitted());
                assertTrue(Arrays.stream(practice.answers).allMatch(JButton::isEnabled));
                assertTrue(practice.submit.isEnabled());
                assertFalse(practice.retry.isEnabled());
                practice.submit.doClick();
                assertTrue(practice.isSubmitted());
                assertEquals(HowToPlayDialog.questionFeedback(i), practice.feedback.getText());
                assertTrue(practice.feedback.getText().startsWith(i == 0 ? "Correct" : "Incorrect"));
                assertTrue(Arrays.stream(practice.answers).noneMatch(JButton::isEnabled));
                assertTrue(practice.retry.isEnabled());
                assertFalse(practice.submit.isEnabled());
                practice.retry.doClick();
                assertFalse(practice.isSubmitted());
                assertEquals(-1,practice.selectedAnswer());
                assertTrue(Arrays.stream(practice.answers).allMatch(JButton::isEnabled));
                assertFalse(practice.retry.isEnabled());
            }
        });
    }

    @Test public void allRealSurpriseStrategiesHaveGuideDescriptionsAndWeights() {
        var entries = new SurpriseManager().getRegisteredStrategies();
        assertEquals(6, entries.size());
        assertEquals(1.0, entries.stream().mapToDouble(SurpriseManager.WeightedStrategy::getProbability).sum(), 1e-9);
        double[] expected = {.10, .10, .10, .30, .30, .10};
        for (int i = 0; i < entries.size(); i++) {
            assertEquals(expected[i], entries.get(i).getProbability(), 1e-9);
            String description = HowToPlayDialog.surpriseDescription(entries.get(i).getStrategy().getName());
            assertFalse(description.equals("Special surprise effect."));
        }
    }
}
