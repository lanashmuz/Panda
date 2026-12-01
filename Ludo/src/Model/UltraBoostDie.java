package Model;

import java.util.Random;

/**
 * Special multiplier die used during UltraBoost turns, rolling values 1 to 6.
 */
public class UltraBoostDie extends Die {

    public UltraBoostDie() {
        super(6);
    }

    public UltraBoostDie(Random random) {
        super(6, random);
    }
}