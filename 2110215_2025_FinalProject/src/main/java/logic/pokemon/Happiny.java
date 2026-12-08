package logic.pokemon;

import effect.AttackEffect;
import effect.ProjectileEffect;
import effect.SlashEffect;
import logic.base.Enemy;

import java.util.List;

/**
 * Happiny line (Normal, healer): Happiny, Chansey and Blissey heal the tanks around them every two
 * seconds (3, 6 and 10 health) and only poke the balls with weak moves.
 */
public class Happiny extends HealerPokemon {

    public Happiny(double x, double y) {
        super(x, y, List.of(
                new Stage("Happiny", "Pound", 1, 100, 1.2, 0, 0.6),
                new Stage("Chansey", "Egg Bomb", 1, 115, 1.0, 90, 1.1),
                new Stage("Blissey", "Hyper Voice", 2, 130, 1.0, 190, 1.5)), 3, 6, 10);
    }

    @Override
    protected void performAttack(Enemy target, List<? extends Enemy> enemies, List<AttackEffect> effects) {
        switch (getName()) {
            case "Happiny" -> hit(target, getDamage(),
                    new SlashEffect(target.getX(), target.getY(), "#f8bbd0", 1, 18, false), effects);
            case "Chansey" -> hit(target, getDamage(), new ProjectileEffect(x, y, target.getX(), target.getY(),
                    "#fff8e1", 9, ProjectileEffect.Style.ORB), effects);
            default -> hit(target, getDamage(), new ProjectileEffect(x, y, target.getX(), target.getY(),
                    "#f48fb1", 11, ProjectileEffect.Style.ORB), effects);
        }
    }
}
