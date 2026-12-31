package View;

import java.awt.Color;

/** Cosmetic palettes; independent of game rules and difficulty. */
public enum GameEnvironment {
    CLASSIC("Classic",
            0xE9EFF6, 0xF5F6F8, 0x142C4C, 0x10263F, 0x2B4767),

    BAMBOO("Bamboo Forest",
            0xE5EFD8, 0xF5EFDB, 0xB78045, 0x75512D, 0xD9B47B),

    MOONLIGHT("Moonlight Garden",
            0x17233F, 0x32385E, 0x2B416D, 0x182442, 0x9FAAD2),

    SNOW("Snowy Bamboo",
            0xE7F3FD, 0xCBDFF0, 0x8DB5D4, 0x517A9F, 0xD2E9FA);

    private final String label;

    public final Color backgroundTop;
    public final Color backgroundBottom;
    public final Color boardTop;
    public final Color boardBottom;
    public final Color boardBorder;

    GameEnvironment(String label, int backgroundTop, int backgroundBottom,
                    int boardTop, int boardBottom, int boardBorder) {
        this.label = label;
        this.backgroundTop = new Color(backgroundTop);
        this.backgroundBottom = new Color(backgroundBottom);
        this.boardTop = new Color(boardTop);
        this.boardBottom = new Color(boardBottom);
        this.boardBorder = new Color(boardBorder);
    }

    @Override
    public String toString() {
        return label;
    }
}