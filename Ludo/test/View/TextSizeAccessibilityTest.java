package View;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Rectangle;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import javax.swing.JButton;
import javax.swing.JEditorPane;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JRootPane;
import javax.swing.JScrollPane;
import javax.swing.JSlider;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import Model.Player;
import Model.Question;

/** Verify text scaling independently of gameplay rules or administrator storage. */
public class TextSizeAccessibilityTest {
    private AccessibilitySettings previous;

    @Before public void rememberSettings() throws Exception {
        previous = AccessibilitySettings.load();
        setSize(AccessibilitySettings.TextSize.STANDARD);
    }

    @After public void restoreSettings() throws Exception {
        if (previous != null) previous.save();
    }

    private void setSize(AccessibilitySettings.TextSize size) throws Exception {
        new AccessibilitySettings(previous.isColorblindFriendly(), previous.isHighContrast(),
                previous.isReducedMotion(), size).save();
    }

    @Test public void sevenLevelsPersistWithoutChangingOtherSettings() throws Exception {
        int[] percentages = {85, 90, 100, 110, 120, 135, 150};
        var sizes = AccessibilitySettings.TextSize.values();
        assertEquals(percentages.length, sizes.length);
        for (int i = 0; i < sizes.length; i++) {
            setSize(sizes[i]);
            assertEquals(sizes[i], AccessibilitySettings.load().getTextSize());
            assertEquals(percentages[i], (int)Math.round(TextSizeSupport.factor() * 100));
            assertEquals(previous.isColorblindFriendly(), AccessibilitySettings.load().isColorblindFriendly());
            assertEquals(previous.isHighContrast(), AccessibilitySettings.load().isHighContrast());
            assertEquals(previous.isReducedMotion(), AccessibilitySettings.load().isReducedMotion());
        }
    }

    @Test public void fontAndPreviewUseExactlyOneScale() throws Exception {
        for (var size : AccessibilitySettings.TextSize.values()) {
            setSize(size);
            assertEquals(20 * size.factor(), GameTheme.font(Font.BOLD, 20).getSize2D(), .01);
            assertEquals(30, TextSizeSupport.previewFont(Font.BOLD, 20,
                    AccessibilitySettings.TextSize.EXTRA_LARGE).getSize());
        }
    }

    @Test public void fontsGrowWithoutResizingControlsOrCompounding() throws Exception {
        JPanel panel = new JPanel();
        JTextField field = new JTextField("Shira");
        field.setFont(GameTheme.font(Font.PLAIN, 20));
        field.setPreferredSize(new Dimension(200, 40));
        field.setMinimumSize(new Dimension(140, 40));
        panel.add(field);
        SwingUtilities.invokeAndWait(() -> TextSizeSupport.refresh(panel));
        setSize(AccessibilitySettings.TextSize.EXTRA_LARGE);
        SwingUtilities.invokeAndWait(() -> {
            TextSizeSupport.refresh(panel);
            TextSizeSupport.refresh(panel);
            assertEquals(30, field.getFont().getSize());
            assertEquals(new Dimension(200, 40), field.getPreferredSize());
            assertEquals("Shira", field.getText());
        });
        setSize(AccessibilitySettings.TextSize.STANDARD);
        SwingUtilities.invokeAndWait(() -> {
            TextSizeSupport.refresh(panel);
            assertEquals(20, field.getFont().getSize());
            assertEquals(new Dimension(200, 40), field.getPreferredSize());
            assertEquals(new Dimension(140, 40), field.getMinimumSize());
        });
    }

