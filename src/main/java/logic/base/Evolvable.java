package logic.base;

import java.util.List;

/**
 * Something the player can pay to evolve into a stronger form. Most evolve one way; some lines
 * split (Charizard into Mega X or Mega Y, Greninja into Ash or Mega), so the options are a list.
 * The HUD's Evolve buttons work with any Evolvable without knowing what it is.
 */
public interface Evolvable {

    boolean canEvolve();

    /** Names of the forms it can evolve into next (empty at the final form). */
    List<String> getEvolveOptionNames();

    /** Price of the first option (only meaningful when canEvolve() is true). */
    int getEvolveCost();

    /** Price of option number option. */
    int getEvolveCost(int option);

    /** Evolves into the first option. */
    void evolve();

    /** Evolves into option number option (ignored if there is no such option). */
    void evolve(int option);
}
