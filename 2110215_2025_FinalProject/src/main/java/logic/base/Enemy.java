package logic.base;

import logic.game.Path;
import logic.game.Point;

import java.util.List;

/**
 * Anything that travels along the road and can be attacked: Poke Balls and legendary bosses.
 * Moving along the path, health, the hit flash and escaping are shared here; each kind says
 * how fast it is, what it pays and what happens when it breaks (inheritance + polymorphism).
 */
public abstract class Enemy extends Entity implements Damageable {

    /** Seconds an enemy flashes white after being hit. */
    public static final double HIT_FLASH = 0.1;

    private final Path path;
    private final int maxHp;
    private int hp;
    private int nextWaypoint = 1;
    private double distanceTravelled;
    private boolean reachedEnd;
    private double flashTimer;
    /** Speed multiplier while slowed (Articuno's ultimate), and seconds left. */
    private double slowFactor = 1;
    /** Speed multiplier from the weather (snow slows everyone a little). */
    private double weatherSpeed = 1;
    private double slowTimer;
    /** Seconds left asleep (Butterfree's Sleep Powder): an enemy that is asleep does not move. */
    private double sleepTimer;
    /** Set by the game each frame while a tank stands right in front of this enemy. */
    private boolean blocked;

    /** An enemy with maxHp health, already startDistance pixels along the road. */
    protected Enemy(Path path, int maxHp, double startDistance) {
        super(path.getStart().x(), path.getStart().y());
        this.path = path;
        this.maxHp = maxHp;
        this.hp = maxHp;
        moveAlong(Math.max(0, startDistance));
    }

    /** Pixels per second. */
    public abstract double getSpeed();

    /** Coins for breaking or defeating it. */
    public abstract int getCoin();

    /** Colour of the burst shown when it breaks. */
    public abstract String getEffectColor();

    /** Lives lost if it escapes at the end of the road. */
    public abstract int getEscapeCost();

    /** What comes out when it breaks (balls inside a ball). Nothing by default. */
    public List<Enemy> breakOpen() {
        return List.of();
    }

    @Override
    public void update(double dt) {
        if (flashTimer > 0) {
            flashTimer = Math.max(0, flashTimer - dt);
        }
        if (slowTimer > 0) {
            slowTimer = Math.max(0, slowTimer - dt);
        }
        if (sleepTimer > 0) {
            sleepTimer = Math.max(0, sleepTimer - dt);
            return; // fast asleep: stays where it is
        }
        if (isDestroyed() || blocked) {
            return; // pushing against a tank: it cannot move on until the tank faints
        }
        moveAlong(getSpeed() * (isSlowed() ? slowFactor : 1) * weatherSpeed * dt);
    }

    private void moveAlong(double step) {
        while (step > 0 && nextWaypoint < path.size()) {
            Point target = path.get(nextWaypoint);
            double dx = target.x() - x;
            double dy = target.y() - y;
            double dist = Math.hypot(dx, dy);
            if (dist <= step) {
                x = target.x();
                y = target.y();
                step -= dist;
                distanceTravelled += dist;
                nextWaypoint++;
            } else {
                x += dx / dist * step;
                y += dy / dist * step;
                distanceTravelled += step;
                step = 0;
            }
        }
        if (nextWaypoint >= path.size()) {
            reachedEnd = true;
            destroy();
        }
    }

    @Override
    public void takeDamage(int amount) {
        if (isDead() || amount <= 0) {
            return;
        }
        hp = Math.max(0, hp - amount);
        flashTimer = HIT_FLASH;
        if (hp == 0) {
            destroy();
        }
    }

    @Override
    public boolean isDead() {
        return hp <= 0;
    }

    /** True if it is heading left on the road right now (bosses face where they walk). */
    public boolean isMovingLeft() {
        return nextWaypoint < path.size() && path.get(nextWaypoint).x() < x - 0.5;
    }

    /** The road it walks on (balls that come out of a ball use the same road). */
    protected Path getPath() {
        return path;
    }

    /** How far along the road it is; used by the First and Last target modes. */
    public double getDistanceTravelled() {
        return distanceTravelled;
    }

    /** True for a moment after a hit, so the screen can flash it white. */
    public boolean isFlashing() {
        return flashTimer > 0;
    }

    /** Moves at factor (e.g. 0.5 = half speed) for the next seconds seconds. */
    /** Sets the weather speed multiplier (1 = normal). The game calls this every frame. */
    public void setWeatherSpeed(double factor) {
        weatherSpeed = Math.max(0.05, Math.min(1, factor));
    }

    public double getWeatherSpeed() {
        return weatherSpeed;
    }

    public void applySlow(double factor, double seconds) {
        slowFactor = Math.max(0.05, Math.min(1, factor));
        slowTimer = Math.max(slowTimer, seconds);
    }

    /**
     * Puts the enemy to sleep: it stops moving for seconds seconds. Bosses are too strong to
     * sleep for long, so they only nod off for a third of the time.
     */
    public void sleep(double seconds) {
        double t = isBoss() ? seconds / 3 : seconds;
        sleepTimer = Math.max(sleepTimer, t);
    }

    /** The game sets this every frame: true while a standing tank blocks the way. */
    public void setBlocked(boolean blocked) {
        this.blocked = blocked;
    }

    public boolean isBlocked() {
        return blocked;
    }

    /**
     * Damage per second this enemy does to a tank it pushes against. Balls and bosses override it
     * (polymorphism): stronger balls and later bosses push harder.
     */
    public double getContactDps() {
        return 1;
    }

    /** True while asleep (drawn with "Zzz"). */
    public boolean isAsleep() {
        return sleepTimer > 0;
    }

    /** Bosses override this; sleep and other effects are weaker on them. */
    public boolean isBoss() {
        return false;
    }

    /** True while frozen slow (drawn with an icy tint). */
    public boolean isSlowed() {
        return slowTimer > 0;
    }

    public boolean hasReachedEnd() {
        return reachedEnd;
    }

    public int getHp() {
        return hp;
    }

    public int getMaxHp() {
        return maxHp;
    }
}
