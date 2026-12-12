package logic.pokemon;

import java.util.List;

/**
 * Munchlax line (Normal, defender): a wall on the road with 30, 80 and 200 health. Like every defender it
 * never attacks; it only stops the balls until it faints.
 */
public class Munchlax extends DefensePokemon {

    public Munchlax(double x, double y) {
        super(x, y, List.of(
                new Stage("Munchlax", "Block", 0, 70, 1.0, 0, 0.6),
                new Stage("Snorlax", "Block", 0, 90, 1.0, 150, 2.1),
                new Stage("Gigantamax Snorlax", "Block", 0, 125, 1.0, 400, 35.0)), 30, 80, 200);
    }
}
