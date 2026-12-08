package effect;

import javafx.scene.canvas.GraphicsContext;
import javafx.scene.shape.StrokeLineCap;

/**
 * Claw marks on the target: parallel diagonal slashes that grow in and fade out
 * (Scratch, Slash, Lick, Dragon Claw). A glowing slash gets a wide soft stroke behind it.
 */
public class SlashEffect extends AttackEffect {

    private final double x;
    private final double y;
    private final String color;
    private final int lines;
    private final double size;
    private final boolean glow;

    public SlashEffect(double x, double y, String color, int lines, double size, boolean glow) {
        super(0.25);
        this.x = x;
        this.y = y;
        this.color = color;
        this.lines = lines;
        this.size = size;
        this.glow = glow;
    }

    @Override
    public String getSoundKey() {
        return "slash";
    }

    @Override
    protected void draw(GraphicsContext gc) {
        double grow = Math.min(1, getProgress() * 3);
        double half = size / 2;
        gc.setLineCap(StrokeLineCap.ROUND);
        for (int i = 0; i < lines; i++) {
            double shift = (i - (lines - 1) / 2.0) * size * 0.32;
            double sx = x - half + shift;
            double sy = y - half - shift;
            double ex = sx + size * grow;
            double ey = sy + size * grow;
            if (glow) {
                gc.setStroke(fade(color, 0.35));
                gc.setLineWidth(size * 0.35);
                gc.strokeLine(sx, sy, ex, ey);
            }
            gc.setStroke(fade(color, 1));
            gc.setLineWidth(size * 0.12);
            gc.strokeLine(sx, sy, ex, ey);
        }
    }

    public int getLines() {
        return lines;
    }

    public boolean isGlowing() {
        return glow;
    }
}
