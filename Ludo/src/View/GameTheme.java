package View;

import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.Map;

import javax.swing.JComponent;

/** Shared visual language for the Panda Ludo Club interface. */
public final class GameTheme {
    public static final Color NAVY = new Color(0x142C4C);
    public static final Color NAVY_LIGHT = new Color(0x1A4B87);
    public static final Color PRIMARY = new Color(0x173E6F);
    public static final Color BACKGROUND = new Color(0xF5F6F8);
    public static final Color SURFACE = Color.WHITE;
    public static final Color TEXT = new Color(0x17263A);
    public static final Color MUTED = new Color(0x536579);
    public static final Color BORDER = new Color(0xD6DFE9);
    public static final Color RED = new Color(0xCC2E3D);
    public static final Color BLUE = new Color(0x2465C6);
    public static final Color GREEN = new Color(0x168349);
    public static final Color YELLOW = new Color(0xE6B522);
    public static final Color GOLD = new Color(0xF0BD2A);
    public static final java.util.List<Color> PLAYER_COLORS = java.util.List.of(RED, BLUE, GREEN, YELLOW);
    public static final int CORNER_RADIUS = 16;

    // Canonical player colors stay unchanged; only the displayed palette varies.
    private static final java.util.List<Color> ACCESSIBLE_PLAYER_COLORS = java.util.List.of(
            new Color(0xD55E00), new Color(0x0072B2),
            new Color(0x009E73), new Color(0xF0E442));
    private static final java.util.List<Color> HIGH_CONTRAST_PLAYER_COLORS = java.util.List.of(
            new Color(0xFF7180), new Color(0x68B5FF),
            new Color(0x52E38B), new Color(0xFFE85B));
    private static final java.util.List<Color> COMBINED_PLAYER_COLORS = java.util.List.of(
            new Color(0xFF9D45), new Color(0x68B5FF),
            new Color(0x4EE9BC), new Color(0xFFF176));
    private static final java.util.List<String> PLAYER_NAMES =
            java.util.List.of("Red", "Blue", "Green", "Yellow");

    // Alternate UI shades for difficulty tiles, status text and feedback.
    private static final Map<Color, Color> ACCESSIBLE_SHADES = Map.ofEntries(
            Map.entry(new Color(0xBCE8CB), new Color(0xB6E3D5)),
            Map.entry(new Color(0xFFD985), new Color(0xBEDDF6)),
            Map.entry(new Color(0xF4B5C0), new Color(0xF7C4A4)),
            Map.entry(new Color(0xE3F4EB), new Color(0xE0F4EF)),
            Map.entry(new Color(0xFFF0CE), new Color(0xE4EFFB)),
            Map.entry(new Color(0xFBE6E8), new Color(0xFBE9DE)),
            Map.entry(new Color(0x176B43), new Color(0x006449)),
            Map.entry(new Color(0x815916), new Color(0x00568A)),
            Map.entry(new Color(0xAD3342), new Color(0x9B4300)),
            Map.entry(new Color(0xB77A13), new Color(0x0072B2)),
            Map.entry(new Color(0xA72D3B), new Color(0x994300)),
            Map.entry(new Color(0xFDECEF), new Color(0xFCECE0)),
            Map.entry(new Color(0x1C54A8), new Color(0x005B91)),
            Map.entry(new Color(0x6497DE), new Color(0x69B0D6)),
            Map.entry(new Color(0xBFD5F6), new Color(0xB6D9EE)),
            Map.entry(new Color(0xAC3040), new Color(0x994300)),
            Map.entry(new Color(0x147347), new Color(0x006449)),
            Map.entry(new Color(0xF4B7BE), new Color(0xF7C4A4)),
            Map.entry(new Color(0xF6C1C7), new Color(0xFFD5BB)),
            Map.entry(new Color(0xDB4F60), new Color(0xD55E00)),
            Map.entry(new Color(0xDFF4E8), new Color(0xDDF3EC)),
            Map.entry(new Color(0x29975C), new Color(0x007D5B)),
            Map.entry(new Color(0xFBE4E4), new Color(0xFCE8DC)),
            Map.entry(new Color(0xCF4444), new Color(0xB74D00)),
            Map.entry(new Color(0x1C4A3B), new Color(0x174C40)),
            Map.entry(new Color(0x593341), new Color(0x5C3822)),
            Map.entry(new Color(0x83DEAA), new Color(0x8AE6CB)),
            Map.entry(new Color(0xFFAFB8), new Color(0xFFD1A8)),
            Map.entry(new Color(0x12683A), new Color(0x006449)),
            Map.entry(new Color(0xB02020), new Color(0x994300)),
            Map.entry(new Color(0xEBFAF0), new Color(0xE2F5EF)),
            Map.entry(new Color(0x96D2A9), new Color(0x78C9AD)),
            Map.entry(new Color(0xB94E59), new Color(0xA84C00)),
            Map.entry(new Color(0xFF989C), new Color(0xFFBD8D)),
            Map.entry(new Color(0x147F83), new Color(0x007D72)),
            Map.entry(new Color(0x583544), new Color(0x753400)),
            Map.entry(new Color(0xE89BA6), new Color(0xD55E00)),
            Map.entry(new Color(0xE4EEFD), new Color(0xE1EFF8)));

