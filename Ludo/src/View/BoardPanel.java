package View;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Polygon;
import java.awt.Rectangle;
import java.awt.RenderingHints;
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
import java.util.Iterator;

import Model.GameState.PieceZone;
import Model.PieceMovement.MovementStep;
import javax.swing.JPanel;

import Model.Castle;
import Model.GameBoard;
import Model.GameState;
import Model.GameState.BoardPathId;
import Model.HomePath;
import Model.Piece;
import Model.Square;
import Model.SquareType;
import Model.GameEvent;
import Model.GameObserver;

/**
 * Shared board display for Easy and Medium difficulty.
 *
 * <p>Draws shared paths, castles, home lanes, and pieces.
 * Geometry is calculated once and reused for drawing and piece selection.
 * Piece movement is handled by the game logic.
 */
public class BoardPanel extends JPanel implements GameObserver{

    private final GameBoard board;
    private GameState gameState;
    private Consumer<Piece> onPieceSelected;
    private List<Piece> selectableOpponentPieces = List.of();
    private Consumer<Piece> onOpponentPieceSelected;

    private static final int MOVEMENT_DELAY_MS = 180;

    private Map<Piece, MovementStep> animationPositions;
    private final int gridSize;
    private final int innerOffset;

    // Cached coordinates shared by drawing and mouse hit testing.
    private final Map<BoardPathId, int[][]> pathCells =
            new EnumMap<>(BoardPathId.class);

    private final Map<String, Integer> sideByColor =
            new LinkedHashMap<>();

    private final int[][] castleCells = new int[4][2];

    private final int[][][] homeCells =
            new int[4][HomePath.LENGTH - 1][2];

    private final int[][] finishCells = new int[4][2];

    // Sides are ordered: left, top, right, bottom.
    private static final int[] HOME_ARROW_INDICES =
            {50, 11, 24, 37};

    private static final String[] ARROW_SYMBOLS =
            {"→", "↓", "←", "↑"};

    private static final Map<String, Color> PLAYER_COLORS = Map.of(
            "Green", new Color(0, 153, 90),
            "Yellow", new Color(245, 196, 40),
            "Blue", new Color(45, 91, 171),
            "Red", new Color(220, 58, 62));

    private static final Map<SquareType, Color> SQUARE_BACKGROUNDS =
            Map.of(
                    SquareType.SAFE, new Color(255, 248, 220),
                    SquareType.QUESTION_EASY, new Color(205, 241, 215),
                    SquareType.QUESTION_MEDIUM, new Color(255, 235, 160),
                    SquareType.QUESTION_HARD, new Color(255, 205, 205),
                    SquareType.SURPRISE, new Color(232, 212, 255));

