package logic.boss;

import java.util.Arrays;
import java.util.List;

/**
 * The legendary and mythical Pokemon that come as bosses. Every one of the 20 waves ends with one.
 * <ul>
 *   <li>Normal waves: 18 legendaries in Pokedex order, from Mew (wave 1) to Groudon (wave 19).</li>
 *   <li>Waves 10 and 20: a <b>titan</b> instead, the strongest form of a legendary
 *   (Armored Mewtwo, then Mega Rayquaza), with {@link #TITAN_HP_MULTIPLIER} times the health.</li>
 * </ul>
 */
public enum Legendary {
    // Normal bosses, in Pokedex order
    MEW("Mew", "mew", 44),
    ARTICUNO("Articuno", "articuno", 42),
    ZAPDOS("Zapdos", "zapdos", 44),
    MOLTRES("Moltres", "moltres", 42),
    MEWTWO("Mewtwo", "mewtwo", 45),
    RAIKOU("Raikou", "raikou", 46),
    ENTEI("Entei", "entei", 42),
    SUICUNE("Suicune", "suicune", 44),
    LUGIA("Lugia", "lugia", 42),
    HO_OH("Ho-Oh", "hooh", 42),
    CELEBI("Celebi", "celebi", 40),
    REGIROCK("Regirock", "regirock", 30),
    REGICE("Regice", "regice", 30),
    REGISTEEL("Registeel", "registeel", 30),
    LATIAS("Latias", "latias", 46),
    LATIOS("Latios", "latios", 46),
    KYOGRE("Kyogre", "kyogre", 38),
    GROUDON("Groudon", "groudon", 36),

    // Titans: waves 10 and 20
    ARMORED_MEWTWO("Armored Mewtwo", "armoredmewtwo", 34, true),
    MEGA_RAYQUAZA("Mega Rayquaza", "megarayquaza", 38, true);

    /** Every TITAN_EVERY waves a titan comes instead of a normal legendary. */
    public static final int TITAN_EVERY = 10;
    /** A titan has this many times a normal boss's health. */
    public static final int TITAN_HP_MULTIPLIER = 2;

    private final String displayName;
    private final String spriteKey;
    private final double speed;
    private final boolean titan;

    Legendary(String displayName, String spriteKey, double speed) {
        this(displayName, spriteKey, speed, false);
    }

    Legendary(String displayName, String spriteKey, double speed, boolean titan) {
        this.displayName = displayName;
        this.spriteKey = spriteKey;
        this.speed = speed;
        this.titan = titan;
    }

    /**
     * The boss of a wave (null for wave 0 or less). Waves 10 and 20 get a titan; every other wave
     * gets the next normal legendary, so wave 1 is Mew, wave 9 Lugia, wave 10 Armored Mewtwo,
     * wave 11 Ho-Oh, wave 19 Groudon and wave 20 Mega Rayquaza. (Past the last one the list would
     * simply start again, but the game ends at wave 20.)
     */
    public static Legendary forWave(int wave) {
        if (wave <= 0) {
            return null;
        }
        if (wave % TITAN_EVERY == 0) {
            List<Legendary> titans = titans();
            return titans.get((wave / TITAN_EVERY - 1) % titans.size());
        }
        List<Legendary> normal = normals();
        int normalWavesBefore = wave - 1 - wave / TITAN_EVERY;
        return normal.get(normalWavesBefore % normal.size());
    }

    /** The normal legendaries, in boss order. */
    public static List<Legendary> normals() {
        return Arrays.stream(values()).filter(l -> !l.titan).toList();
    }

    /** The titans, in boss order. */
    public static List<Legendary> titans() {
        return Arrays.stream(values()).filter(l -> l.titan).toList();
    }

    /** True for the big every-10-waves bosses. */
    public boolean isTitan() {
        return titan;
    }

    public String getDisplayName() {
        return displayName;
    }

    /** Sprite file name in /sprites, e.g. "hooh". */
    public String getSpriteKey() {
        return spriteKey;
    }

    /** Pixels per second: slower than every Poke Ball, so the team gets time to hit it. */
    public double getSpeed() {
        return speed;
    }
}