    @Test public void compactSizesAndResetPreserveControls() throws Exception {
        JTextField field = new JTextField("Panda");
        field.setFont(GameTheme.font(Font.PLAIN, 20));
        field.setPreferredSize(new Dimension(200, 40));
        JPanel panel = new JPanel();
        panel.add(field);
        SwingUtilities.invokeAndWait(() -> TextSizeSupport.refresh(panel));
        for (var size : List.of(AccessibilitySettings.TextSize.COMPACT,
                AccessibilitySettings.TextSize.SLIGHTLY_SMALL)) {
            setSize(size);
            SwingUtilities.invokeAndWait(() -> {
                TextSizeSupport.refresh(panel);
                TextSizeSupport.refresh(panel);
                assertEquals((int)Math.round(20 * size.factor()), field.getFont().getSize());
                assertEquals(new Dimension(200, 40), field.getPreferredSize());
                assertEquals("Panda", field.getText());
            });
        }
        setSize(AccessibilitySettings.TextSize.STANDARD);
        SwingUtilities.invokeAndWait(() -> {
            TextSizeSupport.refresh(panel);
            assertEquals(new Dimension(200, 40), field.getPreferredSize());
            assertEquals(20, field.getFont().getSize());
            JSlider slider = AccessibilityDialog.createTextSizeSlider(AccessibilitySettings.TextSize.COMPACT);
            JButton reset = AccessibilityDialog.createResetTextSizeButton(slider);
            assertEquals(6, slider.getMaximum());
            assertEquals(0, slider.getValue());
            reset.doClick(0);
            assertEquals(2, slider.getValue());
            assertTrue(slider.getAccessibleContext().getAccessibleDescription().contains("100%"));
            slider.setValue(6);
            reset.doClick(0);
            assertEquals(AccessibilitySettings.TextSize.STANDARD.ordinal(), slider.getValue());
        });
    }

    @Test public void compactFontsLeaveCanvasAndButtonsUnchanged() throws Exception {
        AtomicInteger clicks = new AtomicInteger();
        var menu = new StartScreenFrame.StartMenuPanel(null, clicks::incrementAndGet,
                () -> {}, () -> {}, () -> {}, () -> {});
        JScrollPane scroll = TextSizeSupport.designContent(menu);
        SwingUtilities.invokeAndWait(() -> layout(scroll, 1000, 650));
        int base = menu.getWidth();
        JButton start = findButton(menu, "START NEW GAME");
        int baseline = start.getWidth();
        for (var size : List.of(AccessibilitySettings.TextSize.COMPACT,
                AccessibilitySettings.TextSize.SLIGHTLY_SMALL)) {
            setSize(size);
            SwingUtilities.invokeAndWait(() -> {
                TextSizeSupport.refresh(scroll);
                layout(scroll, 1000, 650);
                assertEquals(base, menu.getWidth());
                assertEquals(0, menu.getX());
                assertEquals(baseline, start.getWidth());
                assertFalse(scroll.getHorizontalScrollBar().isVisible());
                assertFalse(scroll.getVerticalScrollBar().isVisible());
                start.doClick(0);
            });
        }
        assertEquals(2, clicks.get());
        setSize(AccessibilitySettings.TextSize.STANDARD);
        SwingUtilities.invokeAndWait(() -> {
            TextSizeSupport.refresh(scroll);
            layout(scroll, 1000, 650);
            assertEquals(base, menu.getWidth());
            assertEquals(baseline, start.getWidth());
        });
    }

    @Test public void tableAndListGeometryDoesNotScaleWithText() throws Exception {
        JPanel panel = new JPanel();
        JTable table = new JTable(new DefaultTableModel(new Object[][]{{"Winner"}}, new Object[]{"Name"}));
        table.setRowHeight(40);
        table.getColumnModel().getColumn(0).setPreferredWidth(100);
        JList<String> list = new JList<>(new String[]{"Question one"});
        list.setFixedCellHeight(48);
        panel.add(new JScrollPane(table));
        panel.add(list);
        SwingUtilities.invokeAndWait(() -> TextSizeSupport.refresh(panel));
        setSize(AccessibilitySettings.TextSize.EXTRA_LARGE);
        SwingUtilities.invokeAndWait(() -> {
            TextSizeSupport.refresh(panel);
            TextSizeSupport.refresh(panel);
            assertEquals(40, table.getRowHeight());
            assertEquals(100, table.getColumnModel().getColumn(0).getPreferredWidth());
            assertEquals(48, list.getFixedCellHeight());
            assertEquals("Winner", table.getValueAt(0,0));
        });
        setSize(AccessibilitySettings.TextSize.STANDARD);
        SwingUtilities.invokeAndWait(() -> {
            TextSizeSupport.refresh(panel);
            assertEquals(40, table.getRowHeight());
            assertEquals(48, list.getFixedCellHeight());
        });
    }

