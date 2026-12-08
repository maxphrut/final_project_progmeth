package logic.ultimate;

import effect.BlizzardEffect;
import effect.DamageText;
import logic.base.Enemy;
import logic.game.GameLogic;

import java.util.ArrayList;

/** Articuno - Sheer Cold: a blizzard hits every ball and boss on the map and slows them down. */
public class Articuno extends UltimateSkill {

    /** Enemies move at this share of their speed while frozen. */
    public static final double SLOW = 0.5;
    /** Seconds the slow lasts. */
    public static final double SLOW_TIME = 6;

    @Override
    public String getName() {
        return "Articuno";
    }

    @Override
    public String getMoveName() {
        return "Sheer Cold";
    }

    @Override
    public String getDescription() {
        return "Blizzard hits the whole map and slows everything for " + (int) SLOW_TIME + " s";
    }

    @Override
    public String getColor() {
        return "#4fc3f7";
    }

    @Override
    public void activate(GameLogic game) {
        game.addEffect(new BlizzardEffect());
        for (Enemy e : new ArrayList<>(game.getEnemies())) {
            int damage = damageFor(e, game.getWave(), BOSS_SHARE);
            e.takeDamage(damage);
            e.applySlow(SLOW, SLOW_TIME);
            game.addEffect(new DamageText(e.getX(), e.getY() - 16, damage));
        }
        game.resolveBroken();
    }
}
