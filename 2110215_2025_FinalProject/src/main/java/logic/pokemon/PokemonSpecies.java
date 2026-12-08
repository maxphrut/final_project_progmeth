package logic.pokemon;

import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

/**
 * The 9 evolution lines the player picks a team of 3 from ("/" marks a split where the player
 * chooses the next form).
 * The shop needs a name and a price before a Pokemon exists, so they live here.
 * The team select screen shows each line by its best-known final form ("Charizard line").
 */
public enum PokemonSpecies {
    CHARMANDER("Charmander", "Charizard", "Charmander > Charmeleon > Charizard > Mega X / Mega Y", "Fire", "#f08030",
            "Close claws, then Mega X claws or Mega Y blast"),
    FROAKIE("Froakie", "Greninja", "Froakie > Frogadier > Greninja > Ash / Mega", "Water", "#6890f0",
            "Water shuriken at several balls"),
    MUNCHLAX("Munchlax", "Snorlax", "Munchlax > Snorlax > Gigantamax Snorlax", "Normal", "#a8a878",
            "Slow body slams that hit an area"),
    ONIX("Onix", "Steelix", "Onix > Steelix > Mega Steelix", "Rock", "#b8a038",
            "Huge and slow, slams the whole area"),
    CATERPIE("Caterpie", "Butterfree", "Caterpie > Metapod > Butterfree > Gigantamax", "Bug", "#a8b820",
            "Sleep Powder: balls stop and doze off"),
    HAPPINY("Happiny", "Blissey", "Happiny > Chansey > Blissey", "Normal", "#a8a878",
            "Heals the tanks around it every 2 s"),
    POLIWAG("Poliwag", "Politoed", "Poliwag > Poliwhirl > Politoed", "Water", "#6890f0",
            "Politoed's Drizzle: rain, Water moves 1.5x"),
    SNORUNT("Snorunt", "Froslass", "Snorunt > Froslass > Mega Froslass", "Ice", "#98d8d8",
            "Mega Froslass brings snow: every ball slower"),
    TORKOAL("Torkoal", "Torkoal", "Torkoal", "Fire", "#f08030",
            "Drought on landing: sun, Fire moves 1.5x");

    public static final int TEAM_SIZE = 3;

    private final String displayName;
    private final String coverForm;
    private final String evolutionLine;
    private final String typeName;
    private final String color;
    private final String description;

    PokemonSpecies(String displayName, String coverForm, String evolutionLine, String typeName,
                   String color, String description) {
        this.displayName = displayName;
        this.coverForm = coverForm;
        this.evolutionLine = evolutionLine;
        this.typeName = typeName;
        this.color = color;
        this.description = description;
    }

    /** Type shown on the team select card, e.g. "Fire". */
    public String getTypeName() {
        return typeName;
    }

    /** Card colour for the type (hex). */
    public String getColor() {
        return color;
    }

    /** Sprite name of the first form, e.g. "charmander". */
    public String getSpriteKey() {
        return Pokemon.spriteKeyOf(displayName);
    }

    /** The form the team select card shows, e.g. "Charizard" for the Charmander line. */
    public String getCoverForm() {
        return coverForm;
    }

    /** Sprite name of the cover form, e.g. "charizard". */
    public String getCoverSpriteKey() {
        return Pokemon.spriteKeyOf(coverForm);
    }

    /** Title on the team select card, e.g. "Charizard line". */
    public String getLineName() {
        return coverForm + " line";
    }

    /** One short sentence on how the line fights. */
    public String getDescription() {
        return description;
    }

    /** Makes the first form of this line at (x, y). */
    public Pokemon create(double x, double y) {
        return switch (this) {
            case CHARMANDER -> new Charmander(x, y);
            case FROAKIE -> new Froakie(x, y);
            case MUNCHLAX -> new Munchlax(x, y);
            case ONIX -> new Onix(x, y);
            case CATERPIE -> new Caterpie(x, y);
            case HAPPINY -> new Happiny(x, y);
            case POLIWAG -> new Poliwag(x, y);
            case SNORUNT -> new Snorunt(x, y);
            case TORKOAL -> new Torkoal(x, y);
        };
    }

    /** The evolution line a placed Pokemon belongs to (its class decides it). */
    public static PokemonSpecies of(Pokemon p) {
        for (PokemonSpecies s : values()) {
            if (s.create(0, 0).getClass() == p.getClass()) {
                return s;
            }
        }
        throw new IllegalArgumentException("Unknown Pokemon " + p.getName());
    }

    /** Role order for "sort by role": attackers, tanks (with their healers), supports, weather. */
    public static final List<Role> ROLE_ORDER =
            List.of(Role.ATTACKER, Role.TANK, Role.HEALER, Role.SUPPORT, Role.WEATHER);

    /**
     * Every line in team select order: by Pokedex number, or by role (attacker, tank, healer,
     * support, weather controller) and by Pokedex number inside each role.
     */
    public static List<PokemonSpecies> sorted(boolean byRole) {
        Comparator<PokemonSpecies> dex = Comparator.comparingInt(PokemonSpecies::getDexNumber);
        Comparator<PokemonSpecies> order = byRole
                ? Comparator.<PokemonSpecies>comparingInt(s -> ROLE_ORDER.indexOf(s.getRole())).thenComparing(dex)
                : dex;
        return Arrays.stream(values()).sorted(order).toList();
    }

    /** National Pokedex number of the first form (the default order on the team select screen). */
    public int getDexNumber() {
        return switch (this) {
            case CHARMANDER -> 4;
            case FROAKIE -> 656;
            case MUNCHLAX -> 446;
            case ONIX -> 95;
            case CATERPIE -> 10;
            case HAPPINY -> 440;
            case POLIWAG -> 60;
            case SNORUNT -> 361;
            case TORKOAL -> 324;
        };
    }

    /** Attacker, support, tank, healer or weather controller (the badge in the corner of the card). */
    public Role getRole() {
        return switch (this) {
            case MUNCHLAX, ONIX -> Role.TANK;
            case CATERPIE -> Role.SUPPORT;
            case POLIWAG, SNORUNT, TORKOAL -> Role.WEATHER;
            case HAPPINY -> Role.HEALER;
            default -> Role.ATTACKER;
        };
    }

    /**
     * Coins to place one. Most lines cost {@link Pokemon#BASE_COST}; lines that bring something
     * extra from the start (weather, sleep, healing, a big tank) cost more, Munchlax less.
     */
    public int getCost() {
        return switch (this) {
            case TORKOAL -> 60;                 // sun from the first second, no evolution to pay for
            case ONIX -> 55;                    // the tank with the most health early on
            case POLIWAG, SNORUNT -> 50;        // weather for the whole team later on
            case CATERPIE, HAPPINY -> 45;       // sleep that stops whole waves / heals the tanks
            case MUNCHLAX -> 30;                // slow to grow
            default -> Pokemon.BASE_COST;       // Charmander, Froakie
        };
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getEvolutionLine() {
        return evolutionLine;
    }
}
