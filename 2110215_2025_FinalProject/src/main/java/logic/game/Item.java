package logic.game;

/**
 * Battle items sold in the Poke Mart. Each one boosts every Pokemon on the map for a while;
 * buying it again while it is still on adds more time (up to {@link #MAX_TIME}).
 */
public enum Item {
    /** Every Pokemon hits harder. */
    X_ATTACK("X Attack", 120, "All Pokemon deal 1.5x damage for 20 s", "#e53935"),
    /** Every Pokemon attacks more often. */
    X_SPEED("X Speed", 120, "All Pokemon attack 1.5x faster for 20 s", "#1e88e5"),
    /** Heals every defender to full at once and wakes up fainted ones. */
    X_HP("X HP", 100, "Heals every defender to full health right away", "#43a047");

    /** How much stronger (X Attack) or faster (X Speed) the Pokemon get. */
    public static final double BOOST = 1.5;
    /** Seconds one item lasts. */
    public static final double DURATION = 20;
    /** Most seconds that can be stacked by buying the same item again. */
    public static final double MAX_TIME = 60;

    private final String displayName;
    private final int cost;
    private final String description;
    private final String color;

    Item(String displayName, int cost, String description, String color) {
        this.displayName = displayName;
        this.cost = cost;
        this.description = description;
        this.color = color;
    }

    public String getDisplayName() {
        return displayName;
    }

    public int getCost() {
        return cost;
    }

    /** X HP works at once; the others last for a while. */
    public boolean isInstant() {
        return this == X_HP;
    }

    public String getDescription() {
        return description;
    }

    /** Colour of the bottle's label in the shop. */
    public String getColor() {
        return color;
    }
}