    @Test public void largeFontsDoNotZoomMenuOrChangeButtonActions() throws Exception {
        AtomicInteger clicks = new AtomicInteger();
        StartScreenFrame.StartMenuPanel menu = new StartScreenFrame.StartMenuPanel(
                null, clicks::incrementAndGet, () -> {}, () -> {}, () -> {}, () -> {});
        JScrollPane scroll = TextSizeSupport.designContent(menu);
        JButton start = findButton(menu, "START NEW GAME");
        SwingUtilities.invokeAndWait(() -> layout(scroll, 900, 560));
        int baseline = start.getWidth();
        setSize(AccessibilitySettings.TextSize.EXTRA_LARGE);
        SwingUtilities.invokeAndWait(() -> {
            TextSizeSupport.refresh(scroll);
            layout(scroll, 900, 560);
            assertEquals(baseline, start.getWidth());
            assertFalse(scroll.getHorizontalScrollBar().isVisible());
            assertFalse(scroll.getVerticalScrollBar().isVisible());
            start.doClick(0);
            assertEquals(1, clicks.get());
        });
        setSize(AccessibilitySettings.TextSize.STANDARD);
        SwingUtilities.invokeAndWait(() -> {
            TextSizeSupport.refresh(scroll);
            layout(scroll, 900, 560);
            assertEquals(baseline, start.getWidth());
            assertFalse(scroll.getHorizontalScrollBar().isVisible());
            assertFalse(scroll.getVerticalScrollBar().isVisible());
        });
    }

    @Test public void setupNamesAndSelectionsSurviveSizeChanges() throws Exception {
        var setup = new GameSetupFrame.SetupPanel(null, config -> {}, () -> {}, (a,b) -> {});
        JScrollPane scroll = TextSizeSupport.designContent(setup);
        SwingUtilities.invokeAndWait(() -> layout(scroll, 1000, 650));
        JTextField input = first(setup, JTextField.class);
        input.setText("Panda");
        int base = input.getFont().getSize();
        setSize(AccessibilitySettings.TextSize.EXTRA_LARGE);
        SwingUtilities.invokeAndWait(() -> {
            TextSizeSupport.refresh(scroll);
            layout(scroll, 1000, 650);
            assertTrue(input.getFont().getSize() > base);
            assertEquals("Panda", input.getText());
        });
    }

    @Test public void savedSettingsRefreshExistingRootWithoutChangingScreens() throws Exception {
        JPanel content = new JPanel(new BorderLayout());
        JLabel label = new JLabel("Current game");
        label.setFont(GameTheme.font(Font.PLAIN, 20));
        label.setPreferredSize(new Dimension(200, 40));
        content.add(label, BorderLayout.NORTH);
        var menu = new StartScreenFrame.StartMenuPanel(null, () -> {}, () -> {}, () -> {}, () -> {}, () -> {});
        JScrollPane scroll = TextSizeSupport.designContent(menu);
        content.add(scroll, BorderLayout.CENTER);
        JRootPane root = new JRootPane();
        root.setContentPane(content);
        SwingUtilities.invokeAndWait(() -> {
            root.setSize(1200, 800);
            layoutTree(root);
        });
        JButton start = findButton(menu, "START NEW GAME");
        int base = start.getWidth();
        int baseCanvas = menu.getWidth();
        assertTrue(base > 0);
        for (var size : List.of(AccessibilitySettings.TextSize.EXTRA_LARGE,
                AccessibilitySettings.TextSize.COMPACT, AccessibilitySettings.TextSize.STANDARD)) {
            setSize(size);
            SwingUtilities.invokeAndWait(() -> {
                // Same application path used when Done refreshes a live window.
                // Do not force another layout from the test.
                AccessibilitySettings.applyPreferences(root);
                assertEquals(size, root.getClientProperty(TextSizeSupport.PROPERTY));
                assertEquals((int)Math.round(20 * size.factor()), label.getFont().getSize());
                assertEquals(baseCanvas, menu.getWidth());
                assertEquals(base, start.getWidth());
                assertEquals((int)Math.round(20 * size.factor()), GameTheme.designFont(Font.BOLD, 20).getSize());
            });
        }
    }

