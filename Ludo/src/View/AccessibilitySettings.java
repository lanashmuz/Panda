package View;

import java.awt.Window;
import java.awt.GraphicsEnvironment;
import java.awt.Toolkit;
import java.awt.AWTEvent;
import java.awt.event.WindowEvent;
import java.util.Objects;
import java.util.prefs.Preferences;
import javax.swing.RootPaneContainer;
import javax.swing.SwingUtilities;

/** Stores accessibility preferences independently of gameplay state. */
public final class AccessibilitySettings {
    public enum TextSize {
        STANDARD("Standard"), LARGE("Large"), EXTRA_LARGE("Extra large");

        private final String label;
        TextSize(String label) { this.label = label; }
        @Override public String toString() { return label; }
    }

    private static final Preferences PREFS =
            Preferences.userNodeForPackage(AccessibilitySettings.class).node("accessibility");
    private static volatile boolean colorblindMode = PREFS.getBoolean("colorblindFriendly", false);
    private static volatile boolean highContrastMode = PREFS.getBoolean("highContrast", false);
    private static volatile boolean reducedMotionMode = PREFS.getBoolean("reducedMotion", false);
    static final String MOTION_PROPERTY = "panda.accessibility.reducedMotion";

    static {
        // Apply persisted preferences to windows created after a mode change.
        if (!GraphicsEnvironment.isHeadless()) {
            Toolkit.getDefaultToolkit().addAWTEventListener(event -> {
                if (event instanceof WindowEvent e && e.getID() == WindowEvent.WINDOW_OPENED
                        && e.getWindow() instanceof RootPaneContainer root
                        && highContrastMode) {
                    GameTheme.refreshColors(root.getRootPane());
                    root.getRootPane().repaint();
                }
            }, AWTEvent.WINDOW_EVENT_MASK);
        }
    }

    private final boolean colorblindFriendly;
    private final boolean highContrast;
    private final boolean reducedMotion;
    private final TextSize textSize;

    public AccessibilitySettings(boolean colorblindFriendly, boolean highContrast,
            boolean reducedMotion, TextSize textSize) {
        this.colorblindFriendly = colorblindFriendly;
        this.highContrast = highContrast;
        this.reducedMotion = reducedMotion;
        this.textSize = Objects.requireNonNull(textSize);
    }

    public boolean isColorblindFriendly() { return colorblindFriendly; }
    public static boolean isColorblindModeEnabled() { return colorblindMode; }
    public boolean isHighContrast() { return highContrast; }
    public static boolean isHighContrastModeEnabled() { return highContrastMode; }
    public boolean isReducedMotion() { return reducedMotion; }
    public static boolean isReducedMotionEnabled() { return reducedMotionMode; }
    public TextSize getTextSize() { return textSize; }

    public static AccessibilitySettings load() {
        TextSize size;
        try {
            size = TextSize.valueOf(PREFS.get("textSize", TextSize.STANDARD.name()));
        } catch (IllegalArgumentException ex) {
            size = TextSize.STANDARD;
        }
        return new AccessibilitySettings(
                PREFS.getBoolean("colorblindFriendly", false),
                PREFS.getBoolean("highContrast", false),
                PREFS.getBoolean("reducedMotion", false), size);
    }

    public void save() throws java.util.prefs.BackingStoreException {
        PREFS.putBoolean("colorblindFriendly", colorblindFriendly);
        PREFS.putBoolean("highContrast", highContrast);
        PREFS.putBoolean("reducedMotion", reducedMotion);
        PREFS.put("textSize", textSize.name());
        PREFS.flush();
        boolean changed = colorblindMode != colorblindFriendly || highContrastMode != highContrast
                || reducedMotionMode != reducedMotion;
        colorblindMode = colorblindFriendly;
        highContrastMode = highContrast;
        reducedMotionMode = reducedMotion;
        if (changed) {
            SwingUtilities.invokeLater(() -> {
                for (Window window : Window.getWindows()) {
                    if (window.isDisplayable() && window instanceof RootPaneContainer root) {
                        GameTheme.refreshColors(root.getRootPane());
                        root.getRootPane().putClientProperty(GameTheme.PALETTE_PROPERTY,
                                (colorblindMode ? 1 : 0) | (highContrastMode ? 2 : 0));
                        root.getRootPane().putClientProperty(MOTION_PROPERTY, reducedMotionMode);
                        root.getRootPane().revalidate();
                        root.getRootPane().repaint();
                    }
                }
            });
        }
    }
}
