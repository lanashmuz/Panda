package Model;

import java.util.Objects;

/** Immutable cosmetic choices shared by all four of a player's pandas. */
public record PandaAppearance(Outfit outfit, Headwear headwear, boolean glasses, boolean bowTie) {
    public static final PandaAppearance DEFAULT =
            new PandaAppearance(Outfit.CLASSIC, Headwear.NONE, false, false);

    public PandaAppearance {
        Objects.requireNonNull(outfit, "Outfit");
        Objects.requireNonNull(headwear, "Headwear");
    }

    public PandaAppearance withOutfit(Outfit next) {
        return new PandaAppearance(next, headwear, glasses, bowTie);
    }

    public PandaAppearance withHeadwear(Headwear next) {
        return new PandaAppearance(outfit, next, glasses, bowTie);
    }

    public PandaAppearance withGlasses(boolean enabled) {
        return new PandaAppearance(outfit, headwear, enabled, bowTie);
    }

    public PandaAppearance withBowTie(boolean enabled) {
        return new PandaAppearance(outfit, headwear, glasses, enabled);
    }

    public enum Outfit {
        CLASSIC("Classic"), DENIM("Denim Overalls"), HOODIE("Cozy Hoodie"),
        VARSITY("Varsity Jacket"), PROFESSOR("Professor Vest"), ADVENTURE("Adventure Vest");

        private final String label;
        Outfit(String label) { this.label = label; }
        public String getLabel() { return label; }
    }

    /** One headwear item at a time; glasses and bow tie are independent. */
    public enum Headwear {
        NONE("None"), CROWN("Crown"), CAP("Cap"), HEADPHONES("Headphones");

        private final String label;
        Headwear(String label) { this.label = label; }
        public String getLabel() { return label; }
    }
}
