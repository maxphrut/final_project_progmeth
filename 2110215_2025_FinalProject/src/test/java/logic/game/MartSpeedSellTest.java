package logic.game;

import logic.pokemon.Pokemon;
import logic.pokemon.PokemonSpecies;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Game speed x1-x3, selling Pokemon, and the Poke Mart's X Attack / X Speed. */
class MartSpeedSellTest {

    private static final double GX = 2 * GameMap.TILE + 24;
    private static final double GY = 6 * GameMap.TILE + 24;

    private GameLogic newGame() {
        return new GameLogic(GameMap.PALLET_MEADOW,
                List.of(PokemonSpecies.CHARMANDER, PokemonSpecies.FROAKIE, PokemonSpecies.CATERPIE));
    }

    @Test
    void speedCyclesOneTwoThreeAndRunsThatManySteps() {
        GameLogic g = newGame();
        assertEquals(1, g.getSpeed());
        assertEquals(2, g.cycleSpeed());
        assertEquals(3, g.cycleSpeed());
        logic.ball.Ball b = new logic.ball.Ball(logic.ball.BallType.POKE, g.getMap().getPath());
        g.addEnemy(b);
        g.step(1.0); // three seconds of game time in one frame
        double fast = b.getDistanceTravelled();
        assertEquals(3 * b.getSpeed(), fast, 1e-6);
        assertEquals(1, g.cycleSpeed());
        g.step(1.0);
        assertEquals(fast + b.getSpeed(), b.getDistanceTravelled(), 1e-6);
    }

    @Test
    void sellingGivesBackSeventyPercentOfEverythingPaid() {
        GameLogic g = newGame();
        g.grantCoins(200); // 250 coins
        assertTrue(g.placePokemon(PokemonSpecies.CHARMANDER, GX, GY));
        Pokemon p = g.getPokemon().get(0);
        int evolveCost = p.getEvolveCost();
        assertTrue(g.evolvePokemon(p));
        int paid = PokemonSpecies.CHARMANDER.getCost() + evolveCost;
        assertEquals(paid, p.getSpent());
        int before = g.getCoins();
        assertEquals(paid * 70 / 100, g.sellPokemon(p));
        assertEquals(before + paid * 70 / 100, g.getCoins());
        assertTrue(g.getPokemon().isEmpty());
        assertEquals(0, g.sellPokemon(p)); // already gone
        assertEquals(0, g.sellPokemon(null));
        assertTrue(g.canPlaceAt(GX, GY)); // the spot is free again
    }

    @Test
    void xAttackAndXSpeedBoostEveryPokemonForAWhile() {
        GameLogic g = newGame();
        assertFalse(g.buyItem(Item.X_ATTACK)); // only 50 coins
        g.grantCoins(300); // 350 coins
        assertTrue(g.placePokemon(PokemonSpecies.CHARMANDER, GX, GY));
        Pokemon p = g.getPokemon().get(0);
        int normal = p.getDamage();

        int coins = g.getCoins();
        assertTrue(g.buyItem(Item.X_ATTACK));
        assertTrue(g.buyItem(Item.X_SPEED));
        assertEquals(coins - Item.X_ATTACK.getCost() - Item.X_SPEED.getCost(), g.getCoins());
        g.update(0.1);
        assertEquals((int) Math.round(normal * Item.BOOST), p.getDamage());
        assertEquals(Item.BOOST, p.getSpeedBoost());
        assertTrue(g.isItemActive(Item.X_ATTACK));

        g.update(Item.DURATION); // wears off
        assertFalse(g.isItemActive(Item.X_ATTACK));
        g.update(0.1);
        assertEquals(normal, p.getDamage());
        assertEquals(1.0, p.getSpeedBoost());
    }

    @Test
    void buyingAgainAddsTimeUpToTheLimit() {
        GameLogic g = newGame();
        g.grantCoins(1000);
        assertTrue(g.buyItem(Item.X_SPEED));
        assertTrue(g.buyItem(Item.X_SPEED));
        assertTrue(g.buyItem(Item.X_SPEED));
        assertEquals(Item.MAX_TIME, g.getItemTime(Item.X_SPEED), 1e-9);
        int coins = g.getCoins();
        assertFalse(g.buyItem(Item.X_SPEED)); // full: no coins taken
        assertEquals(coins, g.getCoins());
    }
}
