package logic.game;

/**
 * Scenery on a map, placed on whole tiles: houses, a Pokemon Center, a Poke Mart, trees, a pond,
 * flowers or tall grass.
 * Big things block the tiles under them so no Pokemon can be placed there; flowers and tall
 * grass are only for looks.
 *
 * @param kind what it is
 * @param col  left tile column
 * @param row  top tile row
 * @param w    width in tiles
 * @param h    height in tiles
 */
public record Decoration(Kind kind, int col, int row, int w, int h) {

    /** The kinds of scenery and whether each one blocks placing a Pokemon. */
    public enum Kind {
        HOUSE_RED(true),
        HOUSE_BLUE(true),
        BIG_BUILDING(true),
        /** Red roof, white walls, sliding glass doors and a "P.C." sign, like in FireRed. */
        POKEMON_CENTER(true),
        /** Blue roof, big shop windows and a "MART" sign. */
        POKE_MART(true),
        TREE(true),
        POND(true),
        /** Sea around an island. */
        WATER(true),
        FLOWERS(false),
        TALL_GRASS(false);

        private final boolean blocking;

        Kind(boolean blocking) {
            this.blocking = blocking;
        }

        public boolean isBlocking() {
            return blocking;
        }
    }

    public boolean isBlocking() {
        return kind.isBlocking();
    }

    /** True if the pixel (x, y) is on one of this decoration's tiles. */
    public boolean contains(double x, double y) {
        return x >= col * GameMap.TILE && x < (col + w) * GameMap.TILE
                && y >= row * GameMap.TILE && y < (row + h) * GameMap.TILE;
    }
}
