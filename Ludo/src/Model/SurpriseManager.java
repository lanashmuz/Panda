package Model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Random;
import java.util.function.DoubleSupplier;

/**
 * Context class in the Strategy pattern responsible for selecting and executing
 * a {@link SurpriseStrategy} based on configured probability weights.
 *
 * <p>Default probability distribution:
 * <ul>
 *   <li>10% - {@link MoveToFinishStrategy}</li>
 *   <li>10% - {@link MoveOpponentBackStrategy}</li>
 *   <li>10% - {@link ReturnToCastleStrategy}</li>
 *   <li>30% - {@link MoveBackwardThreeStrategy}</li>
 *   <li>30% - {@link LoseNextTurnStrategy}</li>
 *   <li>10% - {@link SpecialUltraBoostTurnStrategy}</li>
 * </ul>
 *
 * <p>Adding a new surprise behavior requires only implementing {@link SurpriseStrategy}
 * and registering it via {@link #registerStrategy(double, SurpriseStrategy)} without
 * modifying any existing strategy classes.
 */
public class SurpriseManager {

    public static final class WeightedStrategy {
        private final double probability;
        private final SurpriseStrategy strategy;

        public WeightedStrategy(double probability, SurpriseStrategy strategy) {
            if (probability <= 0.0) {
                throw new IllegalArgumentException("Probability must be positive.");
            }
            this.probability = probability;
            this.strategy = Objects.requireNonNull(strategy, "Strategy cannot be null.");
        }

        public double getProbability() {
            return probability;
        }

        public SurpriseStrategy getStrategy() {
            return strategy;
        }
    }

    private final List<WeightedStrategy> entries = new ArrayList<>();
    private final DoubleSupplier randomSupplier;

    /**
     * Creates a SurpriseManager configured with the 6 standard game probabilities.
     */
    public SurpriseManager() {
        this(new Random()::nextDouble);
    }

    /**
     * Creates a SurpriseManager with a custom random source [0.0, 1.0) for deterministic testing.
     */
    public SurpriseManager(DoubleSupplier randomSupplier) {
        this.randomSupplier = Objects.requireNonNull(randomSupplier, "Random supplier cannot be null.");
        registerDefaultStrategies();
    }

    private void registerDefaultStrategies() {
        registerStrategy(0.10, new MoveToFinishStrategy());
        registerStrategy(0.10, new MoveOpponentBackStrategy());
        registerStrategy(0.10, new ReturnToCastleStrategy());
        registerStrategy(0.30, new MoveBackwardThreeStrategy());
        registerStrategy(0.30, new LoseNextTurnStrategy());
        registerStrategy(0.10, new SpecialUltraBoostTurnStrategy());
    }

    /**
     * Registers an additional surprise strategy without modifying existing strategy classes.
     */
    public final void registerStrategy(double probability, SurpriseStrategy strategy) {
        entries.add(new WeightedStrategy(probability, strategy));
    }

    public List<WeightedStrategy> getRegisteredStrategies() {
        return Collections.unmodifiableList(entries);
    }

    /**
     * Selects a strategy using the configured probabilities without executing it.
     */
    public SurpriseStrategy selectStrategy() {
        if (entries.isEmpty()) {
            throw new IllegalStateException("No surprise strategies registered.");
        }

        double totalWeight = entries.stream()
                .mapToDouble(WeightedStrategy::getProbability)
                .sum();

        double roll = randomSupplier.getAsDouble();
        if (roll < 0.0 || roll >= 1.0) {
            throw new IllegalStateException("Random value must be in [0.0, 1.0), got: " + roll);
        }

        double target = roll * totalWeight;
        double cumulative = 0.0;

        for (WeightedStrategy entry : entries) {
            cumulative += entry.getProbability();
            if (target < cumulative) {
                return entry.getStrategy();
            }
        }

        return entries.get(entries.size() - 1).getStrategy();
    }

    /**
     * Selects one random strategy according to the defined probabilities and executes it.
     */
    public SurpriseOutcome triggerRandomSurprise(SurpriseContext context) {
        Objects.requireNonNull(context, "SurpriseContext cannot be null.");
        SurpriseStrategy chosen = selectStrategy();
        return chosen.execute(context);
    }
}