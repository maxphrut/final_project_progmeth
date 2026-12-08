package effect;

import javafx.scene.canvas.GraphicsContext;

/**
 * Evolution: a white flash over the Pokemon and gold rings rising out of it.
 */
public class EvolveEffect extends AttackEffect {

    private final double x;
    private final double y;

    public EvolveEffect(double x, double y) {
        super(0.8);
        this.x = x;
        this.y = y;
    }

    @Override
    public String getSoundKey() {
        return "evolve";
    }

    @Override
    protected void draw(GraphicsContext gc) {
        double p = getProgress();
        gc.setFill(fade("#ffffff", 0.7));
        gc.fillOval(x - 30, y - 30, 60, 60);
        gc.setLineWidth(3);
        for (int i = 0; i < 3; i++) {
            double t = Math.max(0, p - i * 0.15);
            double r = 15 + 45 * t;
            gc.setStroke(fade(i % 2 == 0 ? "#ffcb05" : "#ffffff", 1));
            gc.strokeOval(x - r, y - r - 20 * t, r * 2, r * 2);
        }
    }
}
