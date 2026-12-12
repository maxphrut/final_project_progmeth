package logic.boss;

import java.util.Arrays;
import java.util.List;

/**
 * The legendary and mythical Pokemon that come as bosses. Every wave ends with one.
 * <ul>
 *   <li>Normal waves: the legendary, mythical and sub-legendary Pokemon in Pokedex order
 *   (Mew, Articuno, Zapdos, Moltres, Mewtwo, Raikou, Entei, Suicune, Lugia ... up to Pecharunt),
 *   then round again. Ordinary Pokemon and pseudo-legendaries are never bosses.</li>
 *   <li>Every 10th wave (10, 20, 30 ...): a <b>titan</b> instead, the strongest form of a legendary
 *   (Armored Mewtwo, Mega Rayquaza, Mega Mewtwo Y, Primal Kyogre, the Origin Forme trio, Ultra Necrozma ...), with {@link #TITAN_HP_MULTIPLIER} times the
 *   health, then round again.</li>
 * </ul>
 */
public enum Legendary {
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
    RAYQUAZA("Rayquaza", "rayquaza", 48),
    JIRACHI("Jirachi", "jirachi", 38),
    DEOXYS("Deoxys", "deoxys", 50),
    UXIE("Uxie", "uxie", 38),
    MESPRIT("Mesprit", "mesprit", 38),
    AZELF("Azelf", "azelf", 40),
    DIALGA("Dialga", "dialga", 36),
    PALKIA("Palkia", "palkia", 38),
    HEATRAN("Heatran", "heatran", 34),
    REGIGIGAS("Regigigas", "regigigas", 28),
    GIRATINA("Giratina", "giratina", 40),
    CRESSELIA("Cresselia", "cresselia", 38),
    MANAPHY("Manaphy", "manaphy", 38),
    DARKRAI("Darkrai", "darkrai", 42),
    SHAYMIN("Shaymin", "shaymin", 38),
    ARCEUS("Arceus", "arceus", 40),
    VICTINI("Victini", "victini", 42),
    COBALION("Cobalion", "cobalion", 40),
    TERRAKION("Terrakion", "terrakion", 40),
    VIRIZION("Virizion", "virizion", 42),
    TORNADUS("Tornadus", "tornadus", 46),
    THUNDURUS("Thundurus", "thundurus", 46),
    RESHIRAM("Reshiram", "reshiram", 40),
    ZEKROM("Zekrom", "zekrom", 42),
    LANDORUS("Landorus", "landorus", 40),
    KYUREM("Kyurem", "kyurem", 36),
    KELDEO("Keldeo", "keldeo", 44),
    MELOETTA("Meloetta", "meloetta", 40),
    GENESECT("Genesect", "genesect", 44),
    XERNEAS("Xerneas", "xerneas", 44),
    YVELTAL("Yveltal", "yveltal", 44),
    ZYGARDE("Zygarde", "zygarde", 40),
    DIANCIE("Diancie", "diancie", 36),
    HOOPA("Hoopa", "hoopa", 38),
    VOLCANION("Volcanion", "volcanion", 36),
    SILVALLY("Silvally", "silvally", 42),
    TAPU_KOKO("Tapu Koko", "tapukoko", 48),
    TAPU_LELE("Tapu Lele", "tapulele", 42),
    TAPU_BULU("Tapu Bulu", "tapubulu", 34),
    TAPU_FINI("Tapu Fini", "tapufini", 38),
    SOLGALEO("Solgaleo", "solgaleo", 42),
    LUNALA("Lunala", "lunala", 42),
    NECROZMA("Necrozma", "necrozma", 36),
    MAGEARNA("Magearna", "magearna", 36),
    MARSHADOW("Marshadow", "marshadow", 48),
    ZERAORA("Zeraora", "zeraora", 50),
    MELMETAL("Melmetal", "melmetal", 28),
    ZACIAN("Zacian", "zacian", 48),
    ZAMAZENTA("Zamazenta", "zamazenta", 38),
    ETERNATUS("Eternatus", "eternatus", 34),
    URSHIFU("Urshifu", "urshifu", 44),
    ZARUDE("Zarude", "zarude", 42),
    REGIELEKI("Regieleki", "regieleki", 54),
    REGIDRAGO("Regidrago", "regidrago", 30),
    GLASTRIER("Glastrier", "glastrier", 32),
    SPECTRIER("Spectrier", "spectrier", 48),
    CALYREX("Calyrex", "calyrex", 36),
    ENAMORUS("Enamorus", "enamorus", 42),
    WO_CHIEN("Wo-Chien", "wochien", 30),
    CHIEN_PAO("Chien-Pao", "chienpao", 46),
    TING_LU("Ting-Lu", "tinglu", 30),
    CHI_YU("Chi-Yu", "chiyu", 42),
    KORAIDON("Koraidon", "koraidon", 46),
    MIRAIDON("Miraidon", "miraidon", 46),
    OKIDOGI("Okidogi", "okidogi", 38),
    MUNKIDORI("Munkidori", "munkidori", 44),
    FEZANDIPITI("Fezandipiti", "fezandipiti", 42),
    OGERPON("Ogerpon", "ogerpon", 44),
    TERAPAGOS("Terapagos", "terapagos", 34),
    PECHARUNT("Pecharunt", "pecharunt", 32),

    // Titans: every 10th wave (10, 20, 30 ...)
    ARMORED_MEWTWO("Armored Mewtwo", "armoredmewtwo", 34, true),
    MEGA_RAYQUAZA("Mega Rayquaza", "megarayquaza", 38, true),
    MEGA_MEWTWO_Y("Mega Mewtwo Y", "megamewtwoy", 40, true),
    MEGA_MEWTWO_X("Mega Mewtwo X", "megamewtwox", 38, true),
    PRIMAL_KYOGRE("Primal Kyogre", "primalkyogre", 30, true),
    PRIMAL_GROUDON("Primal Groudon", "primalgroudon", 28, true),
    ORIGIN_DIALGA("Origin Dialga", "origindialga", 30, true),
    ORIGIN_PALKIA("Origin Palkia", "originpalkia", 32, true),
    ORIGIN_GIRATINA("Origin Giratina", "origingiratina", 38, true),
    WHITE_KYUREM("White Kyurem", "whitekyurem", 32, true),
    BLACK_KYUREM("Black Kyurem", "blackkyurem", 32, true),
    HOOPA_UNBOUND("Hoopa Unbound", "hoopaunbound", 34, true),
    MEGA_ZYGARDE("Mega Zygarde", "megazygarde", 30, true),
    ULTRA_NECROZMA("Ultra Necrozma", "ultranecrozma", 36, true),
    CROWNED_ZACIAN("Crowned Zacian", "crownedzacian", 40, true),
    CROWNED_ZAMAZENTA("Crowned Zamazenta", "crownedzamazenta", 34, true),
    ETERNAMAX_ETERNATUS("Eternamax Eternatus", "eternamaxeternatus", 26, true);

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
     * The boss of a wave (null only for wave 0 or less). Waves 10, 20 ... get the next titan;
     * every other wave gets the next normal legendary, so wave 1 is Mew, wave 2 Articuno,
     * wave 9 Lugia, wave 10 a titan and wave 11 Ho-Oh.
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
