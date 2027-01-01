package View;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JList;
import javax.swing.plaf.basic.BasicComboBoxUI;
import javax.swing.plaf.basic.BasicComboPopup;
import javax.swing.plaf.basic.ComboPopup;

/** Shared, keyboard-accessible environment picker for setup and gameplay. */
public final class EnvironmentSelector extends JComboBox<GameEnvironment> {
    private static final long serialVersionUID = 1L;
    private boolean hovered;

    public EnvironmentSelector() {
        super(GameEnvironment.values());
        setUI(new SelectorUI());
        setOpaque(false);
        setBorder(BorderFactory.createEmptyBorder(2, 5, 2, 3));
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setFont(GameTheme.font(Font.BOLD, 13));
        setRenderer(new EnvironmentRenderer());
        setMaximumRowCount(GameEnvironment.values().length);
        setToolTipText("Choose a game environment");
        getAccessibleContext().setAccessibleName("Environment");
        addMouseListener(new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent e) {
                hovered = true;
                repaint();
            }
            @Override public void mouseExited(MouseEvent e) {
                hovered = false;
                repaint();
            }
        });
    }

    @Override protected void paintComponent(Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics.create();
        GameTheme.configure(g);
        g.setColor(GameTheme.darkSurface(hovered ? new Color(0xEDF3FA) : GameTheme.SURFACE));
        g.fillRoundRect(1, 1, getWidth() - 2, getHeight() - 2, 12, 12);
        boolean focused = hasFocus() || isPopupVisible();
        g.setColor(focused ? GameTheme.focusColor(GameTheme.BLUE)
                : GameTheme.darkBorder(hovered ? new Color(0x7599BC) : GameTheme.BORDER));
        g.setStroke(new BasicStroke(focused ? 2f : 1.2f));
        g.drawRoundRect(1, 1, getWidth() - 3, getHeight() - 3, 12, 12);
        g.dispose();
        super.paintComponent(graphics);
    }

    private final class SelectorUI extends BasicComboBoxUI {
        @Override protected JButton createArrowButton() {
            JButton arrow = new JButton() {
                @Override protected void paintComponent(Graphics graphics) {
                    Graphics2D g = (Graphics2D) graphics.create();
                    GameTheme.configure(g);
                    int cx = getWidth() / 2, cy = getHeight() / 2;
                    g.setColor(GameTheme.darkBorder(GameTheme.BORDER));
                    g.drawLine(0, 6, 0, Math.max(6, getHeight() - 7));
                    g.setColor(GameTheme.darkText(GameTheme.NAVY));
                    g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    if (EnvironmentSelector.this.isPopupVisible()) {
                        g.drawPolyline(new int[]{cx - 4, cx, cx + 4},
                                new int[]{cy + 2, cy - 2, cy + 2}, 3);
                    } else {
                        g.drawPolyline(new int[]{cx - 4, cx, cx + 4},
                                new int[]{cy - 2, cy + 2, cy - 2}, 3);
                    }
                    g.dispose();
                }
            };
            arrow.setOpaque(false);
            arrow.setContentAreaFilled(false);
            arrow.setBorderPainted(false);
            arrow.setFocusable(false);
            arrow.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            return arrow;
        }

        @Override public void paintCurrentValueBackground(Graphics g, Rectangle bounds, boolean hasFocus) {
            // The rounded background is painted by the selector itself.
        }

        @Override public void paintCurrentValue(Graphics g, Rectangle bounds, boolean hasFocus) {
            Component cell = comboBox.getRenderer().getListCellRendererComponent(
                    listBox, (GameEnvironment) getSelectedItem(), -1, false, false);
            currentValuePane.paintComponent(g, cell, EnvironmentSelector.this,
                    bounds.x, bounds.y, bounds.width, bounds.height, true);
        }

        @Override protected ComboPopup createPopup() {
            BasicComboPopup popup = new BasicComboPopup(comboBox) {
                @Override protected Rectangle computePopupBounds(int x, int y, int w, int h) {
                    FontMetrics fm = EnvironmentSelector.this.getFontMetrics(EnvironmentSelector.this.getFont());
                    int textWidth = 0;
                    for (GameEnvironment environment : GameEnvironment.values()) {
                        textWidth = Math.max(textWidth, fm.stringWidth(environment.toString()));
                    }
                    return super.computePopupBounds(x, y, Math.max(w, textWidth + 106), h);
                }
            };
            popup.setBorder(GameTheme.lineBorder(GameTheme.BORDER, 1, true));
            return popup;
        }
    }

    private final class EnvironmentRenderer extends DefaultListCellRenderer {
        @Override public Component getListCellRendererComponent(JList<?> list, Object value,
                int index, boolean isSelected, boolean cellHasFocus) {
            super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
            GameEnvironment environment = value instanceof GameEnvironment selected
                    ? selected : GameEnvironment.CLASSIC;
            boolean inPopup = index >= 0;
            boolean highlighted = inPopup && isSelected;
            setText(environment.toString());
            setFont(EnvironmentSelector.this.getFont());
            int thumbnailHeight = inPopup ? 38 : Math.max(14, Math.min(30, EnvironmentSelector.this.getHeight() - 10));
            int thumbnailWidth = inPopup ? 64 : thumbnailHeight * 5 / 3;
            int available = EnvironmentSelector.this.getWidth();
            int textWidth = getFontMetrics(getFont()).stringWidth(environment.toString());
            // Prioritize the environment name at narrow widths and enlarged text sizes.
            boolean showThumbnail = inPopup || available == 0
                    || available >= textWidth + thumbnailWidth + EnvironmentSelector.this.getHeight() + 19;
            setIcon(showThumbnail ? new EnvironmentThumbnail(environment, thumbnailWidth, thumbnailHeight) : null);
            setIconTextGap(inPopup ? 10 : 7);
            setBorder(BorderFactory.createEmptyBorder(inPopup ? 5 : 0, 4, inPopup ? 5 : 0, 4));
            setOpaque(inPopup);
            setBackground(GameTheme.darkSurface(highlighted ? GameTheme.PRIMARY : GameTheme.SURFACE));
            setForeground(GameTheme.darkText(highlighted ? Color.WHITE : GameTheme.TEXT));
            if (GameTheme.highContrast() && highlighted) {
                setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(GameTheme.focusColor(GameTheme.BLUE), 2),
                        BorderFactory.createEmptyBorder(3, 2, 3, 2)));
            }
            return this;
        }
    }

    private static final class EnvironmentThumbnail implements Icon {
        private final GameEnvironment environment;
        private final int width;
        private final int height;

        EnvironmentThumbnail(GameEnvironment environment, int width, int height) {
            this.environment = environment;
            this.width = width;
            this.height = height;
        }

        @Override public int getIconWidth() { return width; }
        @Override public int getIconHeight() { return height; }

        @Override public void paintIcon(Component c, Graphics graphics, int x, int y) {
            Graphics2D g = (Graphics2D) graphics.create();
            GameTheme.configure(g);
            g.translate(x, y);
            g.clip(new java.awt.geom.RoundRectangle2D.Double(0, 0, width, height, 7, 7));
            g.setPaint(new GradientPaint(0, 0, environment.backgroundTop, width, height, environment.backgroundBottom));
            g.fillRect(0, 0, width, height);
            if (environment == GameEnvironment.CLASSIC) {
                int side = Math.min(width, height) - 4;
                int left = (width - side) / 2, top = (height - side) / 2;
                int half = side / 2;
                g.setColor(GameTheme.NAVY);
                g.fillRoundRect(left, top, side, side, 3, 3);
                Color[] colors = {GameTheme.GREEN, GameTheme.YELLOW, GameTheme.RED, GameTheme.BLUE};
                for (int i = 0; i < colors.length; i++) {
                    g.setColor(GameTheme.displayColor(colors[i]));
                    g.fillRect(left + 1 + i % 2 * half, top + 1 + i / 2 * half,
                            Math.max(1, half - 2), Math.max(1, half - 2));
                }
            } else {
                EnvironmentBackground.draw(g, environment, width, height);
            }
            g.setColor(GameTheme.darkBorder(GameTheme.BORDER));
            g.drawRoundRect(0, 0, width - 1, height - 1, 7, 7);
            g.dispose();
        }
    }
}
