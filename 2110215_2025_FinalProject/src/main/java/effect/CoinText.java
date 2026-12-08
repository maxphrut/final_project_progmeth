package effect;

import javafx.scene.canvas.GraphicsContext;
import javafx.scene.image.Image;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.TextAlignment;
import sharedobject.ResourceLoader;

/**
 * "+N" with a spinning Pikachu Gold coin that floats up from a broken ball, so the player sees
 * the money they earned.
 */
public class CoinText extends AttackEffect {

    /** Size of the coin picture in pixels. */
    public static final double COIN_SIZE = 14;

    private final double x;
    private final double y;
    private final int amount;

    public CoinText(double x, double y, int amount) {
        super(0.8);
        this.x = x;
        this.y = y;
        this.amount = amount;
    }

    /** Current height: rises 26 px over its life. */
    public double getY() {
        return y - 10 - 26 * getProgress();
    }

    public int getAmount() {
        return amount;
    }

    @Override
    protected void draw(GraphicsContext gc) {
        double alpha = getProgress() < 0.6 ? 1 : (1 - getProgress()) / 0.4;
        gc.setGlobalAlpha(alpha);
        Image coin = ResourceLoader.getImage("coin");
        if (coin != null) {
            // Spin: squash the width with a cosine so the coin looks like it turns
            double w = COIN_SIZE * Math.max(0.15, Math.abs(Math.cos(getProgress() * Math.PI * 3)));
            gc.drawImage(coin, x - 8 - w / 2, getY() - COIN_SIZE / 2 - 4, w, COIN_SIZE);
        }
        gc.setFont(Font.font("Consolas", FontWeight.BOLD, 12));
        gc.setTextAlign(TextAlignment.LEFT);
        String text = "+" + amount;
        gc.setFill(fade("#5a3a00", 0.8));
        gc.fillText(text, x + 1, getY() + 1);
        gc.setFill(fade("#ffd740", 1));
        gc.fillText(text, x, getY());
    }
}
