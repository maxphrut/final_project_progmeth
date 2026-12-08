package effect;

import javafx.scene.canvas.GraphicsContext;

/** Zapdos's Thunder on one enemy: a jagged bolt from the sky with a bright flash where it lands. */
public class LightningStrike extends AttackEffect {

    private final double x;
    private final double y;
    private final double[] zigzag = new double[8];

    public LightningStrike(double x, double y) {
        super(0.5);
        this.x = x;
        this.y = y;
        for (int i = 0; i < zigzag.length; i++) {
            zigzag[i] = ((x * 31 + y * 17 + i * 97) % 28) - 14; // fixed per spot, no flicker
        }
    }

    @Override
    public double getShake() {
        return getProgress() < 0.2 ? 5 : 0;
    }

    @Override
    public String getSoundKey() {
        return "electric";
    }

    @Override
    protected void draw(GraphicsContext gc) {
        int n = zigzag.length;
        double[] px = new double[n + 1];
        double[] py = new double[n + 1];
        for (int i = 0; i <= n; i++) {
            py[i] = y - (y + 20) * (1 - i / (double) n);
            px[i] = i == n ? x : x + zigzag[i];
        }
        gc.setStroke(fade("#fff59d", 0.6));
        gc.setLineWidth(10);
        gc.strokePolyline(px, py, n + 1);
        gc.setStroke(fade("#ffffff", 1));
        gc.setLineWidth(3);
        gc.strokePolyline(px, py, n + 1);
        double r = 14 + 20 * getProgress();
        gc.setFill(fade("#ffeb3b", 0.7));
        gc.fillOval(x - r, y - r, 2 * r, 2 * r);
    }
}
