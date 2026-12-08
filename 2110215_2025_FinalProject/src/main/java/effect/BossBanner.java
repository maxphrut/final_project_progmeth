package effect;

import javafx.scene.canvas.GraphicsContext;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.TextAlignment;
import logic.game.GameMap;

/**
 * "WAVE 10 BOSS - LUGIA" sliding across the middle of the map when a legendary arrives,
 * with a short screen shake.
 */
public class BossBanner extends AttackEffect {

    private final String text;

    public BossBanner(int wave, String bossName) {
        this(wave, bossName, false);
    }

    /** A titan's banner says TITAN instead of BOSS. */
    public BossBanner(int wave, String bossName, boolean titan) {
        super(2.2);
        this.text = "WAVE " + wave + (titan ? " TITAN - " : " BOSS - ") + bossName.toUpperCase();
    }

    public String getText() {
        return text;
    }

    @Override
    public double getShake() {
        return getProgress() < 0.25 ? 6 * (1 - getProgress() / 0.25) : 0;
    }

    @Override
    public String getSoundKey() {
        return "boss";
    }

    @Override
    protected void draw(GraphicsContext gc) {
        double p = getProgress();
        // Slides in fast, waits in the middle, slides out.
        double slide = p < 0.15 ? 1 - p / 0.15 : p > 0.85 ? -(p - 0.85) / 0.15 : 0;
        double cx = GameMap.WIDTH / 2 + slide * GameMap.WIDTH;
        double cy = GameMap.HEIGHT / 2;
        // A FireRed dialogue box sliding across, with a red bar and a blinking down arrow.
        double w = GameMap.WIDTH * 0.8;
        drawTextBox(gc, cx - w / 2, cy - 36, w, 72, 1);
        gc.setFill(solid("#e53935", 1));
        gc.fillRect(cx - w / 2 + 10, cy - 28, 6, 56);
        gc.setFont(Font.font("Consolas", FontWeight.BOLD, 30));
        gc.setTextAlign(TextAlignment.CENTER);
        gc.setFill(solid("#d0d0c8", 1));
        gc.fillText(text, cx + 2, cy + 13);
        gc.setFill(solid("#383840", 1));
        gc.fillText(text, cx, cy + 11);
        if ((int) (p * 12) % 2 == 0) {
            gc.setFill(solid("#e53935", 1));
            double ax = cx + w / 2 - 22;
            gc.fillPolygon(new double[] {ax, ax + 10, ax + 5}, new double[] {cy + 16, cy + 16, cy + 23}, 3);
        }
    }
}
