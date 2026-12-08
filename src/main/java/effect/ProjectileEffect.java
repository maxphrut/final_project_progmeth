package effect;

import javafx.scene.canvas.GraphicsContext;

/**
 * Something thrown at a ball (stays solid in flight instead of fading): a glowing orb (Shadow Ball, Aura Sphere, Bubble),
 * a spinning Water Shuriken, or a Razor Leaf. It flies from the Pokemon to the target
 * with a short fading trail.
 */
public class ProjectileEffect extends AttackEffect {

    /** What the projectile looks like. */
    public enum Style { ORB, SHURIKEN, LEAF }

    private static final int TRAIL = 4;

    private final double fromX;
    private final double fromY;
    private final double toX;
    private final double toY;
    private final String color;
    private final double size;
    private final Style style;

    public ProjectileEffect(double fromX, double fromY, double toX, double toY,
                            String color, double size, Style style) {
        super(0.25);
        this.fromX = fromX;
        this.fromY = fromY;
        this.toX = toX;
        this.toY = toY;
        this.color = color;
        this.size = size;
        this.style = style;
    }

    /** Where the projectile is now. */
    public double getX() {
        return lerp(fromX, toX, getProgress());
    }

    public double getY() {
        return lerp(fromY, toY, getProgress());
    }

    /** A whoosh for shuriken, rustling for leaves, a soft hum for orbs. */
    @Override
    public String getSoundKey() {
        return switch (style) {
            case SHURIKEN -> "shuriken";
            case LEAF -> "leaf";
            default -> "orb";
        };
    }

    @Override
    protected void draw(GraphicsContext gc) {
        double p = getProgress();
        for (int i = TRAIL; i >= 0; i--) {
            double t = Math.max(0, p - i * 0.06);
            double px = lerp(fromX, toX, t);
            double py = lerp(fromY, toY, t);
            double s = size * (1 - i * 0.15);
            double alpha = i == 0 ? 1 : 0.35 / i;
            drawShape(gc, px, py, s, alpha, p);
        }
    }

    private void drawShape(GraphicsContext gc, double px, double py, double s, double alpha, double p) {
        switch (style) {
            case SHURIKEN:
                drawStar(gc, px, py, s, p * 25, alpha);
                break;
            case LEAF:
                gc.translate(px, py);
                gc.rotate(Math.toDegrees(p * 18));
                gc.setFill(solid(color, alpha));
                gc.fillOval(-s / 2, -s / 4, s, s / 2);
                gc.rotate(-Math.toDegrees(p * 18));
                gc.translate(-px, -py);
                break;
            default:
                gc.setFill(solid(color, alpha * 0.35));
                gc.fillOval(px - s, py - s, s * 2, s * 2);
                gc.setFill(solid(color, alpha));
                gc.fillOval(px - s / 2, py - s / 2, s, s);
                gc.setFill(solid("#ffffff", alpha * 0.8));
                gc.fillOval(px - s / 5, py - s / 5, s / 2.5, s / 2.5);
        }
    }

    /** A 4-point throwing star, rotated by angle (radians). */
    private void drawStar(GraphicsContext gc, double cx, double cy, double s, double angle, double alpha) {
        double[] xs = new double[8];
        double[] ys = new double[8];
        for (int k = 0; k < 8; k++) {
            double r = k % 2 == 0 ? s : s * 0.3;
            double a = angle + k * Math.PI / 4;
            xs[k] = cx + Math.cos(a) * r;
            ys[k] = cy + Math.sin(a) * r;
        }
        gc.setFill(solid(color, alpha));
        gc.fillPolygon(xs, ys, 8);
        gc.setFill(solid("#ffffff", alpha * 0.7));
        gc.fillOval(cx - s * 0.15, cy - s * 0.15, s * 0.3, s * 0.3);
    }

    public double getSize() {
        return size;
    }

    public Style getStyle() {
        return style;
    }
}
