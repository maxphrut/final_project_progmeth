package logic.pokemon;

import effect.AttackEffect;
import effect.FlameEffect;
import effect.WaveEffect;
import logic.base.Enemy;
import logic.game.Weather;

import java.util.List;

/**
 * Torkoal (Fire, Weather Controller): never evolves, but its Drought brings harsh sunlight the moment
 * it lands, so every Fire-type Pokemon (Torkoal too) hits 1.5x as hard. Heat Wave scorches around
 * the target.
 */
public class Torkoal extends Pokemon implements WeatherSetter {

    /** How far Heat Wave scorches around the target. */
    public static final double HEAT_RADIUS = 30;

    public Torkoal(double x, double y) {
        super(x, y, List.of(
                new Stage("Torkoal", "Heat Wave", 2, 95, 0.9, 0, 0.5)));
    }

    @Override
    public Weather getWeather() {
        return Weather.SUN;
    }

    @Override
    protected void performAttack(Enemy target, List<? extends Enemy> enemies, List<AttackEffect> effects) {
        hit(target, getDamage(), new FlameEffect(x, y, target.getX(), target.getY(), target.hashCode()), effects);
        effects.add(new WaveEffect(target.getX(), target.getY(), "#ff8f00", HEAT_RADIUS, 1));
        splash(target, HEAT_RADIUS, Math.max(1, getDamage() / 2), enemies);
    }
}