    // Neutral colors only: preserve all player identities, question and status accents.
    private static final Map<Color, Color> CONTRAST_NEUTRALS = Map.ofEntries(
            Map.entry(NAVY, Color.BLACK),
            Map.entry(NAVY_LIGHT, new Color(0x162436)),
            Map.entry(PRIMARY, new Color(0x102033)),
            Map.entry(BACKGROUND, Color.WHITE),
            Map.entry(TEXT, Color.BLACK),
            Map.entry(MUTED, Color.BLACK),
            Map.entry(BORDER, new Color(0x252525)),
            Map.entry(new Color(0xE9EFF6), Color.WHITE),
            Map.entry(new Color(0xF7F9FC), Color.WHITE),
            Map.entry(new Color(0xF4F7FB), Color.WHITE),
            Map.entry(new Color(0xF5F8FC), Color.WHITE),
            Map.entry(new Color(0xF1F5FA), Color.WHITE),
            Map.entry(new Color(0xECF1F7), Color.WHITE),
            Map.entry(new Color(0x10294F), Color.BLACK),
            Map.entry(new Color(0x10263D), Color.BLACK),
            Map.entry(new Color(0x10263F), Color.BLACK),
            Map.entry(new Color(0x101F37), Color.BLACK),
            Map.entry(new Color(0xBCD0E4), Color.WHITE),
            Map.entry(new Color(0xDFEAF7), Color.WHITE),
            Map.entry(new Color(0x7599BC), Color.WHITE),
            Map.entry(new Color(0x1C3859), new Color(0x162436)));

    static final String PALETTE_PROPERTY = "panda.theme.palette";
    private static final String ORIGINAL_FOREGROUND = "panda.theme.foreground";
    private static final String ORIGINAL_BACKGROUND = "panda.theme.background";

    private static final String CONTRAST_FOREGROUND = "panda.contrast.originalForeground";
    private static final String CONTRAST_BACKGROUND = "panda.contrast.originalBackground";
    private static final String APPLIED_SUFFIX = ".applied";

    private static final String DARK_FOREGROUND = "panda.theme.darkForeground";
    private static final String DARK_BACKGROUND = "panda.theme.darkBackground";
    private static final Color CONTRAST_ACTION = Color.YELLOW;
    private static final Color CONTRAST_FOCUS = Color.CYAN;

    private GameTheme() { }

    static boolean highContrast() {
        return AccessibilitySettings.isHighContrastModeEnabled();
    }

    /** Explicit roles keep text on dark cards distinct from text on white input fields. */
    static Color darkSurface(Color original) {
        return highContrast() ? Color.BLACK : original;
    }

