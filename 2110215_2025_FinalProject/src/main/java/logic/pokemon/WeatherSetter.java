package logic.pokemon;

import logic.game.Weather;

/**
 * A Pokemon that can change the weather over the whole map while it is on the field
 * (Politoed's Drizzle, Torkoal's and Mega Charizard Y's Drought, Mega Froslass's Snow Warning).
 * When several are on the field, the one that arrived last decides the weather.
 */
public interface WeatherSetter {

    /** The weather this Pokemon's current form brings, or null if this form brings none. */
    Weather getWeather();
}
