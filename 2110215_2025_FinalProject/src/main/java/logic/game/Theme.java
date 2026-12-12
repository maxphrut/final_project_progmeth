package logic.game;

/**
 * The look of a map (Pallet Meadow is a town, Cinnabar Volcano a volcano). The game rules are the same on both; only the art changes
 * (ground, road, what a "tree" or a "pond" looks like) and what drifts around in the air.
 */
public enum Theme {
    /** Green grass, dirt road, trees, a town. */
    TOWN("Town"),
    /** Ash and basalt, lava pools, burnt trees and floating embers. */
    VOLCANO("Volcano");

    private final String label;

    Theme(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
