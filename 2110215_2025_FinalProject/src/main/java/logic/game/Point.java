package logic.game;

/** A position on the map in pixels. Kept free of JavaFX so the logic can be unit tested. */
public record Point(double x, double y) {
}
