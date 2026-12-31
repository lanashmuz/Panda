package View;

import static org.junit.Assert.*;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import javax.swing.Icon;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import Model.SquareType;

/** Automated checks of the actual colorblind-mode rendering and settings. */
public class ColorblindAccessibilityTest {

    private static final String[] PLAYERS = {"Red", "Blue", "Green", "Yellow"};
    private static final Color[] ORIGINAL = {
            GameTheme.RED, GameTheme.BLUE, GameTheme.GREEN, GameTheme.YELLOW
    };
    private static final Color[] ACCESSIBLE = {
            new Color(0xD55E00), new Color(0x0072B2),
            new Color(0x009E73), new Color(0xF0E442)
    };

    private AccessibilitySettings original;

    @Before
    public void rememberPreferences() {
        original = AccessibilitySettings.load();
    }

    @After
    public void restorePreferences() throws Exception {
        if (original != null) {
            original.save();
        }
    }

    private void setColorblind(boolean enabled) throws Exception {
        new AccessibilitySettings(enabled, original.isHighContrast(),
                original.isReducedMotion(), original.getTextSize()).save();
    }

    @Test
    public void disabledModeKeepsOriginalPlayerColors() throws Exception {
        setColorblind(false);
        for (Color color : ORIGINAL) {
            assertEquals(color, GameTheme.displayColor(color));
        }
    }

    @Test
    public void enabledModeUsesAccessiblePalette() throws Exception {
        setColorblind(true);
        for (int i = 0; i < ORIGINAL.length; i++) {
            assertEquals(PLAYERS[i], ACCESSIBLE[i],
                    GameTheme.displayColor(ORIGINAL[i]));
        }
        assertEquals(4, new HashSet<>(Arrays.asList(ACCESSIBLE)).size());
    }

    @Test
    public void logicalColorIdentityIsStableAcrossBothPalettes() throws Exception {
        for (boolean enabled : new boolean[] {false, true}) {
            setColorblind(enabled);
            for (int i = 0; i < PLAYERS.length; i++) {
                assertEquals(PLAYERS[i], GameTheme.colorIdentity(ORIGINAL[i]));
                assertEquals(PLAYERS[i], GameTheme.colorIdentity(ACCESSIBLE[i]));
            }
        }
    }

    @Test
    public void switchingOffRestoresOriginalColorsEvenFromAccessibleColors()
            throws Exception {
        setColorblind(true);
        Color[] mapped = new Color[4];
        for (int i = 0; i < mapped.length; i++) {
            mapped[i] = GameTheme.displayColor(ORIGINAL[i]);
        }
        setColorblind(false);
        for (int i = 0; i < mapped.length; i++) {
            assertEquals(ORIGINAL[i], GameTheme.displayColor(mapped[i]));
        }
    }

    @Test
    public void unrelatedInterfaceColorsRemainUnchanged() throws Exception {
        Color unrelated = new Color(0xAB87CD);
        for (boolean enabled : new boolean[] {false, true}) {
            setColorblind(enabled);
            assertEquals(unrelated, GameTheme.displayColor(unrelated));
            assertEquals(GameTheme.NAVY, GameTheme.displayColor(GameTheme.NAVY));
            assertEquals("", GameTheme.colorIdentity(unrelated));
        }
    }

    @Test
    public void difficultyAndFeedbackShadesFollowThePalette() throws Exception {
        Color[] originalShades = {
                new Color(0xBCE8CB), new Color(0xFFD985), new Color(0xF4B5C0),
                new Color(0xE3F4EB), new Color(0xFBE6E8)
        };
        setColorblind(false);
        for (Color color : originalShades) assertEquals(color, GameTheme.displayColor(color));
        setColorblind(true);
        for (Color color : originalShades) assertNotEquals(color, GameTheme.displayColor(color));
        assertEquals(GameTheme.displayColor(GameTheme.BLUE),
                GameTheme.difficultyAccent("Medium", GameTheme.YELLOW));
        setColorblind(false);
        assertEquals(GameTheme.YELLOW, GameTheme.difficultyAccent("Medium", GameTheme.YELLOW));
        for (Color color : originalShades) assertEquals(color, GameTheme.displayColor(color));
    }

    @Test
    public void existingSwingComponentsRefreshAndRestore() throws Exception {
        setColorblind(false);
        javax.swing.JPanel panel = new javax.swing.JPanel();
        javax.swing.JLabel label = new javax.swing.JLabel("Success");
        panel.add(label);
        Color fill = new Color(0xE3F4EB);
        GameTheme.applyBackground(panel, fill);
        GameTheme.applyForeground(label, GameTheme.GREEN);
        setColorblind(true);
        GameTheme.refreshColors(panel);
        assertNotEquals(fill, panel.getBackground());
        assertEquals(GameTheme.accentText(GameTheme.GREEN), label.getForeground());
        setColorblind(false);
        GameTheme.refreshColors(panel);
        assertEquals(fill, panel.getBackground());
        assertEquals(GameTheme.GREEN, label.getForeground());
    }

    @Test
    public void accessibleButtonsUseReadableBlackOrWhiteLabels() throws Exception {
        setColorblind(true);
        assertEquals(Color.BLACK, GameTheme.foregroundOn(GameTheme.displayColor(GameTheme.GREEN), Color.WHITE));
        assertEquals(Color.WHITE, GameTheme.foregroundOn(GameTheme.displayColor(GameTheme.BLUE), Color.WHITE));
        assertEquals(Color.BLACK, GameTheme.foregroundOn(GameTheme.displayColor(GameTheme.YELLOW), Color.WHITE));
        setColorblind(false);
        assertEquals(Color.WHITE, GameTheme.foregroundOn(GameTheme.GREEN, Color.WHITE));
    }

