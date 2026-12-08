package logic.ball;

/**
 * The 9 kinds of Poke Ball that float along the road, weakest first.
 * <p>
 * Balls are stacked like layers: when a ball's health runs out it breaks open and the balls
 * inside it come out at the same spot (for example a Great Ball holds a Poke Ball). So the
 * real toughness of a ball is its own health plus everything inside it, see {@link #getTotalHp()}.
 * Each kind also has its own idea: Quick Balls are fast, Master Balls are slow but huge.
 */
public enum BallType {
    POKE("Poke Ball", 1, 1, 80, "#e53935", null, 0),
    GREAT("Great Ball", 2, 2, 95, "#1e63d6", POKE, 1),
    QUICK("Quick Ball", 2, 3, 185, "#1e88e5", POKE, 1),
    ULTRA("Ultra Ball", 3, 3, 105, "#2b2b2b", GREAT, 1),
    DUSK("Dusk Ball", 5, 4, 100, "#2e7d32", ULTRA, 1),
    PREMIER("Premier Ball", 6, 5, 90, "#f5f5f5", ULTRA, 1),
    LUXURY("Luxury Ball", 8, 6, 85, "#212121", DUSK, 2),
    BEAST("Beast Ball", 15, 8, 90, "#3949ab", PREMIER, 2),
    MASTER("Master Ball", 30, 15, 60, "#7b1fa2", LUXURY, 1);

    private final String displayName;
    private final int hp;
    private final int coin;
    private final double speed;
    private final String color;
    private final BallType child;
    private final int childCount;

    BallType(String displayName, int hp, int coin, double speed, String color, BallType child, int childCount) {
        this.displayName = displayName;
        this.hp = hp;
        this.coin = coin;
        this.speed = speed;
        this.color = color;
        this.child = child;
        this.childCount = childCount;
    }

    public String getDisplayName() {
        return displayName;
    }

    /** Health of this layer only. */
    public int getHp() {
        return hp;
    }

    /** Coins for breaking this layer. */
    public int getCoin() {
        return coin;
    }

    /** Pixels per second. */
    public double getSpeed() {
        return speed;
    }

    /** Main colour (top half), also used for the break effect. */
    public String getColor() {
        return color;
    }

    /** The kind of ball inside, or null for the plain Poke Ball. */
    public BallType getChild() {
        return child;
    }

    /** How many balls come out when this one breaks. */
    public int getChildCount() {
        return child == null ? 0 : childCount;
    }

    /** Health of this ball plus every ball stacked inside it. */
    public int getTotalHp() {
        return hp + (child == null ? 0 : childCount * child.getTotalHp());
    }
}
