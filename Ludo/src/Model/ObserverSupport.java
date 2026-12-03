package Model;

import java.util.Set;
import java.util.LinkedHashSet;
import java.util.ArrayList;

// Manages observer registration, removal and notification.
public class ObserverSupport {

    private final Set<GameObserver> observers =
            new LinkedHashSet<>();

    // Registers an observer without allowing duplicates.
    public void addObserver(GameObserver observer) {
        if (observer != null) {
            observers.add(observer);
        }
    }

    // Removes a registered observer.
    public void removeObserver(GameObserver observer) {
        observers.remove(observer);
    }

    // Notifies all registered observers about a game event.
    public void notifyObservers(GameEvent event) {
        for (GameObserver observer : new ArrayList<>(observers)) {
            observer.update(event);
        }
    }
}