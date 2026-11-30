package Model;

import java.util.Objects;

/**
 * Immutable result produced when a {@link SurpriseStrategy} executes.
 */
public final class SurpriseOutcome {

    private final String surpriseName;
    private final String message;
    private final boolean pieceMoved;

    public SurpriseOutcome(String surpriseName, String message, boolean pieceMoved) {
        this.surpriseName = Objects.requireNonNull(surpriseName, "Surprise name cannot be null");
        this.message = Objects.requireNonNull(message, "Surprise message cannot be null");
        this.pieceMoved = pieceMoved;
    }

    public String getSurpriseName() {
        return surpriseName;
    }

    public String getMessage() {
        return message;
    }

    public boolean isPieceMoved() {
        return pieceMoved;
    }
}