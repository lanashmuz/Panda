package View;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Polygon;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Area;
import java.awt.geom.Path2D;
import java.awt.geom.AffineTransform;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseMotionAdapter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import javax.swing.Timer;
import Model.GameState.PieceZone;
import Model.PieceMovement.MovementStep;
import javax.swing.JPanel;
import Model.Castle;
import Model.GameBoard;
import Model.GameState;
import Model.GameState.BoardPathId;
import Model.HomePath;
import Model.Piece;
import Model.Player;
import Model.Square;
import Model.SquareType;
import Model.GameEvent;
import Model.GameObserver;
/**
 * Shared board display for Easy and Medium difficulty.
 *
 * <p>
 * Draws shared paths, castles, home lanes, and pieces.
 * Geometry is calculated once and reused for drawing and piece selection.
 * Piece movement is handled by the game logic.
 */
public class BoardPanel extends JPanel implements GameObserver {
    private final GameBoard board;
    private GameState gameState;
    private Consumer<Piece> onPieceSelected;
    private List<Piece> selectableOpponentPieces = List.of();
    private Consumer<Piece> onOpponentPieceSelected;
    private static final int FRAME_DELAY_MS = 16;
    private static final int HOP_DURATION_MS = 155;
    private static final int SPECIAL_HOP_DURATION_MS = 320;
    private record AnimationLeg(Piece piece, MovementStep destination, int durationMs) { }
    private AnimationLeg activeLeg;
    private double hopProgress;
    private Map<Piece, MovementStep> animationPositions;
    private final int gridSize;
    private final int innerOffset;
    // Cached coordinates shared by drawing and mouse hit testing.
    private final Map<BoardPathId, int[][]> pathCells = new EnumMap<>(BoardPathId.class);
    private final Map<String, Integer> sideByColor = new LinkedHashMap<>();
    private final int[][] castleCells = new int[4][2];
    private final int[][][] homeCells = new int[4][HomePath.LENGTH - 1][2];
    private final int[][] finishCells = new int[4][2];
    // Sides are ordered: left, top, right, bottom.
    private static final int[] HOME_ARROW_INDICES = { 50, 11, 24, 37 };
    private static final String[] ARROW_SYMBOLS = { "→", "↓", "←", "↑" };
    private static final Map<String, Color> PLAYER_COLORS = Map.of(
            "Green", GameTheme.GREEN,
            "Yellow", GameTheme.YELLOW,
            "Blue", GameTheme.BLUE,
            "Red", GameTheme.RED);
    private static final Map<SquareType, Color> SQUARE_BACKGROUNDS = Map.of(
            SquareType.SAFE, new Color(0xFFE9AA),
            SquareType.QUESTION_EASY, new Color(0xBCE8CB),
            SquareType.QUESTION_MEDIUM, new Color(0xFFD985),
            SquareType.QUESTION_HARD, new Color(0xF4B5C0),
            SquareType.SURPRISE, new Color(0xDCC6F6));
    // Coordinates of the original 52-square path: {row, column}.
    private static final int[][] PATH_CELLS = {
            { 6, 1 }, { 6, 2 }, { 6, 3 }, { 6, 4 }, { 6, 5 },
            { 5, 6 }, { 4, 6 }, { 3, 6 }, { 2, 6 }, { 1, 6 },
            { 0, 6 }, { 0, 7 }, { 0, 8 },
            { 1, 8 }, { 2, 8 }, { 3, 8 }, { 4, 8 }, { 5, 8 },
            { 6, 9 }, { 6, 10 }, { 6, 11 }, { 6, 12 }, { 6, 13 },
            { 6, 14 }, { 7, 14 }, { 8, 14 },
            { 8, 13 }, { 8, 12 }, { 8, 11 }, { 8, 10 }, { 8, 9 },
            { 9, 8 }, { 10, 8 }, { 11, 8 }, { 12, 8 }, { 13, 8 },
            { 14, 8 }, { 14, 7 }, { 14, 6 },
            { 13, 6 }, { 12, 6 }, { 11, 6 }, { 10, 6 }, { 9, 6 },
            { 8, 5 }, { 8, 4 }, { 8, 3 }, { 8, 2 }, { 8, 1 },
            { 8, 0 }, { 7, 0 }, { 6, 0 }
    };
    /**
     * Creates the display and caches the geometry required by this board.
     *
     * @param board the board model to display
     */
    public BoardPanel(GameBoard board) {
        if (board == null) {
            throw new IllegalArgumentException("Board cannot be null");
        }
        this.board = board;
        if (board.getPaths().containsKey(BoardPathId.PATH_72)) {
            innerOffset = 2;
        } else if (board.getPaths().containsKey(BoardPathId.PATH_64)) {
            innerOffset = 1;
        } else {
            innerOffset = 0;
        }
        gridSize = 15 + 2 * innerOffset;
        initializeLayout();
        setPreferredSize(new Dimension(600, 600));
        setBackground(GameTheme.NAVY);
        addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent event) {
                if (event.getButton() != MouseEvent.BUTTON1) {
                    return;
                }
                Piece selectedPiece = findClickedPiece(
                        event.getX(), event.getY());
                if (selectedPiece == null) {
                    return;
                }
                // Handle opponent selection during a surprise.
                if (onOpponentPieceSelected != null) {
                    if (selectableOpponentPieces.contains(selectedPiece)) {
                        onOpponentPieceSelected.accept(selectedPiece);
                    }
                    return;
                }
                // Handle normal piece selection.
                if (onPieceSelected != null) {
                    onPieceSelected.accept(selectedPiece);
                }
            }
        });
        addMouseMotionListener(new MouseMotionAdapter() {
            @Override
            public void mouseMoved(MouseEvent event) {
                Piece hoveredPiece = findClickedPiece(
                        event.getX(), event.getY());
                int cursorType = hoveredPiece != null
                        ? Cursor.HAND_CURSOR
                        : Cursor.DEFAULT_CURSOR;
                setCursor(Cursor.getPredefinedCursor(cursorType));
            }
        });
    }
    /**
     * Caches shared-path coordinates and color-specific player areas.
     * The inner board is shifted by one cell when an outer path exists.
     */
    private void initializeLayout() {
        int[][] inner = new int[PATH_CELLS.length][2];
        for (int i = 0; i < PATH_CELLS.length; i++) {
            inner[i][0] = PATH_CELLS[i][0] + innerOffset;
            inner[i][1] = PATH_CELLS[i][1] + innerOffset;
        }
        pathCells.put(BoardPathId.PATH_52, inner);
        for (BoardPathId path : board.getPaths().keySet()) {
            if (path != BoardPathId.PATH_52) {
                pathCells.put(path, createPerimeterCells(path));
            }
        }
        int[][] castles = {
                { 0, 0 }, { 0, 9 }, { 9, 9 }, { 9, 0 }
        };
        int[][] finishes = {
                { 7, 6 }, { 6, 7 }, { 7, 8 }, { 8, 7 }
        };
        for (int side = 0; side < 4; side++) {
            Square arrow = board.getCommonPath()
                    .get(HOME_ARROW_INDICES[side]);
            if (arrow.getType() != SquareType.ARROW
                    || arrow.getPlayerColor() == null) {
                throw new IllegalArgumentException(
                        "Missing inner home arrow");
            }
            sideByColor.put(arrow.getPlayerColor(), side);
            castleCells[side][0] = castles[side][0] + innerOffset;
            castleCells[side][1] = castles[side][1] + innerOffset;
            finishCells[side][0] = finishes[side][0] + innerOffset;
            finishCells[side][1] = finishes[side][1] + innerOffset;
        }
        for (int i = 0; i < HomePath.LENGTH - 1; i++) {
            homeCells[0][i] = new int[] {
                    7 + innerOffset, 1 + i + innerOffset
            };
            homeCells[1][i] = new int[] {
                    1 + i + innerOffset, 7 + innerOffset
            };
            homeCells[2][i] = new int[] {
                    7 + innerOffset, 13 - i + innerOffset
            };
            homeCells[3][i] = new int[] {
                    13 - i + innerOffset, 7 + innerOffset
            };
        }
    }
    /**
     * Builds the 64-cell perimeter clockwise.
     * Each corner appears exactly once.
     */
    private int[][] createPerimeterCells(BoardPathId path) {
        int[][] cells = new int[path.getLength()][2];
        int sideLength = path.getLength() / 4 + 1;
        int first = (gridSize - sideLength) / 2;
        int last = first + sideLength - 1;
        int next = 0;
        for (int column = first; column < last; column++) {
            cells[next++] = new int[] { first, column };
        }
        for (int row = first; row < last; row++) {
            cells[next++] = new int[] { row, last };
        }
        for (int column = last; column > first; column--) {
            cells[next++] = new int[] { last, column };
        }
        for (int row = last; row > first; row--) {
            cells[next++] = new int[] { row, first };
        }
        return cells;
    }
    private int sideFor(String playerColor) {
        Integer side = sideByColor.get(playerColor);
        if (side == null) {
            throw new IllegalArgumentException(
                    "Unknown color: " + playerColor);
        }
        return side;
    }
    /**
     * Connects the display to the positions stored in the game state.
     *
     * @param gameState the state belonging to the displayed board
     */
    public void setGameState(GameState gameState) {
        if (gameState == null) {
            throw new IllegalArgumentException(
                    "Game state can't be null");
        }
        this.gameState = gameState;
        repaint();
    }
    // Refreshes the board when the game state changes.
    @Override
    public void update(GameEvent event) {
        if (event.getType() == GameEvent.Type.PIECE_MOVED
                || event.getType() == GameEvent.Type.PIECE_CAPTURED
                || event.getType() == GameEvent.Type.GAME_ENDED) {
            repaint();
        }
    }
    // Captures piece positions before a move.
    public Map<Piece, MovementStep> capturePiecePositions() {
        Map<Piece, MovementStep> positions = new LinkedHashMap<>();
        for (Piece piece : gameState.getPieces()) {
            GameState.PiecePosition position = gameState.getPiecePosition(piece);
            positions.put(piece, new MovementStep(
                    position.getZone(),
                    position.getPath(),
                    position.getIndex()));
        }
        return positions;
    }
    // Checks whether a movement animation is active.
    public boolean isAnimating() {
        return animationPositions != null;
    }
    // Returns the visual position during an animation.
    private MovementStep getDisplayedPosition(Piece piece) {
        if (isAnimating() && animationPositions.containsKey(piece)) {
            return animationPositions.get(piece);
        }
        GameState.PiecePosition position = gameState.getPiecePosition(piece);
        return new MovementStep(
                position.getZone(),
                position.getPath(),
                position.getIndex());
    }
    // Animates the already accepted model route without modifying GameState.
    public void animateMovement(
            Piece piece,
            List<MovementStep> movementPath,
            Map<Piece, MovementStep> previousPositions,
            Runnable onFinished) {
        if (isAnimating()) {
            throw new IllegalStateException("A movement animation is already active");
        }
        List<AnimationLeg> legs = new ArrayList<>();
        MovementStep from = previousPositions.get(piece);
        if (from == null) {
            from = getDisplayedPosition(piece);
        }
        int stepDuration = movementPath.size() > 12 ? 110 : HOP_DURATION_MS;
        for (MovementStep destination : movementPath) {
            if (!from.equals(destination)) {
                legs.add(new AnimationLeg(piece, destination,
                        legDuration(from, destination, stepDuration)));
                from = destination;
            }
        }
        // Direct surprise effects may not supply an intermediate movement path.
        MovementStep actual = getDisplayedPosition(piece);
        if (!from.equals(actual)) {
            legs.add(new AnimationLeg(piece, actual, SPECIAL_HOP_DURATION_MS));
        }
        // Captured opponents remain on their previous square until the moving
        // panda lands, then hop back to their original castle socket.
        for (Map.Entry<Piece, MovementStep> entry : previousPositions.entrySet()) {
            Piece other = entry.getKey();
            if (other == piece || entry.getValue().zone() == PieceZone.CASTLE) {
                continue;
            }
            MovementStep destination = getDisplayedPosition(other);
            if (destination.zone() == PieceZone.CASTLE) {
                legs.add(new AnimationLeg(other, destination, SPECIAL_HOP_DURATION_MS));
            }
        }
        if (legs.isEmpty()) {
            repaint();
            onFinished.run();
            return;
        }
        animationPositions = new LinkedHashMap<>(previousPositions);
        setCursor(Cursor.getDefaultCursor());
        activeLeg = legs.get(0);
        hopProgress = 0;
        long[] started = { System.nanoTime() };
        int[] index = { 0 };
        Timer timer = new Timer(FRAME_DELAY_MS, null);
        timer.setCoalesce(true);
        timer.addActionListener(event -> {
            double elapsed = (System.nanoTime() - started[0]) / 1_000_000.0;
            hopProgress = Math.min(1.0, elapsed / activeLeg.durationMs());
            if (hopProgress >= 1.0) {
                animationPositions.put(activeLeg.piece(), activeLeg.destination());
                index[0]++;
                if (index[0] < legs.size()) {
                    activeLeg = legs.get(index[0]);
                    hopProgress = 0;
                    started[0] = System.nanoTime();
                } else {
                    timer.stop();
                    activeLeg = null;
                    animationPositions = null;
                    hopProgress = 0;
                    repaint();
                    if (isShowing()) {
                        paintImmediately(0, 0, getWidth(), getHeight());
                    }
                    onFinished.run();
                    return;
                }
            }
            repaint();
        });
        repaint();
        timer.start();
    }
    private int legDuration(MovementStep from, MovementStep to, int stepDuration) {
        if (from.zone() == PieceZone.CASTLE || to.zone() == PieceZone.CASTLE
                || to.zone() == PieceZone.FINISHED) {
            return SPECIAL_HOP_DURATION_MS;
        }
        return stepDuration;
    }
    private boolean isMovingPanda(Piece piece) {
        return activeLeg != null && activeLeg.piece() == piece;
    }
    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        int cellSize = Math.min(getWidth(), getHeight()) / gridSize;
        if (cellSize < 1) {
            return;
        }
        Graphics2D g2 = (Graphics2D) graphics.create();
        try {
            GameTheme.configure(g2);
            int left = (getWidth() - gridSize * cellSize) / 2;
            int top = (getHeight() - gridSize * cellSize) / 2;
            g2.translate(left, top);
            int boardSize = gridSize * cellSize;
            // The navy playing surface is visible between raised tiles.
            // Its extent is exactly the same grid used for mouse hit testing.
            g2.setColor(new Color(0x10263F));
            g2.fillRoundRect(0, 0, boardSize, boardSize, Math.max(6, cellSize / 2), Math.max(6, cellSize / 2));
            g2.setFont(new Font(
                    Font.DIALOG,
                    Font.BOLD,
                    Math.max(12, cellSize / 2)));
            drawCastles(g2, cellSize);
            for (Map.Entry<BoardPathId, List<Square>> entry : board.getPaths().entrySet()) {
                int[][] cells = pathCells.get(entry.getKey());
                for (Square square : entry.getValue()) {
                    int[] position = cells[square.getIndex()];
                    drawSquare(
                            g2,
                            square,
                            position[1] * cellSize,
                            position[0] * cellSize,
                            cellSize);
                }
            }
            drawHomePaths(g2, cellSize);
            drawMovedPieces(g2, cellSize);
            drawHoppingPanda(g2, cellSize);
        } finally {
            g2.dispose();
        }
    }
    /** Paints a square using its type, difficulty, and player color. */
    private void drawSquare(
            Graphics2D g2, Square square,
            int x, int y, int size) {
        Color background = switch (square.getType()) {
            case START -> colorFor(square.getPlayerColor());
            case ARROW -> mix(colorFor(square.getPlayerColor()), Color.WHITE, .83);
            default -> SQUARE_BACKGROUNDS.getOrDefault(square.getType(), new Color(0xF5F8FC));
        };
        drawTile(g2, x, y, size, background);
        String symbol = switch (square.getType()) {
            case START -> "#";
            case SAFE -> "★";
            case ARROW -> arrowFor(square.getPlayerColor());
            case QUESTION_EASY,
                    QUESTION_MEDIUM,
                    QUESTION_HARD ->
                "?";
            case SURPRISE -> "!";
            default -> "";
        };
        Color symbolColor = GameTheme.TEXT;
        if (square.getType() == SquareType.ARROW) {
            symbolColor = GameTheme.shade(colorFor(square.getPlayerColor()),
                    "Yellow".equals(square.getPlayerColor()) ? .65 : .86);
        } else if (square.getType() == SquareType.START
                && !"Yellow".equals(square.getPlayerColor())) {
            symbolColor = Color.WHITE;
        }
        g2.setFont(GameTheme.font(Font.BOLD, Math.max(11, size * .46f)));
        g2.setColor(symbolColor);
        FontMetrics metrics = g2.getFontMetrics();
        int textX = x + (size - metrics.stringWidth(symbol)) / 2;
        int textY = y + (size - metrics.getHeight()) / 2
                + metrics.getAscent();
        g2.drawString(symbol, textX, textY);
    }
    /** Small gaps and soft edges add a tactile tile appearance without changing a cell's hit area. */
    private void drawTile(Graphics2D g, int x, int y, int size, Color color) {
        if (size < 9) {
            g.setColor(color);
            g.fillRect(x, y, size, size);
            return;
        }
        int inset = size >= 34 ? 2 : 1;
        int w = size - inset * 2;
        int radius = Math.max(3, size / 6);
        g.setColor(GameTheme.shade(color, .78));
        g.fillRoundRect(x + inset, y + inset + 1, w, w - 1, radius, radius);
        g.setPaint(new GradientPaint(x, y, mix(color, Color.WHITE, .10),
                x, y + size, color));
        g.fillRoundRect(x + inset, y + inset, w, Math.max(1, w - 2), radius, radius);
    }
    private static Color mix(Color first, Color second, double amount) {
        return new Color(
                (int) Math.round(first.getRed() * (1 - amount) + second.getRed() * amount),
                (int) Math.round(first.getGreen() * (1 - amount) + second.getGreen() * amount),
                (int) Math.round(first.getBlue() * (1 - amount) + second.getBlue() * amount));
    }
    private String castleName(String color) {
        if (gameState != null) {
            for (Player player : gameState.getConfiguration().getPlayers()) {
                if (color.equals(player.getColor())) return player.getName();
            }
        }
        return color;
    }
    private void fitCastleLabel(Graphics2D g, String name, int centerX, int baseline, int maxWidth, int fontSize) {
        g.setFont(GameTheme.font(Font.BOLD, fontSize));
        FontMetrics fm = g.getFontMetrics();
        if (fm.stringWidth(name) > maxWidth) {
            String suffix = "…";
            while (!name.isEmpty() && fm.stringWidth(name + suffix) > maxWidth) {
                name = name.substring(0, name.length() - 1);
            }
            name += suffix;
        }
        g.drawString(name, centerX - fm.stringWidth(name) / 2, baseline);
    }
    // View-only helpers for a legend that matches the actual board.
    static Color squareBackground(SquareType type) {
        return SQUARE_BACKGROUNDS.getOrDefault(type, Color.WHITE);
    }
    boolean hasSquareType(SquareType type) {
        return board.getPaths().values().stream()
                .flatMap(List::stream)
                .anyMatch(square -> square.getType() == type);
    }
    private Color colorFor(String playerColor) {
        return PLAYER_COLORS.getOrDefault(
                playerColor, Color.GRAY);
    }
    private String arrowFor(String playerColor) {
        return ARROW_SYMBOLS[sideFor(playerColor)];
    }
    /** Draws all castle areas and the pieces currently inside them. */
    private void drawCastles(Graphics2D g2, int cellSize) {
        for (String color : sideByColor.keySet()) {
            int[] origin = castleCell(color);
            int x = origin[1] * cellSize;
            int y = origin[0] * cellSize;
            int size = 6 * cellSize;
            Color colorBase = colorFor(color);
            int pad = Math.max(1, cellSize / 14);
            int radius = Math.max(5, cellSize * 2 / 3);
            g2.setColor(GameTheme.shade(colorBase, .64));
            g2.fillRoundRect(x + pad, y + pad, size - 2 * pad, size - 2 * pad, radius, radius);
            g2.setPaint(new GradientPaint(x, y, mix(colorBase, Color.WHITE, .11),
                    x + size, y + size, GameTheme.shade(colorBase, .84)));
            g2.fillRoundRect(x + pad, y + pad, size - 2 * pad, size - 3 * pad, radius, radius);
            // Colored name strip, then four independent recessed sockets.
            g2.setColor("Yellow".equals(color) ? GameTheme.NAVY : Color.WHITE);
            fitCastleLabel(g2, castleName(color), x + size / 2, y + (int) (cellSize * .82),
                    size - cellSize, Math.max(10, (int) (cellSize * .42)));
            int innerX = x + (int) (cellSize * .65), innerY = y + (int) (cellSize * 1.10);
            int innerW = size - 2 * (int) (cellSize * .65);
            int innerH = size - (int) (cellSize * 1.65);
            int innerRadius = Math.max(6, cellSize / 2);
            g2.setColor(mix(colorBase, Color.WHITE, .88));
            g2.fillRoundRect(innerX, innerY, innerW, innerH, innerRadius, innerRadius);
            g2.setColor(mix(colorBase, Color.WHITE, .64));
            g2.drawRoundRect(innerX, innerY, innerW - 1, innerH - 1, innerRadius, innerRadius);
            int socket = Math.max(4, (int) (cellSize * 1.43));
            for (int i = 0; i < 4; i++) {
                int centerX = (origin[1] + 2 + 2 * (i % 2)) * cellSize;
                int centerY = (origin[0] + 2 + 2 * (i / 2)) * cellSize;
                int sx = centerX - socket / 2, sy = centerY - socket / 2;
                g2.setColor(mix(colorBase, Color.WHITE, .64));
                g2.fillOval(sx, sy, socket, socket);
                g2.setColor(mix(colorBase, Color.WHITE, .93));
                g2.fillOval(sx + pad, sy + pad, socket - 2 * pad, socket - 2 * pad);
                g2.setColor(mix(colorBase, Color.WHITE, .42));
                g2.drawOval(sx, sy, socket - 1, socket - 1);
            }
        }
        for (Castle castle : board.getCastles()) {
            for (Piece piece : castle.getPieces()) {
                if (gameState != null
                        && getDisplayedPosition(piece).zone() != PieceZone.CASTLE) {
                    continue;
                }
                if (isMovingPanda(piece)) {
                    continue;
                }
                Rectangle bounds = castlePieceBounds(piece, cellSize);
                drawPandaPiece(g2, piece.getPlayerColor(), bounds.x, bounds.y, bounds.width);
            }
        }
    }
    private Rectangle castlePieceBounds(Piece piece, int cellSize) {
        int[] origin = castleCell(piece.getPlayerColor());
        int id = piece.getId();
        int cx = (origin[1] + 2 + 2 * (id % 2)) * cellSize;
        int cy = (origin[0] + 2 + 2 * (id / 2)) * cellSize;
        int size = Math.max(1, (int) Math.round(cellSize * 1.24));
        return new Rectangle(cx - size / 2, cy - size / 2, size, size);
    }
    private int[] castleCell(String playerColor) {
        return castleCells[sideFor(playerColor)];
    }
    /** Draws the home lanes and finish triangles for all four colors. */
    private void drawHomePaths(Graphics2D g2, int cellSize) {
        for (String color : sideByColor.keySet()) {
            for (int i = 0; i < HomePath.LENGTH - 1; i++) {
                int[] position = homeCell(color, i);
                int x = position[1] * cellSize;
                int y = position[0] * cellSize;
                drawTile(g2, x, y, cellSize, colorFor(color));
            }
            drawFinishTriangle(g2, color, cellSize);
        }
    }
    private int[] homeCell(String playerColor, int index) {
        return homeCells[sideFor(playerColor)][index];
    }
    /** Draws the final home position as a colored center triangle. */
    private void drawFinishTriangle(
            Graphics2D g2, String playerColor,
            int cellSize) {
        int low = (6 + innerOffset) * cellSize;
        int high = (9 + innerOffset) * cellSize;
        int middle = gridSize * cellSize / 2;
        Polygon triangle = switch (sideFor(playerColor)) {
            case 0 -> new Polygon(
                    new int[] { low, middle, low },
                    new int[] { low, middle, high }, 3);
            case 1 -> new Polygon(
                    new int[] { low, high, middle },
                    new int[] { low, low, middle }, 3);
            case 2 -> new Polygon(
                    new int[] { high, high, middle },
                    new int[] { low, high, middle }, 3);
            case 3 -> new Polygon(
                    new int[] { low, middle, high },
                    new int[] { high, middle, high }, 3);
            default -> throw new IllegalArgumentException(
                    "Unknown color: " + playerColor);
        };
        Color color = colorFor(playerColor);
        g2.setPaint(new GradientPaint(low, low, mix(color, Color.WHITE, .10),
                high, high, GameTheme.shade(color, .82)));
        g2.fillPolygon(triangle);
        g2.setColor(new Color(0x10263F));
        g2.setStroke(new BasicStroke(Math.max(1f, cellSize / 20f)));
        g2.drawPolygon(triangle);
        g2.setStroke(new BasicStroke(1f));
    }
    /** Draws a standing panda with a player-colored silhouette outline. */
    private void drawPandaPiece(Graphics2D g2, String playerColor,
            int x, int y, int size) {
        drawPandaPiece(g2, playerColor, x, y, size, 0, 0, false);
    }
    private void drawPandaPiece(Graphics2D g2, String playerColor,
            double x, double y, double size, double lift, double stride, boolean sad) {
        if (size <= 0) return;
        Graphics2D panda = (Graphics2D) g2.create();
        try {
            GameTheme.configure(panda);
            panda.translate(x, y);
            panda.scale(size / 100.0, size / 100.0);
            double hop = Math.max(0, Math.min(1, lift));
            double shadowWidth = 72 - 24 * hop;
            panda.setColor(new Color(10, 23, 40, (int) (76 - 36 * hop)));
            panda.fill(new Ellipse2D.Double(50 - shadowWidth / 2, 89, shadowWidth, 9 - 3 * hop));
            panda.translate(0, -31 * hop);
            // A gentle stretch at the top of a jump; feet move in opposite directions.
            panda.translate(50, 91);
            panda.scale(1 - .055 * hop, 1 + .055 * hop);
            panda.translate(-50, -91);
            Color dark = new Color(0x18283A);
            Color playerColorOutline = colorFor(playerColor);
            Color fur = new Color(0xFFFEFC);
            // Leave room for the colored border while keeping the token inside its hit area.
            panda.translate(50, 50);
            panda.scale(.95, .95);
            panda.translate(-50, -50);
            // A single connected silhouette follows the moving limbs and ears.
            Area outline = new Area();
            addPandaOutline(outline, 12, 53, 23, 28, 25 - stride * 2);
            addPandaOutline(outline, 65, 53, 23, 28, -25 + stride * 2);
            addPandaOutline(outline, 25, 49, 50, 42, 0);
            addPandaOutline(outline, 27, 80 + stride * 1.3, 22, 14, -8);
            addPandaOutline(outline, 51, 80 - stride * 1.3, 22, 14, 8);
            addPandaOutline(outline, 12, 4, 25, 25, sad ? -25 : 0);
            addPandaOutline(outline, 63, 4, 25, 25, sad ? 25 : 0);
            addPandaOutline(outline, 10, 10, 80, 53, 0);
            panda.setColor(playerColorOutline);
            panda.setStroke(new BasicStroke(11.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            panda.fill(outline);
            panda.draw(outline);
            // Arms, body, belly and little feet.
            pandaOval(panda, 12, 53, 23, 28, dark, 25 - stride * 2);
            pandaOval(panda, 65, 53, 23, 28, dark, -25 + stride * 2);
            pandaOval(panda, 25, 49, 50, 42, dark, 0);
            pandaOval(panda, 32, 62, 36, 24, fur, 0);
            pandaOval(panda, 27, 80 + stride * 1.3, 22, 14, dark, -8);
            pandaOval(panda, 51, 80 - stride * 1.3, 22, 14, dark, 8);
            // Friendly oversized head and black ears.
            pandaOval(panda, 12, 4, 25, 25, dark, sad ? -25 : 0);
            pandaOval(panda, 63, 4, 25, 25, dark, sad ? 25 : 0);
            pandaOval(panda, 17, 8, 15, 14, new Color(0x34465C), 0);
            pandaOval(panda, 68, 8, 15, 14, new Color(0x34465C), 0);
            pandaOval(panda, 10, 10, 80, 53, dark, 0);
            pandaOval(panda, 13, 12, 74, 49, fur, 0);
            pandaOval(panda, 23, 26, 22, 23, dark, 26);
            pandaOval(panda, 55, 26, 22, 23, dark, -26);
            pandaOval(panda, 31, 29, 8, 8, Color.WHITE, 0);
            pandaOval(panda, 62, 29, 8, 8, Color.WHITE, 0);
            pandaOval(panda, 43, 40, 14, 7, dark, 0);
            pandaOval(panda, 19, 45, 10, 5, new Color(0xF3B0BB), 0);
            pandaOval(panda, 71, 45, 10, 5, new Color(0xF3B0BB), 0);
            panda.setColor(dark);
            panda.setStroke(new BasicStroke(2.7f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            if (sad) {
                panda.drawArc(43, 48, 14, 10, 0, 180);
            } else {
                pandaOval(panda, 43, 47, 14, 10, dark, 0);
                pandaOval(panda, 46, 52, 8, 4, new Color(0xF17F96), 0);
            }
        } finally {
            panda.dispose();
        }
    }
    private static void addPandaOutline(Area outline, double x, double y,
            double w, double h, double angle) {
        Ellipse2D ellipse = new Ellipse2D.Double(x, y, w, h);
        AffineTransform rotation = AffineTransform.getRotateInstance(
                Math.toRadians(angle), x + w / 2, y + h / 2);
        outline.add(new Area(rotation.createTransformedShape(ellipse)));
    }
    private static void pandaOval(Graphics2D g, double x, double y, double w,
            double h, Color color, double angle) {
        AffineTransform old = g.getTransform();
        g.rotate(Math.toRadians(angle), x + w / 2, y + h / 2);
        g.setColor(color);
        g.fill(new Ellipse2D.Double(x, y, w, h));
        g.setTransform(old);
    }
    private void drawHoppingPanda(Graphics2D g2, int cellSize) {
        if (activeLeg == null) return;
        Piece piece = activeLeg.piece();
        MovementStep from = getDisplayedPosition(piece);
        MovementStep to = activeLeg.destination();
        Rectangle first = visualBounds(piece, from, cellSize);
        Rectangle last = visualBounds(piece, to, cellSize);
        if (first == null || last == null) return;
        double t = Math.max(0, Math.min(1, hopProgress));
        double size = interpolate(first.width, last.width, t);
        double x = interpolate(first.getCenterX(), last.getCenterX(), t) - size / 2;
        double y = interpolate(first.getCenterY(), last.getCenterY(), t) - size / 2;
        double lift = Math.sin(Math.PI * t);
        double stride = Math.sin(2 * Math.PI * t);
        // Keep the entire panda visible when hopping along the uppermost row.
        double topMargin = (getHeight() - gridSize * cellSize) / 2.0;
        y = Math.max(y, size * .37 * lift - topMargin);
        drawPandaPiece(g2, piece.getPlayerColor(), x, y, size, lift, stride,
                to.zone() == PieceZone.CASTLE);
        if (to.zone() == PieceZone.FINISHED && t > .35) {
            drawFinishSparkles(g2, x + size / 2, y + size / 2 - size * .25 * lift,
                    size, t);
        }
    }
    private Rectangle visualBounds(Piece piece, MovementStep position, int cellSize) {
        if (position.zone() == PieceZone.CASTLE) {
            return castlePieceBounds(piece, cellSize);
        }
        return calculateMovedPieceBounds(cellSize, piece, position).get(piece);
    }
    private static double interpolate(double from, double to, double progress) {
        return from + (to - from) * progress;
    }
    private void drawFinishSparkles(Graphics2D graphics, double cx, double cy,
            double size, double progress) {
        Graphics2D g = (Graphics2D) graphics.create();
        try {
            g.setColor(new Color(240, 189, 42, (int) (220 * Math.sin(Math.PI * (progress - .35) / .65))));
            for (int i = 0; i < 5; i++) {
                double angle = 2 * Math.PI * i / 5 + progress * .6;
                double x = cx + Math.cos(angle) * size * .62;
                double y = cy + Math.sin(angle) * size * .62;
                double r = Math.max(1.5, size * .085);
                Path2D star = new Path2D.Double();
                star.moveTo(x, y - r);
                star.lineTo(x + r * .3, y - r * .3);
                star.lineTo(x + r, y);
                star.lineTo(x + r * .3, y + r * .3);
                star.lineTo(x, y + r);
                star.lineTo(x - r * .3, y + r * .3);
                star.lineTo(x - r, y);
                star.lineTo(x - r * .3, y - r * .3);
                star.closePath();
                g.fill(star);
            }
        } finally {
            g.dispose();
        }
    }
    private int[] finishCell(String playerColor) {
        return finishCells[sideFor(playerColor)];
    }
    /** Draws pieces according to their positions in GameState. */
    private void drawMovedPieces(
            Graphics2D g2, int cellSize) {
        if (gameState == null) {
            return;
        }
        Map<Piece, Rectangle> pieceBounds = calculateMovedPieceBounds(cellSize);
        for (Map.Entry<Piece, Rectangle> entry : pieceBounds.entrySet()) {
            Piece piece = entry.getKey();
            if (isMovingPanda(piece)) {
                continue;
            }
            Rectangle bounds = entry.getValue();
            drawPandaPiece(
                    g2,
                    piece.getPlayerColor(),
                    bounds.x,
                    bounds.y,
                    bounds.width);
            // Highlights opponent pieces available for selection.
            if (onOpponentPieceSelected != null
                    && selectableOpponentPieces.contains(piece)) {
                Graphics2D highlight = (Graphics2D) g2.create();
                highlight.setColor(GameTheme.GOLD);
                highlight.setStroke(new BasicStroke(3f));
                highlight.drawOval(bounds.x + 1, bounds.y + 1,
                        Math.max(1, bounds.width - 2), Math.max(1, bounds.height - 2));
                highlight.dispose();
            }
        }
    }
    /**
     * Registers the controller callback for piece selection.
     *
     * @param onPieceSelected the action receiving the selected piece
     */
    public void setOnPieceSelected(
            Consumer<Piece> onPieceSelected) {
        this.onPieceSelected = onPieceSelected;
    }
    // Enables opponent piece selection.
    public void beginOpponentSelection(
            List<Piece> eligiblePieces,
            Consumer<Piece> onSelected) {
        selectableOpponentPieces = List.copyOf(eligiblePieces);
        onOpponentPieceSelected = onSelected;
        repaint();
    }
    // Restores normal piece selection.
    public void endOpponentSelection() {
        selectableOpponentPieces = List.of();
        onOpponentPieceSelected = null;
        setCursor(Cursor.getDefaultCursor());
        repaint();
    }
    /** Finds a piece using the same geometry used for drawing. */
    private Piece findClickedPiece(int mouseX, int mouseY) {
        if (gameState == null || isAnimating()) {
            return null;
        }
        int cellSize = Math.min(getWidth(), getHeight()) / gridSize;
        if (cellSize < 1) {
            return null;
        }
        int left = (getWidth() - gridSize * cellSize) / 2;
        int top = (getHeight() - gridSize * cellSize) / 2;
        int x = mouseX - left;
        int y = mouseY - top;
        // Check pieces currently in castles.
        for (Castle castle : board.getCastles()) {
            for (Piece piece : castle.getPieces()) {
                if (onOpponentPieceSelected != null
                        || !gameState.isInCastle(piece)) {
                    continue;
                }
                Rectangle bounds = castlePieceBounds(piece, cellSize);
                if (isInsidePiece(x, y, bounds.x, bounds.y, bounds.width)) {
                    return piece;
                }
            }
        }
        // Check pieces on shared paths, home paths, or the finish.
        Map<Piece, Rectangle> pieceBounds = calculateMovedPieceBounds(cellSize);
        for (Map.Entry<Piece, Rectangle> entry : pieceBounds.entrySet()) {
            if (onOpponentPieceSelected != null
                    && !selectableOpponentPieces.contains(entry.getKey())) {
                continue;
            }
            Rectangle bounds = entry.getValue();
            if (isInsidePiece(
                    x, y,
                    bounds.x, bounds.y,
                    bounds.width)) {
                return entry.getKey();
            }
        }
        return null;
    }
    private boolean isInsidePiece(
            int x, int y,
            int pieceX, int pieceY, int size) {
        return x >= pieceX
                && x < pieceX + size
                && y >= pieceY
                && y < pieceY + size;
    }
    // Resolves the displayed piece position to a board cell.
    private int[] cellForMovedPiece(Piece piece, MovementStep position) {
        switch (position.zone()) {
            case BOARD_PATH:
                int[][] cells = pathCells.get(position.path());
                return cells == null
                        ? null
                        : cells[position.index()];
            case HOME_PATH:
                return homeCell(
                        piece.getPlayerColor(),
                        position.index());
            case FINISHED:
                return finishCell(piece.getPlayerColor());
            case CASTLE:
            default:
                return null;
        }
    }
    /**
     * Gives each piece a separate drawing and selection area,
     * including when several pieces occupy the same cell.
     */
    private Map<Piece, Rectangle> calculateMovedPieceBounds(int cellSize) {
        return calculateMovedPieceBounds(cellSize, null, null);
    }
    private Map<Piece, Rectangle> calculateMovedPieceBounds(int cellSize,
            Piece overridePiece, MovementStep overridePosition) {
        Map<Point, List<Piece>> groups = new LinkedHashMap<>();
        Map<Piece, Rectangle> bounds = new LinkedHashMap<>();
        if (gameState == null) {
            return bounds;
        }
        List<Piece> pieces = new ArrayList<>(gameState.getPieces());
        // Stable ordering keeps drawing and selection consistent.
        pieces.sort(
                Comparator.comparing(Piece::getPlayerColor)
                        .thenComparingInt(Piece::getId));
        for (Piece piece : pieces) {
            MovementStep position = piece == overridePiece
                    ? overridePosition : getDisplayedPosition(piece);
            int[] cell = cellForMovedPiece(piece, position);
            if (cell == null) {
                continue;
            }
            Point cellPoint = new Point(cell[1], cell[0]);
            groups.computeIfAbsent(
                    cellPoint,
                    key -> new ArrayList<>()).add(piece);
        }
        for (Map.Entry<Point, List<Piece>> entry : groups.entrySet()) {
            List<Piece> group = entry.getValue();
            int count = group.size();
            int columns = (int) Math.ceil(Math.sqrt(count));
            int rows = (int) Math.ceil((double) count / columns);
            int pieceSize = Math.max(
                    1, cellSize / Math.max(columns, rows));
            int startX = entry.getKey().x * cellSize
                    + (cellSize - columns * pieceSize) / 2;
            int startY = entry.getKey().y * cellSize
                    + (cellSize - rows * pieceSize) / 2;
            for (int i = 0; i < count; i++) {
                int column = i % columns;
                int row = i / columns;
                int x = startX + column * pieceSize;
                int y = startY + row * pieceSize;
                bounds.put(
                        group.get(i),
                        new Rectangle(
                                x, y, pieceSize, pieceSize));
            }
        }
        return bounds;
    }
}