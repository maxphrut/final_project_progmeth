package effect;

import javafx.scene.canvas.GraphicsContext;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.TextAlignment;

/**
 * A damage number that floats up from a ball and fades.
 */
public class DamageText extends AttackEffect {

    private final double x;
    private final double y;
    private final int amount;

    public DamageText(double x, double y, int amount) {
        super(0.6);
        this.x = x;
        this.y = y;
        this.amount = amount;
    }

    /** Current height: rises 22 px over its life. */
    public double getY() {
        return y - 22 * getProgress();
    }

    public int getAmount() {
        return amount;
    }

    @Override
    protected void draw(GraphicsContext gc) {
        gc.setFont(Font.font("Arial", FontWeight.BOLD, 14));
        gc.setTextAlign(TextAlignment.CENTER);
        gc.setFill(fade("#000000", 0.6));
        gc.fillText(String.valueOf(amount), x + 1, getY() + 1);
        gc.setFill(fade("#ffffff", 1));
        gc.fillText(String.valueOf(amount), x, getY());
    }
}