    @Test
    public void eachPlayerHasUniqueStableShape() {
        String[] expected = {"circle", "triangle", "diamond", "square"};
        for (int i = 0; i < PLAYERS.length; i++) {
            assertEquals(expected[i], PlayerColorMarker.shapeName(PLAYERS[i]));
        }
        assertEquals(4, new HashSet<>(List.of(expected)).size());
        assertEquals("", PlayerColorMarker.shapeName(null));
    }

    @Test
    public void questionMarkersChangeAndReturnToNormal() throws Exception {
        setColorblind(false);
        assertEquals("?", BoardPanel.questionSymbol(SquareType.QUESTION_EASY));
        assertEquals("?", BoardPanel.questionSymbol(SquareType.QUESTION_MEDIUM));
        assertEquals("?", BoardPanel.questionSymbol(SquareType.QUESTION_HARD));

        setColorblind(true);
        assertEquals("E?", BoardPanel.questionSymbol(SquareType.QUESTION_EASY));
        assertEquals("M?", BoardPanel.questionSymbol(SquareType.QUESTION_MEDIUM));
        assertEquals("H?", BoardPanel.questionSymbol(SquareType.QUESTION_HARD));

        setColorblind(false);
        assertEquals("?", BoardPanel.questionSymbol(SquareType.QUESTION_EASY));
        assertEquals("?", BoardPanel.questionSymbol(SquareType.QUESTION_MEDIUM));
        assertEquals("?", BoardPanel.questionSymbol(SquareType.QUESTION_HARD));
    }

    @Test
    public void activePlayerIconAppearsAndDisappearsWithSetting() throws Exception {
        AtomicReference<String> color = new AtomicReference<>("Red");
        Icon icon = PlayerColorMarker.activePlayerIcon(color::get);
        setColorblind(false);
        assertEquals(0, icon.getIconWidth());
        setColorblind(true);
        assertTrue(icon.getIconWidth() > 0);
        assertTrue(icon.getIconHeight() > 0);
        color.set(null);
        assertEquals(0, icon.getIconWidth());
        color.set("Blue");
        assertTrue(icon.getIconWidth() > 0);
        setColorblind(false);
        assertEquals(0, icon.getIconWidth());
    }

    @Test
    public void badgesAreNotPaintedInDisabledMode() throws Exception {
        setColorblind(false);
        BufferedImage image = renderBadge("Red");
        for (int pixel : pixels(image)) {
            assertEquals(0, pixel >>> 24);
        }
    }

    @Test
    public void enabledBadgesRenderFourDifferentShapes() throws Exception {
        setColorblind(true);
        int[][] rendered = new int[PLAYERS.length][];
        for (int i = 0; i < PLAYERS.length; i++) {
            rendered[i] = pixels(renderBadge(PLAYERS[i]));
            assertTrue(PLAYERS[i] + " should have visible pixels",
                    Arrays.stream(rendered[i]).anyMatch(p -> (p >>> 24) != 0));
        }
        for (int i = 0; i < rendered.length; i++) {
            for (int j = i + 1; j < rendered.length; j++) {
                assertFalse(PLAYERS[i] + " and " + PLAYERS[j],
                        Arrays.equals(rendered[i], rendered[j]));
            }
        }
    }

    @Test
    public void pandaRendererUsesPaletteAndRestoresOriginalImage() throws Exception {
        for (int i = 0; i < ORIGINAL.length; i++) {
            setColorblind(false);
            int[] before = pixels(renderPanda(ORIGINAL[i]));
            assertTrue("Original outline: " + PLAYERS[i],
                    containsColor(before, ORIGINAL[i]));

            setColorblind(true);
            int[] accessible = pixels(renderPanda(ORIGINAL[i]));
            assertTrue("Accessible outline: " + PLAYERS[i],
                    containsColor(accessible, ACCESSIBLE[i]));
            assertFalse(Arrays.equals(before, accessible));

            setColorblind(false);
            assertArrayEquals("Normal rendering must be restored: " + PLAYERS[i],
                    before, pixels(renderPanda(ORIGINAL[i])));
        }
    }

    @Test
    public void preferenceRoundTripDoesNotChangeOtherOptions() throws Exception {
        for (boolean enabled : new boolean[] {true, false}) {
            setColorblind(enabled);
            AccessibilitySettings loaded = AccessibilitySettings.load();
            assertEquals(enabled, loaded.isColorblindFriendly());
            assertEquals(enabled, AccessibilitySettings.isColorblindModeEnabled());
            assertEquals(original.isHighContrast(), loaded.isHighContrast());
            assertEquals(original.isReducedMotion(), loaded.isReducedMotion());
            assertEquals(original.getTextSize(), loaded.getTextSize());
        }
    }

    private static BufferedImage renderBadge(String color) {
        BufferedImage image = new BufferedImage(80, 80, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        try {
            PlayerColorMarker.drawBadge(g, color, 8, 8, 64);
        } finally {
            g.dispose();
        }
        return image;
    }

    private static BufferedImage renderPanda(Color color) {
        BufferedImage image = new BufferedImage(240, 240, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        try {
            PandaTokenRenderer.draw(g, color, 15, 15, 200, 0, 0, false);
        } finally {
            g.dispose();
        }
        return image;
    }

    private static int[] pixels(BufferedImage image) {
        return image.getRGB(0, 0, image.getWidth(), image.getHeight(),
                null, 0, image.getWidth());
    }

    private static boolean containsColor(int[] pixels, Color color) {
        return Arrays.stream(pixels).anyMatch(p -> p == color.getRGB());
    }
}
