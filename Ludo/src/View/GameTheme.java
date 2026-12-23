package View;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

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

    private GameTheme() { }

    public static Font font(int style, float size) {
        return new Font(Font.SANS_SERIF, style, Math.max(1, Math.round(size)));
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