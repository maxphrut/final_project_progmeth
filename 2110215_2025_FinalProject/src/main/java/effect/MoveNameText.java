package effect;

import javafx.scene.canvas.GraphicsContext;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.TextAlignment;

/**
 * The move's name popping up above the Pokemon, e.g. "FLAMETHROWER!", like an arena callout.
 * It pops in slightly bigger, settles, then fades.
 */
public class MoveNameText extends AttackEffect {

    private final double x;
    private final double y;
    private final String text;

    public MoveNameText(double x, double y, String moveName) {
        super(0.9);
        this.x = x;
        this.y = y;
        this.text = moveName.toUpperCase() + "!";
    }

    public String getText() {
        return text;
    }

    /** 1.3 at the start, 1.0 after the first 15% of its life. */
    public double getScale() {
        double p = getProgress();
        return p < 0.15 ? 1.3 - 2 * p : 1.0;
    }

    @Override
    protected void draw(GraphicsContext gc) {
        double fadeOut = getProgress() < 0.7 ? 1 : (1 - getProgress()) / 0.3;
        gc.translate(x, y);
        gc.scale(getScale(), getScale());
        gc.setFont(Font.font("Consolas", FontWeight.BOLD, 13));
        gc.setTextAlign(TextAlignment.CENTER);
        double w = text.length() * 7.5 + 20;
        drawTextBox(gc, -w / 2, -16, w, 24, fadeOut);
        gc.setFill(solid("#d0d0c8", fadeOut));
        gc.fillText(text, 1, 2);
        gc.setFill(solid("#383840", fadeOut));
        gc.fillText(text, 0, 1);
    }
}