    // Coordinates of the original 52-square path: {row, column}.
    private static final int[][] PATH_CELLS = {
        {6, 1}, {6, 2}, {6, 3}, {6, 4}, {6, 5},
        {5, 6}, {4, 6}, {3, 6}, {2, 6}, {1, 6},
        {0, 6}, {0, 7}, {0, 8},
        {1, 8}, {2, 8}, {3, 8}, {4, 8}, {5, 8},
        {6, 9}, {6, 10}, {6, 11}, {6, 12}, {6, 13},
        {6, 14}, {7, 14}, {8, 14},
        {8, 13}, {8, 12}, {8, 11}, {8, 10}, {8, 9},
        {9, 8}, {10, 8}, {11, 8}, {12, 8}, {13, 8},
        {14, 8}, {14, 7}, {14, 6},
        {13, 6}, {12, 6}, {11, 6}, {10, 6}, {9, 6},
        {8, 5}, {8, 4}, {8, 3}, {8, 2}, {8, 1},
        {8, 0}, {7, 0}, {6, 0}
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

        innerOffset = board.getPaths()
                .containsKey(BoardPathId.PATH_64) ? 1 : 0;

        gridSize = 15 + 2 * innerOffset;

        initializeLayout();

        setPreferredSize(new Dimension(600, 600));
        setBackground(new Color(245, 247, 250));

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

        if (board.getPaths().containsKey(BoardPathId.PATH_64)) {
            pathCells.put(
                    BoardPathId.PATH_64, createOuterCells());
        }

        int[][] castles = {
            {0, 0}, {0, 9}, {9, 9}, {9, 0}
        };

        int[][] finishes = {
            {7, 6}, {6, 7}, {7, 8}, {8, 7}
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

            castleCells[side][0] =
                    castles[side][0] + innerOffset;

            castleCells[side][1] =
                    castles[side][1] + innerOffset;

            finishCells[side][0] =
                    finishes[side][0] + innerOffset;

            finishCells[side][1] =
                    finishes[side][1] + innerOffset;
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
    private int[][] createOuterCells() {
        int[][] cells =
                new int[BoardPathId.PATH_64.getLength()][2];

        int last = gridSize - 1;
        int next = 0;

        for (int column = 0; column < last; column++) {
            cells[next++] = new int[] {0, column};
        }

        for (int row = 0; row < last; row++) {
            cells[next++] = new int[] {row, last};
        }

        for (int column = last; column > 0; column--) {
            cells[next++] = new int[] {last, column};
        }

        for (int row = last; row > 0; row--) {
            cells[next++] = new int[] {row, 0};
        }

        return cells;
    }

    /** Returns a player's side using the model's inner arrows. */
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
            GameState.PiecePosition position =
                    gameState.getPiecePosition(piece);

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

        GameState.PiecePosition position =
                gameState.getPiecePosition(piece);

        return new MovementStep(
                position.getZone(),
                position.getPath(),
                position.getIndex());
    }

    // Displays each movement step before continuing the game.
    public void animateMovement(
            Piece piece,
            List<MovementStep> movementPath,
            Map<Piece, MovementStep> previousPositions,
            Runnable onFinished) {

        if (isAnimating()) {
            throw new IllegalStateException(
                    "A movement animation is already active");
        }

        if (movementPath.isEmpty()) {
            repaint();
            onFinished.run();
            return;
        }

        animationPositions = new LinkedHashMap<>(previousPositions);

        setCursor(Cursor.getDefaultCursor());
        repaint();

        Iterator<MovementStep> steps = movementPath.iterator();

        Timer timer = new Timer(MOVEMENT_DELAY_MS, null);

        timer.addActionListener(event -> {

            MovementStep step = steps.next();

            if (steps.hasNext()) {
                animationPositions.put(piece, step);
                repaint();
            } else {
                timer.stop();

                animationPositions = null;

                repaint();

                if (isShowing()) {
                    paintImmediately(0, 0, getWidth(), getHeight());
                }

                onFinished.run();
            }
        });

        timer.start();
    }
    
    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);

        int cellSize =
                Math.min(getWidth(), getHeight()) / gridSize;

        if (cellSize < 1) {
            return;
        }

        Graphics2D g2 = (Graphics2D) graphics.create();

        try {
            g2.setRenderingHint(
                    RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);

            int left =
                    (getWidth() - gridSize * cellSize) / 2;

            int top =
                    (getHeight() - gridSize * cellSize) / 2;

            g2.translate(left, top);

            g2.setFont(new Font(
                    Font.DIALOG,
                    Font.BOLD,
                    Math.max(12, cellSize / 2)));

            drawCastles(g2, cellSize);

            for (Map.Entry<BoardPathId, List<Square>> entry
                    : board.getPaths().entrySet()) {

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

        } finally {
            g2.dispose();
        }
    }

