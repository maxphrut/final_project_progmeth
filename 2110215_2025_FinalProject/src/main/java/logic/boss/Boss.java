package logic.boss;

import logic.base.Enemy;
import logic.game.Path;

/**
 * A legendary or mythical Pokemon walking the road at the end of every wave.
 * <p>
 * Its health grows with the wave: {@code hp = 3 x wave^2}, so wave 5 is 75, wave 10 is 300,
 * wave 20 is 1200 (halved after play-testing: bosses felt too strong). That roughly follows how much damage a team can deal by then (more Pokemon
 * and more evolutions, about 12 damage per second at wave 5 and 40 at wave 10, over the
 * 15 or so seconds the slow boss spends in range), so it is a real fight but beatable. Early
 * bosses are small (wave 1 Mew has 3 health). Escaping costs a fixed number of lives.
 * <p>
 * A titan (every 10th wave) has {@link Legendary#TITAN_HP_MULTIPLIER} times the health, gives
 * three times the coins and costs {@link #TITAN_ESCAPE_LIVES} lives if it gets through.
 */
public class Boss extends Enemy {

    /** Lives lost if a boss reaches the end of the road. */
    public static final int ESCAPE_LIVES = 15;
    /** Lives lost if a titan reaches the end of the road. */
    public static final int TITAN_ESCAPE_LIVES = 50;

    private final Legendary legendary;
    private final int wave;

    public Boss(Legendary legendary, int wave, Path path) {
        super(path, hpForWave(wave) * (legendary.isTitan() ? Legendary.TITAN_HP_MULTIPLIER : 1), 0);
        this.legendary = legendary;
        this.wave = wave;
    }

    /** Boss health for a wave: 3 x wave squared (at least 1). */
    public static int hpForWave(int wave) {
        return Math.max(1, 3 * wave * wave);
    }

    /** Coins for beating the boss: 10 + 3 per wave (a boss comes every wave now). */
    public static int coinForWave(int wave) {
        return 10 + 3 * wave;
    }

    @Override
    public double getSpeed() {
        return legendary.getSpeed();
    }

    @Override
    public int getCoin() {
        return coinForWave(wave) * (legendary.isTitan() ? 3 : 1);
    }

    @Override
    public String getEffectColor() {
        return "#ffcb05";
    }

    @Override
    public int getEscapeCost() {
        return legendary.isTitan() ? TITAN_ESCAPE_LIVES : ESCAPE_LIVES;
    }

    public Legendary getLegendary() {
        return legendary;
    }

    public int getWave() {
        return wave;
    }

    /** A boss pushes a defender hard, more in later waves (titans twice as hard). */
    @Override
    public double getContactDps() {
        return (4 + getWave() / 2.0) * (getLegendary().isTitan() ? 2 : 1);
    }

    /** A boss is a boss (shown with its own health bar and banner). */
    @Override
    public boolean isBoss() {
        return true;
    }
}
