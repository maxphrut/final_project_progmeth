package logic.pokemon;

/**
 * Which ball a Pokemon attacks first; the player picks it per Pokemon.
 */
public enum TargetMode {
    /** Furthest along the road (closest to escaping). */
    FIRST,
    /** Least far along the road. */
    LAST,
    /** Most health left. */
    STRONG,
    /** Nearest to the Pokemon. */
    CLOSE
}
