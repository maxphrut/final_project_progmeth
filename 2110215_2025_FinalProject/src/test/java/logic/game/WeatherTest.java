package logic.game;

import logic.ball.Ball;
import logic.base.Enemy;
import logic.pokemon.Charmander;
import logic.pokemon.Pokemon;
import logic.pokemon.PokemonSpecies;
import logic.pokemon.Role;
import logic.pokemon.WeatherSetter;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Weather Controllers: rain, harsh sunlight and snow over the whole map. */
class WeatherTest {

    /** Places the species on the first free grass tile and returns it. */
    private static Pokemon place(GameLogic g, PokemonSpecies s) {
        for (int ty = 1; ty < 12; ty++) {
            for (int tx = 1; tx < 20; tx++) {
                double x = (tx + 0.5) * GameMap.TILE;
                double y = (ty + 0.5) * GameMap.TILE;
                if (g.canPlace(s, x, y) && g.placePokemon(s, x, y)) {
                    return g.getPokemon().get(g.getPokemon().size() - 1);
                }
            }
        }
        throw new AssertionError("no room for " + s);
    }

    private static GameLogic game(PokemonSpecies... team) {
        GameLogic g = new GameLogic(GameMap.PALLET_MEADOW, List.of(team));
        g.grantCoins(300); // enough coins
        return g;
    }

    @Test
    void megaCharizardYBringsSunAndXDoesNot() {
        Charmander y = new Charmander(0, 0);
        y.evolve();
        y.evolve();
        assertNull(y.getWeather());
        y.evolve(1);
        assertEquals("Mega Charizard Y", y.getName());
        assertEquals(Weather.SUN, y.getWeather());
        Charmander x = new Charmander(0, 0);
        x.evolve();
        x.evolve();
        x.evolve(0);
        assertNull(x.getWeather());
    }

    @Test
    void weatherControllersCanChangeTheWeather() {
        for (PokemonSpecies s : PokemonSpecies.values()) {
            if (s.getRole() == Role.WEATHER) {
                assertTrue(s.create(0, 0) instanceof WeatherSetter, s.name());
            }
        }
        assertEquals(Weather.TYPE_BOOST, Weather.RAIN.damageFor("Water"), 1e-9);
        assertEquals(1, Weather.RAIN.damageFor("Fire"), 1e-9);
        assertEquals(1, Weather.SUN.getEnemySpeed(), 1e-9);
    }

    @Test
    void torkoalBringsSunThatPowersUpOnlyFireTypes() {
        GameLogic g = game(PokemonSpecies.TORKOAL, PokemonSpecies.CHARMANDER, PokemonSpecies.FROAKIE);
        Pokemon charmander = place(g, PokemonSpecies.CHARMANDER);
        Pokemon froakie = place(g, PokemonSpecies.FROAKIE);
        g.update(0.01);
        assertEquals(Weather.CLEAR, g.getWeather());
        assertEquals(1, charmander.getDamage());
        place(g, PokemonSpecies.TORKOAL);
        g.update(0.01);
        assertEquals(Weather.SUN, g.getWeather());
        assertEquals(Weather.TYPE_BOOST, charmander.getWeatherBoost(), 1e-9);
        assertEquals(2, charmander.getDamage()); // 1 x 1.5 rounds to 2
        assertEquals(1, froakie.getWeatherBoost(), 1e-9);
    }

    @Test
    void theNewestWeatherWinsAndTheSkyClearsWhenTheyLeave() {
        GameLogic g = game(PokemonSpecies.TORKOAL, PokemonSpecies.POLIWAG, PokemonSpecies.FROAKIE);
        g.grantCoins(1000);
        Pokemon torkoal = place(g, PokemonSpecies.TORKOAL);
        Pokemon poliwag = place(g, PokemonSpecies.POLIWAG);
        Pokemon froakie = place(g, PokemonSpecies.FROAKIE);
        g.update(0.01);
        assertEquals(Weather.SUN, g.getWeather()); // Poliwag brings no rain yet
        poliwag.evolve();
        poliwag.evolve(); // Politoed: Drizzle
        g.update(0.01);
        assertEquals(Weather.RAIN, g.getWeather());
        assertEquals(Weather.TYPE_BOOST, froakie.getWeatherBoost(), 1e-9); // Water x1.5
        g.sellPokemon(poliwag);
        g.update(0.01);
        assertEquals(Weather.SUN, g.getWeather());
        g.sellPokemon(torkoal);
        g.update(0.01);
        assertEquals(Weather.CLEAR, g.getWeather());
        assertEquals(1, froakie.getWeatherBoost(), 1e-9);
    }

    @Test
    void megaFroslassSnowSlowsEveryBallALittle() {
        GameLogic g = game(PokemonSpecies.SNORUNT, PokemonSpecies.CHARMANDER, PokemonSpecies.FROAKIE);
        Pokemon snorunt = place(g, PokemonSpecies.SNORUNT);
        snorunt.evolve();
        assertNull(((WeatherSetter) snorunt).getWeather()); // Froslass alone brings no snow
        snorunt.evolve();
        Ball ball = new Ball(logic.ball.BallType.MASTER, GameMap.PALLET_MEADOW.getPath(), 0);
        g.addEnemy(ball);
        g.update(0.01);
        assertEquals(Weather.SNOW, g.getWeather());
        for (Enemy e : g.getEnemies()) {
            assertEquals(Weather.SNOW.getEnemySpeed(), e.getWeatherSpeed(), 1e-9);
        }
        double before = ball.getDistanceTravelled();
        ball.update(1.0);
        double walked = ball.getDistanceTravelled() - before;
        assertTrue(walked < ball.getSpeed(), "snow should slow the ball");
        assertTrue(walked > ball.getSpeed() * 0.8, "but only a little");
    }
}
