package logic.ultimate;

import logic.game.FirePatch;
import logic.game.GameLogic;
import logic.game.GameMap;
import logic.game.Path;
import logic.game.Point;

import java.util.Random;

/**
 * Moltres - Fire Spin: fires start at random spots along the road. Anything that walks
 * through a fire keeps getting burned until the fire dies out.
 */
public class Moltres extends UltimateSkill {

    /** How many fires start. */
    public static final int FIRES = 10;
    /** Seconds each fire burns. */
    public static final double BURN_TIME = 9;

    private final Random random = new Random();

    @Override
    public String getName() {
        return "Moltres";
    }

    @Override
    public String getMoveName() {
        return "Fire Spin";
    }

    @Override
    public String getDescription() {
        return "Sets " + FIRES + " fires on the road; anything walking through burns";
    }

    @Override
    public String getColor() {
        return "#ff7043";
    }

    @Override
    public void activate(GameLogic game) {
        Path path = game.getMap().getPath();
        int placed = 0;
        int tries = 0;
        while (placed < FIRES && tries++ < FIRES * 20) {
            int i = random.nextInt(path.size() - 1);
            Point a = path.get(i);
            Point b = path.get(i + 1);
            double t = random.nextDouble();
            double x = a.x() + (b.x() - a.x()) * t;
            double y = a.y() + (b.y() - a.y()) * t;
            boolean inside = x > GameMap.TILE / 2 && x < GameMap.WIDTH - GameMap.TILE / 2
                    && y > GameMap.TILE / 2 && y < GameMap.HEIGHT - GameMap.TILE / 2;
            if (inside) {
                game.addFire(new FirePatch(x, y, BURN_TIME, Math.max(1, baseDamage(game.getWave()) / 2)));
                placed++;
            }
        }
    }
}
