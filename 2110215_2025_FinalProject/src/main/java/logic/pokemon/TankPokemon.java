package logic.pokemon;

import effect.AttackEffect;
import logic.base.Damageable;
import logic.base.Enemy;

import java.util.List;

/**
 * A Pokemon that is placed on the road itself. Balls that walk into it stop and push against it,
 * hurting it every second; only when its health runs out (it faints) can they pass. A fainted tank
 * gets back up with full health after {@link #REVIVE_TIME} seconds.
 * <p>
 * Tanks never attack: they deal no damage at all, their only job is to hold the road.
 */
public abstract class TankPokemon extends Pokemon implements Damageable {

    /** Seconds a fainted tank needs before it stands up again. */
    public static final double REVIVE_TIME = 12;

    /** Full health of each form, in the same order as the forms. */
    private final int[] maxHp;
    /** Damage taken so far (fractions add up, so 0.4 damage per frame still counts). */
    private double damage;
    private double faintTimer;
    /** How far along the road the tank stands (set when it is placed). */
    private double pathDistance;

    protected TankPokemon(double x, double y, List<Stage> stages, int... maxHp) {
        super(x, y, stages);
        if (maxHp.length != stages.size()) {
            throw new IllegalArgumentException("one health value per form");
        }
        this.maxHp = maxHp.clone();
    }

    /** Full health of the current form (evolving raises it, so it also heals). */
    public int getMaxHp() {
        return maxHp[Math.min(getStageNumber(), maxHp.length - 1)];
    }

    public int getHp() {
        return (int) Math.ceil(Math.max(0, getMaxHp() - damage));
    }

    /** Pushing balls hurt the tank a little every frame; dps * dt can be a fraction. */
    public void takeHit(double amount) {
        if (isDead() || amount <= 0) {
            return;
        }
        damage += amount;
        if (damage >= getMaxHp()) {
            faintTimer = REVIVE_TIME;
        }
    }

    @Override
    public void takeDamage(int amount) {
        takeHit(amount);
    }

    /** Heals amount health (a healer's pulse). A fainted tank cannot be healed. Returns what was healed. */
    public double heal(double amount) {
        if (isDead() || amount <= 0) {
            return 0;
        }
        double healed = Math.min(amount, damage);
        damage -= healed;
        return healed;
    }

    /** Back to full health; a fainted tank stands up at once (X HP). */
    public void heal() {
        damage = 0;
        faintTimer = 0;
    }

    /** Fainted: lets the balls through and does not attack until it revives. */
    @Override
    public boolean isDead() {
        return faintTimer > 0;
    }

    /** Seconds until a fainted tank stands up again. */
    public double getReviveIn() {
        return faintTimer;
    }

    @Override
    public void update(double dt) {
        super.update(dt);
        if (faintTimer > 0) {
            faintTimer = Math.max(0, faintTimer - dt);
            if (faintTimer == 0) {
                damage = 0; // back on its feet with full health
            }
        }
    }

    /** Tanks never attack (no damage at all): they only block the road. */
    @Override
    public boolean tryAttack(List<? extends Enemy> enemies, List<AttackEffect> effects) {
        return false;
    }

    @Override
    protected final void performAttack(Enemy target, List<? extends Enemy> enemies, List<AttackEffect> effects) {
        // never called: tanks do not attack
    }

    /** A standing tank blocks the road. */
    @Override
    public boolean blocksRoad() {
        return !isDead();
    }

    public double getPathDistance() {
        return pathDistance;
    }

    public void setPathDistance(double pathDistance) {
        this.pathDistance = pathDistance;
    }

    /** A tank's health in each form, for the team select guide. */
    @Override
    public String describeStage(int stageIndex) {
        return stageIndex < maxHp.length ? maxHp[stageIndex] + " HP" : "";
    }
}
