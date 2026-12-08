package logic.pokemon;

import effect.AttackEffect;
import effect.PopEffect;

import java.util.List;

/**
 * A Pokemon whose main job is to keep the tanks standing: every {@link #HEAL_INTERVAL} seconds it
 * heals every tank in its range. It still has a weak attack of its own.
 * <p>
 * How much it heals was worked out against what a tank takes: a Snorlax (60 health) blocking a
 * wave-10 boss loses 9 health a second and falls in about 7 s; with a Blissey next to it
 * (5 health a second) it holds about 15 s. Healers slow tanks down falling, they never make them
 * unbreakable.
 */
public abstract class HealerPokemon extends Pokemon {

    /** Seconds between two heals. */
    public static final double HEAL_INTERVAL = 2.0;

    /** Health given to each tank per heal, for each form. */
    private final int[] healPerPulse;
    private double healTimer;

    protected HealerPokemon(double x, double y, List<Stage> stages, int... healPerPulse) {
        super(x, y, stages);
        if (healPerPulse.length != stages.size()) {
            throw new IllegalArgumentException("one heal value per form");
        }
        this.healPerPulse = healPerPulse.clone();
    }

    /** Health each tank in range gets per heal in the current form. */
    public int getHealAmount() {
        return healPerPulse[Math.min(getStageNumber(), healPerPulse.length - 1)];
    }

    /**
     * Counts down and, when it is time, heals every damaged standing tank in range.
     * Returns the total health given this frame.
     */
    public double updateHealing(double dt, List<Pokemon> team, List<AttackEffect> effects) {
        healTimer -= dt;
        if (healTimer > 0) {
            return 0;
        }
        healTimer = HEAL_INTERVAL;
        double total = 0;
        for (Pokemon p : team) {
            if (p instanceof TankPokemon tank && distanceTo(tank) <= getRange()) {
                double healed = tank.heal(getHealAmount());
                if (healed > 0) {
                    effects.add(new PopEffect(tank.getX(), tank.getY() - 10, "#ff8ad0"));
                    total += healed;
                }
            }
        }
        return total;
    }

    /** How much each form heals, for the team select guide. */
    @Override
    public String describeStage(int stageIndex) {
        return stageIndex < healPerPulse.length
                ? "heals " + healPerPulse[stageIndex] + " HP / " + (int) HEAL_INTERVAL + " s" : "";
    }
}
