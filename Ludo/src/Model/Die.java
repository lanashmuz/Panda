package Model;

import java.util.Random;

public abstract class Die {

    private final int sides;
    private final Random random = new Random();

    protected Die(int sides) {
        if (sides < 1) {
            throw new IllegalArgumentException(
                    "A die must have at least one side");
        }

        this.sides = sides;
    }

    // Generates an equally likely result from 1 to sides.
    public int roll() {
        return random.nextInt(sides) + 1;
    }
}