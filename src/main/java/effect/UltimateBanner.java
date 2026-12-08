package effect;

import javafx.scene.canvas.GraphicsContext;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.TextAlignment;
import logic.game.GameMap;

/** "ARTICUNO used SHEER COLD!" in a FireRed text box across the top of the map. */
public class UltimateBanner extends AttackEffect {

    private final String text;
    private final String color;

    public UltimateBanner(String bird, String move, String color) {
        super(1.8);
        this.text = bird.toUpperCase() + " used " + move.toUpperCase() + "!";
        this.color = color;
    }

    public String getText() {
        return text;
    }

    @Override
    public String getSoundKey() {
        return "boss";
    }

    @Override
    protected void draw(GraphicsContext gc) {
        double p = getProgress();
        double drop = p < 0.12 ? 1 - p / 0.12 : p > 0.85 ? (p - 0.85) / 0.15 : 0;
        double w = GameMap.WIDTH * 0.7;
        double x = (GameMap.WIDTH - w) / 2;
        double y = 24 - drop * 90;
        drawTextBox(gc, x, y, w, 56, 1);
        gc.setFill(solid(color, 1));
        gc.fillRect(x + 10, y + 8, 6, 40);
        gc.setFont(Font.font("Consolas", FontWeight.BOLD, 24));
        gc.setTextAlign(TextAlignment.CENTER);
        gc.setFill(solid("#d0d0c8", 1));
        gc.fillText(text, GameMap.WIDTH / 2 + 2, y + 37);
        gc.setFill(solid("#383840", 1));
        gc.fillText(text, GameMap.WIDTH / 2, y + 35);
    }
}
