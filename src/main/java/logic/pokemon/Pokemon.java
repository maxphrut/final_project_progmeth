package logic.pokemon;

import effect.AttackEffect;
import effect.DamageText;
import effect.MoveNameText;
import logic.base.Enemy;
import logic.base.Entity;
import logic.base.Evolvable;

import java.util.ArrayList;
import java.util.List;

/**
 * A Pokemon placed on the grass. Shared parts live here: cooldown, range, choosing a target
 * by TargetMode, and evolving through its Stage list. Each species only says HOW it attacks
 * by overriding performAttack (polymorphism).
 */
public abstract class Pokemon extends Entity implements Evolvable {

    public static final int BASE_COST = 40;
    /** Selling gives back this share (in percent) of everything paid for the Pokemon. */
    public static final int SELL_PERCENT = 70;
    /** Seconds a lunge or hop takes, out and back. */
    public static final double LUNGE_TIME = 0.2;
    /** How far (px) a Pokemon may step away from its spot toward a ball. */
    public static final double LEASH = 16;
    /** Walking speed in px per second. */
    public static final double WALK_SPEED = 60;
    /** Seconds a Pokemon keeps facing and stepping toward its last target. */
    public static final double FOCUS_TIME = 1.0;
    /** Minimum seconds between two move-name callouts of one Pokemon. */
    public static final double CALLOUT_GAP = 3.0;

    private final List<Stage> stages;
    /** Forms to choose from after the last stage (e.g. Mega Charizard X or Y); empty if none. */
    private final List<Stage> branches;
    /**
     * The form each branch evolves into next, by branch name (Gardevoir -> Mega Gardevoir,
     * Gallade -> Mega Gallade; both Mega Charizards -> Gigantamax Charizard). Empty if none.
     */
    private final java.util.Map<String, Stage> afterBranch;
    /** The form reached after the branch, or null while still at the branch (or before it). */
    private Stage afterForm;
    private int stageIndex;
    /** The branch form picked when evolving past the last stage, or null. */
    private Stage chosenBranch;
    private TargetMode targetMode = TargetMode.FIRST;
    private double cooldownTimer;
    private double lungeTimer;
    private double lungeDx;
    private double lungeDy;
    private double walkX;
    private double walkY;
    private double aimX;
    private double aimY;
    private double focusTimer;
    private double calloutTimer;
    private boolean facingRight;
    /** Coins paid for this Pokemon so far (buying it plus every evolution). */
    private int spent;
    /** Damage and attack speed multipliers from Poke Mart items (1 = no item). */
    /** Damage multiplier from the weather (1.5 for Water in rain, Fire in sun). */
    private double weatherBoost = 1;
    private double damageBoost = 1;
    private double speedBoost = 1;

    /** A line that evolves straight through stages. */
    protected Pokemon(double x, double y, List<Stage> stages) {
        this(x, y, stages, List.of());
    }

    /**
     * A line that evolves through stages and then splits: after the last stage the player picks
     * one of branches (two Mega forms, or the eight Eevee evolutions).
     */
    protected Pokemon(double x, double y, List<Stage> stages, List<Stage> branches) {
        this(x, y, stages, branches, java.util.Map.of());
    }

    /**
     * A line that splits and then joins again in one last form, e.g. Charizard: Mega X or Mega Y,
     * and from either of them Gigantamax Charizard.
     */
    protected Pokemon(double x, double y, List<Stage> stages, List<Stage> branches, Stage capstone) {
        this(x, y, stages, branches, everyBranchTo(branches, capstone));
    }

    /**
     * A line whose branches each evolve once more into their own form, e.g. Ralts: Gardevoir
     * then Mega Gardevoir, or Gallade then Mega Gallade.
     *
     * @param afterBranch the next form for each branch, keyed by the branch's name
     */
    protected Pokemon(double x, double y, List<Stage> stages, List<Stage> branches,
                      java.util.Map<String, Stage> afterBranch) {
        super(x, y);
        if (stages.isEmpty()) {
            throw new IllegalArgumentException("A Pokemon needs at least one stage");
        }
        this.stages = List.copyOf(stages);
        this.branches = List.copyOf(branches);
        this.afterBranch = java.util.Map.copyOf(afterBranch);
    }

