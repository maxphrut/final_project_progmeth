package logic.pokemon;

import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

/**
 * The 5 evolution lines the player picks a team of 3 from ("/" marks a split where the player
 * chooses the next form): three attack lines and two defense lines.
 * The shop needs a name and a price before a Pokemon exists, so they live here.
 * The team select screen shows each line by its best-known final form ("Charizard line").
 */
public enum PokemonSpecies {
    CHARMANDER("Charmander", "Charizard", "Charmander > Charmeleon > Charizard > Mega X / Mega Y", "Fire", "#f08030",
            "Close claws, then Mega X claws or Mega Y blast"),
    GIBLE("Gible", "Garchomp", "Gible > Gabite > Garchomp > Mega / Mega Z", "Dragon", "#7038f8",
            "Dashing dragon slashes, then Earthquake or Outrage"),
    FROAKIE("Froakie", "Greninja", "Froakie > Frogadier > Greninja > Ash / Mega", "Water", "#6890f0",
            "Water shuriken at several balls"),
    MUNCHLAX("Munchlax", "Snorlax", "Munchlax > Snorlax > Gigantamax Snorlax", "Normal", "#a8a878",
            "Blocks the road with its huge body"),
    ONIX("Onix", "Steelix", "Onix > Steelix > Mega Steelix", "Rock", "#b8a038",
            "A long rock wall across the road");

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
            case GIBLE -> new Gible(x, y);
            case FROAKIE -> new Froakie(x, y);
            case MUNCHLAX -> new Munchlax(x, y);
            case ONIX -> new Onix(x, y);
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

    /** Role order for "sort by role": attack lines first, then defense lines. */
    public static final List<Role> ROLE_ORDER = List.of(Role.ATTACK, Role.DEFENSE);

    /**
     * Every line in team select order: by Pokedex number, or by role (attack, then defense)
     * and by Pokedex number inside each role.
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
            case GIBLE -> 443;
            case FROAKIE -> 656;
            case MUNCHLAX -> 446;
            case ONIX -> 95;
        };
    }

    /** Attack or defense (the badge in the corner of the card). */
    public Role getRole() {
        return switch (this) {
            case MUNCHLAX, ONIX -> Role.DEFENSE;
            default -> Role.ATTACK;
        };
    }

    /**
     * Coins to place one. Attack lines cost {@link Pokemon#BASE_COST} (Garchomp a little more,
     * it hits harder early on); Onix costs more for its early health, Munchlax less.
     */
    public int getCost() {
        return switch (this) {
            case ONIX -> 55;                    // the defense line with the most health early on
            case GIBLE -> 45;                   // strong dragon from the start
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
