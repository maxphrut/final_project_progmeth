package logic.pokemon;

/**
 * What a Pokemon line is for, shown as a round badge on its card:
 * attackers hit hard, supports slow or sleep the balls, tanks stand on the road and block it,
 * healers keep the tanks standing, weather controllers change the weather over the whole map.
 */
public enum Role {
    /** Deals most of the damage (red sword badge). */
    ATTACKER("Attacker", "#ff5a4a", "#b3141e", "role_attacker",
            "Put it on the grass beside the road: it hits the balls that come into its range."),
    /** Slows, sleeps or weakens the balls (green handshake badge). */
    SUPPORT("Support", "#5ee36b", "#1b7f2a", "role_support",
            "Put it beside the road: it slows, sleeps or softens the balls so the attackers can finish them."),
    /** Placed on the road: balls must break through it before they can pass (blue armour badge). */
    TANK("Tank", "#4fb3ff", "#0b4fd6", "role_tank",
            "Put it ON the road: it never attacks, it just stops the balls. Fainted? Up again after 12 s. Heal it with X HP or a healer."),
    /** Heals the tanks around it every few seconds (pink cross badge). */
    HEALER("Healer", "#ff8ad0", "#c2185b", "role_healer",
            "Put it near your tanks: every 2 s it heals each tank in its range. Take it with a tank."),
    /** Changes the weather over the whole map: rain, sun or snow (amber sun-and-cloud badge). */
    WEATHER("Weather Controller", "#ffcf3f", "#d97700", "role_weather",
            "Changes the weather over the whole map while it is out (the newest weather wins). Team it with the type it powers up.");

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