    private static java.util.Map<String, Stage> everyBranchTo(List<Stage> branches, Stage capstone) {
        java.util.Map<String, Stage> map = new java.util.HashMap<>();
        if (capstone != null) {
            branches.forEach(b -> map.put(b.name(), capstone));
        }
        return map;
    }

    @Override
    public void update(double dt) {
        if (cooldownTimer > 0) {
            cooldownTimer -= dt;
        }
        if (lungeTimer > 0) {
            lungeTimer = Math.max(0, lungeTimer - dt);
        }
        if (calloutTimer > 0) {
            calloutTimer -= dt;
        }
        if (focusTimer > 0) {
            focusTimer -= dt;
        }
        walk(dt);
    }

    /** Steps toward the last target (at most LEASH from the spot), or back to the spot when idle. */
    private void walk(double dt) {
        double goalX = 0;
        double goalY = 0;
        if (focusTimer > 0) {
            double dx = aimX - x;
            double dy = aimY - y;
            double d = Math.hypot(dx, dy);
            if (d > 0) {
                double reach = Math.min(d, LEASH);
                goalX = dx / d * reach;
                goalY = dy / d * reach;
            }
        }
        double mx = goalX - walkX;
        double my = goalY - walkY;
        double dist = Math.hypot(mx, my);
        double step = WALK_SPEED * dt;
        if (dist <= step) {
            walkX = goalX;
            walkY = goalY;
        } else {
            walkX += mx / dist * step;
            walkY += my / dist * step;
        }
    }

    /**
     * Attacks if the cooldown is over and a ball is in range.
     * Pictures of the attack are added to effects. Returns true if it attacked.
     */
    public boolean tryAttack(List<? extends Enemy> enemies, List<AttackEffect> effects) {
        if (cooldownTimer > 0) {
            return false;
        }
        Enemy target = selectTarget(enemies);
        if (target == null) {
            return false;
        }
        aimX = target.getX();
        aimY = target.getY();
        focusTimer = FOCUS_TIME;
        facingRight = target.getX() > x + walkX;
        performAttack(target, enemies, effects);
        if (calloutTimer <= 0) {
            // Above the head: taller forms get their callout higher up.
            effects.add(new MoveNameText(x, y - 8 - 40 * getStage().sizeScale(), getStage().move()));
            calloutTimer = CALLOUT_GAP;
        }
        cooldownTimer = getStage().cooldown() / speedBoost;
        return true;
    }

    /** Each species attacks with its own move. */
    protected abstract void performAttack(Enemy target, List<? extends Enemy> enemies, List<AttackEffect> effects);

    /** The ball in range picked by the current TargetMode, or null. */
    public Enemy selectTarget(List<? extends Enemy> enemies) {
        Enemy best = null;
        for (Enemy b : enemies) {
            if (b.isDestroyed() || !inRange(b)) {
                continue;
            }
            if (best == null || isBetterTarget(b, best)) {
                best = b;
            }
        }
        return best;
    }

    private boolean isBetterTarget(Enemy a, Enemy b) {
        switch (targetMode) {
            case LAST:
                return a.getDistanceTravelled() < b.getDistanceTravelled();
            case STRONG:
                return a.getHp() > b.getHp()
                        || (a.getHp() == b.getHp() && a.getDistanceTravelled() > b.getDistanceTravelled());
            case CLOSE:
                return distanceTo(a) < distanceTo(b);
            default:
                return a.getDistanceTravelled() > b.getDistanceTravelled();
        }
    }

    public boolean inRange(Enemy ball) {
        return distanceTo(ball) <= getStage().range();
    }

    /** Helper for subclasses: hit one ball, show the move's effect and a damage number. */
    protected void hit(Enemy target, int damage, AttackEffect effect, List<AttackEffect> effects) {
        target.takeDamage(damage);
        effects.add(effect);
        effects.add(new DamageText(target.getX(), target.getY() - 16, damage));
    }

    /** Helper for subclasses: damage every other enemy within radius of center (splash, explosion). */
    protected void splash(Enemy center, double radius, int damage, List<? extends Enemy> enemies) {
        for (Enemy e : enemies) {
            if (e != center && !e.isDestroyed() && e.distanceTo(center) <= radius) {
                e.takeDamage(damage);
            }
        }
    }

