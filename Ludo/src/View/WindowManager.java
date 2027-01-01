package View;

import java.awt.GraphicsEnvironment;
import java.awt.Rectangle;

import javax.swing.JFrame;

public final class WindowManager {

    private static final Rectangle WINDOW_BOUNDS =
            GraphicsEnvironment.getLocalGraphicsEnvironment()
                    .getMaximumWindowBounds();

    private WindowManager() {
    }

    public static void prepare(JFrame frame) {
        frame.setExtendedState(JFrame.NORMAL);
        frame.setBounds(WINDOW_BOUNDS);
    }

    public static void showMaximized(JFrame frame) {
        prepare(frame);
        GameTheme.refreshColors(frame.getRootPane());
        TextSizeSupport.refresh(frame.getRootPane());
        frame.setVisible(true);
    
        javax.swing.Timer check = new javax.swing.Timer(500, event -> {
            System.out.printf(
                    "%s | expected=%dx%d | actual=%dx%d | content=%dx%d | state=%d%n",
                    frame.getClass().getSimpleName(),
                    WINDOW_BOUNDS.width, WINDOW_BOUNDS.height,
                    frame.getWidth(), frame.getHeight(),
                    frame.getContentPane().getWidth(),
                    frame.getContentPane().getHeight(),
                    frame.getExtendedState());
        });
    
        check.setRepeats(false);
        check.start();
    }

    public static void switchTo(JFrame current, JFrame next) {
        Rectangle bounds = current.getBounds();
    
        next.setExtendedState(JFrame.NORMAL);
        next.setBounds(bounds);
        GameTheme.refreshColors(next.getRootPane());
        TextSizeSupport.refresh(next.getRootPane());
        next.setVisible(true);
    
        javax.swing.SwingUtilities.invokeLater(() -> {
            next.setBounds(bounds);
            next.validate();
            current.setVisible(false);
        });
    }
}