    /** Paints a square using its type, difficulty, and player color. */
    private void drawSquare(
            Graphics2D g2, Square square,
            int x, int y, int size) {

        Color background =
                square.getType() == SquareType.START
                ? colorFor(square.getPlayerColor())
                : SQUARE_BACKGROUNDS.getOrDefault(
                        square.getType(), Color.WHITE);

        g2.setColor(background);
        g2.fillRect(x, y, size, size);

        g2.setColor(Color.DARK_GRAY);
        g2.drawRect(x, y, size - 1, size - 1);

        String symbol = switch (square.getType()) {
            case START -> "#";
            case SAFE -> "★";
            case ARROW -> arrowFor(square.getPlayerColor());
            case QUESTION_EASY,
                 QUESTION_MEDIUM,
                 QUESTION_HARD -> "?";
            case SURPRISE -> "!";
            default -> "";
        };

        Color symbolColor = Color.BLACK;

        if (square.getType() == SquareType.ARROW) {
            symbolColor = colorFor(square.getPlayerColor());

        } else if (square.getType() == SquareType.START
                && !"Yellow".equals(square.getPlayerColor())) {

            symbolColor = Color.WHITE;
        }

        g2.setColor(symbolColor);

        FontMetrics metrics = g2.getFontMetrics();

        int textX =
                x + (size - metrics.stringWidth(symbol)) / 2;

        int textY =
                y + (size - metrics.getHeight()) / 2
                + metrics.getAscent();

        g2.drawString(symbol, textX, textY);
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

            g2.setColor(colorFor(color));
            g2.fillRect(x, y, size, size);

            g2.setColor(Color.DARK_GRAY);
            g2.drawRect(x, y, size - 1, size - 1);

            g2.setColor(Color.WHITE);
            g2.fillRoundRect(
                    x + cellSize,
                    y + cellSize,
                    4 * cellSize,
                    4 * cellSize,
                    cellSize,
                    cellSize);

            g2.setColor(Color.DARK_GRAY);
            g2.drawRoundRect(
                    x + cellSize,
                    y + cellSize,
                    4 * cellSize - 1,
                    4 * cellSize - 1,
                    cellSize,
                    cellSize);
        }

        for (Castle castle : board.getCastles()) {
            int[] origin =
                    castleCell(castle.getPlayerColor());

            for (Piece piece : castle.getPieces()) {
            	if (gameState != null
            	        && getDisplayedPosition(piece).zone() != PieceZone.CASTLE) {
            	    continue;
            	}

                int id = piece.getId();

                int centerX =
                        (origin[1] + 2 + 2 * (id % 2))
                        * cellSize;

                int centerY =
                        (origin[0] + 2 + 2 * (id / 2))
                        * cellSize;

                drawPandaPiece(
                        g2,
                        piece.getPlayerColor(),
                        centerX - cellSize / 2,
                        centerY - cellSize / 2,
                        cellSize);
            }
        }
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

                g2.setColor(colorFor(color));
                g2.fillRect(x, y, cellSize, cellSize);

