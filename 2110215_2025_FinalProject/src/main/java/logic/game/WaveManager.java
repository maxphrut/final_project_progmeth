package logic.game;

import logic.ball.Ball;
import logic.ball.BallType;
import logic.base.Enemy;
import logic.boss.Boss;
import logic.boss.Legendary;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/**
 * Builds each wave and releases its balls one at a time.
 * Waves grow and stronger balls join over time: Great Ball at wave 2, Quick at 3, Ultra at 4,
 * Dusk at 6, Premier at 7, Luxury at 9, Beast at 11 and Master at 13. Every wave ends with
 * a legendary boss (a titan every 10th wave) (see {@link Legendary#forWave(int)} and {@link Boss}).
 */
public class WaveManager {

    private final Path path;
    private final Deque<BallType> queue = new ArrayDeque<>();
    /** The boss still to come this wave, or null. It walks in after the last ball. */
    private Legendary pendingBoss;
    private int wave;
    private double spawnTimer;

    public WaveManager(Path path) {
        this.path = path;
    }

    /** Starts the next wave. Ignored while the current wave is still spawning. */
    public void startNextWave() {
        if (isSpawning()) {
            return;
        }
        wave++;
        queue.addAll(buildWave(wave));
        pendingBoss = Legendary.forWave(wave);
        spawnTimer = 0;
    }

    /** The balls of a wave, in spawn order (weak ones first, the boss last). */
    public static List<BallType> buildWave(int wave) {
        List<BallType> list = new ArrayList<>();
        addMany(list, BallType.POKE, 8 + wave * 2);
        if (wave >= 2) addMany(list, BallType.GREAT, wave * 2);
        if (wave >= 3) addMany(list, BallType.QUICK, wave - 1);
        if (wave >= 4) addMany(list, BallType.ULTRA, wave);
        if (wave >= 6) addMany(list, BallType.DUSK, wave - 4);
        if (wave >= 7) addMany(list, BallType.PREMIER, wave - 5);
        if (wave >= 9) addMany(list, BallType.LUXURY, wave - 7);
        if (wave >= 11) addMany(list, BallType.BEAST, wave - 9);
        if (wave >= 13) addMany(list, BallType.MASTER, (wave - 11) / 2);
        return list;
    }

    private static void addMany(List<BallType> list, BallType type, int count) {
        for (int i = 0; i < count; i++) {
            list.add(type);
        }
    }

    /** Seconds between two balls: tighter in later waves, never below 0.25 s. */
    public double getSpawnInterval() {
        return Math.max(0.25, 0.8 - wave * 0.04);
    }

    /** Returns the balls (and at the end of a boss wave, the boss) that appear during this frame. */
    public List<Enemy> update(double dt) {
        List<Enemy> spawned = new ArrayList<>();
        if (!isSpawning()) {
            return spawned;
        }
        spawnTimer -= dt;
        while (spawnTimer <= 0 && !queue.isEmpty()) {
            spawned.add(new Ball(queue.poll(), path));
            spawnTimer += getSpawnInterval();
        }
        if (queue.isEmpty() && pendingBoss != null && spawnTimer <= 0) {
            spawned.add(new Boss(pendingBoss, wave, path));
            pendingBoss = null;
        }
        return spawned;
    }

    public boolean isSpawning() {
        return !queue.isEmpty() || pendingBoss != null;
    }

    public int getWave() {
        return wave;
    }

    public int getRemainingToSpawn() {
        return queue.size();
    }
}
