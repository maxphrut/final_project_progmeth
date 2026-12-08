package logic.pokemon;

import effect.AttackEffect;
import effect.ProjectileEffect;
import effect.SlashEffect;
import effect.WaveEffect;
import logic.base.Enemy;

import java.util.List;

/**
 * Caterpie line (Bug): crowd control. Caterpie's String Shot slows a ball; Butterfree's Sleep Powder
 * puts a ball to sleep so it stops on the road for a while; Gigantamax Butterfree's G-Max Befuddle
 * puts every ball in range to sleep.
 */
public class Caterpie extends Pokemon {

    /** Seconds a ball sleeps after Sleep Powder. */
    public static final double SLEEP_TIME = 1.6;
    /** Seconds every ball in range sleeps after G-Max Befuddle. */
    public static final double BEFUDDLE_SLEEP = 1.2;
    /** String Shot: speed share and seconds. */
    public static final double STRING_SLOW = 0.6;
    public static final double STRING_TIME = 1.0;

    public Caterpie(double x, double y) {
        super(x, y, List.of(
                new Stage("Caterpie", "String Shot", 1, 80, 0.7, 0, 0.3),
                new Stage("Metapod", "Bug Bite", 1, 80, 0.55, 60, 0.7),
                new Stage("Butterfree", "Sleep Powder", 2, 100, 1.1, 150, 1.1),
                new Stage("Gigantamax Butterfree", "G-Max Befuddle", 3, 120, 1.4, 300, 1.7)));
    }

    @Override
    protected void performAttack(Enemy target, List<? extends Enemy> enemies, List<AttackEffect> effects) {
        switch (getName()) {
            case "Caterpie" -> { // String Shot: sticky thread that slows the ball
                hit(target, getDamage(), new ProjectileEffect(x, y, target.getX(), target.getY(), "#f5f5f5", 6,
                        ProjectileEffect.Style.ORB), effects);
                target.applySlow(STRING_SLOW, STRING_TIME);
            }
            case "Metapod" -> { // Bug Bite: a small bite (it is mostly busy hardening)
                hit(target, getDamage(), new SlashEffect(target.getX(), target.getY(), "#8bc34a", 1, 20, false), effects);
            }
            case "Butterfree" -> { // Sleep Powder: puts one ball to sleep, preferring one that is awake
                Enemy sleeper = awakeTarget(target, enemies);
                hit(sleeper, getDamage(), new ProjectileEffect(x, y, sleeper.getX(), sleeper.getY(), "#b39ddb", 10,
                        ProjectileEffect.Style.ORB), effects);
                effects.add(new WaveEffect(sleeper.getX(), sleeper.getY(), "#ce93d8", 22, 0));
                sleeper.sleep(SLEEP_TIME);
            }
            default -> { // Gigantamax Butterfree - G-Max Befuddle: everything in range falls asleep
                effects.add(new WaveEffect(x, y, "#e1bee7", getRange(), 1));
                for (Enemy e : allInRange(enemies)) {
                    hit(e, getDamage(), new SlashEffect(e.getX(), e.getY(), "#ba68c8", 2, 18, false), effects);
                    e.sleep(BEFUDDLE_SLEEP);
                }
            }
        }
    }

    /** The target if it is awake, otherwise the first awake ball in range (or the target anyway). */
    private Enemy awakeTarget(Enemy target, List<? extends Enemy> enemies) {
        if (!target.isAsleep()) {
            return target;
        }
        for (Enemy e : allInRange(enemies)) {
            if (!e.isAsleep()) {
                return e;
            }
        }
        return target;
    }
}
