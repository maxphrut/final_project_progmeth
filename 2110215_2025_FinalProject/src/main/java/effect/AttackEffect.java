package effect;

import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;

/**
 * A short animation on the map: a slash, a projectile, a bolt, a pop...
 * Every effect shares the timing (update, progress, finished); each subclass only decides
 * how it looks by overriding draw (polymorphism). The game loop calls render on all of them
 * without knowing which kind each one is.
 */
public abstract class AttackEffect {

    private final double duration;
    private double elapsed;
    private boolean soundPlayed;

    protected AttackEffect(double duration) {
        this.duration = duration;
    }

    public void update(double dt) {
        elapsed += dt;
    }

    public boolean isFinished() {
        return elapsed >= duration;
    }

    /** 0.0 when the effect starts, 1.0 when it ends. */
    public double getProgress() {
        return Math.min(1.0, elapsed / duration);
    }

    /** How much this effect shakes the screen right now, in pixels (most effects: 0). */
    public double getShake() {
        return 0;
    }

    /**
     * Name of the sound this effect makes when it appears (a file in /sounds), or null for a
     * silent effect. Each kind of effect picks its own sound (polymorphism).
     */
    public String getSoundKey() {
        return null;
    }

    /** True the first time it is called, false after: the screen plays each effect's sound once. */
    public boolean takeSoundCue() {
        if (soundPlayed) {
            return false;
        }
        soundPlayed = true;
        return true;
    }

    /** Draws the effect without leaking colours, fonts or line widths into the rest of the frame. */
    public final void render(GraphicsContext gc) {
        gc.save();
        draw(gc);
        gc.restore();
    }

    /** Each kind of effect draws itself. */
    protected abstract void draw(GraphicsContext gc);

    /** The colour faded out as the effect ends. */
    protected Color fade(String hex, double strength) {
        return Color.web(hex, Math.max(0, Math.min(1, strength * (1 - getProgress()))));
    }

    /** The colour at a fixed strength (for things that should not fade, like a projectile in flight). */
    protected static Color solid(String hex, double strength) {
        return Color.web(hex, Math.max(0, Math.min(1, strength)));
    }

    /** Linear interpolation helper. */
    protected static double lerp(double a, double b, double t) {
        return a + (b - a) * t;
    }

    /**
     * Draws a FireRed-style text box (dark outline, slate-blue frame, cream inside) at
     * (x, y, w, h), faded by alpha. Used by the move callouts and the boss banner.
     */
    protected void drawTextBox(GraphicsContext gc, double x, double y, double w, double h, double alpha) {
        gc.setFill(Color.web("#384058", alpha));
        gc.fillRoundRect(x, y, w, h, 10, 10);
        gc.setFill(Color.web("#6878a8", alpha));
        gc.fillRoundRect(x + 2, y + 2, w - 4, h - 4, 8, 8);
        gc.setFill(Color.web("#f8f8e8", alpha));
        gc.fillRoundRect(x + 5, y + 5, w - 10, h - 10, 5, 5);
    }
}
