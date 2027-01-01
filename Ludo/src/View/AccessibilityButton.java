package View;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Graphics;
import java.awt.Graphics2D;

import javax.swing.JButton;
import javax.swing.SwingUtilities;

/** Reusable keyboard-accessible button for the game and main menu. */
final class AccessibilityButton extends JButton {
    private static final long serialVersionUID = 1L;

    AccessibilityButton() {
        setOpaque(false);
        setContentAreaFilled(false);
        setBorderPainted(false);
        setFocusPainted(false);
        setRolloverEnabled(true);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setToolTipText("Accessibility settings");
        getAccessibleContext().setAccessibleName("Accessibility settings");
        addActionListener(e -> AccessibilityDialog.showDialog(
                SwingUtilities.getWindowAncestor(this)));
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics.create();
        GameTheme.configure(g);
        int size = Math.min(getWidth(), getHeight());
        if (size <= 0) {
            g.dispose();
            return;
        }
        g.translate((getWidth() - size) / 2.0, (getHeight() - size) / 2.0);
        g.scale(size / 36.0, size / 36.0);
        g.setColor(GameTheme.contrastColor(getModel().isPressed() || getModel().isRollover()
                ? GameTheme.NAVY_LIGHT : GameTheme.NAVY));
        g.fillOval(2, 2, 32, 32);
        g.setColor(GameTheme.GOLD);
        g.setStroke(new BasicStroke(hasFocus() ? 3f : 1.8f));
        g.drawOval(2, 2, 32, 32);

        // Universal accessibility figure.
        g.setColor(Color.WHITE);
        g.fillOval(15, 7, 6, 6);
        g.setStroke(new BasicStroke(2.4f, BasicStroke.CAP_ROUND,
                BasicStroke.JOIN_ROUND));
        g.drawLine(9, 15, 18, 17);
        g.drawLine(18, 17, 27, 15);
        g.drawLine(18, 16, 18, 22);
        g.drawLine(18, 22, 13, 29);
        g.drawLine(18, 22, 23, 29);
        g.dispose();
    }
}
