package Model;

// Represents a change that occurred during the game.
public final class GameEvent {

    // Defines the supported game event types.
    public enum Type {
        PIECE_MOVED,
        PIECE_CAPTURED,
        TURN_CHANGED,
        PLAYER_FINISHED,
        GAME_ENDED
    }

    private final Type type;
    private final Player player;

    public GameEvent(Type type, Player player) {
        this.type = type;
        this.player = player;
    }

    public Type getType() {
        return type;
    }

    public Player getPlayer() {
        return player;
    }
}