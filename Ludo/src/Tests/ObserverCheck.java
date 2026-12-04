package Tests;

import java.util.ArrayList;
import java.util.List;

import Model.GameEvent;
import Model.GameObserver;
import Model.ObserverSupport;
import Model.Player;

public class ObserverCheck {

    private static int passed = 0;

    public static void main(String[] args) {

        Player player = new Player("Test Player", "Red");

        GameEvent event = new GameEvent(
                GameEvent.Type.TURN_CHANGED, player);

        ObserverSupport support = new ObserverSupport();

        List<GameEvent> firstEvents = new ArrayList<>();
        List<GameEvent> secondEvents = new ArrayList<>();

        GameObserver firstObserver = firstEvents::add;
        GameObserver secondObserver = secondEvents::add;

        // Test 1: Register and notify an observer.
        support.addObserver(firstObserver);
        support.notifyObservers(event);

        check(firstEvents.size() == 1,
                "Observer registration");

        check(firstEvents.get(0) == event,
                "Correct event delivery");

        // Test 2: Notify multiple observers.
        support.addObserver(secondObserver);
        support.notifyObservers(event);

        check(firstEvents.size() == 2
                && secondEvents.size() == 1,
                "Multiple observers");

        // Test 3: Prevent duplicate registration.
        support.addObserver(firstObserver);
        support.notifyObservers(event);

        check(firstEvents.size() == 3,
                "Duplicate registration prevention");

        // Test 4: Remove an observer.
        support.removeObserver(firstObserver);
        support.notifyObservers(event);

        check(firstEvents.size() == 3
                && secondEvents.size() == 3,
                "Observer removal");

        // Test 5: Preserve registration order.
        ObserverSupport orderedSupport = new ObserverSupport();
        List<String> order = new ArrayList<>();

        orderedSupport.addObserver(e -> order.add("First"));
        orderedSupport.addObserver(e -> order.add("Second"));
        orderedSupport.notifyObservers(event);

        check(order.equals(List.of("First", "Second")),
                "Notification order");

        // Test 6: Ignore null observers.
        support.addObserver(null);
        support.notifyObservers(event);

        check(secondEvents.size() == 4,
                "Null observer handling");

        // Test 7: Remove an observer during notification.
        ObserverSupport removalSupport = new ObserverSupport();

        List<GameEvent> selfEvents = new ArrayList<>();
        List<GameEvent> remainingEvents = new ArrayList<>();

        GameObserver selfRemovingObserver = new GameObserver() {

            @Override
            public void update(GameEvent event) {
                selfEvents.add(event);
                removalSupport.removeObserver(this);
            }
        };

        removalSupport.addObserver(selfRemovingObserver);
        removalSupport.addObserver(remainingEvents::add);

        removalSupport.notifyObservers(event);
        removalSupport.notifyObservers(event);

        check(selfEvents.size() == 1
                && remainingEvents.size() == 2,
                "Removal during notification");

        // Test 8: Independent ObserverSupport instances.
        ObserverSupport independentSupport =
                new ObserverSupport();

        independentSupport.notifyObservers(event);

        check(secondEvents.size() == 4,
                "Independent observer collections");

        // Test 9: Repeated event notifications.
        support.notifyObservers(event);
        support.notifyObservers(event);

        check(secondEvents.size() == 6,
                "Repeated event notifications");

        System.out.println(
                "\nALL OBSERVER CHECKS PASSED: " + passed);
    }

    private static void check(boolean condition, String message) {

        if (!condition) {
            throw new AssertionError("FAIL: " + message);
        }

        passed++;
        System.out.println("PASS: " + message);
    }
}