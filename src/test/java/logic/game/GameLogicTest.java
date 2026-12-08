package logic.game;

import effect.EvolveEffect;
import effect.PopEffect;
import logic.ball.Ball;
import logic.ball.BallType;
import logic.pokemon.Pokemon;
import logic.pokemon.PokemonSpecies;
import logic.pokemon.TargetMode;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The game rules from the brief: team of 3, coins, placing, evolving, lives and waves. */
class GameLogicTest {

    private static final List<PokemonSpecies> TEAM =
            List.of(PokemonSpecies.CHARMANDER, PokemonSpecies.FROAKIE, PokemonSpecies.CATERPIE);
    /** Pallet Meadow, tile (2, 6): open grass. */
    private static final double GX = 2 * GameMap.TILE + 24;
    private static final double GY = 6 * GameMap.TILE + 24;

    private GameLogic newGame() {
        return new GameLogic(GameMap.PALLET_MEADOW, TEAM);
    }

    private static void run(GameLogic g, double seconds) {
        for (double t = 0; t < seconds; t += 0.05) {
            g.update(0.05);
        }
    }

    @Test
    void coinsOnlyComeFromPressingStart() {
        GameLogic g = newGame();
        assertEquals(50, g.getCoins());
        run(g, 5);
        assertEquals(50, g.getCoins()); // no income over time
        assertTrue(g.startNextWave());
        assertEquals(50 + GameLogic.coinsForWave(1), g.getCoins());
        assertEquals(GameLogic.coinsForWave(1), g.getLastReward());
        assertEquals(54, GameLogic.coinsForWave(1));
        assertEquals(1840, GameLogic.coinsForWave(20));
    }

    @Test
    void placingCosts40AndOnlyWorksOnGrass() {
        GameLogic g = newGame();
        Point road = GameMap.PALLET_MEADOW.getPath().get(1);
        assertFalse(g.placePokemon(PokemonSpecies.CHARMANDER, road.x(), road.y()));
        assertTrue(g.placePokemon(PokemonSpecies.CHARMANDER, GX, GY));
        assertEquals(10, g.getCoins());
        assertEquals(1, g.getPokemon().size());
    }

    @Test
    void poppingABallPaysNoCoins() {
        GameLogic g = newGame();
        Ball b = new Ball(BallType.POKE, g.getMap().getPath());
        g.addEnemy(b);
        b.takeDamage(99);
        g.update(0.01);
        assertEquals(50, g.getCoins());
        assertEquals(1, g.getPopped());
        assertTrue(g.getEffects().stream().anyMatch(e -> e instanceof PopEffect));
        assertFalse(g.getEffects().stream().anyMatch(e -> e instanceof effect.CoinText));
    }

    @Test
    void wavesOnlyStartWithStartAndTheGameIsWonAfterWave20() {
        GameLogic g = newGame();
        assertTrue(g.canStartWave());
        for (int w = 1; w <= GameLogic.FINAL_WAVE; w++) {
            assertTrue(g.startNextWave(), "wave " + w);
            assertFalse(g.canStartWave()); // the wave is running
            clear(g);
            assertEquals(w, g.getWave());
            if (w < GameLogic.FINAL_WAVE) {
                assertFalse(g.isGameOver());
                run(g, 5);
                assertEquals(w, g.getWave()); // no wave starts by itself
            }
        }
        assertTrue(g.isVictory());
        assertTrue(g.isGameOver());
        assertFalse(g.startNextWave()); // there is no wave 21
    }

    /** Lets the current wave spawn and breaks everything that comes, so the wave ends. */
    private static void clear(GameLogic g) {
        for (int i = 0; i < 20000 && g.isWaveRunning(); i++) {
            for (var e : g.getEnemies()) {
                e.takeDamage(1_000_000);
            }
            g.update(0.05);
        }
        assertFalse(g.isWaveRunning());
    }

    @Test
    void anEscapedBallCostsLivesForItsHealthLeftAndTheBallsInside() {
        GameLogic g = newGame();
        Ball b = new Ball(BallType.PREMIER, g.getMap().getPath()); // 6 hp, holds an Ultra (6 total)
        b.takeDamage(3); // 3 + 6 left
        g.addEnemy(b);
        run(g, 25);
        assertEquals(GameLogic.START_LIVES - 9, g.getLives());
        assertTrue(g.getEnemies().isEmpty());
    }

    @Test
    void evolvingCostsCoins() {
        GameLogic g = newGame();
        g.placePokemon(PokemonSpecies.CHARMANDER, GX, GY); // 10 left
        Pokemon p = g.getPokemon().get(0);
        assertFalse(g.evolvePokemon(p));
        g.grantCoins(50); // 60 coins
        assertTrue(g.evolvePokemon(p));
        assertEquals(0, g.getCoins());
        assertEquals("Charmeleon", p.getName());
        assertTrue(g.getEffects().stream().anyMatch(e -> e instanceof EvolveEffect));
    }

    @Test
    void finishedEffectsAreRemovedAndShakeComesFromEffects() {
        GameLogic g = newGame();
        g.grantCoins(50);
        g.placePokemon(PokemonSpecies.CHARMANDER, GX, GY);
        g.evolvePokemon(g.getPokemon().get(0));
        assertEquals(0, g.getShake(), 1e-9);
        assertEquals(1, g.getEffects().size());
        g.update(1.0);
        assertTrue(g.getEffects().isEmpty());
    }

    @Test
    void nextWaveOnlyStartsWhenTheMapIsClear() {
        GameLogic g = newGame();
        assertTrue(g.startNextWave());
        assertEquals(1, g.getWave());
        assertFalse(g.startNextWave());
    }

    @Test
    void gameOverWhenLivesRunOut() {
        GameLogic g = newGame();
        for (int i = 0; i < 4; i++) { // 4 Luxury Balls x 30 total hp > 100 lives
            g.addEnemy(new Ball(BallType.LUXURY, g.getMap().getPath()));
        }
        run(g, 25);
        assertTrue(g.isGameOver());
        assertEquals(0, g.getLives());
        assertFalse(g.startNextWave());
    }

    @Test
    void breakingABallReleasesTheBallsInsideAtTheSameSpot() {
        GameLogic g = newGame();
        Ball luxury = new Ball(BallType.LUXURY, g.getMap().getPath());
        g.addEnemy(luxury);
        g.update(1.0);
        double where = luxury.getDistanceTravelled();
        luxury.takeDamage(99);
        g.update(0.001);
        assertEquals(2, g.getEnemies().size());
        for (var e : g.getEnemies()) {
            Ball inside = (Ball) e;
            assertEquals(BallType.DUSK, inside.getType());
            assertTrue(inside.getDistanceTravelled() <= where + 1);
            assertTrue(inside.getDistanceTravelled() >= where - Ball.CHILD_GAP - 1);
        }
        assertEquals(50, g.getCoins()); // breaking balls pays nothing
    }
}
