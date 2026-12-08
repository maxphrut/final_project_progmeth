package logic.pokemon;

import effect.AttackEffect;
import effect.FlameEffect;
import effect.SlashEffect;
import effect.WaveEffect;
import logic.base.Enemy;

import java.util.List;

/**
 * Charmander line: fast single hits up close, then Charizard splits into two Mega forms:
 * Mega Charizard X (Dragon Claw, a fast glowing melee hit) or Mega Charizard Y
 * (Blast Burn, a slower fire explosion that burns every ball around the target; its Drought
 * brings harsh sunlight, so every Fire-type hits harder). From either Mega it can go on to
 * Gigantamax Charizard (500 coins): G-Max Wildfire burns every ball in range at once.
 */
public class Charmander extends Pokemon implements WeatherSetter {

    /** How far Blast Burn's explosion reaches around the target. */
    public static final double BLAST_RADIUS = 50;

    public Charmander(double x, double y) {
        super(x, y, List.of(
                new Stage("Charmander", "Scratch", 1, 70, 0.5, 0, 0.6),
                new Stage("Charmeleon", "Slash", 2, 80, 0.45, 60, 1.1),
                new Stage("Charizard", "Flamethrower", 3, 100, 0.4, 150, 1.7)),
                List.of(
                new Stage("Mega Charizard X", "Dragon Claw", 5, 110, 0.35, 300, 1.7),
                new Stage("Mega Charizard Y", "Blast Burn", 5, 130, 0.9, 300, 1.7)),
                new Stage("Gigantamax Charizard", "G-Max Wildfire", 8, 140, 0.6, 500, 28.0));
    }

    /** Mega Charizard Y's Drought: harsh sunlight while it is on the field. */
    @Override
    public logic.game.Weather getWeather() {
        // the sun stays when a Mega Charizard Y goes on to Gigantamax
        return "Mega Charizard Y".equals(getBranchName()) ? logic.game.Weather.SUN : null;
    }

    @Override
    protected void performAttack(Enemy target, List<? extends Enemy> enemies, List<AttackEffect> effects) {
        if (isForm("Gigantamax Charizard")) {
            // G-Max Wildfire: a storm of fire on every ball in range at once
            effects.add(new FlameEffect(x, y, target.getX(), target.getY(), target.hashCode()));
            effects.add(new WaveEffect(x, y, "#ff3d00", getRange(), 5));
            for (Enemy e : allInRange(enemies)) {
                e.takeDamage(getDamage());
            }
            return;
        }
        if (isForm("Mega Charizard Y")) {
            // Blast Burn: fire to the target, then an explosion that hits everything near it
            hit(target, getDamage(), new FlameEffect(x, y, target.getX(), target.getY(), target.hashCode()), effects);
            effects.add(new WaveEffect(target.getX(), target.getY(), "#ff6d00", BLAST_RADIUS, 4));
            splash(target, BLAST_RADIUS, getDamage(), enemies);
            return;
        }
        switch (getStageIndex()) {
            case 0: // Scratch: dash in, three orange claw marks
                lunge(target);
                hit(target, getDamage(), new SlashEffect(target.getX(), target.getY(), "#ff7043", 3, 22, false), effects);
                break;
            case 1: // Slash: dash in, bigger marks
                lunge(target);
                hit(target, getDamage(), new SlashEffect(target.getX(), target.getY(), "#ff5722", 3, 30, false), effects);
                break;
            case 2: // Flamethrower: a cone of fire from where it stands
                hit(target, getDamage(), new FlameEffect(x, y, target.getX(), target.getY(), target.hashCode()), effects);
                break;
            default: // Mega Charizard X - Dragon Claw: dash in, huge glowing green claws
                lunge(target);
                hit(target, getDamage(), new SlashEffect(target.getX(), target.getY(), "#00e676", 3, 40, true), effects);
        }
    }
}
