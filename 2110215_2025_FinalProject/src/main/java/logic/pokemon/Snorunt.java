package logic.pokemon;

import effect.AttackEffect;
import effect.BeamEffect;
import effect.ProjectileEffect;
import effect.WaveEffect;
import logic.base.Enemy;
import logic.game.Weather;

import java.util.List;

/**
 * Snorunt line (Ice, later Ice/Ghost, Weather Controller): Froslass's Icy Wind chills its target.
 * Mega Froslass's Snow Warning brings snow over the whole map, so every ball walks a little slower.
 */
public class Snorunt extends Pokemon implements WeatherSetter {

    /** Speed left after Icy Wind. */
    public static final double CHILL = 0.7;
    /** Seconds Icy Wind lasts. */
    public static final double CHILL_TIME = 1.5;

    public Snorunt(double x, double y) {
        super(x, y, List.of(
                new Stage("Snorunt", "Powder Snow", 1, 80, 0.6, 0, 0.7),
                new Stage("Froslass", "Icy Wind", 2, 90, 0.6, 100, 1.3),
                new Stage("Mega Froslass", "Blizzard", 3, 100, 0.9, 250, 1.5)));
    }

    @Override
    public Weather getWeather() {
        return isForm("Mega Froslass") ? Weather.SNOW : null;
    }

    @Override
    protected void performAttack(Enemy target, List<? extends Enemy> enemies, List<AttackEffect> effects) {
        switch (getName()) {
            case "Snorunt" -> hit(target, getDamage(), new ProjectileEffect(x, y, target.getX(), target.getY(),
                    "#e1f5fe", 7, ProjectileEffect.Style.ORB), effects);
            case "Froslass" -> {
                hit(target, getDamage(), new BeamEffect(x, y, target.getX(), target.getY(), "#b3e5fc", 4), effects);
                target.applySlow(CHILL, CHILL_TIME);
            }
            default -> { // Mega Froslass - Blizzard over everything in range
                effects.add(new WaveEffect(x, y, "#e1f5fe", getRange(), 2));
                for (Enemy e : allInRange(enemies)) {
                    e.takeDamage(getDamage());
                }
            }
        }
    }
}
