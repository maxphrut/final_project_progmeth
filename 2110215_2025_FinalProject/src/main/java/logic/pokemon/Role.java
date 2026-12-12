package logic.pokemon;

/**
 * What a Pokemon line is for, shown as a round badge on its card:
 * attack lines stand on the grass and hit the balls, defense lines stand on the road and stop them.
 */
public enum Role {
    /** Deals the damage (red sword badge). */
    ATTACK("Attack", "#ff5a4a", "#b3141e", "role_attack",
            "Put it on the grass beside the road: it hits the balls that come into its range."),
    /** Placed on the road: balls must break through it before they can pass (blue armour badge). */
    DEFENSE("Defense", "#4fb3ff", "#0b4fd6", "role_defense",
            "Put it ON the road: it never attacks, it just stops the balls. Fainted? Up again after 12 s. Heal it with X HP.");

    private final String label;
    private final String light;
    private final String dark;
    private final String iconKey;
    private final String tip;

    Role(String label, String light, String dark, String iconKey, String tip) {
        this.label = label;
        this.light = light;
        this.dark = dark;
        this.iconKey = iconKey;
        this.tip = tip;
    }

    /** One sentence on how to use this role, for players new to the game. */
    public String getTip() {
        return tip;
    }

    public String getLabel() {
        return label;
    }

    /** Bright colour of the badge. */
    public String getLight() {
        return light;
    }

    /** Dark edge colour of the badge. */
    public String getDark() {
        return dark;
    }

    /** Icon file in resources/icons (white on transparent). */
    public String getIconKey() {
        return iconKey;
    }
}
