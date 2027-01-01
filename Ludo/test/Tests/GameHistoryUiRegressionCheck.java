package Tests;

import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GraphicsEnvironment;
import java.awt.Image;
import java.awt.Rectangle;
import java.awt.event.MouseEvent;
import java.lang.reflect.Method;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;

import Model.GameResult;
import Model.GameResultCsvReader;
import Model.GameResultCsvWriter;
import View.GameHistoryFrame;

/** Isolated regression checks for the redesigned Game History screen. */
public class GameHistoryUiRegressionCheck {

    private static final String[] COLUMNS = {
            "Game ID", "Difficulty", "Timestamp", "1st Place",
            "2nd Place", "3rd Place", "4th Place", "Duration"
    };

    private static final LocalDateTime TIME =
            LocalDateTime.of(2026, 12, 18, 16, 8, 9);

    public static void main(String[] args) throws Exception {
        URL icon = GameHistoryFrame.class.getResource("/View/Images/panda_app_icon.png");
        check(icon != null, "Panda icon resource exists");

        if (Arrays.asList(args).contains("--headless")) {
            // Optional layout-only preflight, without constructing a JFrame.
            SwingUtilities.invokeAndWait(() -> {
                try {
                    checkHeadlessLayout(icon);
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            });
            System.out.println("HEADLESS LAYOUT CHECK PASSED (desktop checks not run)");
            return;
        }

        if (GraphicsEnvironment.isHeadless()) {
            throw new IllegalStateException("Run this test with a desktop display.");
        }

        Path directory = Files.createTempDirectory("panda-history-ui-");
        Path csv = directory.resolve("history.csv");

        try {
            SwingUtilities.invokeAndWait(() -> {
                GameHistoryFrame frame = new GameHistoryFrame(csv);
                try {
                    runChecks(frame, csv, icon);
                } catch (Exception e) {
                    throw new RuntimeException(e);
                } finally {
                    frame.dispose();
                }
            });
        } finally {
            Files.deleteIfExists(csv);
            Files.deleteIfExists(directory);
        }

        System.out.println("GAME HISTORY UI REGRESSION PASSED");
        System.out.println("Temporary history removed; production files untouched.");
        System.out.println("Verify the Windows taskbar icon manually in the real game.");
    }

    private static void runChecks(GameHistoryFrame frame, Path csv, URL icon)
            throws Exception {
        Image actual = frame.getIconImage();
        Image expected = new ImageIcon(icon).getImage();
        check(actual != null && actual.getWidth(null) == expected.getWidth(null)
                && actual.getHeight(null) == expected.getHeight(null),
                "History frame uses the Panda icon resource");

        frame.setSize(1280, 720);
        frame.setVisible(true);
        JTable table = find(frame, JTable.class);
        JScrollPane scroll = tableScrollPane(table);
        JButton refresh = findButton(frame, "Refresh");
        JButton back = findButton(frame, "\u2190  Back to Main Menu");

        refresh.doClick();
        checkState(frame, 0, "No access to the history file.");
        check(Files.notExists(csv), "Missing history: refresh does not create files");

        Files.writeString(csv, GameResultCsvReader.HEADER + "\n", StandardCharsets.UTF_8);
        refresh.doClick();
        checkState(frame, 0, "No completed games found in history.");
        Files.writeString(csv, "", StandardCharsets.UTF_8);
        refresh.doClick();
        checkState(frame, 0, "No completed games found in history.");
        System.out.println("PASS: missing, empty and header-only histories");

        GameResultCsvWriter writer = new GameResultCsvWriter(csv);
        writer.append(new GameResult(1, "Easy", TIME, List.of("Alice", "Bob, Jr."), 90));
        writer.append(new GameResult(3, "Medium", TIME,
                List.of("A < B & C", "Charlie", "Dani"), 3601));
        writer.append(new GameResult(6, "Hard", TIME,
                List.of("First \"quoted\" name", "Ben", "Third", "Fourth"), 450));

        byte[] valid = Files.readAllBytes(csv);
        refresh.doClick();
        checkState(frame, 3, "Loaded 3 completed game(s).");
        check(table.getColumnCount() == COLUMNS.length, "Eight columns retained");
        for (int i = 0; i < COLUMNS.length; i++) {
            check(COLUMNS[i].equals(table.getColumnName(i)), "Column " + i + " unchanged");
        }
        checkRow(table, 0, 1L, "Easy", "18/12/2026 16:08:09",
                "Alice", "Bob, Jr.", "-", "-", "00:01:30");
        checkRow(table, 1, 3L, "Medium", "18/12/2026 16:08:09",
                "A < B & C", "Charlie", "Dani", "-", "01:00:01");
        checkRow(table, 2, 6L, "Hard", "18/12/2026 16:08:09",
                "First \"quoted\" name", "Ben", "Third", "Fourth", "00:07:30");
        refresh.doClick();
        checkState(frame, 3, "Loaded 3 completed game(s).");
        check(Arrays.equals(valid, Files.readAllBytes(csv)), "Refresh is read-only");
        System.out.println("PASS: all columns, values, rankings, order and read-only refresh");

        layout(frame);
        checkLayout(table, scroll, true);
        checkHeaderAfterFontChange(frame, back, refresh);
        checkTooltip(table);
        frame.setSize(frame.getMinimumSize());
        layout(frame);
        checkLayout(table, scroll, false);
        checkButtonFits(back);
        checkButtonFits(refresh);
        frame.setSize(1280, 720);
        layout(frame);
        checkLayout(table, scroll, true);
        System.out.println("PASS: wide and minimum-width layouts, complete button labels, scroll and long-name tooltip");

        writer.append(new GameResult(7, "Easy", TIME, List.of("New", "Player"), 1));
        valid = Files.readAllBytes(csv);
        refresh.doClick();
        checkState(frame, 4, "Loaded 4 completed game(s).");
        checkRow(table, 3, 7L, "Easy", "18/12/2026 16:08:09",
                "New", "Player", "-", "-", "00:00:01");
        System.out.println("PASS: newly saved result appears on Refresh");

        Files.writeString(csv, new String(valid, StandardCharsets.UTF_8)
                + "8,medium,31/02/2026;13:05:09,A,B,,,00:01:00\n",
                StandardCharsets.UTF_8);
        byte[] corrupt = Files.readAllBytes(csv);
        refresh.doClick();
        checkState(frame, 0, "No access to the history file.");
        check(Arrays.equals(corrupt, Files.readAllBytes(csv)), "Corrupted history untouched");

        Files.write(csv, valid);
        refresh.doClick();
        checkState(frame, 4, "Loaded 4 completed game(s).");
        check(Arrays.equals(valid, Files.readAllBytes(csv)), "Repaired history untouched");
        System.out.println("PASS: invalid history warning and recovery");

        AtomicInteger navigation = new AtomicInteger();
        frame.setOnBackToMainMenu(navigation::incrementAndGet);
        back.doClick();
        check(navigation.get() == 1, "Back callback invoked exactly once");
        check(Arrays.equals(valid, Files.readAllBytes(csv)), "Navigation does not write CSV");
        System.out.println("PASS: Back to Main Menu preserves history and calls navigation");
    }

    private static void checkHeadlessLayout(URL icon) throws Exception {
        DefaultTableModel model = new DefaultTableModel(COLUMNS, 0);
        model.addRow(new Object[] { 1L, "Easy", "18/12/2026 16:08:09",
                "Alice", "Bob", "-", "-", "00:00:01" });
        model.addRow(new Object[] { 3L, "Medium", "18/12/2026 16:08:09",
                "A < B & C", "Charlie", "Dani", "-", "01:00:01" });
        AtomicInteger backs = new AtomicInteger();
        AtomicInteger refreshes = new AtomicInteger();
        Method method = GameHistoryFrame.class.getDeclaredMethod("createContent",
                URL.class, DefaultTableModel.class, JLabel.class,
                Runnable.class, Runnable.class);
        method.setAccessible(true);
        JPanel root = (JPanel) method.invoke(null, icon, model,
                new JLabel("Loaded 2 completed game(s)."),
                (Runnable) backs::incrementAndGet, (Runnable) refreshes::incrementAndGet);
        JTable table = find(root, JTable.class);
        JScrollPane scroll = tableScrollPane(table);
        root.setSize(new Dimension(1280, 720));
        layout(root);
        checkLayout(table, scroll, true);
        checkTooltip(table);
        root.setSize(new Dimension(780, 480));
        layout(root);
        checkLayout(table, scroll, false);
        JButton back = findButton(root, "\u2190  Back to Main Menu");
        JButton refresh = findButton(root, "Refresh");
        checkButtonFits(back);
        checkButtonFits(refresh);
        back.doClick();
        refresh.doClick();
        check(backs.get() == 1 && refreshes.get() == 1, "Button actions connected");
        root.setSize(new Dimension(1280, 720));
        layout(root);
        checkLayout(table, scroll, true);
        checkHeaderAfterFontChange(root, back, refresh);
        System.out.println("PASS: heading, controls, scrolling, resizing and tooltip");
    }

    // The history screen is wrapped in an additional accessibility scroll pane.
    private static JScrollPane tableScrollPane(JTable table) {
        check(table != null, "History table exists");
        JScrollPane scroll = (JScrollPane) SwingUtilities.getAncestorOfClass(
                JScrollPane.class, table);
        check(scroll != null && scroll.getViewport().getView() == table,
                "History table has its own scroll pane");
        return scroll;
    }

    private static void checkLayout(JTable table, JScrollPane scroll, boolean wide) {
        check(scroll.getColumnHeader() != null
                && scroll.getColumnHeader().getView() == table.getTableHeader()
                && table.getTableHeader().getHeight() > 0, "Table header visible");
        check(table.getColumnCount() == 8, "Columns remain available after resize");
        if (wide) {
            check(table.getScrollableTracksViewportWidth(), "Wide table fits viewport");
            check(!scroll.getHorizontalScrollBar().isVisible(), "No wide horizontal scrollbar");
        } else {
            check(!table.getScrollableTracksViewportWidth(), "Narrow table allows scrolling");
            check(scroll.getHorizontalScrollBar().isVisible(), "Narrow horizontal scrollbar visible");
        }
    }

    private static void checkTooltip(JTable table) {
        Rectangle r = table.getCellRect(1, 3, true);
        MouseEvent event = new MouseEvent(table, MouseEvent.MOUSE_MOVED,
                System.currentTimeMillis(), 0, r.x + 5, r.y + 5, 0, false);
        String tip = table.getToolTipText(event);
        check(tip != null && tip.contains("A &lt; B &amp; C"), "Escaped full-name tooltip");
    }

    // A late change of font metrics (for example on a scaled display) must not
    // leave a button wider than its parent container.
    private static void checkHeaderAfterFontChange(Component root, JButton back, JButton refresh) {
        Font backFont = back.getFont();
        Font refreshFont = refresh.getFont();
        try {
            back.setFont(backFont.deriveFont(backFont.getSize2D() + 3f));
            refresh.setFont(refreshFont.deriveFont(refreshFont.getSize2D() + 3f));
            layout(root);
            checkButtonFits(back);
            checkButtonFits(refresh);
        } finally {
            back.setFont(backFont);
            refresh.setFont(refreshFont);
            layout(root);
        }
        checkButtonFits(back);
        checkButtonFits(refresh);
        System.out.println("PASS: whole button borders remain visible after font metrics change");
    }

    private static void checkButtonFits(JButton button) {
        check(button.getWidth() >= button.getPreferredSize().width
                && button.getHeight() >= button.getPreferredSize().height,
                "Button fits: " + button.getText());

        // Verify the actual button rectangle is not clipped by any JPanel ancestor.
        for (Container parent = button.getParent(); parent instanceof JPanel;
                parent = parent.getParent()) {
            Rectangle bounds = SwingUtilities.convertRectangle(button,
                    new Rectangle(0, 0, button.getWidth(), button.getHeight()), parent);
            check(new Rectangle(0, 0, parent.getWidth(), parent.getHeight()).contains(bounds),
                    "Button border clipped by parent: " + button.getText());
        }

        // The full label must fit with comfortable padding, not just the button itself.
        FontMetrics metrics = button.getFontMetrics(button.getFont());
        check(button.getWidth() >= metrics.stringWidth(button.getText()) + 40,
                "Full button label fits horizontally: " + button.getText());
        check(button.getHeight() >= metrics.getHeight() + 16,
                "Full button label fits vertically: " + button.getText());
    }

    private static void checkState(GameHistoryFrame frame, int count, String status) {
        check(frame.getDisplayedRowCount() == count, "Expected " + count + " displayed rows");
        check(status.equals(frame.getStatusText()), "Expected status: " + status);
    }

    private static void checkRow(JTable table, int row, Object... values) {
        for (int col = 0; col < values.length; col++) {
            check(values[col].equals(table.getValueAt(row, col)),
                    "Unexpected cell at row " + row + ", column " + col);
            check(!table.isCellEditable(row, col), "History cells are read-only");
        }
    }

    private static void layout(Component root) {
        for (int i = 0; i < 4; i++) {
            layoutTree(root);
        }
    }

    private static void layoutTree(Component root) {
        if (root instanceof Container container) {
            container.doLayout();
            for (Component child : container.getComponents()) {
                layoutTree(child);
            }
        }
    }

    private static <T extends Component> T find(Component root, Class<T> type) {
        if (type.isInstance(root)) return type.cast(root);
        if (root instanceof Container container) {
            for (Component child : container.getComponents()) {
                T found = find(child, type);
                if (found != null) return found;
            }
        }
        return null;
    }

    private static JButton findButton(Component root, String text) {
        if (root instanceof JButton button && text.equals(button.getText())) return button;
        if (root instanceof Container container) {
            for (Component child : container.getComponents()) {
                JButton found = findButton(child, text);
                if (found != null) return found;
            }
        }
        return null;
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
