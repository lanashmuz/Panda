package View;

import java.awt.AWTEvent;
import java.awt.GraphicsEnvironment;
import java.awt.Toolkit;
import java.awt.Window;
import java.awt.event.WindowEvent;
import java.util.Objects;
import java.util.prefs.Preferences;

import javax.swing.JRootPane;
import javax.swing.RootPaneContainer;
import javax.swing.SwingUtilities;

/** Stores accessibility preferences independently of gameplay state. */
public final class AccessibilitySettings {
    public enum TextSize {
        COMPACT("85%", 0.85), SLIGHTLY_SMALL("90%", 0.90),
        STANDARD("100%", 1.0), SLIGHTLY_LARGE("110%", 1.10), LARGE("120%", 1.20),
        VERY_LARGE("135%", 1.35), EXTRA_LARGE("150%", 1.50);

        private final String label;
        private final double factor;
        TextSize(String label, double factor) { this.label = label; this.factor = factor; }
        public double factor() { return factor; }
        @Override public String toString() { return label; }
    }

    private static final Preferences PREFS =
            Preferences.userNodeForPackage(AccessibilitySettings.class).node("accessibility");
    private static volatile boolean colorblindMode = PREFS.getBoolean("colorblindFriendly", false);
    private static volatile boolean highContrastMode = PREFS.getBoolean("highContrast", false);
    private static volatile boolean reducedMotionMode = PREFS.getBoolean("reducedMotion", false);
    private static volatile TextSize activeTextSize = readTextSize();
    static TextSize activeTextSize() { return activeTextSize; }
    static final String MOTION_PROPERTY = "panda.accessibility.reducedMotion";

    static {
        // Apply persisted preferences to windows created after a mode change.
        if (!GraphicsEnvironment.isHeadless()) {
            Toolkit.getDefaultToolkit().addAWTEventListener(event -> {
                if (event instanceof WindowEvent e && e.getID() == WindowEvent.WINDOW_OPENED
                        && e.getWindow() instanceof RootPaneContainer root) {
                    TextSizeSupport.refreshTooltips();
                    refreshWindow(e.getWindow(), root);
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

    private static TextSize readTextSize() {
        try {
            return TextSize.valueOf(PREFS.get("textSize", TextSize.STANDARD.name()));
        } catch (IllegalArgumentException ex) {
            return TextSize.STANDARD;
        }
    }

    public static AccessibilitySettings load() {
        return new AccessibilitySettings(
                PREFS.getBoolean("colorblindFriendly", false),
                PREFS.getBoolean("highContrast", false),
                PREFS.getBoolean("reducedMotion", false), readTextSize());
    }

    public void save() throws java.util.prefs.BackingStoreException {
        PREFS.putBoolean("colorblindFriendly", colorblindFriendly);
        PREFS.putBoolean("highContrast", highContrast);
        PREFS.putBoolean("reducedMotion", reducedMotion);
        PREFS.put("textSize", textSize.name());
        PREFS.flush();
        colorblindMode = colorblindFriendly;
        highContrastMode = highContrast;
        reducedMotionMode = reducedMotion;
        activeTextSize = textSize;
        // Always reapply the preferences on Done, even if this size was already
        // saved. Existing and hidden screens must not keep their old layout.
        Runnable refresh = () -> {
            TextSizeSupport.refreshTooltips();
            for (Window window : Window.getWindows()) {
                if (window.isDisplayable() && window instanceof RootPaneContainer root) {
                    refreshWindow(window, root);
                }
            }
        };
        if (SwingUtilities.isEventDispatchThread()) {
            refresh.run();
        } else {
            SwingUtilities.invokeLater(refresh);
        }
    }

    static void applyPreferences(JRootPane root) {
        GameTheme.refreshColors(root);
        TextSizeSupport.refresh(root);
        root.putClientProperty(TextSizeSupport.PROPERTY, activeTextSize);
        root.putClientProperty(GameTheme.PALETTE_PROPERTY,
                (colorblindMode ? 1 : 0) | (highContrastMode ? 2 : 0));
        root.putClientProperty(MOTION_PROPERTY, reducedMotionMode);
        root.revalidate();
        root.repaint();
    }

    private static void refreshWindow(Window window, RootPaneContainer root) {
        applyPreferences(root.getRootPane());
        // Revalidate from the top-level window, not only the scroll pane.
        window.invalidate();
        window.validate();
        window.repaint();
    }
}