                g2.setColor(Color.DARK_GRAY);
                g2.drawRect(
                        x, y, cellSize - 1, cellSize - 1);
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
                    new int[] {low, middle, low},
                    new int[] {low, middle, high}, 3);

            case 1 -> new Polygon(
                    new int[] {low, high, middle},
                    new int[] {low, low, middle}, 3);

            case 2 -> new Polygon(
                    new int[] {high, high, middle},
                    new int[] {low, high, middle}, 3);

            case 3 -> new Polygon(
                    new int[] {low, middle, high},
                    new int[] {high, middle, high}, 3);

            default -> throw new IllegalArgumentException(
                    "Unknown color: " + playerColor);
        };

        g2.setColor(colorFor(playerColor));
        g2.fillPolygon(triangle);

        g2.setColor(Color.DARK_GRAY);
        g2.drawPolygon(triangle);
    }

    /** Draws a panda face in a lighter shade of the player's color. */
    private void drawPandaPiece(
            Graphics2D g2, String playerColor,
            int x, int y, int size) {

        Graphics2D panda = (Graphics2D) g2.create();

        try {
            panda.translate(x, y);
            panda.scale(size / 100.0, size / 100.0);

            Color base = colorFor(playerColor);

            Color face = new Color(
                    (base.getRed() + 3 * 255) / 4,
                    (base.getGreen() + 3 * 255) / 4,
                    (base.getBlue() + 3 * 255) / 4);

            Color dark = new Color(32, 35, 40);

            panda.setStroke(new BasicStroke(
                    3f,
                    BasicStroke.CAP_ROUND,
                    BasicStroke.JOIN_ROUND));

            // Shadow.
            panda.setColor(new Color(0, 0, 0, 25));
            panda.fillOval(12, 20, 84, 78);

            // Ears.
            panda.setColor(dark);
            panda.fillOval(7, 2, 30, 30);
            panda.fillOval(63, 2, 30, 30);

            // Face and player-color outline.
            panda.setColor(face);
            panda.fillOval(8, 14, 84, 82);

            panda.setColor(base.darker());
            panda.drawOval(8, 14, 84, 82);

            // Eye patches.
            panda.setColor(dark);
            panda.fillOval(21, 34, 24, 31);
            panda.fillOval(55, 34, 24, 31);

            // Eyes.
            panda.setColor(Color.WHITE);
            panda.fillOval(29, 44, 9, 11);
            panda.fillOval(62, 44, 9, 11);

            panda.setColor(dark);
            panda.fillOval(33, 48, 5, 6);
            panda.fillOval(63, 48, 5, 6);

            // Cheeks.
            panda.setColor(new Color(245, 159, 170));
            panda.fillOval(16, 64, 14, 7);
            panda.fillOval(69, 64, 14, 7);

            // Nose and smile.
            panda.setColor(dark);
            panda.fillOval(43, 61, 14, 10);
            panda.drawLine(50, 70, 50, 74);
            panda.drawArc(38, 68, 12, 12, 180, 180);
            panda.drawArc(50, 68, 12, 12, 180, 180);

        } finally {
            panda.dispose();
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

        Map<Piece, Rectangle> pieceBounds =
                calculateMovedPieceBounds(cellSize);

        for (Map.Entry<Piece, Rectangle> entry
                : pieceBounds.entrySet()) {

            Piece piece = entry.getKey();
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

                highlight.setColor(new Color(255, 193, 7));
                highlight.setStroke(new BasicStroke(3f));

                highlight.drawRoundRect(
                        bounds.x + 1,
                        bounds.y + 1,
                        Math.max(1, bounds.width - 2),
                        Math.max(1, bounds.height - 2),
                        10, 10);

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

        int cellSize =
                Math.min(getWidth(), getHeight()) / gridSize;

        if (cellSize < 1) {
            return null;
        }

        int left =
                (getWidth() - gridSize * cellSize) / 2;

        int top =
                (getHeight() - gridSize * cellSize) / 2;

        int x = mouseX - left;
        int y = mouseY - top;

        // Check pieces currently in castles.
        for (Castle castle : board.getCastles()) {
            int[] origin =
                    castleCell(castle.getPlayerColor());

            for (Piece piece : castle.getPieces()) {
            	if (onOpponentPieceSelected != null
            	        || !gameState.isInCastle(piece)) {
            	    continue;
            	}

                int id = piece.getId();

                int centerX =
                        (origin[1] + 2 + 2 * (id % 2))
                        * cellSize;

                int centerY =
                        (origin[0] + 2 + 2 * (id / 2))
                        * cellSize;

                int pieceX = centerX - cellSize / 2;
                int pieceY = centerY - cellSize / 2;

                if (isInsidePiece(
                        x, y, pieceX, pieceY, cellSize)) {
                    return piece;
                }
            }
        }

        // Check pieces on shared paths, home paths, or the finish.
        Map<Piece, Rectangle> pieceBounds =
                calculateMovedPieceBounds(cellSize);

        for (Map.Entry<Piece, Rectangle> entry
                : pieceBounds.entrySet()) {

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
    private int[] cellForMovedPiece(Piece piece) {

        MovementStep position = getDisplayedPosition(piece);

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
    private Map<Piece, Rectangle> calculateMovedPieceBounds(
            int cellSize) {

        Map<Point, List<Piece>> groups =
                new LinkedHashMap<>();

        Map<Piece, Rectangle> bounds =
                new LinkedHashMap<>();

        if (gameState == null) {
            return bounds;
        }

        List<Piece> pieces =
                new ArrayList<>(gameState.getPieces());

        // Stable ordering keeps drawing and selection consistent.
        pieces.sort(
                Comparator.comparing(Piece::getPlayerColor)
                        .thenComparingInt(Piece::getId));

        for (Piece piece : pieces) {
            int[] cell = cellForMovedPiece(piece);

            if (cell == null) {
                continue;
            }

            Point cellPoint = new Point(cell[1], cell[0]);

            groups.computeIfAbsent(
                    cellPoint,
                    key -> new ArrayList<>()).add(piece);
        }

        for (Map.Entry<Point, List<Piece>> entry
                : groups.entrySet()) {

            List<Piece> group = entry.getValue();

            int count = group.size();

            int columns =
                    (int) Math.ceil(Math.sqrt(count));

            int rows =
                    (int) Math.ceil((double) count / columns);

            int pieceSize = Math.max(
                    1, cellSize / Math.max(columns, rows));

            int startX =
                    entry.getKey().x * cellSize
                    + (cellSize - columns * pieceSize) / 2;

            int startY =
                    entry.getKey().y * cellSize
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