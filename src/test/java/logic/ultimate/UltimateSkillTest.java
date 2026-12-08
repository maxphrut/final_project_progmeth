package logic.ultimate;

import logic.ball.Ball;
import logic.ball.BallType;
import logic.base.Enemy;
import logic.boss.Boss;
import logic.boss.Legendary;
import logic.game.GameLogic;
import logic.game.GameMap;
import logic.pokemon.PokemonSpecies;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The legendary birds' ultimates: the gauge, and what each bird's move does. */
class UltimateSkillTest {

    private static final List<PokemonSpecies> TEAM =
            List.of(PokemonSpecies.CHARMANDER, PokemonSpecies.FROAKIE, PokemonSpecies.CATERPIE);

    private static GameLogic game(Bird bird) {
        return new GameLogic(GameMap.PALLET_MEADOW, TEAM, bird);
    }

    private static Ball ball(BallType type, double along) {
        return new Ball(type, GameMap.PALLET_MEADOW.getPath(), along);
    }

    @Test
    void eachBirdIsItsOwnSubclass() {
        assertInstanceOf(Articuno.class, Bird.ARTICUNO.create());
        assertInstanceOf(Zapdos.class, Bird.ZAPDOS.create());
        assertInstanceOf(Moltres.class, Bird.MOLTRES.create());
        for (Bird b : Bird.values()) {
            UltimateSkill u = b.create();
            assertFalse(u.getMoveName().isBlank());
            assertEquals(b.name().toLowerCase(), u.getSpriteKey());
        }
    }

    @Test
    void gaugeMustBeFullAndThenStartsAgain() {
        GameLogic g = game(Bird.ZAPDOS);
        assertFalse(g.isUltimateReady());
        assertFalse(g.useUltimate());
        g.chargeUltimate(GameLogic.ULTIMATE_CHARGE / 2.0);
        assertEquals(0.5, g.getUltimateFill(), 1e-9);
        g.chargeUltimate(10_000); // never past full
        assertEquals(1.0, g.getUltimateFill(), 1e-9);
        assertTrue(g.useUltimate());
        assertEquals(0, g.getUltimateFill(), 1e-9);
        assertFalse(g.useUltimate());
    }

    @Test
    void damageDealtByThePokemonFillsTheGauge() {
        GameLogic g = game(Bird.ARTICUNO);
        g.update(100);
        Ball target = ball(BallType.MASTER, 4 * GameMap.TILE); // on the road near Pallet's first bend
        g.addEnemy(target);
        assertTrue(g.placePokemon(PokemonSpecies.CHARMANDER, target.getX(), target.getY() + GameMap.TILE * 1.1)
                || g.placePokemon(PokemonSpecies.CHARMANDER, target.getX() + GameMap.TILE * 1.1, target.getY()));
        for (int i = 0; i < 40; i++) {
            g.update(0.05);
        }
        assertTrue(g.getUltimateFill() > 0);
    }

    @Test
    void zapdosBreaksTwoLayers() {
        GameLogic g = game(Bird.ZAPDOS);
        g.addEnemy(ball(BallType.GREAT, 100)); // Great -> Poke -> gone
        g.addEnemy(ball(BallType.ULTRA, 200)); // Ultra -> Great -> one Poke Ball left
        g.chargeUltimate(GameLogic.ULTIMATE_CHARGE);
        assertTrue(g.useUltimate());
        assertEquals(1, g.getEnemies().size());
        Ball left = (Ball) g.getEnemies().get(0);
        assertEquals(BallType.POKE, left.getType());
        assertEquals(4, g.getPopped()); // the Great, its Poke Ball, the Ultra and its Great
    }

    @Test
    void zapdosHitsABossHardButDoesNotKillIt() {
        GameLogic g = game(Bird.ZAPDOS);
        Boss boss = new Boss(Legendary.MEWTWO, 10, GameMap.PALLET_MEADOW.getPath());
        g.addEnemy(boss);
        g.chargeUltimate(GameLogic.ULTIMATE_CHARGE);
        g.useUltimate();
        int expected = boss.getMaxHp() - (int) Math.round(boss.getMaxHp() * Zapdos.BOSS_THUNDER);
        assertEquals(expected, boss.getHp());
    }

    @Test
    void articunoHitsEverythingAndSlowsIt() {
        GameLogic g = game(Bird.ARTICUNO);
        Ball master = ball(BallType.MASTER, 100);
        g.addEnemy(master);
        g.chargeUltimate(GameLogic.ULTIMATE_CHARGE);
        g.useUltimate();
        assertEquals(BallType.MASTER.getHp() - UltimateSkill.baseDamage(0), master.getHp());
        assertTrue(master.isSlowed());
        // Moves at half speed while slowed
        double before = master.getDistanceTravelled();
        master.update(1.0);
        assertEquals(BallType.MASTER.getSpeed() * Articuno.SLOW, master.getDistanceTravelled() - before, 1e-6);
        master.update(Articuno.SLOW_TIME);
        assertFalse(master.isSlowed());
    }

    @Test
    void moltresFiresBurnWhatWalksThroughThem() {
        GameLogic g = game(Bird.MOLTRES);
        g.chargeUltimate(GameLogic.ULTIMATE_CHARGE);
        g.useUltimate();
        assertEquals(Moltres.FIRES, g.getFires().size());
        // A fire lit right where a Master Ball stands burns it
        Ball master = ball(BallType.MASTER, 300);
        logic.game.FirePatch fire = new logic.game.FirePatch(master.getX(), master.getY(), 5, 3);
        assertEquals(3, fire.update(0.01, List.<Enemy>of(master)));
        assertEquals(BallType.MASTER.getHp() - 3, master.getHp());
        assertEquals(0, fire.update(0.01, List.<Enemy>of(master))); // waits for the next tick
        g.update(Moltres.BURN_TIME + 1);
        assertTrue(g.getFires().isEmpty()); // they burn out
    }
}
