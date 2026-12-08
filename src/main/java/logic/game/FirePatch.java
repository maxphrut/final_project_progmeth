package logic.game;

import logic.base.Enemy;
import logic.boss.Boss;

import java.util.List;

/** A fire on the road from Moltres's ultimate: it burns every enemy standing in it a few times a second. */
public class FirePatch {

    /** Enemies closer than this (pixels) to the middle of the fire get burned. */
    public static final double RADIUS = 26;
    /** Seconds between two burns. */
    public static final double TICK = 0.4;
    /** Bosses lose this share of their full health per burn. */
    public static final double BOSS_SHARE = 0.01;

    private final double x;
    private final double y;
    private final double duration;
    private final int damage;
    private double timeLeft;
    private double tickTimer;

    public FirePatch(double x, double y, double duration, int damage) {
        this.x = x;
        this.y = y;
        this.duration = duration;
        this.timeLeft = duration;
        this.damage = damage;
    }

    /** Burns down; every {@link #TICK} seconds it hurts each enemy inside it. Returns the damage dealt. */
    public int update(double dt, List<Enemy> enemies) {
        timeLeft -= dt;
        tickTimer -= dt;
        if (tickTimer > 0 || isOut()) {
            return 0;
        }
        tickTimer = TICK;
        int dealt = 0;
        for (Enemy e : enemies) {
            if (!e.isDestroyed() && Math.hypot(e.getX() - x, e.getY() - y) <= RADIUS) {
                int d = e instanceof Boss ? Math.max(1, (int) Math.round(e.getMaxHp() * BOSS_SHARE)) : damage;
                e.takeDamage(d);
                dealt += d;
            }
        }
        return dealt;
    }

    public boolean isOut() {
        return timeLeft <= 0;
    }

    public double getX() {
        return x;
    }

    public double getY() {
        return y;
    }

    /** 1 when just lit, 0 when out (the flames shrink as it burns down). */
    public double getStrength() {
        return Math.max(0, timeLeft / duration);
    }
}
