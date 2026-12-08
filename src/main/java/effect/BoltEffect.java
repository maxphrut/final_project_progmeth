package effect;

import javafx.scene.canvas.GraphicsContext;
import javafx.scene.shape.StrokeLineJoin;

import java.util.Random;

/**
 * A zigzag lightning bolt between two points (Thunder Shock, Thunderbolt, Thunder).
 * The zigzag is fixed per bolt (seeded), and the bolt flickers as it fades.
 */
public class BoltEffect extends AttackEffect {

    private static final int SEGMENTS = 6;

    private final double fromX;
    private final double fromY;
    private final double toX;
    private final double toY;
    private final String color;
    private final long seed;

    public BoltEffect(double fromX, double fromY, double toX, double toY, String color, long seed) {
        super(0.18);
        this.fromX = fromX;
        this.fromY = fromY;
        this.toX = toX;
        this.toY = toY;
        this.color = color;
        this.seed = seed;
    }

    @Override
    public String getSoundKey() {
        return "electric";
    }

    @Override
    protected void draw(GraphicsContext gc) {
        Random r = new Random(seed);
        double len = Math.hypot(toX - fromX, toY - fromY);
        double nx = len == 0 ? 0 : -(toY - fromY) / len;
        double ny = len == 0 ? 0 : (toX - fromX) / len;
        double[] xs = new double[SEGMENTS + 1];
        double[] ys = new double[SEGMENTS + 1];
        for (int i = 0; i <= SEGMENTS; i++) {
            double t = (double) i / SEGMENTS;
            double jitter = (i == 0 || i == SEGMENTS) ? 0 : (r.nextDouble() - 0.5) * 20;
            xs[i] = lerp(fromX, toX, t) + nx * jitter;
            ys[i] = lerp(fromY, toY, t) + ny * jitter;
        }
        double flicker = (int) (getProgress() * 10) % 2 == 0 ? 1 : 0.6;
        gc.setLineJoin(StrokeLineJoin.MITER);
        gc.setStroke(fade(color, 0.5 * flicker));
        gc.setLineWidth(10);
        gc.strokePolyline(xs, ys, xs.length);
        gc.setStroke(fade(color, flicker));
        gc.setLineWidth(4.5);
        gc.strokePolyline(xs, ys, xs.length);
        gc.setStroke(fade("#ffffff", flicker));
        gc.setLineWidth(1.8);
        gc.strokePolyline(xs, ys, xs.length);
    }
}