    @Test public void allSevenSizesPreserveMenuSetupAndBoardGeometry() throws Exception {
        var menu = new StartScreenFrame.StartMenuPanel(null, () -> {}, () -> {}, () -> {}, () -> {}, () -> {});
        var setup = new GameSetupFrame.SetupPanel(null, config -> {}, () -> {}, (a,b) -> {});
        var menuScroll = TextSizeSupport.designContent(menu);
        var setupScroll = TextSizeSupport.designContent(setup);
        var board = new JPanel();
        var dice = new DicePanel(null, true);
        var sidebar = new GameSidebarPanel(List.of(new Player("A", "Red"),
                new Player("B", "Blue")), dice);
        var game = new GameFrame.GamePlayPanel(board, sidebar, null, () -> {});
        var gameScroll = TextSizeSupport.frameContent(game);
        SwingUtilities.invokeAndWait(() -> {
            layout(menuScroll, 1500, 900);
            layout(setupScroll, 1500, 900);
            layout(gameScroll, 1500, 900);
        });
        JButton start = findButton(menu, "START NEW GAME");
        JTextField playerName = first(setup, JTextField.class);
        Rectangle menuBounds = menu.getBounds(), buttonBounds = start.getBounds();
        Rectangle setupBounds = setup.getBounds(), fieldBounds = playerName.getBounds();
        Rectangle boardBounds = board.getBounds();
        int inputFont = playerName.getFont().getSize();
        for (var size : AccessibilitySettings.TextSize.values()) {
            setSize(size);
            SwingUtilities.invokeAndWait(() -> {
                TextSizeSupport.refresh(menuScroll);
                TextSizeSupport.refresh(setupScroll);
                TextSizeSupport.refresh(gameScroll);
                layout(menuScroll, 1500, 900);
                layout(setupScroll, 1500, 900);
                layout(gameScroll, 1500, 900);
                assertEquals(menuBounds, menu.getBounds());
                assertEquals(buttonBounds, start.getBounds());
                assertEquals(setupBounds, setup.getBounds());
                assertEquals(fieldBounds, playerName.getBounds());
                assertEquals(boardBounds, board.getBounds());
                assertEquals((int)Math.round(inputFont * size.factor()), playerName.getFont().getSize());
            });
        }
    }

    @Test public void questionLayoutAndAnswerCallbackWorkAtLargestSize() throws Exception {
        setSize(AccessibilitySettings.TextSize.EXTRA_LARGE);
        SwingUtilities.invokeAndWait(() -> {
            Question question = new Question("SIZE_TEST", "Choose the correct answer.",
                    List.of("First option","Second option","Third option","Fourth option"),
                    0,"An explanation.","Easy","Tests","Tests");
            AtomicInteger submitted = new AtomicInteger();
            var panel = new QuestionDialog.QuestionPanel(question, "Panda", i -> submitted.incrementAndGet());
            TextSizeSupport.refresh(panel);
            panel.setSize(960, 650);
            layoutTree(panel);
            JButton answer = namedButton(panel, "question.answer.0");
            JButton submit = namedButton(panel, "question.submit");
            assertFalse(submit.isEnabled());
            answer.doClick(0);
            submit.doClick(0);
            assertEquals(1, submitted.get());
            assertEquals(0, panel.committedAnswerIndex());
        });
    }

    @Test public void guidePagesAndAdminLoginScaleWhenCreatedAtLargestSize() throws Exception {
        setSize(AccessibilitySettings.TextSize.EXTRA_LARGE);
        SwingUtilities.invokeAndWait(() -> {
            var guide = new HowToPlayDialog.GuidePanel(() -> {});
            JScrollPane guideScroll = TextSizeSupport.content(guide);
            layout(guideScroll, 1000, 650);
            guide.showTopic(HowToPlayDialog.Topic.QUESTIONS);
            layout(guideScroll, 1000, 650);
            assertEquals(HowToPlayDialog.Topic.QUESTIONS, guide.activeTopic());
            assertTrue(guide.nextButton().getFont().getSize() > 13);
            var login = new AdminLoginDialog.LoginForm((u,p) -> false, new boolean[1], () -> {});
            JScrollPane loginScroll = TextSizeSupport.content(login);
            layout(loginScroll, 620, 500);
            JTextField input = first(login, JTextField.class);
            assertTrue(input.getFont().getSize() > 15);
        });
    }