    static Color darkText(Color original) {
        return highContrast() ? Color.WHITE : accentText(original);
    }

    static Color darkBorder(Color original) {
        return highContrast() ? Color.WHITE : original;
    }

    static Color actionColor(Color original) {
        return highContrast() ? CONTRAST_ACTION : original;
    }

    static Color focusColor(Color original) {
        return highContrast() ? CONTRAST_FOCUS : original;
    }

    static void applyDarkForeground(JComponent component, Color original) {
        component.putClientProperty(DARK_FOREGROUND, original);
        component.setForeground(darkText(original));
    }

    static void applyDarkBackground(JComponent component, Color original) {
        component.putClientProperty(DARK_BACKGROUND, original);
        component.setBackground(darkSurface(original));
    }

    /** Stronger neutral colors without altering player colors or gameplay artwork. */
    public static Color contrastColor(Color original) {
        if (original == null || !AccessibilitySettings.isHighContrastModeEnabled()) return original;
        return CONTRAST_NEUTRALS.getOrDefault(original, original);
    }

    /** Contrast-aware borders retain their original insets and layout. */
    static javax.swing.border.Border lineBorder(Color color) {
        return lineBorder(color, 1, false);
    }

    static javax.swing.border.Border lineBorder(Color color, int thickness, boolean rounded) {
        return new javax.swing.border.LineBorder(color, thickness, rounded) {
            @Override
            public void paintBorder(Component c, java.awt.Graphics g, int x, int y, int w, int h) {
                // Keep the reported border insets unchanged across mode switches.
                new javax.swing.border.LineBorder(contrastColor(color), thickness, rounded)
                        .paintBorder(c, g, x, y, w, h);
            }
        };
    }

    private static int playerColorIndex(Color color) {
        if (color == null) return -1;
        int index = PLAYER_COLORS.indexOf(color);
        if (index < 0) index = ACCESSIBLE_PLAYER_COLORS.indexOf(color);
        if (index < 0) index = HIGH_CONTRAST_PLAYER_COLORS.indexOf(color);
        if (index < 0) index = COMBINED_PLAYER_COLORS.indexOf(color);
        return index;
    }

    /** Canonical color for a player name; independent of accessibility mode. */
    static Color playerColor(String name, Color fallback) {
        int index = PLAYER_NAMES.indexOf(name == null ? "" : name);
        return index < 0 ? fallback : PLAYER_COLORS.get(index);
    }

    /** Medium uses blue in the accessible UI, even where the normal theme uses gold. */
    static Color difficultyAccent(String difficulty, Color original) {
        return AccessibilitySettings.isColorblindModeEnabled()
                && "Medium".equalsIgnoreCase(difficulty) ? displayColor(BLUE) : displayColor(original);
    }

    static String colorIdentity(Color color) {
        int index = playerColorIndex(color);
        return index < 0 ? "" : PLAYER_NAMES.get(index);
    }

    /** Resolve an original UI color at paint time, without changing game state. */
    public static Color displayColor(Color original) {
        if (original == null) return null;
        boolean accessible = AccessibilitySettings.isColorblindModeEnabled();
        int index = playerColorIndex(original);
        if (index >= 0) {
            if (highContrast()) {
                return (accessible ? COMBINED_PLAYER_COLORS : HIGH_CONTRAST_PLAYER_COLORS).get(index);
            }
            return (accessible ? ACCESSIBLE_PLAYER_COLORS : PLAYER_COLORS).get(index);
        }
        return contrastColor(accessible ? ACCESSIBLE_SHADES.getOrDefault(original, original) : original);
    }

    /** Darker accent text on light surfaces; original appearance in normal mode. */
    static Color accentText(Color original) {
        Color color = displayColor(original);
        return (AccessibilitySettings.isColorblindModeEnabled() || AccessibilitySettings.isHighContrastModeEnabled())
                && playerColorIndex(original) >= 0
                ? shade(color, highContrast() ? .48 : .65) : color;
    }