    /** Helper for subclasses: first, then up to max - 1 more enemies in range (for multi-target moves). */
    protected List<Enemy> targetsInRange(Enemy first, List<? extends Enemy> enemies, int max) {
        List<Enemy> picked = new ArrayList<>(List.of(first));
        for (Enemy e : enemies) {
            if (picked.size() >= max) {
                break;
            }
            if (e != first && !e.isDestroyed() && inRange(e)) {
                picked.add(e);
            }
        }
        return picked;
    }

    /** Helper for subclasses: every enemy in range (for moves that hit the whole area). */
    protected List<Enemy> allInRange(List<? extends Enemy> enemies) {
        List<Enemy> picked = new ArrayList<>();
        for (Enemy e : enemies) {
            if (!e.isDestroyed() && inRange(e)) {
                picked.add(e);
            }
        }
        return picked;
    }

    /** Melee moves: the Pokemon dashes part of the way to the target and springs back. */
    protected void lunge(Enemy target) {
        double d = distanceTo(target);
        if (d == 0) {
            return;
        }
        double reach = Math.min(d * 0.6, 28);
        lungeDx = (target.getX() - x) / d * reach;
        lungeDy = (target.getY() - y) / d * reach;
        lungeTimer = LUNGE_TIME;
    }

    /** Ground moves: a small jump straight up. */
    protected void hop() {
        lungeDx = 0;
        lungeDy = -14;
        lungeTimer = LUNGE_TIME;
    }

    /** 0 -> 1 -> 0 over a lunge, 0 when not lunging. */
    private double lungeAmount() {
        return lungeTimer <= 0 ? 0 : Math.sin((1 - lungeTimer / LUNGE_TIME) * Math.PI);
    }

    /** Where to draw the Pokemon relative to its spot (only moves during a lunge or hop). */
    public double getDrawOffsetX() {
        return lungeDx * lungeAmount();
    }

    public double getDrawOffsetY() {
        return lungeDy * lungeAmount();
    }

    /** How far the Pokemon has stepped from its spot (drawing only; range and clicks use the spot). */
    public double getWalkOffsetX() {
        return walkX;
    }

    public double getWalkOffsetY() {
        return walkY;
    }

    /** True while the Pokemon is still stepping (used for the walking bounce). */
    public boolean isWalking() {
        return focusTimer > 0 || Math.hypot(walkX, walkY) > 0.5;
    }

    /** Sprites face left; the screen flips them when the target is to the right. */
    public boolean isFacingRight() {
        return facingRight;
    }

    /** The forms it can evolve into next: one for a straight line, several at a split, none at the end. */
    public List<Stage> getEvolveOptions() {
        if (chosenBranch != null) {
            Stage next = afterBranch.get(chosenBranch.name());
            return next != null && afterForm == null ? List.of(next) : List.of();
        }
        if (stageIndex < stages.size() - 1) {
            return List.of(stages.get(stageIndex + 1));
        }
        return branches;
    }

    @Override
    public List<String> getEvolveOptionNames() {
        return getEvolveOptions().stream().map(Stage::name).toList();
    }

    @Override
    public boolean canEvolve() {
        return !getEvolveOptions().isEmpty();
    }

    /** Price of the first option (the only one, unless the line splits here). */
    @Override
    public int getEvolveCost() {
        return getEvolveCost(0);
    }

    @Override
    public int getEvolveCost(int option) {
        List<Stage> options = getEvolveOptions();
        return option >= 0 && option < options.size() ? options.get(option).evolveCost() : 0;
    }

    /** Evolves into the first option. */
    @Override
    public void evolve() {
        evolve(0);
    }

    /** Moves to the chosen next form: new stats, new move and new sprite. */
    @Override
    public void evolve(int option) {
        List<Stage> options = getEvolveOptions();
        if (option < 0 || option >= options.size()) {
            return;
        }
        if (chosenBranch != null) {
            afterForm = options.get(option);
        } else if (stageIndex < stages.size() - 1) {
            stageIndex++;
        } else {
            chosenBranch = options.get(option);
        }
    }

    /** Name of the next form (the first option at a split), or null at the last form. */
    public String getNextFormName() {
        return canEvolve() ? getEvolveOptions().get(0).name() : null;
    }

