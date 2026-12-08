package logic.ultimate;

import logic.base.Enemy;
import logic.boss.Boss;
import logic.game.GameLogic;

/**
 * A legendary bird's ultimate move that hits the whole map. The player picks one bird before the
 * game; its gauge fills with the damage the team deals and the move can be used when it is full.
 * <p>
 * Each bird is a subclass with its own {@link #activate(GameLogic)} (polymorphism): Articuno
 * freezes, Zapdos strikes, Moltres sets the road on fire.
 */
public abstract class UltimateSkill {

    /** Bosses take this share of their full health from a big hit, so the move stays useful late. */
    protected static final double BOSS_SHARE = 0.10;

    /** The bird's name, e.g. "Articuno". */
    public abstract String getName();

    /** The move's name, e.g. "Sheer Cold". */
    public abstract String getMoveName();

    /** What the move does, shown on the team select screen. */
    public abstract String getDescription();

    /** Colour of the gauge's glow and the banner. */
    public abstract String getColor();

    /** Sprite key of the bird (sprites/key.gif). */
    public String getSpriteKey() {
        return getName().toLowerCase();
    }

    /** Uses the move on the game: every subclass does something different. */
    public abstract void activate(GameLogic game);

    /** Damage a normal ball takes from a map-wide hit: grows with the wave. */
    public static int baseDamage(int wave) {
        return 2 + wave / 3;
    }

    /** Damage for enemy e from a hit: bosses lose share of their full health, balls take baseDamage. */
    protected static int damageFor(Enemy e, int wave, double share) {
        if (e instanceof Boss) {
            return Math.max(1, (int) Math.round(e.getMaxHp() * share));
        }
        return baseDamage(wave);
    }
}
