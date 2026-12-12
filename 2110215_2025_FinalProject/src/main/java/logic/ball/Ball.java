package logic.ball;

import logic.base.Enemy;
import logic.game.Path;

import java.util.ArrayList;
import java.util.List;

/**
 * A Poke Ball floating along the road. When it breaks, {@link #breakOpen()} gives the balls
 * that were stacked inside it, and an escaped ball costs a life per hit point left in it and
 * in everything inside it.
 */
public class Ball extends Enemy {

    /** Gap in pixels between balls that come out of the same broken ball. */
    public static final double CHILD_GAP = 14;

    private final BallType type;

    /** A new ball at the start of the road. */
    public Ball(BallType type, Path path) {
        this(type, path, 0);
    }

    /** A ball that is already startDistance pixels along the road (used for balls inside balls). */
    public Ball(BallType type, Path path, double startDistance) {
        super(path, type.getHp(), startDistance);
        this.type = type;
    }

    @Override
    public double getSpeed() {
        return type.getSpeed();
    }

    @Override
    public int getCoin() {
        return type.getCoin();
    }

    @Override
    public String getEffectColor() {
        return type.getColor();
    }

    /** What is left of this ball plus everything inside it. */
    @Override
    public int getEscapeCost() {
        return getRemainingTotalHp();
    }

    /**
     * The balls that come out when this one breaks: its child kind, childCount times,
     * lined up slightly behind it on the road. Empty for a Poke Ball.
     */
    @Override
    public List<Enemy> breakOpen() {
        List<Enemy> inside = new ArrayList<>();
        for (int i = 0; i < type.getChildCount(); i++) {
            inside.add(new Ball(type.getChild(), getPath(), getDistanceTravelled() - i * CHILD_GAP));
        }
        return inside;
    }

    /** Hit points left in this ball plus every ball stacked inside it. */
    public int getRemainingTotalHp() {
        return type.getTotalHp() - (type.getHp() - getHp());
    }

    /** Stronger balls push harder against a defender: about the square root of their health. */
    @Override
    public double getContactDps() {
        return Math.max(1, Math.round(Math.sqrt(type.getHp())));
    }

    public BallType getType() {
        return type;
    }
}
