package effect;

import javafx.scene.canvas.GraphicsContext;

/**
 * An expanding ring: a splash around a target, a Force Palm hit, or a Body Slam shockwave.
 * A shockwave can also shake the screen while it is strong.
 */
public class WaveEffect extends AttackEffect {

    private final double x;
    private final double y;
    private final String color;
    private final double maxRadius;
    private final double shake;

    public WaveEffect(double x, double y, String color, double maxRadius, double shake) {
        super(0.35);
        this.x = x;
        this.y = y;
        this.color = color;
        this.maxRadius = maxRadius;
        this.shake = shake;
    }

    /** Current radius: grows from 0 to maxRadius. */
    public double getRadius() {
        return maxRadius * getProgress();
    }

    @Override
    public double getShake() {
        return shake * (1 - getProgress());
    }

    /** A big boom for waves that shake the screen, a softer splash for the rest. */
    @Override
    public String getSoundKey() {
        return shake >= 3 ? "boom" : "wave";
    }

    @Override
    protected void draw(GraphicsContext gc) {
        double r = getRadius();
        gc.setFill(fade(color, 0.18));
        gc.fillOval(x - r, y - r, r * 2, r * 2);
        gc.setStroke(fade(color, 1));
        gc.setLineWidth(2 + 5 * (1 - getProgress()));
        gc.strokeOval(x - r, y - r, r * 2, r * 2);
    }
}
