package effect;

import javafx.scene.canvas.GraphicsContext;
import javafx.scene.shape.StrokeLineCap;

/**
 * A straight stream that shoots out to the target (Water Gun, Hydro Pump, Solar Beam):
 * it grows quickly, then thins out and fades.
 */
public class BeamEffect extends AttackEffect {

    private final double fromX;
    private final double fromY;
    private final double toX;
    private final double toY;
    private final String color;
    private final double width;

    public BeamEffect(double fromX, double fromY, double toX, double toY, String color, double width) {
        super(0.25);
        this.fromX = fromX;
        this.fromY = fromY;
        this.toX = toX;
        this.toY = toY;
        this.color = color;
        this.width = width;
    }

    @Override
    public String getSoundKey() {
        return "beam";
    }

    @Override
    protected void draw(GraphicsContext gc) {
        double reach = Math.min(1, getProgress() * 4);
        double ex = lerp(fromX, toX, reach);
        double ey = lerp(fromY, toY, reach);
        double w = width * (1 - getProgress() * 0.5);
        gc.setLineCap(StrokeLineCap.ROUND);
        gc.setStroke(fade(color, 0.35));
        gc.setLineWidth(w * 2);
        gc.strokeLine(fromX, fromY, ex, ey);
        gc.setStroke(fade(color, 1));
        gc.setLineWidth(w);
        gc.strokeLine(fromX, fromY, ex, ey);
        gc.setStroke(fade("#ffffff", 0.8));
        gc.setLineWidth(w * 0.3);
        gc.strokeLine(fromX, fromY, ex, ey);
    }

    public double getWidth() {
        return width;
    }
}
