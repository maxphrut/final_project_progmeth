package logic.game;

import logic.game.Decoration.Kind;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * A level: a field with a road through it, a small town (at least a Pokemon Center and a
 * Poke Mart) and a ring of trees (or sea) around the edge. Each map has a {@link Theme} that only
 * changes how it looks. Balls use the road; Pokemon can only be
 * placed on open grass, not on the road or on houses, trees or water.
 */
public enum GameMap {
    PALLET_MEADOW("Pallet Meadow", Theme.TOWN, new int[][]{
            {-1, 2}, {5, 2}, {5, 9}, {10, 9}, {10, 3}, {15, 3}, {15, 9}, {20, 9}},
            new Decoration(Kind.BIG_BUILDING, 8, 0, 3, 2),
            new Decoration(Kind.HOUSE_RED, 0, 4, 2, 2),
            new Decoration(Kind.HOUSE_BLUE, 1, 8, 2, 2),
            new Decoration(Kind.POKEMON_CENTER, 7, 4, 2, 2),
            new Decoration(Kind.POKE_MART, 17, 4, 2, 2),
            new Decoration(Kind.HOUSE_RED, 12, 10, 2, 2),
            new Decoration(Kind.POND, 12, 5, 2, 3)),
    CINNABAR_VOLCANO("Cinnabar Volcano", Theme.VOLCANO, new int[][]{
            {-1, 5}, {6, 5}, {6, 10}, {13, 10}, {13, 1}, {17, 1}, {17, 7}, {20, 7}},
            new Decoration(Kind.POKEMON_CENTER, 1, 8, 2, 2),
            new Decoration(Kind.POKE_MART, 8, 1, 2, 2),
            new Decoration(Kind.POND, 9, 5, 2, 3),
            new Decoration(Kind.POND, 2, 1, 2, 2));

    /** Big scenery must keep at least this far (from tile centre) from the road's centre line. */
    public static final double SCENERY_CLEARANCE = 1.4;
    /** Flowers and tall grass may come a little closer to the road. */
    public static final double PLANT_CLEARANCE = 0.9;

    public static final double TILE = 48;
    public static final int COLUMNS = 20;
    public static final int ROWS = 12;
    public static final double WIDTH = COLUMNS * TILE;
    public static final double HEIGHT = ROWS * TILE;
    /** Half the road's width plus room for a Pokemon. */
    public static final double ROAD_CLEARANCE = TILE * 0.85;

    private final String displayName;
    private final Theme theme;
    private final Path path;
    private final List<Decoration> decorations;

    GameMap(String displayName, Theme theme, int[][] cells, Decoration... town) {
        this.displayName = displayName;
        this.theme = theme;
        List<Point> pts = new ArrayList<>();
        for (int[] c : cells) {
            pts.add(new Point(c[0] * TILE + TILE / 2, c[1] * TILE + TILE / 2));
        }
        this.path = new Path(pts);
        this.decorations = Collections.unmodifiableList(buildScenery(town));
    }

    /**
     * The hand-placed town, then a border on every free edge tile (trees, or sea on an island),
     * then flowers and tall grass (and palm trees on an island) scattered on free tiles. A fixed seed per map gives the same picture every game.
     */
    private List<Decoration> buildScenery(Decoration[] town) {
        List<Decoration> list = new ArrayList<>(List.of(town));
        boolean[][] used = new boolean[COLUMNS][ROWS];
        for (Decoration d : town) {
            mark(used, d);
        }
        for (int c = 0; c < COLUMNS; c++) {
            for (int r = 0; r < ROWS; r++) {
                boolean edge = c == 0 || r == 0 || c == COLUMNS - 1 || r == ROWS - 1;
                if (edge && !used[c][r] && tileClearance(c, r) >= SCENERY_CLEARANCE) {
                    Kind border = theme == Theme.ISLAND ? Kind.WATER : Kind.TREE;
                    Decoration tree = new Decoration(border, c, r, 1, 1);
                    list.add(tree);
                    mark(used, tree);
                }
            }
        }
        Random random = new Random(31L * ordinal() + 7);
        for (int c = 0; c < COLUMNS; c++) {
            for (int r = 0; r < ROWS; r++) {
                double roll = random.nextDouble();
                if (used[c][r] || tileClearance(c, r) < PLANT_CLEARANCE) {
                    continue;
                }
                if (theme == Theme.ISLAND && roll > 0.93 && tileClearance(c, r) >= SCENERY_CLEARANCE) {
                    Decoration palm = new Decoration(Kind.TREE, c, r, 1, 1);
                    list.add(palm);
                    mark(used, palm);
                } else if (roll < 0.12) {
                    list.add(new Decoration(Kind.FLOWERS, c, r, 1, 1));
                } else if (roll < 0.22) {
                    list.add(new Decoration(Kind.TALL_GRASS, c, r, 1, 1));
                }
            }
        }
        return list;
    }

    private static void mark(boolean[][] used, Decoration d) {
        for (int c = d.col(); c < d.col() + d.w(); c++) {
            for (int r = d.row(); r < d.row() + d.h(); r++) {
                if (c >= 0 && c < COLUMNS && r >= 0 && r < ROWS) {
                    used[c][r] = true;
                }
            }
        }
    }

    /** Distance in tiles from the middle of tile (col, row) to the road's centre line. */
    public double tileClearance(int col, int row) {
        return path.distanceToPath(col * TILE + TILE / 2, row * TILE + TILE / 2) / TILE;
    }

    /** True if (x, y) is open grass: inside the map, away from the road, not on a house, tree or pond. */
    public boolean isGrass(double x, double y) {
        boolean inside = x >= TILE / 2 && x <= WIDTH - TILE / 2 && y >= TILE / 2 && y <= HEIGHT - TILE / 2;
        if (!inside || path.distanceToPath(x, y) < ROAD_CLEARANCE) {
            return false;
        }
        for (Decoration d : decorations) {
            if (d.isBlocking() && d.contains(x, y)) {
                return false;
            }
        }
        return true;
    }

    /** All scenery on this map, town first, then trees, flowers and tall grass. */
    public List<Decoration> getDecorations() {
        return decorations;
    }

    /** What the map looks like: town, cave, island, volcano or snow. */
    public Theme getTheme() {
        return theme;
    }

    public String getDisplayName() {
        return displayName;
    }

    public Path getPath() {
        return path;
    }
}
