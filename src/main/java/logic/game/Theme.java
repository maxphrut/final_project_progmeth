package logic.game;

/**
 * The look of a map. The game rules are the same on every theme; only the art changes
 * (ground, road, what a "tree" or a "pond" looks like) and what drifts around in the air.
 */
public enum Theme {
    /** Green grass, dirt road, trees, a town. */
    TOWN("Town"),
    /** Dark stone floor, plank road, boulders and glowing crystals. */
    CAVE("Mine cave"),
    /** A grassy island ringed by sea, palm trees, wooden bridges where the road leaves. */
    ISLAND("Island"),
    /** Ash and basalt, lava pools, burnt trees and floating embers. */
    VOLCANO("Volcano"),
    /** Snowfield, icy road, snowy pines and frozen ponds. */
    SNOW("Snow");

    private final String label;

    Theme(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
