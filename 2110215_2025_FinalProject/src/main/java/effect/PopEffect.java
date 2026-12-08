package effect;

import javafx.scene.canvas.GraphicsContext;

/**
 * A ball popping: 8 shards in its colour fly outward and fade, with a white flash in the middle.
 */
public class PopEffect extends AttackEffect {

    public static final int SHARDS = 8;

    private final double x;
    private final double y;
    private final String color;

    public PopEffect(double x, double y, String color) {
        super(0.3);
        this.x = x;
        this.y = y;
        this.color = color;
    }

    @Override
    public String getSoundKey() {
        return "pop";
    }

    @Override
    protected void draw(GraphicsContext gc) {
        double p = getProgress();
        gc.setFill(fade("#ffffff", 0.7));
        double flash = 18 * (1 - p);
        gc.fillOval(x - flash / 2, y - flash / 2, flash, flash);
        double dist = 4 + 26 * p;
        gc.setFill(fade(color, 1));
        for (int k = 0; k < SHARDS; k++) {
            double a = k * Math.PI * 2 / SHARDS;
            double sx = x + Math.cos(a) * dist;
            double sy = y + Math.sin(a) * dist;
            gc.fillOval(sx - 3, sy - 3, 6, 6);
        }
    }
}