    @Test public void enlargedResultsStillExposeBothActions() throws Exception {
        setSize(AccessibilitySettings.TextSize.EXTRA_LARGE);
        SwingUtilities.invokeAndWait(() -> {
            AtomicInteger exits = new AtomicInteger();
            var panel = (GameResultsDialog.ResultsPanel) GameResultsDialog.createContent(
                    List.of(new Player("A","Red"), new Player("B","Blue")),
                    "Easy", "00:01:00", true, exits::incrementAndGet, exits::incrementAndGet);
            JScrollPane scroll = TextSizeSupport.designContent(panel);
            layout(scroll, 800, 600);
            assertFalse(scroll.getHorizontalScrollBar().isVisible());
            assertTrue(findButton(panel,"View Final Board").getWidth() > 0);
            assertTrue(findButton(panel,"Back to Game Setup").getWidth() > 0);
            panel.stopAnimation();
        });
    }

    @Test public void gameplayKeepsBoardAndRollControlsTogetherAtLargestSize() throws Exception {
        setSize(AccessibilitySettings.TextSize.EXTRA_LARGE);
        SwingUtilities.invokeAndWait(() -> {
            var dice = new DicePanel(null, true);
            var sidebar = new GameSidebarPanel(
                    List.of(new Player("A", "Red"), new Player("B", "Blue")), dice);
            JPanel board = new JPanel();
            var play = new GameFrame.GamePlayPanel(board, sidebar, null, () -> {});
            JScrollPane scroll = TextSizeSupport.content(play);
            layout(scroll, 1500, 900);
            assertFalse(scroll.getHorizontalScrollBar().isVisible());
            assertTrue(board.getWidth() > 300);
            assertTrue(board.getHeight() > 300);
            assertTrue(dice.getFont().getSize() > 12);
        });
    }

    @Test public void questionManagerKeepsListRowsAndScalesHtmlText() throws Exception {
        setSize(AccessibilitySettings.TextSize.EXTRA_LARGE);
        SwingUtilities.invokeAndWait(() -> {
            Question question = new Question("TEXT_TEST", "Example question",
                    List.of("A", "B", "C", "D"), 0, "Example explanation",
                    "Easy", "Tests", "Tests");
            var content = QuestionManagerDialog.createContent(null, () -> List.of(question),
                    c -> false, (c,q) -> false, (c,q) -> false, (c,q) -> false,
                    title -> {}, () -> {});
            JScrollPane scroll = TextSizeSupport.content(content.root());
            layout(scroll, 1240, 850);
            JList<?> list = first(content.root(), JList.class);
            assertEquals(66, list.getFixedCellHeight());
            list.setSelectedIndex(0);
            JEditorPane details = first(content.root(), JEditorPane.class);
            assertTrue(details.getText().contains("Example question"));
            try {
                var document = (javax.swing.text.html.HTMLDocument) details.getDocument();
                int position = document.getText(0, document.getLength()).indexOf("Example question");
                assertTrue(position >= 0);
                var attributes = document.getParagraphElement(position).getAttributes();
                assertTrue(document.getStyleSheet().getFont(attributes).getSize() > 19);
            } catch (javax.swing.text.BadLocationException ex) { throw new AssertionError(ex); }
        });
    }

    private static void layout(JScrollPane scroll, int width, int height) {
        scroll.setSize(width, height);
        // Match Swing's validation passes, including a changed viewport extent.
        for (int i=0; i<4; i++) layoutTree(scroll);
    }

    private static void layoutTree(Container c) {
        c.doLayout();
        for (Component child : c.getComponents())
            if (child instanceof Container nested) layoutTree(nested);
    }

    private static JButton findButton(Container root, String text) {
        for (Component child : root.getComponents()) {
            if (child instanceof JButton b && text.equals(b.getText())) return b;
            if (child instanceof Container nested) {
                JButton button = findButton(nested,text);
                if (button != null) return button;
            }
        }
        return null;
    }

    private static JButton namedButton(Container root, String name) {
        for (Component child : root.getComponents()) {
            if (child instanceof JButton b && name.equals(b.getName())) return b;
            if (child instanceof Container nested) {
                JButton button = namedButton(nested,name);
                if (button != null) return button;
            }
        }
        return null;
    }

    private static <T extends Component> T first(Container root, Class<T> type) {
        for (Component child : root.getComponents()) {
            if (type.isInstance(child)) return type.cast(child);
            if (child instanceof Container nested) {
                T result = first(nested, type);
                if (result != null) return result;
            }
        }
        return null;
    }
}
