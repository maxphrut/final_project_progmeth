package effect;

import javafx.scene.canvas.GraphicsContext;

import java.util.Random;

/**
 * Flamethrower: a cone of fire particles from the Pokemon to the target,
 * yellow near the mouth, orange and red further out.
 */
public class FlameEffect extends AttackEffect {

    private static final int PARTICLES = 14;
    private static final String[] COLORS = {"#fff176", "#ffb300", "#ff7043", "#e53935"};

    private final double fromX;
    private final double fromY;
    private final double toX;
    private final double toY;
    private final long seed;

    public FlameEffect(double fromX, double fromY, double toX, double toY, long seed) {
        super(0.3);
        this.fromX = fromX;
        this.fromY = fromY;
        this.toX = toX;
        this.toY = toY;
        this.seed = seed;
    }

    @Override
    public String getSoundKey() {
        return "fire";
    }

    @Override
    protected void draw(GraphicsContext gc) {
        Random r = new Random(seed);
        double len = Math.hypot(toX - fromX, toY - fromY);
        double nx = len == 0 ? 0 : -(toY - fromY) / len;
        double ny = len == 0 ? 0 : (toX - fromX) / len;
        double reach = Math.min(1, getProgress() * 2.5);
        for (int i = 0; i < PARTICLES; i++) {
            double f = (double) i / PARTICLES * reach;
            double spread = (r.nextDouble() - 0.5) * 18 * f;
            double px = lerp(fromX, toX, f) + nx * spread;
            double py = lerp(fromY, toY, f) + ny * spread;
            double s = 6 + f * 12;
            gc.setFill(fade(COLORS[Math.min(COLORS.length - 1, (int) (f * COLORS.length))], 0.85));
            gc.fillOval(px - s / 2, py - s / 2, s, s);
        }
    }
}
