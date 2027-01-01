package View;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.GraphicsEnvironment;
import java.awt.KeyboardFocusManager;
import java.awt.Rectangle;
import java.awt.Window;
import java.util.Objects;

import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JToolTip;
import javax.swing.JViewport;
import javax.swing.Scrollable;
import javax.swing.SwingConstants;
import javax.swing.UIManager;

/** Presentation-only text scaling. Keeps original sizes, so returning to 100% is reversible. */
final class TextSizeSupport {
    static final String PROPERTY = "panda.accessibility.textSize";
    static final String PREVIEW_FONT = "panda.text.preview";
    private static final String BASE_FONT = "panda.text.baseFont";
    private static final String APPLIED = "panda.text.applied";
    private static final String BASE_ROW = "panda.text.baseRow";
    private static Font tooltipBase;

    private TextSizeSupport() { }

    static {
        // Keyboard navigation reveals the focused control when enlarged text requires scrolling.
        if (!GraphicsEnvironment.isHeadless()) {
            KeyboardFocusManager.getCurrentKeyboardFocusManager()
                    .addPropertyChangeListener("focusOwner", e -> {
                        if (factor() > 1 && e.getNewValue() instanceof JComponent focused) {
                            focused.scrollRectToVisible(new Rectangle(0, 0,
                                    focused.getWidth(), focused.getHeight()));
                        }
                    });
        }
    }

    static void refreshTooltips() {
        if (tooltipBase == null) tooltipBase = UIManager.getFont("ToolTip.font");
        if (tooltipBase != null)
            UIManager.put("ToolTip.font", new javax.swing.plaf.FontUIResource(resize(tooltipBase, factor())));
    }

    static double factor() {
        return AccessibilitySettings.activeTextSize().factor();
    }

    static int textPixels(int base) {
        return Math.max(1, (int)Math.round(base * factor()));
    }

    /** Base size follows the font even when a renderer keeps a cached instance. */
    private static final class SizedFont extends Font {
        final Font base;
        SizedFont(Font base, double factor) {
            super(base.deriveFont((float) Math.max(1, base.getSize2D() * factor)));
            this.base = base;
        }
    }

    static Font font(int style, float size) {
        return resize(new Font(Font.SANS_SERIF, style, Math.max(1, Math.round(size))), factor());
    }

    static Font previewFont(int style, float base, AccessibilitySettings.TextSize size) {
        return new Font(Font.SANS_SERIF, style, Math.max(1, Math.round(base * (float) size.factor())));
    }

    private static Font resize(Font font, double factor) {
        return new SizedFont(font instanceof SizedFont original ? original.base : font, factor);
    }

    /** Custom-painted text uses the same preference; drawing coordinates do not. */
    static Font designFont(int style, float size) {
        return font(style, size);
    }

    static JScrollPane content(JComponent root) {
        return createScroll(root, false, false);
    }

    static JScrollPane frameContent(JComponent root) {
        return createScroll(root, false, true);
    }

    static JScrollPane designContent(JComponent root) {
        return createScroll(root, true, true);
    }

    private static JScrollPane createScroll(JComponent root, boolean design, boolean fixedViewport) {
        Sheet sheet = new Sheet(root, design, fixedViewport);
        refresh(root);
        JScrollPane scroll = new JScrollPane(sheet);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.getVerticalScrollBar().setUnitIncrement(24);
        scroll.getHorizontalScrollBar().setUnitIncrement(24);
        return scroll;
    }

    /** Fixed-design and full-screen content always fills the original viewport. */
    private static final class Sheet extends JPanel implements Scrollable {
        private final JComponent content;
        private final boolean design;
        private final boolean fixedViewport;

        Sheet(JComponent content, boolean design, boolean fixedViewport) {
            super(new BorderLayout());
            this.content = content;
            this.design = design;
            this.fixedViewport = fixedViewport;
            setOpaque(false);
            add(content);
        }

