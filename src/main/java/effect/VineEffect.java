package effect;

import javafx.scene.canvas.GraphicsContext;
import javafx.scene.shape.StrokeLineCap;

/**
 * Vine Whip / Frenzy Plant: a curved vine that whips out to the target and back.
 */
public class VineEffect extends AttackEffect {

    private final double fromX;
    private final double fromY;
    private final double toX;
    private final double toY;
    private final String color;
    private final double width;

    public VineEffect(double fromX, double fromY, double toX, double toY, String color, double width) {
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
        return "leaf";
    }

    @Override
    protected void draw(GraphicsContext gc) {
        double reach = Math.sin(getProgress() * Math.PI);
        double ex = lerp(fromX, toX, reach);
        double ey = lerp(fromY, toY, reach);
        double len = Math.hypot(toX - fromX, toY - fromY);
        double bend = 0.35 * len * (1 - getProgress());
        double nx = len == 0 ? 0 : -(toY - fromY) / len;
        double ny = len == 0 ? 0 : (toX - fromX) / len;
        double cx = (fromX + ex) / 2 + nx * bend;
        double cy = (fromY + ey) / 2 + ny * bend;
        gc.setLineCap(StrokeLineCap.ROUND);
        gc.setStroke(fade(color, 1));
        gc.setLineWidth(width);
        gc.beginPath();
        gc.moveTo(fromX, fromY);
        gc.quadraticCurveTo(cx, cy, ex, ey);
        gc.stroke();
        gc.setFill(fade("#a5d6a7", 1));
        gc.fillOval(ex - width, ey - width, width * 2, width * 2);
    }
}
