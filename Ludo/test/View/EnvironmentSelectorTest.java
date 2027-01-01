package View;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import java.awt.Component;
import java.awt.Container;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JToggleButton;
import javax.swing.SwingUtilities;

import org.junit.Test;

/** The environment controls are cosmetic and preserve the original selection contract. */
public class EnvironmentSelectorTest {
    @Test public void setupSelectionChangesBackgroundAndCanReturnToClassic() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            var setup = new GameSetupFrame.SetupPanel(null, config -> {}, () -> {}, (a,b) -> {});
            setup.setSize(1080, 650);
            layoutTree(setup);
            var selector = find(setup, "setup.environment", EnvironmentSelector.class);
            assertArrayEquals(GameEnvironment.values(), new GameEnvironment[] {
                    selector.getItemAt(0), selector.getItemAt(1),
                    selector.getItemAt(2), selector.getItemAt(3)});
            int classic = pixel(setup);
            for (GameEnvironment environment : GameEnvironment.values()) {
                selector.setSelectedItem(environment);
                assertEquals(environment, setup.getSelectedEnvironment());
                if (environment != GameEnvironment.CLASSIC && !GameTheme.highContrast()) {
                    assertNotEquals(classic, pixel(setup));
                }
            }
            selector.setSelectedItem(GameEnvironment.CLASSIC);
            assertEquals(classic, pixel(setup));
        });
    }

    @Test public void gameplayUsesSameSelectorAndUpdatesItsBackground() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            var play = new GameFrame.GamePlayPanel(new JPanel(), new JPanel(), null, () -> {});
            play.setSize(1200, 760);
            layoutTree(play);
            var selector = find(play, "game.environment", EnvironmentSelector.class);
            int classic = pixel(play);
            selector.setSelectedItem(GameEnvironment.MOONLIGHT);
            assertEquals(GameEnvironment.MOONLIGHT, selector.getSelectedItem());
            if (!GameTheme.highContrast()) assertNotEquals(classic, pixel(play));
            selector.setSelectedItem(GameEnvironment.CLASSIC);
            assertEquals(classic, pixel(play));
        });
    }

    @Test public void allEnvironmentsRenderWithNamesAndThumbnails() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            var selector = new EnvironmentSelector();
            for (int i = 0; i < selector.getItemCount(); i++) {
                GameEnvironment value = selector.getItemAt(i);
                var cell = (JLabel) selector.getRenderer().getListCellRendererComponent(
                        new JList<GameEnvironment>(), value, i, true, false);
                assertEquals(value.toString(), cell.getText());
                assertNotNull(cell.getIcon());
                assertTrue(cell.getIcon().getIconWidth() >= 60);
            }
        });
    }

    @Test public void soundButtonPreservesMuteBehavior() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            boolean previous = GameSoundEffects.isMuted();
            try {
                JToggleButton button = GameSoundEffects.createMuteButton();
                button.doClick(0);
                assertEquals(!previous, GameSoundEffects.isMuted());
                button.doClick(0);
                assertEquals(previous, GameSoundEffects.isMuted());
            } finally {
                GameSoundEffects.setMuted(previous);
            }
        });
    }

    private static int pixel(JComponent component) {
        BufferedImage image = new BufferedImage(component.getWidth(), component.getHeight(),
                BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        component.paint(g);
        g.dispose();
        return image.getRGB(2, 100);
    }

    private static void layoutTree(Container container) {
        container.doLayout();
        for (Component child : container.getComponents()) {
            if (child instanceof Container nested) layoutTree(nested);
        }
    }

    private static <T extends Component> T find(Container root, String name, Class<T> type) {
        for (Component child : root.getComponents()) {
            if (type.isInstance(child) && name.equals(child.getName())) return type.cast(child);
            if (child instanceof Container nested) {
                T match = find(nested, name, type);
                if (match != null) return match;
            }
        }
        return null;
    }
}
