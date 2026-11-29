
package Model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import Model.GameState.BoardPathId;

// Shared data and construction helpers for all board difficulties.
public abstract class GameBoard {

    private final Map<BoardPathId, List<Square>> paths =
            new EnumMap<>(BoardPathId.class);

    private final Map<BoardPathId, List<Square>> readOnlyPaths =
            Collections.unmodifiableMap(paths);

    private final List<Castle> castles;
    private final List<HomePath> homePaths;

    protected GameBoard(GameConfiguration configuration) {
        if (configuration == null) {
            throw new IllegalArgumentException(
                    "Configuration cannot be null");
        }

        List<Castle> playerCastles = new ArrayList<>();
        List<HomePath> playerHomePaths = new ArrayList<>();

        for (Player player : configuration.getPlayers()) {
            String color = player.getColor();

            playerCastles.add(new Castle(color));
            playerHomePaths.add(new HomePath(color));
        }

        castles = List.copyOf(playerCastles);
        homePaths = List.copyOf(playerHomePaths);
    }

    // Creates a mutable path for placing special squares.
    protected final List<Square> createRegularPath(
            BoardPathId pathId) {

        List<Square> squares =
                new ArrayList<>(pathId.getLength());

        for (int i = 0; i < pathId.getLength(); i++) {
            squares.add(
                    new Square(i, SquareType.REGULAR, null));
        }

        return squares;
    }

    // Stores a completed path as an unmodifiable list.
    protected final void registerPath(
            BoardPathId pathId, List<Square> squares) {

        if (squares.size() != pathId.getLength()) {
            throw new IllegalArgumentException(
                    "Incorrect path length");
        }

        if (paths.containsKey(pathId)) {
            throw new IllegalArgumentException(
                    "Path already exists: " + pathId);
        }

        paths.put(pathId, List.copyOf(squares));
    }

    // Random placement preserves existing special squares.
    protected final void placeRandomSquares(
            List<Square> squares,
            SquareType type,
            int count) {

        List<Integer> available = new ArrayList<>();

        for (int i = 0; i < squares.size(); i++) {
            if (squares.get(i).getType()
                    == SquareType.REGULAR) {

                available.add(i);
            }
        }

        if (count < 0 || count > available.size()) {
            throw new IllegalArgumentException(
                    "Invalid random square count");
        }

        Collections.shuffle(available);

        for (int i = 0; i < count; i++) {
            int index = available.get(i);
            Square original = squares.get(index);

            squares.set(index, new Square(
                    original.getIndex(),
                    type,
                    original.getPlayerColor()));
        }
    }

    public final List<Square> getPath(
            BoardPathId pathId) {

        List<Square> path = paths.get(pathId);

        if (path == null) {
            throw new IllegalArgumentException(
                    "Path is not supported by this board: "
                    + pathId);
        }

        return path;
    }

    public final Map<BoardPathId, List<Square>> getPaths() {
        return readOnlyPaths;
    }

    public final List<Square> getCommonPath() {
        return getPath(BoardPathId.PATH_52);
    }

    public final List<Castle> getCastles() {
        return castles;
    }

    public final List<HomePath> getHomePaths() {
        return homePaths;
    }
}