        @Override public Dimension getPreferredScrollableViewportSize() {
            return content.getPreferredSize();
        }
        @Override public int getScrollableUnitIncrement(Rectangle visible, int orientation, int direction) {
            return 24;
        }
        @Override public int getScrollableBlockIncrement(Rectangle visible, int orientation, int direction) {
            return Math.max(24, (orientation == SwingConstants.HORIZONTAL ? visible.width : visible.height) - 24);
        }
        @Override public boolean getScrollableTracksViewportWidth() { return true; }
        @Override public boolean getScrollableTracksViewportHeight() {
            return fixedViewport || getParent() instanceof JViewport viewport
                    && viewport.getExtentSize().height >= getPreferredSize().height;
        }
    }

    /** For existing as well as newly constructed windows, including hidden ones. */
    static void refresh(Component component) {
        if (component instanceof JComponent c) {
            refreshFont(c);
            // Keep table and list geometry; only add row height if text would
            // otherwise be cut vertically. Never scale the columns.
            if (c instanceof JTable table) {
                NumberSize previous = (NumberSize)c.getClientProperty(BASE_ROW);
                int current = table.getRowHeight();
                int base = previous != null && previous.applied() == current ? previous.base() : current;
                int target = Math.max(base, table.getFontMetrics(table.getFont()).getHeight() + 4);
                if (target != current) table.setRowHeight(target);
                c.putClientProperty(BASE_ROW, new NumberSize(base, target));
            }
        }
        if (component instanceof Container container)
            for (Component child : container.getComponents()) refresh(child);
        if (component instanceof JScrollPane scroll
                && scroll.getViewport().getView() instanceof Sheet sheet) {
            updateSheetLayout(scroll, sheet);
        }
        if (component instanceof JComponent c) {
            c.revalidate();
            c.repaint();
        }
    }

    /** Revalidate the existing viewport without scaling its geometry. */
    private static void updateSheetLayout(JScrollPane scroll, Sheet sheet) {
        if (scroll.getWidth() <= 0 || scroll.getHeight() <= 0) return;
        // The scrollbar visibility changes the viewport extent; a second pass
        // settles its final dimensions before updating the controls.
        for (int pass = 0; pass < 2; pass++) {
            scroll.doLayout();
            scroll.getViewport().doLayout();
            sheet.doLayout();
        }
        if (sheet.design) layoutDesignChildren(sheet.content);
        scroll.revalidate();
        scroll.repaint();
    }

    private static void layoutDesignChildren(Container container) {
        container.doLayout();
        for (Component child : container.getComponents()) {
            if (child instanceof Container nested) layoutDesignChildren(nested);
        }
    }

    private static void refreshFont(JComponent c) {
        if (c instanceof JToolTip || Boolean.TRUE.equals(c.getClientProperty(PREVIEW_FONT)) || !c.isFontSet()) return;
        Font current = c.getFont();
        if (current == null) return;
        Font base = current instanceof SizedFont sized ? sized.base
                : c.getClientProperty(BASE_FONT) instanceof Font stored
                    && Objects.equals(current, c.getClientProperty(BASE_FONT + APPLIED)) ? stored : current;
        Font result = resize(base, factor());
        c.putClientProperty(BASE_FONT, base);
        c.putClientProperty(BASE_FONT + APPLIED, result);
        if (!current.equals(result)) c.setFont(result);
    }

    private record NumberSize(int base, int applied) { }

    /** Prevent a large label from overflowing a fixed-size custom button. */
    static Font fitFont(Graphics2D graphics, Font font, String text, int width, int height) {
        float size = font.getSize2D();
        if (width <= 0 || height <= 0) return font.deriveFont(1f);
        while (size > 1) {
            Font candidate = font.deriveFont(size);
            FontMetrics fm = graphics.getFontMetrics(candidate);
            if (fm.stringWidth(text) <= width && fm.getHeight() <= height) return candidate;
            size -= 1;
        }
        return font.deriveFont(1f);
    }

    static void limitToScreen(Window window) {
        Rectangle usable = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        window.setSize(Math.min(window.getWidth(), Math.max(1, usable.width - 24)),
                Math.min(window.getHeight(), Math.max(1, usable.height - 32)));
    }
}
