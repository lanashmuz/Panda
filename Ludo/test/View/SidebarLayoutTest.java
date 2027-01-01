package View;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.awt.Component;
import java.awt.Container;
import java.awt.Rectangle;
import java.util.List;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import Model.EasyBoard;
import Model.GameConfiguration;
import Model.HardBoard;
import Model.MediumBoard;
import Model.Player;

/** Regression checks for the scrollbar-free gameplay column. */
public class SidebarLayoutTest {
    private AccessibilitySettings previous;

    @Before public void rememberPreferences() {
        previous = AccessibilitySettings.load();
    }

    @After public void restorePreferences() throws Exception {
        previous.save();
    }

    @Test public void allDifficultiesAndPlayerCountsKeepControlsInsideColumn() throws Exception {
        for (var textSize : AccessibilitySettings.TextSize.values()) {
            new AccessibilitySettings(false, false, true, textSize).save();
            SwingUtilities.invokeAndWait(() -> {
                for (String difficulty : List.of("Easy", "Medium", "Hard")) {
                    for (int count = 2; count <= 4; count++) {
                        var players = players(count);
                        var config = new GameConfiguration(players, difficulty);
                        var board = new BoardPanel(switch (difficulty) {
                            case "Hard" -> new HardBoard(config);
                            case "Medium" -> new MediumBoard(config);
                            default -> new EasyBoard(config);
                        });
                        var dice = new DicePanel(null, !difficulty.equals("Easy"));
                        var sidebar = new GameSidebarPanel(players, dice);
                        var game = new GameFrame.GamePlayPanel(board, sidebar, null, () -> {});
                        var selector = find(game, EnvironmentSelector.class);
                        selector.setSelectedItem(GameEnvironment.BAMBOO);
                        dice.updateActivePlayerDisplay(players.get(0).getName());
                        sidebar.updateActivePlayer(players.get(0));
                        if (!difficulty.equals("Easy")) dice.updateUltraBoostResults(5, 3, 15);
                        sidebar.showSuccess("Move Completed", "Shira moved a piece. Hila, roll the dice!");
                        for (int[] size : new int[][]{{960, 610}, {980, 650}, {1270, 710}, {1600, 900}}) {
                            game.setSize(size[0], size[1]);
                            for (int i = 0; i < 3; i++) layout(game);
                            assertNull(find(game, JScrollPane.class));
                            JPanel column = (JPanel) named(game, "game.sidebarColumn");
                            assertNotNull(column);
                            assertInside(column, sidebar);
                            JButton roll = button(game, "ROLL DICE");
                            assertNotNull(roll);
                            assertInside(column, roll);
                            for (int i = 0; i < count; i++) {
                                JLabel rowName = label(sidebar, players.get(i).getName());
                                assertNotNull(rowName);
                                assertInside(column, rowName);
                            }
                            JButton details = button(sidebar, "Details");
                            JTextArea status = find(sidebar, JTextArea.class);
                            assertNotNull(status);
                            if (details.isVisible()) assertInside(column, details);
                            else {
                                assertInside(column, status);
                                assertTrue("Status text clipped without Details",
                                        status.getHeight() >= status.getPreferredSize().height);
                            }
                            PandaCompanionPanel companion = find(game, PandaCompanionPanel.class);
                            assertInside(column, companion);
                            assertTrue(companion.getY() >= sidebar.getY() + sidebar.getHeight());
                        }
                    }
                }
            });
        }
    }

