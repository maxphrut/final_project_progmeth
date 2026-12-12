package logic.boss;

import effect.BossBanner;
import logic.base.Enemy;
import logic.game.GameLogic;
import logic.game.GameMap;
import logic.game.Path;
import logic.game.Point;
import logic.game.WaveManager;
import logic.pokemon.PokemonSpecies;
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
    void everyWaveHasABossInPokedexOrderThenRoundAgain() {
        assertNull(Legendary.forWave(0));
        assertEquals(Legendary.MEW, Legendary.forWave(1));
        assertEquals(Legendary.ARTICUNO, Legendary.forWave(2));
        assertEquals(Legendary.ZAPDOS, Legendary.forWave(3));
        assertEquals(Legendary.MOLTRES, Legendary.forWave(4));
        assertEquals(Legendary.MEWTWO, Legendary.forWave(5));
        assertEquals(Legendary.RAIKOU, Legendary.forWave(6));
        assertEquals(Legendary.SUICUNE, Legendary.forWave(8));
        assertEquals(Legendary.LUGIA, Legendary.forWave(9));
        assertEquals(Legendary.ARMORED_MEWTWO, Legendary.forWave(10)); // titan
        assertEquals(Legendary.HO_OH, Legendary.forWave(11));
        assertEquals(Legendary.MEGA_RAYQUAZA, Legendary.forWave(20));
        assertEquals(Legendary.MEGA_MEWTWO_Y, Legendary.forWave(30));
        for (int w = 1; w <= 2000; w++) {
            assertTrue(Legendary.forWave(w) != null, "wave " + w);
        }
        // after the last normal boss the list goes round again from Mew
        int n = Legendary.normals().size();
        int wave = 1;
        for (int seen = 0; seen < n; wave++) {
            if (wave % Legendary.TITAN_EVERY != 0) {
                seen++;
            }
        }
        while (wave % Legendary.TITAN_EVERY == 0) {
            wave++;
        }
        assertEquals(Legendary.MEW, Legendary.forWave(wave));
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
    void everyTenthWaveIsATitanWithMoreHealthCoinsAndEscapeCost() {
        for (int w = 1; w <= 1000; w++) {
            assertEquals(w % 10 == 0, Legendary.forWave(w).isTitan(), "wave " + w);
        }
        // Every normal legendary and every titan shows up in the first round of waves
        assertEquals(Legendary.normals().size() + Legendary.titans().size(), Legendary.values().length);
        Boss titan = new Boss(Legendary.HOOPA_UNBOUND, 50, road);
        assertEquals(Boss.hpForWave(50) * Legendary.TITAN_HP_MULTIPLIER, titan.getMaxHp());
        assertEquals(Boss.coinForWave(50) * 3, titan.getCoin());
        assertEquals(Boss.TITAN_ESCAPE_LIVES, titan.getEscapeCost());
        assertEquals(Boss.ESCAPE_LIVES, new Boss(Legendary.ZACIAN, 45, road).getEscapeCost());
    }
}
