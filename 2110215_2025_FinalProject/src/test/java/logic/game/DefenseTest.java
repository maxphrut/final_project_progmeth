package logic.game;

import logic.ball.Ball;
import logic.ball.BallType;
import logic.pokemon.Munchlax;
import logic.pokemon.Pokemon;
import logic.pokemon.PokemonSpecies;
import logic.pokemon.Role;
import logic.pokemon.DefensePokemon;
import logic.pokemon.Stage;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Roles, and defenders that stand on the road and must be broken before the balls can pass. */
class DefenseTest {

    /** A spot in the middle of Pallet Meadow's first straight road. */
    private static final double RX = 3.5 * GameMap.TILE;
    private static final double RY = 2.5 * GameMap.TILE;

    private static GameLogic game() {
        return new GameLogic(GameMap.PALLET_MEADOW,
                List.of(PokemonSpecies.MUNCHLAX, PokemonSpecies.CHARMANDER, PokemonSpecies.GIBLE));
    }

    @Test
    void everyLineHasARole() {
        assertEquals(Role.DEFENSE, PokemonSpecies.MUNCHLAX.getRole());
        assertEquals(Role.DEFENSE, PokemonSpecies.ONIX.getRole());
        assertEquals(Role.ATTACK, PokemonSpecies.CHARMANDER.getRole());
        assertEquals(Role.ATTACK, PokemonSpecies.GIBLE.getRole());
        assertEquals(Role.ATTACK, PokemonSpecies.FROAKIE.getRole());
        for (PokemonSpecies s : PokemonSpecies.values()) {
            // a line is a defender exactly when its Pokemon class is a DefensePokemon
            assertEquals(s.getRole() == Role.DEFENSE, s.create(0, 0) instanceof DefensePokemon, s.name());
            assertTrue(getClass().getResource("/icons/" + s.getRole().getIconKey() + ".png") != null);
        }
    }

    @Test
    void tanksGoOnTheRoadAndEveryoneElseOnTheGrass() {
        GameLogic g = game();
        g.grantCoins(100);
        assertTrue(g.canPlace(PokemonSpecies.MUNCHLAX, RX, RY));
        assertFalse(g.canPlace(PokemonSpecies.CHARMANDER, RX, RY));
        assertFalse(g.canPlace(PokemonSpecies.MUNCHLAX, 2.5 * GameMap.TILE, 6.5 * GameMap.TILE)); // grass
        assertTrue(g.placePokemon(PokemonSpecies.MUNCHLAX, RX + 5, RY + 8));
        Pokemon tank = g.getPokemon().get(0);
        assertEquals(RY, tank.getY(), 1e-6); // snapped to the middle of the road
        assertFalse(g.canPlace(PokemonSpecies.MUNCHLAX, RX + 10, RY)); // not on top of another
    }

    @Test
    void ballsStopAtATankUntilItFaints() {
        GameLogic g = game();
        g.grantCoins(100);
        assertTrue(g.placePokemon(PokemonSpecies.MUNCHLAX, RX, RY));
        DefensePokemon tank = (DefensePokemon) g.getPokemon().get(0);
        double tankAt = tank.getPathDistance();
        Ball master = new Ball(BallType.MASTER, GameMap.PALLET_MEADOW.getPath(), tankAt - 50);
        g.addEnemy(master);
        for (int i = 0; i < 20; i++) {
            g.update(0.1);
        }
        assertTrue(master.isBlocked());
        assertTrue(master.getDistanceTravelled() <= tankAt);
        assertTrue(tank.getHp() < tank.getMaxHp());
        // keep pushing until the defender faints, then the ball walks on
        for (int i = 0; i < 100 && !tank.isDead(); i++) {
            g.update(0.1);
        }
        assertTrue(tank.isDead());
        g.update(0.1);
        g.update(0.5);
        assertTrue(master.getDistanceTravelled() > tankAt);
        // it stands up again later with full health
        g.update(DefensePokemon.REVIVE_TIME);
        assertFalse(tank.isDead());
        assertEquals(tank.getMaxHp(), tank.getHp());
    }

    @Test
    void xHpHealsTanksAndNeedsOne() {
        GameLogic g = game();
        g.grantCoins(1000);
        assertFalse(g.buyItem(Item.X_HP)); // no defender yet: nothing to heal, no coins taken
        assertTrue(g.placePokemon(PokemonSpecies.MUNCHLAX, RX, RY));
        DefensePokemon tank = (DefensePokemon) g.getPokemon().get(0);
        tank.takeHit(tank.getMaxHp()); // faints
        assertTrue(tank.isDead());
        int coins = g.getCoins();
        assertTrue(g.buyItem(Item.X_HP));
        assertEquals(coins - Item.X_HP.getCost(), g.getCoins());
        assertFalse(tank.isDead());
        assertEquals(tank.getMaxHp(), tank.getHp());
    }

    @Test
    void evolvingATankRaisesItsHealth() {
        Munchlax m = new Munchlax(0, 0);
        int small = m.getMaxHp();
        m.evolve();
        assertTrue(m.getMaxHp() > small);
        assertInstanceOf(DefensePokemon.class, m);
    }

    @Test
    void tanksNeverAttack() {
        GameLogic g = game();
        g.grantCoins(1000);
        assertTrue(g.placePokemon(PokemonSpecies.MUNCHLAX, RX, RY));
        DefensePokemon tank = (DefensePokemon) g.getPokemon().get(0);
        tank.evolve();
        tank.evolve(); // even Gigantamax Snorlax
        Ball poke = new Ball(BallType.POKE, GameMap.PALLET_MEADOW.getPath(), tank.getPathDistance() - 40);
        g.addEnemy(poke);
        for (int i = 0; i < 40; i++) {
            g.update(0.1);
        }
        assertFalse(poke.isDestroyed()); // stopped at the defender, but never hurt
        assertEquals(BallType.POKE.getHp(), poke.getHp());
        assertEquals(0, tank.getDamage());
        assertFalse(tank.tryAttack(List.of(poke), new java.util.ArrayList<>()));
        for (PokemonSpecies s : PokemonSpecies.values()) {
            if (s.getRole() == Role.DEFENSE) {
                for (Stage st : s.create(0, 0).getStages()) {
                    assertEquals(0, st.damage(), st.name());
                }
            }
        }
    }
}
