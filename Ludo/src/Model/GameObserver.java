package Model;

/**
 * Observer interface for objects interested in game state changes.
 */
public interface GameObserver {

    /**
     * Receives a notification when a game event occurs.
     *
     * @param event the event describing the change
     */
    void update(GameEvent event);
}