    @Test public void companionUsesSpareHeightAndRestoresAfterClassic() throws Exception {
        new AccessibilitySettings(false, false, true, AccessibilitySettings.TextSize.STANDARD).save();
        SwingUtilities.invokeAndWait(() -> {
            var players = players(2);
            var board = new BoardPanel(new EasyBoard(new GameConfiguration(players, "Easy")));
            var sidebar = new GameSidebarPanel(players, new DicePanel(null, false));
            var game = new GameFrame.GamePlayPanel(board, sidebar, null, () -> {});
            var companion = find(game, PandaCompanionPanel.class);
            var selector = find(game, EnvironmentSelector.class);
            game.setSize(1270, 710);
            selector.setSelectedItem(GameEnvironment.BAMBOO);
            layout(game);
            assertTrue(companion.getHeight() > 0);
            selector.setSelectedItem(GameEnvironment.CLASSIC);
            layout(game);
            assertFalse(companion.isVisible());
            selector.setSelectedItem(GameEnvironment.SNOW);
            layout(game);
            assertTrue(companion.isVisible());
            assertTrue(companion.getHeight() > 0);
        });
    }

    @Test public void longStatusAtSmallWindowHasDetailsWithoutLosingText() throws Exception {
        new AccessibilitySettings(false, false, true, AccessibilitySettings.TextSize.EXTRA_LARGE).save();
        SwingUtilities.invokeAndWait(() -> {
            var players = players(4);
            var board = new BoardPanel(new HardBoard(new GameConfiguration(players, "Hard")));
            var dice = new DicePanel(null, true);
            dice.updateUltraBoostResults(5, 3, 15);
            var sidebar = new GameSidebarPanel(players, dice);
            var game = new GameFrame.GamePlayPanel(board, sidebar, null, () -> {});
            String message = "Shira moved a piece. Hila, roll Steps + UltraBoost dice for your special turn! ".repeat(5);
            sidebar.showSuccess("Move Completed", message);
            game.setSize(980, 650);
            for (int i = 0; i < 3; i++) layout(game);
            assertEquals(message, find(sidebar, JTextArea.class).getText());
            assertTrue(button(sidebar, "Details").isVisible());
            assertTrue(named(game, "game.compactLegend").isVisible());
            game.setSize(1600, 1200);
            sidebar.updateStatus("Roll the dice.");
            for (int i = 0; i < 3; i++) layout(game);
            assertFalse(button(sidebar, "Details").isVisible());
            assertFalse(named(game, "game.compactLegend").isVisible());
        });
    }

    private static List<Player> players(int count) {
        return List.of(new Player("Shira", "Red"), new Player("Hila", "Blue"),
                new Player("Stav", "Green"), new Player("Leana", "Yellow")).subList(0, count);
    }
    private static void assertInside(Container parent, Component child) {
        Rectangle r = SwingUtilities.convertRectangle(child.getParent(), child.getBounds(), parent);
        assertTrue(child.getClass().getSimpleName() + " outside column: " + r + " vs " + parent.getSize(),
                r.x >= 0 && r.y >= 0 && r.width >= 0 && r.height >= 0
                && r.x + r.width <= parent.getWidth() && r.y + r.height <= parent.getHeight());
    }
    private static void layout(Container c) {
        c.doLayout();
        for (Component child : c.getComponents()) if (child instanceof Container nested) layout(nested);
    }
    private static Component named(Container c, String name) {
        for (Component child : c.getComponents()) {
            if (name.equals(child.getName())) return child;
            if (child instanceof Container nested) {
                Component found = named(nested, name); if (found != null) return found;
            }
        }
        return null;
    }
    private static JButton button(Container c, String text) {
        for (Component child : c.getComponents()) {
            if (child instanceof JButton b && text.equals(b.getText())) return b;
            if (child instanceof Container nested) {
                JButton found = button(nested, text); if (found != null) return found;
            }
        }
        return null;
    }
    private static JLabel label(Container c, String text) {
        for (Component child : c.getComponents()) {
            if (child instanceof JLabel l && text.equals(l.getText())) return l;
            if (child instanceof Container nested) {
                JLabel found = label(nested, text); if (found != null) return found;
            }
        }
        return null;
    }
    private static <T extends Component> T find(Container c, Class<T> type) {
        for (Component child : c.getComponents()) {
            if (type.isInstance(child)) return type.cast(child);
            if (child instanceof Container nested) {
                T found = find(nested, type); if (found != null) return found;
            }
        }
        return null;
    }
}
