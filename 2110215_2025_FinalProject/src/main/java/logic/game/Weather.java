package logic.game;

/**
 * Weather a Weather Controller puts over the whole map while it stands on the field.
 * Rain powers up Water moves, harsh sunlight powers up Fire moves, and snow slows every ball a little.
 */
public enum Weather {
    CLEAR("Clear", null, 1.0, "#ffffff"),
    /** Drizzle (Politoed): Water-type Pokemon hit 1.5x as hard. */
    RAIN("Rain", "Water", 1.0, "#4fa3ff"),
    /** Drought (Torkoal, Mega Charizard Y): Fire-type Pokemon hit 1.5x as hard. */
    SUN("Harsh Sunlight", "Fire", 1.0, "#ffb300"),
    /** Snow Warning (Mega Froslass): every ball and boss walks at 85% speed. */
    SNOW("Snow", null, 0.85, "#b3e5fc");

    /** Damage multiplier for the type the weather powers up. */
    public static final double TYPE_BOOST = 1.5;

    private final String displayName;
    private final String boostedType;
    private final double enemySpeed;
    private final String color;

    Weather(String displayName, String boostedType, double enemySpeed, String color) {
        this.displayName = displayName;
        this.boostedType = boostedType;
        this.enemySpeed = enemySpeed;
        this.color = color;
    }

    /** Damage multiplier for a Pokemon of the given type, e.g. 1.5 for "Fire" in the sun. */
    public double damageFor(String typeName) {
        return boostedType != null && typeName != null && typeName.contains(boostedType) ? TYPE_BOOST : 1.0;
    }

    public String getDisplayName() {
        return displayName;
    }

    /** The type this weather powers up, or null. */
    public String getBoostedType() {
        return boostedType;
    }

    /** Speed multiplier for every enemy (1 = normal). */
    public double getEnemySpeed() {
        return enemySpeed;
    }

    public String getColor() {
        return color;
    }
}