    /** True if the current form is called name, e.g. isForm("Mega Charizard Y"); used for branch moves. */
    protected boolean isForm(String name) {
        return getName().equals(name);
    }

    /** Sprite file name: the current form in lower case without spaces, e.g. "megacharizardx". */
    public String getSpriteKey() {
        return spriteKeyOf(getName());
    }

    /** The forms in evolution order (without the branch forms). */
    public List<Stage> getStages() {
        return stages;
    }

    /** The forms to choose from after the last stage (empty if the line does not split). */
    public List<Stage> getBranches() {
        return branches;
    }

    /**
     * Extra facts about one form for the team select guide, e.g. a tank's health.
     * Most Pokemon have none; TankPokemon and HealerPokemon override this (polymorphism).
     *
     * @param stageIndex index in {@link #getStages()}
     */
    public String describeStage(int stageIndex) {
        return "";
    }

    /** The form a branch evolves into next (Mega Gardevoir after Gardevoir), or null. */
    public Stage getAfterBranch(String branchName) {
        return afterBranch.get(branchName);
    }

    /** The branch form this Pokemon took (also after it evolved past it), or null. */
    protected String getBranchName() {
        return chosenBranch == null ? null : chosenBranch.name();
    }

    /** Every form this line can ever take (stages, branches, then what comes after them), e.g. for loading pictures early. */
    public List<String> getAllFormNames() {
        List<String> names = new ArrayList<>();
        stages.forEach(st -> names.add(st.name()));
        branches.forEach(st -> names.add(st.name()));
        afterBranch.values().stream().map(Stage::name).distinct().sorted().forEach(names::add);
        return names;
    }

    /** Sprite file name for any form name: "Mega Charizard X" becomes "megacharizardx". */
    public static String spriteKeyOf(String formName) {
        return formName.toLowerCase().replaceAll("[^a-z0-9]", "");
    }

    public Stage getStage() {
        if (afterForm != null) {
            return afterForm;
        }
        return chosenBranch != null ? chosenBranch : stages.get(stageIndex);
    }

    /** 0 for the first form, +1 per evolution (a branch form counts as one more than the last stage). */
    public int getStageIndex() {
        return stageIndex + (chosenBranch != null ? 1 : 0);
    }

    /** How many forms it goes through (a split counts as one step). */
    public int getStageCount() {
        return stages.size() + (branches.isEmpty() ? 0 : 1);
    }

    public String getName() {
        return getStage().name();
    }

    /** Damage of the current form, raised by X Attack and by weather that suits its type. */
    public int getDamage() {
        return (int) Math.round(getStage().damage() * damageBoost * weatherBoost);
    }

    /** Sets the weather boost for this Pokemon's type (1 = none). The game calls this every frame. */
    public void setWeatherBoost(double boost) {
        this.weatherBoost = Math.max(1, boost);
    }

    public double getWeatherBoost() {
        return weatherBoost;
    }

    /** Sets the item boosts (1 = none). The game calls this every frame. */
    public void setBoosts(double damage, double speed) {
        this.damageBoost = Math.max(1, damage);
        this.speedBoost = Math.max(1, speed);
    }

    public double getDamageBoost() {
        return damageBoost;
    }

    public double getSpeedBoost() {
        return speedBoost;
    }

    /** Adds the price of buying or evolving this Pokemon to what has been paid for it. */
    public void addSpent(int coins) {
        spent += Math.max(0, coins);
    }

    public int getSpent() {
        return spent;
    }

    /** Coins given back when this Pokemon is sold: {@link #SELL_PERCENT}% of what was paid. */
    public int getSellValue() {
        return spent * SELL_PERCENT / 100;
    }

    public double getRange() {
        return getStage().range();
    }

    public TargetMode getTargetMode() {
        return targetMode;
    }

    public void setTargetMode(TargetMode targetMode) {
        this.targetMode = targetMode;
    }

    /** 0 for the first form, 1 after the first evolution, and so on (branch forms count as the last). */
    protected int getStageNumber() {
        return stageIndex;
    }

    /** Only tanks stand on the road and block the balls; everyone else stands on the grass. */
    public boolean blocksRoad() {
        return false;
    }
}
