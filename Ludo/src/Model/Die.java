package Model;

import java.util.Objects;
import java.util.Random;

public abstract class Die {

    private final int sides;
    private final Random random;

    protected Die(int sides) {
        this(sides, new Random());
    }

    protected Die(int sides, Random random) {
        if (sides < 1) {
            throw new IllegalArgumentException(
                    "A die must have at least one side");
        }

        this.sides = sides;
        this.random = Objects.requireNonNull(random, "Random cannot be null");
    }

    // Generates an equally likely result from 1 to sides.
    public int roll() {
        return random.nextInt(sides) + 1;
    }
}