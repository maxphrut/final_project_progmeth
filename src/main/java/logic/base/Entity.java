package logic.base;

/**
 * Anything that lives on the map: a Pokemon or a ball.
 * Holds what both share (position, update every frame, removed or not), so the game loop
 * can update one list of Entity without knowing the exact type (polymorphism).
 */
public abstract class Entity {

    protected double x;
    protected double y;
    private boolean destroyed;

    protected Entity(double x, double y) {
        this.x = x;
        this.y = y;
    }

    /** Called once per frame. dt = seconds since the last frame. */
    public abstract void update(double dt);

    public double distanceTo(Entity other) {
        return Math.hypot(x - other.x, y - other.y);
    }

    public double distanceTo(double px, double py) {
        return Math.hypot(x - px, y - py);
    }

    public void destroy() {
        destroyed = true;
    }

    public boolean isDestroyed() {
        return destroyed;
    }

    public double getX() {
        return x;
    }

    public double getY() {
        return y;
    }
}
