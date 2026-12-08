package effect;

import javafx.scene.canvas.GraphicsContext;
import logic.game.GameMap;

/** Articuno's Sheer Cold: an icy flash over the whole map and a storm of snow blowing sideways. */
public class BlizzardEffect extends AttackEffect {

    private static final int FLAKES = 90;

    public BlizzardEffect() {
        super(1.6);
    }

    @Override
    public double getShake() {
        return getProgress() < 0.3 ? 4 : 0;
    }

    @Override
    public String getSoundKey() {
        return "wave";
    }

    @Override
    protected void draw(GraphicsContext gc) {
        double p = getProgress();
        gc.setFill(fade("#b3e5fc", 0.45));
        gc.fillRect(0, 0, GameMap.WIDTH, GameMap.HEIGHT);
        for (int i = 0; i < FLAKES; i++) {
            double x = (i * 53 + p * 900 * (1 + i % 3 * 0.4)) % (GameMap.WIDTH + 40) - 20;
            double y = (i * 37 + p * 160) % GameMap.HEIGHT;
            double size = 3 + i % 3 * 2;
            gc.setFill(fade("#ffffff", 0.95));
            gc.fillRect(x, y, size, size);
            gc.setFill(fade("#ffffff", 0.4));
            gc.fillRect(x - size * 3, y + size / 3, size * 3, 1.5);
        }
    }
}
