package logic.pokemon;

import effect.AttackEffect;
import effect.ProjectileEffect;
import logic.base.Enemy;
import logic.game.Weather;

import java.util.List;

/**
 * Poliwag line (Water, Weather Controller): once it is Politoed, its Drizzle makes it rain over the
 * whole map, so every Water-type Pokemon (Politoed too) hits 1.5x as hard.
 */
public class Poliwag extends Pokemon implements WeatherSetter {

    public Poliwag(double x, double y) {
        super(x, y, List.of(
                new Stage("Poliwag", "Bubble", 1, 80, 0.6, 0, 0.6),
                new Stage("Poliwhirl", "Water Gun", 2, 85, 0.6, 80, 1.0),
                new Stage("Politoed", "Hydro Pump", 3, 95, 0.7, 170, 1.1)));
    }

    @Override
    public Weather getWeather() {
        return isForm("Politoed") ? Weather.RAIN : null;
    }

    @Override
    protected void performAttack(Enemy target, List<? extends Enemy> enemies, List<AttackEffect> effects) {
        hit(target, getDamage(), new ProjectileEffect(x, y, target.getX(), target.getY(), "#4fc3f7",
                7 + getStageIndex() * 2, ProjectileEffect.Style.ORB), effects);
    }
}
