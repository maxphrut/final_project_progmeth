package logic.pokemon;

import effect.AttackEffect;
import effect.ProjectileEffect;
import logic.base.Enemy;

import java.util.List;

/**
 * Froakie line: throws several Water Shuriken at once, each at a different ball. Greninja
 * splits: Ash-Greninja throws 5 huge shuriken; Mega Greninja spins a storm of 8 small ones
 * at once, one for every ball in range.
 */
public class Froakie extends Pokemon {

    /** Shuriken per throw for each form: Froakie 1, Frogadier 2, Greninja 3, Ash-Greninja 5. */
    private static final int[] SHURIKEN = {1, 2, 3, 5};
    /** Mega Greninja's storm throws this many. */
    public static final int STORM_SHURIKEN = 8;

    public Froakie(double x, double y) {
        super(x, y, List.of(
                new Stage("Froakie", "Bubble", 1, 100, 0.8, 0, 0.3),
                new Stage("Frogadier", "Water Shuriken", 1, 110, 0.7, 70, 0.6),
                new Stage("Greninja", "Water Shuriken", 2, 120, 0.6, 160, 1.5)),
                List.of(
                new Stage("Ash-Greninja", "Huge Water Shuriken", 4, 130, 0.55, 320, 1.5),
                new Stage("Mega Greninja", "Shuriken Storm", 2, 120, 0.5, 320, 1.5)));
    }

    public int getShurikenCount() {
        return isForm("Mega Greninja") ? STORM_SHURIKEN : SHURIKEN[getStageIndex()];
    }

    @Override
    protected void performAttack(Enemy target, List<? extends Enemy> enemies, List<AttackEffect> effects) {
        hit(target, getDamage(), throwAt(target), effects);
        int thrown = 1;
        for (Enemy b : enemies) {
            if (thrown >= getShurikenCount()) {
                break;
            }
            if (b != target && !b.isDestroyed() && inRange(b)) {
                hit(b, getDamage(), throwAt(b), effects);
                thrown++;
            }
        }
    }

    /** Bubble for Froakie, Water Shuriken after that, a huge shuriken for Ash-Greninja. */
    ProjectileEffect throwAt(Enemy b) {
        if (getStageIndex() == 0) {
            return new ProjectileEffect(x, y, b.getX(), b.getY(), "#81d4fa", 7, ProjectileEffect.Style.ORB);
        }
        double size = isForm("Ash-Greninja") ? 22 : 10 + Math.min(2, getStageIndex()) * 2;
        return new ProjectileEffect(x, y, b.getX(), b.getY(), "#29b6f6", size, ProjectileEffect.Style.SHURIKEN);
    }
}
