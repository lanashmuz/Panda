package View;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.lang.reflect.Field;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import javax.swing.JButton;
import javax.swing.JTextField;
import javax.swing.JToggleButton;
import javax.swing.SwingUtilities;

import org.junit.Test;

import Model.BoardCreator;
import Model.GameBoard;
import Model.GameConfiguration;
import Model.GameState;
import Model.PandaAppearance;
import Model.PandaAppearance.Headwear;
import Model.PandaAppearance.Outfit;
import Model.Piece;
import Model.Player;

public class PandaCustomizationTest {
    private static final PandaAppearance LOOK = new PandaAppearance(Outfit.DENIM, Headwear.CROWN, true, true);
    private static final PandaAppearance OTHER = new PandaAppearance(Outfit.HOODIE, Headwear.CAP, true, false);

    @Test public void oldPlayerConstructorKeepsClassicAppearance() {
        assertEquals(PandaAppearance.DEFAULT, new Player("A","Red").getAppearance());
    }

    @Test public void appearanceIsIndependentOfPlayerIdentityAndFinishStatus() {
        Player p = new Player("A","Red",LOOK);
        Player q = new Player("B","Blue",OTHER);
        p.setFinishedGame(true);
        assertEquals(LOOK,p.getAppearance());
        assertEquals(OTHER,q.getAppearance());
        assertEquals("Red",p.getColor());
        assertEquals("A",p.getName());
        assertTrue(p.hasFinishedGame());
    }

