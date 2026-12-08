package logic.game;

import logic.ball.BallType;
import org.junit.jupiter.api.Test;

import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Wave size, which balls join when, and the spawn timing. */
class WaveManagerTest {

    private final Path path = new Path(List.of(new Point(0, 0), new Point(100, 0)));

    @Test
    void waveOneIsTenPokeBalls() {
        List<BallType> w = WaveManager.buildWave(1);
        assertEquals(10, w.size());
        assertEquals(10, Collections.frequency(w, BallType.POKE));
    }

    @Test
    void strongerBallsJoinInOrder() {
        assertEquals(0, Collections.frequency(WaveManager.buildWave(1), BallType.GREAT));
        assertEquals(4, Collections.frequency(WaveManager.buildWave(2), BallType.GREAT));
        assertEquals(2, Collections.frequency(WaveManager.buildWave(3), BallType.QUICK));
        assertEquals(0, Collections.frequency(WaveManager.buildWave(3), BallType.ULTRA));
        assertEquals(4, Collections.frequency(WaveManager.buildWave(4), BallType.ULTRA));
        assertEquals(2, Collections.frequency(WaveManager.buildWave(6), BallType.DUSK));
        assertEquals(2, Collections.frequency(WaveManager.buildWave(7), BallType.PREMIER));
        assertEquals(2, Collections.frequency(WaveManager.buildWave(9), BallType.LUXURY));
        assertEquals(2, Collections.frequency(WaveManager.buildWave(11), BallType.BEAST));
    }

    @Test
    void masterBallsJoinFromWaveThirteenAndGrow() {
        assertEquals(0, Collections.frequency(WaveManager.buildWave(12), BallType.MASTER));
        assertEquals(1, Collections.frequency(WaveManager.buildWave(13), BallType.MASTER));
        assertEquals(4, Collections.frequency(WaveManager.buildWave(19), BallType.MASTER));
    }

    @Test
    void spawnsOneBallPerInterval() {
        WaveManager w = new WaveManager(path);
        w.startNextWave();
        double interval = w.getSpawnInterval();
        assertEquals(1, w.update(0).size());
        assertEquals(0, w.update(interval / 2).size());
        assertEquals(1, w.update(interval / 2).size());
        assertEquals(8, w.getRemainingToSpawn());
    }

    @Test
    void spawnIntervalShrinksButHasAFloor() {
        WaveManager w = new WaveManager(path);
        w.startNextWave();
        double first = w.getSpawnInterval();
        for (int i = 0; i < 30; i++) {
            w.update(1000);
            w.startNextWave();
        }
        assertTrue(w.getSpawnInterval() < first);
        assertEquals(0.25, w.getSpawnInterval(), 1e-9);
    }

    @Test
    void cannotStartAnotherWaveWhileSpawning() {
        WaveManager w = new WaveManager(path);
        w.startNextWave();
        w.startNextWave();
        assertEquals(1, w.getWave());
        w.update(1000);
        assertFalse(w.isSpawning());
    }
}
