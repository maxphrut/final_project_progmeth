package logic.pokemon;

import effect.AttackEffect;
import effect.SlashEffect;
import effect.WaveEffect;
import logic.base.Enemy;

import java.util.List;

/**
 * Gible line: a land shark that dashes in. Garchomp's Dragon Rush hits hard and knocks a ring
 * around the target. Garchomp then picks one of two Mega Evolutions:
 * <ul>
 *   <li>Mega Garchomp: Earthquake hits every ball in range and shakes the screen (slow, wide).</li>
 *   <li>Mega Garchomp Z (pure Dragon, from Legends Z-A): Outrage, a very fast rampage of
 *   dragon slashes on up to {@link #OUTRAGE_TARGETS} balls (quick, focused).</li>
 * </ul>
 */
public class Gible extends Pokemon {

    /** How many balls one Outrage hits. */
    public static final int OUTRAGE_TARGETS = 3;

    public Gible(double x, double y) {
        super(x, y, List.of(
                new Stage("Gible", "Dragon Rage", 1, 75, 0.6, 0, 0.7),
                new Stage("Gabite", "Dragon Claw", 2, 85, 0.55, 70, 1.4),
                new Stage("Garchomp", "Dragon Rush", 4, 100, 0.55, 170, 1.9)),
                List.of(
                new Stage("Mega Garchomp", "Earthquake", 4, 115, 0.9, 330, 1.9),
                new Stage("Mega Garchomp Z", "Outrage", 3, 105, 0.25, 330, 1.9)));
    }

    @Override
    protected void performAttack(Enemy target, List<? extends Enemy> enemies, List<AttackEffect> effects) {
        if (isForm("Mega Garchomp Z")) {
            // Outrage: dash at the target and slash it and the next balls in a blue-violet frenzy
            lunge(target);
            for (Enemy e : targetsInRange(target, enemies, OUTRAGE_TARGETS)) {
                hit(e, getDamage(), new SlashEffect(e.getX(), e.getY(), "#7c4dff", 5, 30, true), effects);
            }
            return;
        }
        switch (getStageIndex()) {
            case 0, 1 -> {
                lunge(target);
                hit(target, getDamage(), new SlashEffect(target.getX(), target.getY(), "#5c6bc0", 3,
                        22 + getStageIndex() * 8, false), effects);
            }
            case 2 -> {
                lunge(target);
                hit(target, getDamage(), new SlashEffect(target.getX(), target.getY(), "#3949ab", 4, 34, true), effects);
                effects.add(new WaveEffect(target.getX(), target.getY(), "#7986cb", 35, 1));
                splash(target, 35, 1, enemies);
            }
            default -> {
                hop();
                effects.add(new WaveEffect(x, y, "#a1887f", getRange(), 6));
                for (Enemy e : allInRange(enemies)) {
                    hit(e, getDamage(), new SlashEffect(e.getX(), e.getY(), "#8d6e63", 2, 18, false), effects);
                }
            }
        }
    }
}
