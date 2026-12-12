package logic.boss;

import logic.base.Enemy;
import logic.game.GameLogic;
import logic.game.Path;
import logic.game.Point;
import logic.game.WaveManager;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Legendary bosses: which wave gets which, how tough they are, and what happens when they arrive or escape. */
class BossTest {

    private final Path road = new Path(List.of(new Point(0, 0), new Point(200, 0)));

    @Test
    void everyWaveHasItsOwnBossAndWaves10And20AreTitans() {
        assertNull(Legendary.forWave(0));
        assertEquals(Legendary.MEW, Legendary.forWave(1));
        assertEquals(Legendary.ARTICUNO, Legendary.forWave(2));
        assertEquals(Legendary.LUGIA, Legendary.forWave(9));
        assertEquals(Legendary.ARMORED_MEWTWO, Legendary.forWave(10));
        assertEquals(Legendary.HO_OH, Legendary.forWave(11));
        assertEquals(Legendary.GROUDON, Legendary.forWave(19));
        assertEquals(Legendary.MEGA_RAYQUAZA, Legendary.forWave(20));
        // the 20 waves use all 20 bosses, each once
        java.util.Set<Legendary> seen = new java.util.HashSet<>();
        for (int w = 1; w <= GameLogic.FINAL_WAVE; w++) {
            Legendary l = Legendary.forWave(w);
            assertEquals(w % Legendary.TITAN_EVERY == 0, l.isTitan(), "wave " + w);
            seen.add(l);
        }
        assertEquals(Legendary.values().length, seen.size());
    }

    @Test
    void healthGrowsWithTheWave() {
        assertEquals(75, Boss.hpForWave(5));
        assertEquals(300, Boss.hpForWave(10));
        assertEquals(1200, Boss.hpForWave(20));
        Boss mewtwo = new Boss(Legendary.MEWTWO, 5, road);
        assertEquals(75, mewtwo.getHp());
        assertEquals(75, mewtwo.getMaxHp());
        assertEquals(Boss.coinForWave(5), mewtwo.getCoin());
    }

    @Test
    void bossIsSlowerThanEveryBall() {
        for (Legendary l : Legendary.values()) {
            for (logic.ball.BallType t : logic.ball.BallType.values()) {
                assertTrue(l.getSpeed() < t.getSpeed(), l + " vs " + t);
            }
        }
    }

    @Test
    void bossWalksInAfterTheLastBallOfItsWave() {
        WaveManager w = new WaveManager(road);
        for (int i = 0; i < 5; i++) {
            while (w.isSpawning()) { // finish the wave (and its boss) before the next one
                w.update(1);
            }
            w.startNextWave();
        }
        assertEquals(5, w.getWave());
        List<Enemy> spawned = new ArrayList<>();
        for (int i = 0; i < 500 && w.isSpawning(); i++) {
            spawned.addAll(w.update(1));
        }
        assertTrue(spawned.get(spawned.size() - 1) instanceof Boss);
        assertEquals(1, spawned.stream().filter(e -> e instanceof Boss).count());
        assertFalse(w.isSpawning());
    }

    @Test
    void aTitanHasMoreHealthCoinsAndEscapeCost() {
        Boss titan = new Boss(Legendary.ARMORED_MEWTWO, 10, road);
        assertEquals(Boss.hpForWave(10) * Legendary.TITAN_HP_MULTIPLIER, titan.getMaxHp());
        assertEquals(Boss.coinForWave(10) * 3, titan.getCoin());
        assertEquals(Boss.TITAN_ESCAPE_LIVES, titan.getEscapeCost());
        assertEquals(Boss.ESCAPE_LIVES, new Boss(Legendary.LUGIA, 9, road).getEscapeCost());
    }
}
