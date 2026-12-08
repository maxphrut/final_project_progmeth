package logic.ultimate;

import effect.LightningStrike;
import logic.ball.Ball;
import logic.base.Enemy;
import logic.game.GameLogic;

import java.util.ArrayList;
import java.util.List;

/**
 * Zapdos - Thunder: a lightning bolt falls on every enemy. A ball loses {@link #LAYERS} layers at
 * once (a Great Ball is gone, an Ultra Ball turns into a Poke Ball); a boss takes a big hit.
 */
public class Zapdos extends UltimateSkill {

    /** How many layers of every ball the thunder breaks. */
    public static final int LAYERS = 2;
    /** Bosses lose this share of their full health. */
    public static final double BOSS_THUNDER = 0.15;

    @Override
    public String getName() {
        return "Zapdos";
    }

    @Override
    public String getMoveName() {
        return "Thunder";
    }

    @Override
    public String getDescription() {
        return "Lightning on every ball: breaks 2 layers at once (Ultra -> Poke)";
    }

    @Override
    public String getColor() {
        return "#ffd600";
    }

    @Override
    public void activate(GameLogic game) {
        List<Enemy> targets = new ArrayList<>(game.getEnemies());
        for (Enemy e : targets) {
            game.addEffect(new LightningStrike(e.getX(), e.getY()));
            if (e instanceof Ball) {
                e.takeDamage(e.getHp());
            } else {
                e.takeDamage(damageFor(e, game.getWave(), BOSS_THUNDER));
            }
        }
        // The balls that came out of the broken ones get struck too, once per extra layer.
        for (int layer = 1; layer < LAYERS; layer++) {
            for (Enemy inside : game.resolveBroken()) {
                if (inside instanceof Ball) {
                    inside.takeDamage(inside.getHp());
                }
            }
        }
        game.resolveBroken();
    }
}