    /** Readable text on a colored surface, including hovered and pressed buttons. */
    static Color foregroundOn(Color background, Color normal) {
        if (!AccessibilitySettings.isColorblindModeEnabled() && !AccessibilitySettings.isHighContrastModeEnabled()) return normal;
        double luminance = .2126 * linear(background.getRed())
                + .7152 * linear(background.getGreen()) + .0722 * linear(background.getBlue());
        return luminance > .179 ? Color.BLACK : Color.WHITE;
    }

    private static double linear(int channel) {
        double s = channel / 255.0;
        return s <= .04045 ? s / 12.92 : Math.pow((s + .055) / 1.055, 2.4);
    }

    static Color playerLabelColor(String player, Color normal) {
        int index = PLAYER_NAMES.indexOf(player == null ? "" : player);
        return index < 0 ? normal : foregroundOn(displayColor(PLAYER_COLORS.get(index)), normal);
    }

    // Store the original color for existing Swing labels and panels that are not custom painted.
    static void applyForeground(JComponent component, Color original) {
        component.putClientProperty(ORIGINAL_FOREGROUND, original);
        component.setForeground(accentText(original));
    }

    static void applyBackground(JComponent component, Color original) {
        component.putClientProperty(ORIGINAL_BACKGROUND, original);
        component.setBackground(displayColor(original));
    }

    static void refreshColors(Component component) {
        if (component instanceof JComponent c) {
            if (c.getClientProperty(DARK_FOREGROUND) instanceof Color original)
                c.setForeground(darkText(original));
            else if (c.getClientProperty(ORIGINAL_FOREGROUND) instanceof Color original)
                c.setForeground(accentText(original));
            else refreshNeutral(c, true);
            if (c.getClientProperty(DARK_BACKGROUND) instanceof Color original)
                c.setBackground(darkSurface(original));
            else if (c.getClientProperty(ORIGINAL_BACKGROUND) instanceof Color original)
                c.setBackground(displayColor(original));
            else refreshNeutral(c, false);
        }
        if (component instanceof Container container)
            for (Component child : container.getComponents()) refreshColors(child);
    }

    // Ordinary Swing components may not use the explicit color bindings above.
    // Remember only colors that actually change, so disabling the mode restores them.
    private static void refreshNeutral(JComponent c, boolean foreground) {
        String key = foreground ? CONTRAST_FOREGROUND : CONTRAST_BACKGROUND;
        Color current = foreground ? c.getForeground() : c.getBackground();
        // A component may have changed its own color between refreshes.
        Color original = c.getClientProperty(key) instanceof Color saved
                && java.util.Objects.equals(current, c.getClientProperty(key + APPLIED_SUFFIX))
                ? saved : current;
        Color resolved = contrastColor(original);
        if (AccessibilitySettings.isHighContrastModeEnabled() && !java.util.Objects.equals(original, resolved)) {
            c.putClientProperty(key, original);
            c.putClientProperty(key + APPLIED_SUFFIX, resolved);
        } else {
            c.putClientProperty(key, null);
            c.putClientProperty(key + APPLIED_SUFFIX, null);
        }
        if (!java.util.Objects.equals(current, resolved)) {
            if (foreground) c.setForeground(resolved);
            else c.setBackground(resolved);
        }
    }

    public static Font font(int style, float size) {
        return TextSizeSupport.font(style, size);
    }

    static Font designFont(int style, float size) {
        return TextSizeSupport.designFont(style, size);
    }

    public static void configure(Graphics2D graphics) {
        graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        graphics.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        graphics.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
    }

    public static Color shade(Color color, double factor) {
        return new Color(clamp(color.getRed() * factor), clamp(color.getGreen() * factor), clamp(color.getBlue() * factor));
    }

    private static int clamp(double value) {
        return Math.max(0, Math.min(255, (int) Math.round(value)));
    }
}