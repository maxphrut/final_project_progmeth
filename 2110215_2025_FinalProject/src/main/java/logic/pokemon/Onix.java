package logic.pokemon;

import java.util.List;

/**
 * Onix line (Rock, later Steel, defender): the sturdiest wall from the start, 50, 110 and 180 health.
 * Like every defender it never attacks; it only stops the balls until it faints.
 */
public class Onix extends DefensePokemon {

    public Onix(double x, double y) {
        super(x, y, List.of(
                new Stage("Onix", "Iron Defense", 0, 85, 1.0, 0, 8.8),
                new Stage("Steelix", "Iron Defense", 0, 90, 1.0, 160, 9.2),
                new Stage("Mega Steelix", "Iron Defense", 0, 100, 1.0, 320, 10.5)), 50, 110, 180);
    }
}
