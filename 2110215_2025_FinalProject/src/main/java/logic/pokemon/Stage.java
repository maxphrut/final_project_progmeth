package logic.pokemon;

/**
 * One form in an evolution line, e.g. Charmeleon.
 *
 * @param name       form name (also the sprite file name, see getSpriteKey in Pokemon)
 * @param move       attack name shown in the HUD
 * @param damage     damage per hit
 * @param range      attack range in pixels
 * @param cooldown   seconds between attacks
 * @param evolveCost coins to evolve INTO this form (0 for the first form)
 * @param heightM    real Pokedex height in metres, used to draw the forms at believable sizes
 */
public record Stage(String name, String move, int damage, double range, double cooldown, int evolveCost,
                    double heightM) {

    /** Smallest drawn size, in tiles (a 0.3 m Pokemon like Caterpie). */
    public static final double MIN_SCALE = 0.75;
    /** Largest drawn size, in tiles (a giant like Gigantamax Snorlax is capped here). */
    public static final double MAX_SCALE = 2.0;

    /**
     * Drawn size in tiles. Grows with the real height so later forms look bigger than earlier
     * ones, but squeezed into MIN..MAX so tiny Pokemon stay visible and giants fit the map.
     */
    public double sizeScale() {
        return Math.max(MIN_SCALE, Math.min(MAX_SCALE, 0.6 + 0.5 * heightM));
    }
}