    @Test public void choosingOutfitPreservesHeadwearAndBothExtras() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            var panel = new PandaCustomizationDialog.CustomizationPanel("A", GameTheme.RED,
                    LOOK, a -> {}, () -> {});
            panel.outfitButton(Outfit.ADVENTURE).doClick();
            assertEquals(new PandaAppearance(Outfit.ADVENTURE, Headwear.CROWN, true, true),panel.getSelection());
            panel.headwearButton(Headwear.CAP).doClick();
            assertEquals(new PandaAppearance(Outfit.ADVENTURE, Headwear.CAP, true, true),panel.getSelection());
            assertTrue(panel.headwearButton(Headwear.CAP).isSelected());
            assertFalse(panel.headwearButton(Headwear.CROWN).isSelected());
        });
    }

    @Test public void glassesAndBowTieCanBeToggledIndependentlyWithAnyHeadwear() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            var panel = new PandaCustomizationDialog.CustomizationPanel("A", GameTheme.GREEN,
                    PandaAppearance.DEFAULT, a -> {}, () -> {});
            panel.headwearButton(Headwear.HEADPHONES).doClick();
            panel.glassesButton().doClick();
            panel.bowTieButton().doClick();
            assertEquals(new PandaAppearance(Outfit.CLASSIC, Headwear.HEADPHONES, true, true),
                    panel.getSelection());
            panel.headwearButton(Headwear.NONE).doClick();
            assertEquals(new PandaAppearance(Outfit.CLASSIC, Headwear.NONE, true, true),
                    panel.getSelection());
            panel.glassesButton().doClick();
            assertFalse(panel.getSelection().glasses());
            assertTrue(panel.getSelection().bowTie());
            panel.bowTieButton().doClick();
            assertEquals(PandaAppearance.DEFAULT, panel.getSelection());
        });
    }

    @Test public void resetAndApplyReturnClassicAndCancelDoesNotApply() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            AtomicReference<PandaAppearance> applied = new AtomicReference<>();
            java.util.concurrent.atomic.AtomicBoolean cancelled = new java.util.concurrent.atomic.AtomicBoolean();
            var panel = new PandaCustomizationDialog.CustomizationPanel("A", GameTheme.RED,
                    LOOK, applied::set, () -> cancelled.set(true));
            panel.headwearButton(Headwear.CAP).doClick();
            panel.cancelButton.doClick();
            assertTrue(cancelled.get());
            assertNull(applied.get());
            assertEquals(Headwear.CROWN, LOOK.headwear());
            panel.resetButton.doClick();
            panel.applyButton.doClick();
            assertEquals(PandaAppearance.DEFAULT, applied.get());
        });
    }

    @Test public void setupPassesAppearanceWithCorrectNameAndColorAfterRemovingPlayer() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            try {
                AtomicReference<GameConfiguration> result = new AtomicReference<>();
                var setup = new GameSetupFrame.SetupPanel(null, result::set, () -> {},
                        (title,message) -> fail(message));
                var count = (JToggleButton[]) field(setup,"counts");
                count[2].doClick();
                Object[] cards = (Object[]) field(setup,"players");
                for(int i=0;i<4;i++) ((JTextField) field(cards[i],"nameField")).setText("Player "+i);
                Field style = cards[0].getClass().getDeclaredField("appearance");
                style.setAccessible(true);
                style.set(cards[1],LOOK);
                style.set(cards[2],OTHER);
                ((JButton) field(cards[0],"removeButton")).doClick();
                ((JButton) field(setup,"startButton")).doClick();
                var players = result.get().getPlayers();
                assertEquals(3,players.size());
                assertEquals("Player 1",players.get(0).getName());
                assertEquals("Blue",players.get(0).getColor());
                assertEquals(LOOK,players.get(0).getAppearance());
                assertEquals(OTHER,players.get(1).getAppearance());
                assertEquals(PandaAppearance.DEFAULT,style.get(cards[3]));
            } catch (ReflectiveOperationException e) { throw new AssertionError(e); }
        });
    }

    private static Object field(Object instance, String name) throws ReflectiveOperationException {
        Field field = instance.getClass().getDeclaredField(name);
        field.setAccessible(true);
        return field.get(instance);
    }

    @Test public void allFourPiecesInEveryDifficultyUseTheirOwnPlayerAppearance() {
        for (String difficulty : List.of("Easy","Medium","Hard")) {
            var configuration = new GameConfiguration(List.of(new Player("A","Red",LOOK),
                    new Player("B","Blue",OTHER), new Player("C","Green"),
                    new Player("D","Yellow")), difficulty);
            GameBoard board = BoardCreator.forDifficulty(difficulty).createBoard(configuration);
            GameState state = new GameState(configuration,board.getCastles());
            BoardPanel panel = new BoardPanel(board);
            panel.setGameState(state);
            for(Player player : configuration.getPlayers()) {
                var pieces = state.getPieces().stream().filter(p -> p.getPlayerColor().equals(player.getColor())).toList();
                assertEquals(4,pieces.size());
                for(Piece piece:pieces)
                    assertEquals(player.getAppearance(),panel.appearanceForColor(piece.getPlayerColor()));
            }
        }
    }

    @Test public void all96CombinationsRenderAndRetainPlayerColor() {
        for(Outfit outfit:Outfit.values()) for(Headwear headwear:Headwear.values())
            for(boolean glasses : new boolean[]{false,true})
                for(boolean bowTie : new boolean[]{false,true}) {
            var appearance = new PandaAppearance(outfit, headwear, glasses, bowTie);
            for (Color color : GameTheme.PLAYER_COLORS) {
                var normal = render(appearance,color,false,0);
                var hop = render(appearance,color,true,.6);
                assertTrue(countColor(normal,color)>100);
                assertTrue(countColor(hop,color)>100);
            }
        }
    }

    @Test public void playerColorChangesClothingAccentNotJustOutline() {
        for (Outfit outfit : Outfit.values()) {
            if (outfit == Outfit.CLASSIC) continue;
            var appearance = PandaAppearance.DEFAULT.withOutfit(outfit);
            var red = render(appearance, GameTheme.RED, false, 0);
            var blue = render(appearance, GameTheme.BLUE, false, 0);
            int changed = 0;
            // The interior of the torso is clear of the outer identity outline.
            for (int y=109; y<125; y++) for(int x=59; x<81; x++)
                if (red.getRGB(x,y) != blue.getRGB(x,y)) changed++;
            assertTrue("Missing color accent: " + outfit, changed > 0);
        }
    }

    @Test public void applyKeepsAllFourChoices() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            AtomicReference<PandaAppearance> applied = new AtomicReference<>();
            var panel = new PandaCustomizationDialog.CustomizationPanel("A", GameTheme.RED,
                    PandaAppearance.DEFAULT, applied::set, () -> {});
            panel.outfitButton(Outfit.VARSITY).doClick();
            panel.headwearButton(Headwear.CAP).doClick();
            panel.glassesButton().doClick();
            panel.bowTieButton().doClick();
            panel.applyButton.doClick();
            assertEquals(new PandaAppearance(Outfit.VARSITY, Headwear.CAP, true, true), applied.get());
        });
    }

    @Test public void stylingChangesImageButDoesNotHideSadExpression() {
        assertNotEquals(hash(render(PandaAppearance.DEFAULT,GameTheme.RED,false,0)),
                hash(render(LOOK,GameTheme.RED,false,0)));
        assertNotEquals(hash(render(LOOK,GameTheme.RED,false,0)),
                hash(render(LOOK,GameTheme.RED,true,0)));
    }

    @Test public void podiumRendersSelectedAppearanceFromRankedPlayer() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            Player classic = new Player("A", "Red");
            Player customized = new Player("A", "Red", LOOK);
            Player opponent = new Player("B", "Blue");
            assertNotEquals(podiumHash(List.of(classic, opponent)),
                    podiumHash(List.of(customized, opponent)));
        });
    }

    private static int podiumHash(List<Player> players) {
        var results = (GameResultsDialog.ResultsPanel) GameResultsDialog.createContent(
                players, "Easy", "00:15:00", true, () -> {}, () -> {});
        results.setSize(940, 650);
        results.doLayout();
        results.setElapsedMillis(8000); // All players revealed; no active confetti.
        BufferedImage image = new BufferedImage(940, 650, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        results.printAll(g);
        g.dispose();
        return hash(image);
    }

    private static BufferedImage render(PandaAppearance a, Color color, boolean sad, double hop) {
        BufferedImage image = new BufferedImage(150,160,BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        PandaTokenRenderer.draw(g,color,20,45,100,hop,1,sad,a);
        g.dispose();
        return image;
    }
    private static int countColor(BufferedImage image,Color color) {
        int count=0;
        for(int y=0;y<image.getHeight();y++) for(int x=0;x<image.getWidth();x++)
            if(image.getRGB(x,y)==color.getRGB()) count++;
        return count;
    }
    private static int hash(BufferedImage image) {
        return java.util.Arrays.hashCode(image.getRGB(0,0,image.getWidth(),image.getHeight(),null,0,image.getWidth()));
    }
}
