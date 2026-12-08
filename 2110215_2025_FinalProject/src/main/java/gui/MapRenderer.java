package gui;

import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.image.Image;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.TextAlignment;
import logic.game.Decoration;
import logic.game.GameMap;
import logic.game.Path;
import logic.game.Point;
import logic.game.Theme;

import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

/**
 * Paints a map's background once and keeps it as one Image, so each frame only copies it.
 * <p>
 * The town art comes from the free "Tiny Town" tileset by Kenney (CC0, see resources/tiles/LICENSE.txt):
 * 16 x 16 pixel tiles drawn three times bigger, one per 48 px map tile. Grass, the dirt road
 * (with grass edges worked out from its neighbours), trees and the roof and wall pieces of every
 * building are tiles; the Poke Ball on the Center, the shop signs and the pond are drawn on top
 * with shapes. The other {@link Theme}s (cave, volcano, snow, island) are painted in the same
 * 3-pixel "big pixel" style so everything matches. Tall grass is drawn every frame by
 * {@link MapAmbience} so it can sway.
 */
public final class MapRenderer {

    private static final double T = GameMap.TILE;
    /** Size of one tile in the tileset image. */
    private static final int SRC = 16;
    private static final int SHEET_COLUMNS = 12;
    private static final Color OUTLINE = Color.web("#3e2731");

    // Tile numbers in tiny_town.png (row by row, 12 per row)
    private static final int GRASS = 0;
    private static final int GRASS_TUFTS = 1;
    private static final int GRASS_FLOWERS = 2;
    /** Trees that stand out from the grass (the plain green pines blend into it). */
    private static final int[] TREES = {16, 15, 5, 16, 27, 3, 16};
    private static final int MUSHROOMS = 29;
    /** The dirt square with grass edges: [row][column] = top-left ... bottom-right. */
    private static final int[][] DIRT = {{12, 13, 14}, {24, 25, 26}, {36, 37, 38}};
    private static final int[] BLUE_ROOF_TOP = {48, 49, 50};
    private static final int[] BLUE_ROOF_LOW = {60, 61, 62};
    private static final int[] RED_ROOF_TOP = {52, 53, 54};
    private static final int[] RED_ROOF_LOW = {64, 65, 66};
    private static final int WOOD_WINDOW = 84;
    private static final int WOOD_DOOR = 85;
    private static final int STONE_WINDOW = 88;
    private static final int STONE_DOOR = 89;
    private static final int STONE_DOOR_OPEN = 78;
    private static final int STONE_DOUBLE_DOOR = 90;

    /** One pixel of the 16 px tileset, drawn on the 48 px map. */
    private static final double PX = T / SRC;

    private static Image sheet;

    /** Ground and road colours of a painted theme: base, dark, light. */
    private record Palette(String ground, String groundDark, String groundLight,
                           String road, String roadDark, String roadLight) {
    }

    private static Palette palette(Theme theme) {
        return switch (theme) {
            case CAVE -> new Palette("#5d5868", "#4b4656", "#716b7e", "#8a6c4a", "#5e4630", "#a7865f");
            case VOLCANO -> new Palette("#4b3b3a", "#3a2d2c", "#5e4b48", "#7a6a64", "#4e423e", "#968780");
            case SNOW -> new Palette("#e9f1f8", "#d2deeb", "#ffffff", "#bccbdb", "#93a8bf", "#d8e3ee");
            default -> new Palette("#84c669", "#65a556", "#8bd87d", "#eaa56c", "#cf8254", "#f2bd8a");
        };
    }

    private MapRenderer() {
    }

    /** The whole background including tall grass (used for the small map previews). */
    public static Image render(GameMap map) {
        return render(map, true);
    }

    /**
     * Draws the background of map into a new image (call on the JavaFX thread).
     * withTallGrass = false leaves the tall grass out, for the game screen that animates it.
     */
    public static Image render(GameMap map, boolean withTallGrass) {
        Canvas canvas = new Canvas(GameMap.WIDTH, GameMap.HEIGHT);
        GraphicsContext gc = canvas.getGraphicsContext2D();
        gc.setImageSmoothing(false); // keep the pixel art sharp when scaled up
        Random random = new Random(1000L + map.ordinal());
        Theme theme = map.getTheme();
        Set<Long> road = roadCells(map.getPath());
        if (theme == Theme.TOWN || theme == Theme.ISLAND) {
            drawGrass(gc, map, random);
            drawRoad(gc, road);
        } else {
            drawGround(gc, map, palette(theme), random);
            drawPaintedRoad(gc, road, palette(theme), random);
        }
        // Back rows first, so a tree in front overlaps the house behind it.
        List<Decoration> sorted = map.getDecorations().stream()
                .sorted(Comparator.comparingInt(d -> d.row() + d.h())).toList();
        for (Decoration d : sorted) {
            if (d.kind() != Decoration.Kind.TALL_GRASS || withTallGrass) {
                drawDecoration(gc, d, theme, random);
            }
        }
        if (theme == Theme.ISLAND) {
            drawShore(gc, map);
            drawBridges(gc, road);
        }
        return canvas.snapshot(null, null);
    }

    /** Draws tile number index of the tileset at (x, y), one map tile big. */
    static void tile(GraphicsContext gc, int index, double x, double y) {
        part(gc, index, 0, 0, SRC, SRC, x, y, T, T);
    }

    /** Draws part (sx, sy, sw, sh in tile pixels) of tile index into (x, y, w, h). */
    private static void part(GraphicsContext gc, int index, double sx, double sy, double sw, double sh,
                             double x, double y, double w, double h) {
        Image img = sheet();
        if (img == null) {
            return;
        }
        double tx = (index % SHEET_COLUMNS) * SRC;
        double ty = (index / SHEET_COLUMNS) * SRC;
        gc.drawImage(img, tx + sx, ty + sy, sw, sh, x, y, w, h);
    }

    private static Image sheet() {
        if (sheet == null) {
            var url = MapRenderer.class.getResource("/tiles/tiny_town.png");
            sheet = url == null ? null : new Image(url.toExternalForm());
        }
        return sheet;
    }

    // ---------- ground ----------

    /** Plain grass, some tufts, and a few mushrooms far from the road. */
    private static void drawGrass(GraphicsContext gc, GameMap map, Random random) {
        for (int c = 0; c < GameMap.COLUMNS; c++) {
            for (int r = 0; r < GameMap.ROWS; r++) {
                tile(gc, random.nextDouble() < 0.22 ? GRASS_TUFTS : GRASS, c * T, r * T);
                if (map.tileClearance(c, r) > 1.6 && random.nextDouble() < 0.05) {
                    tile(gc, MUSHROOMS, c * T, r * T);
                }
            }
        }
    }

    /** The map tiles the road passes through (also the ones just outside the map where it enters). */
    static Set<Long> roadCells(Path path) {
        Set<Long> cells = new HashSet<>();
        for (int i = 0; i + 1 < path.size(); i++) {
            Point a = path.get(i);
            Point b = path.get(i + 1);
            double len = Math.hypot(b.x() - a.x(), b.y() - a.y());
            for (double s = 0; s <= len; s += T / 4) {
                double t = len == 0 ? 0 : s / len;
                cells.add(key((int) Math.floor((a.x() + (b.x() - a.x()) * t) / T),
                        (int) Math.floor((a.y() + (b.y() - a.y()) * t) / T)));
            }
        }
        return cells;
    }

    private static long key(int c, int r) {
        return ((long) c << 32) ^ (r & 0xffffffffL);
    }

    /**
     * Each road tile is drawn as four quarters. A quarter looks at its two outside neighbours: road
     * on both sides gives plain dirt, grass on one side gives that dirt edge, grass on both gives a
     * corner, so straight bits, bends and ends all get neat grass borders.
     */
    private static void drawRoad(GraphicsContext gc, Set<Long> road) {
        double h = T / 2;
        for (long k : road) {
            int c = (int) (k >> 32);
            int r = (int) k;
            if (c < 0 || r < 0 || c >= GameMap.COLUMNS || r >= GameMap.ROWS) {
                continue;
            }
            boolean n = road.contains(key(c, r - 1));
            boolean s = road.contains(key(c, r + 1));
            boolean w = road.contains(key(c - 1, r));
            boolean e = road.contains(key(c + 1, r));
            double x = c * T;
            double y = r * T;
            quarter(gc, n ? 1 : 0, w ? 1 : 0, 0, 0, x, y, h);
            quarter(gc, n ? 1 : 0, e ? 1 : 2, 8, 0, x + h, y, h);
            quarter(gc, s ? 1 : 2, w ? 1 : 0, 0, 8, x, y + h, h);
            quarter(gc, s ? 1 : 2, e ? 1 : 2, 8, 8, x + h, y + h, h);
        }
    }

    private static void quarter(GraphicsContext gc, int dirtRow, int dirtCol, int sx, int sy,
                                double x, double y, double h) {
        part(gc, DIRT[dirtRow][dirtCol], sx, sy, 8, 8, x, y, h, h);
    }

    // ---------- scenery ----------

    private static void drawDecoration(GraphicsContext gc, Decoration d, Theme theme, Random random) {
        double x = d.col() * T;
        double y = d.row() * T;
        double w = d.w() * T;
        double h = d.h() * T;
        switch (d.kind()) {
            case TREE -> {
                switch (theme) {
                    case CAVE -> drawBoulder(gc, x, y, random, "#7d7789", "#5d5868", "#9a94a6");
                    case VOLCANO -> {
                        if (random.nextBoolean()) {
                            drawDeadTree(gc, x, y);
                        } else {
                            drawBoulder(gc, x, y, random, "#3b2f2e", "#2a2120", "#56453f");
                        }
                    }
                    case SNOW -> drawSnowPine(gc, x, y);
                    case ISLAND -> drawPalm(gc, x, y, random);
                    default -> drawTree(gc, x, y, random);
                }
            }
            case WATER -> drawSea(gc, d);
            case HOUSE_RED -> drawBuilding(gc, d, RED_ROOF_TOP, RED_ROOF_LOW, STONE_WINDOW, STONE_DOOR);
            case HOUSE_BLUE -> drawBuilding(gc, d, BLUE_ROOF_TOP, BLUE_ROOF_LOW, WOOD_WINDOW, WOOD_DOOR);
            case BIG_BUILDING -> drawBuilding(gc, d, BLUE_ROOF_TOP, BLUE_ROOF_LOW, STONE_WINDOW, STONE_DOUBLE_DOOR);
            case POKEMON_CENTER -> {
                drawBuilding(gc, d, RED_ROOF_TOP, RED_ROOF_LOW, STONE_WINDOW, STONE_DOOR_OPEN);
                if (theme == Theme.SNOW) {
                    drawSnowOnRoof(gc, d);
                }
                drawPokeBallEmblem(gc, x + w / 2, y + T * 0.42);
                drawSign(gc, x + w / 2, y + T - 2, "P.C.", "#c62828");
            }
            case POKE_MART -> {
                drawBuilding(gc, d, BLUE_ROOF_TOP, BLUE_ROOF_LOW, STONE_WINDOW, STONE_DOOR_OPEN);
                if (theme == Theme.SNOW) {
                    drawSnowOnRoof(gc, d);
                }
                drawSign(gc, x + w / 2, y + T - 2, "MART", "#1e4fa3");
            }
            case POND -> {
                switch (theme) {
                    case VOLCANO -> drawLava(gc, x, y, w, h);
                    case SNOW -> drawIce(gc, x, y, w, h);
                    case CAVE -> drawPool(gc, x, y, w, h, "#4a4556", "#1f4e5f", "#2f7486");
                    default -> drawPond(gc, x, y, w, h, random);
                }
            }
            case FLOWERS -> {
                switch (theme) {
                    case CAVE -> drawCrystals(gc, x, y, random);
                    case VOLCANO -> drawVent(gc, x, y);
                    case SNOW -> drawIceShards(gc, x, y, random);
                    default -> tile(gc, GRASS_FLOWERS, x, y);
                }
            }
            case TALL_GRASS -> MapAmbience.drawTallGrass(gc, x, y, 0, theme);
            default -> { }
        }
    }

    /** A tree tile with a soft shadow under it. */
    private static void drawTree(GraphicsContext gc, double x, double y, Random random) {
        gc.setFill(Color.web("#000000", 0.18));
        gc.fillOval(x + 8, y + T - 10, T - 16, 8);
        tile(gc, TREES[random.nextInt(TREES.length)], x, y);
    }

    /**
     * A building from tiles: the top rows are roof (the roof's top edge and its eaves squeezed into
     * one row when the building is only one roof row high), the bottom row is the wall with windows
     * and a door in the middle.
     */
    private static void drawBuilding(GraphicsContext gc, Decoration d, int[] roofTop, int[] roofLow,
                                     int window, int door) {
        double x = d.col() * T;
        double y = d.row() * T;
        int cols = d.w();
        int roofRows = d.h() - 1;
        gc.setFill(Color.web("#000000", 0.18));
        gc.fillRect(x + 6, y + d.h() * T - 4, cols * T - 2, 6);
        for (int c = 0; c < cols; c++) {
            int piece = c == 0 ? 0 : c == cols - 1 ? 2 : 1;
            for (int r = 0; r < roofRows; r++) {
                double ry = y + r * T;
                if (roofRows == 1) {
                    // top half of the top row + bottom half of the eaves row
                    part(gc, roofTop[piece], 0, 0, SRC, 8, x + c * T, ry, T, T / 2);
                    part(gc, roofLow[piece], 0, 8, SRC, 8, x + c * T, ry + T / 2, T, T / 2);
                } else {
                    tile(gc, r == roofRows - 1 ? roofLow[piece] : roofTop[piece], x + c * T, ry);
                }
            }
            tile(gc, c == cols / 2 ? door : window, x + c * T, y + roofRows * T);
        }
    }

    /** The Pokemon Center's Poke Ball on the roof. */
    private static void drawPokeBallEmblem(GraphicsContext gc, double cx, double cy) {
        double r = 9;
        gc.setFill(OUTLINE);
        gc.fillOval(cx - r - 2, cy - r - 2, 2 * r + 4, 2 * r + 4);
        gc.setFill(Color.web("#f5f5f5"));
        gc.fillOval(cx - r, cy - r, 2 * r, 2 * r);
        gc.setFill(Color.web("#e53935"));
        gc.fillArc(cx - r, cy - r, 2 * r, 2 * r, 0, 180, javafx.scene.shape.ArcType.ROUND);
        gc.setFill(OUTLINE);
        gc.fillRect(cx - r, cy - 1.5, 2 * r, 3);
        gc.fillOval(cx - 4, cy - 4, 8, 8);
        gc.setFill(Color.web("#f5f5f5"));
        gc.fillOval(cx - 2, cy - 2, 4, 4);
    }

    /** A small sign plate with the shop's name, hanging under the roof. */
    private static void drawSign(GraphicsContext gc, double cx, double y, String text, String color) {
        double w = 38;
        gc.setFill(OUTLINE);
        gc.fillRoundRect(cx - w / 2 - 2, y - 7, w + 4, 14, 4, 4);
        gc.setFill(Color.web(color));
        gc.fillRoundRect(cx - w / 2, y - 5, w, 10, 3, 3);
        gc.setFill(Color.WHITE);
        gc.setFont(Font.font("Monospaced", FontWeight.BOLD, 9));
        gc.setTextAlign(TextAlignment.CENTER);
        gc.fillText(text, cx, y + 3);
        gc.setTextAlign(TextAlignment.LEFT);
    }

    // ---------- painted themes (cave, volcano, snow, island sea) ----------

    /** Fills a block of big pixels: (px, py) and the size are in tileset pixels from (x, y). */
    private static void pix(GraphicsContext gc, double x, double y, int px, int py, int w, int h) {
        gc.fillRect(x + px * PX, y + py * PX, w * PX, h * PX);
    }

    /** Stone, ash or snow ground: a base colour with light and dark big-pixel specks. */
    private static void drawGround(GraphicsContext gc, GameMap map, Palette pal, Random random) {
        Theme theme = map.getTheme();
        for (int c = 0; c < GameMap.COLUMNS; c++) {
            for (int r = 0; r < GameMap.ROWS; r++) {
                double x = c * T;
                double y = r * T;
                gc.setFill(Color.web(pal.ground()));
                gc.fillRect(x, y, T, T);
                for (int i = 0; i < 7; i++) {
                    gc.setFill(Color.web(i % 2 == 0 ? pal.groundDark() : pal.groundLight()));
                    pix(gc, x, y, random.nextInt(15), random.nextInt(15), 1 + random.nextInt(2), 1);
                }
                double extra = random.nextDouble();
                if (theme == Theme.CAVE && extra < 0.12) {
                    // a small pebble
                    gc.setFill(Color.web(pal.groundDark()));
                    pix(gc, x, y, 5, 9, 4, 3);
                    gc.setFill(Color.web(pal.groundLight()));
                    pix(gc, x, y, 6, 9, 2, 1);
                } else if (theme == Theme.VOLCANO && extra < 0.10) {
                    // a glowing crack
                    gc.setFill(Color.web("#2a1f1e"));
                    pix(gc, x, y, 3, 8, 5, 1);
                    pix(gc, x, y, 7, 7, 4, 1);
                    gc.setFill(Color.web("#ff8a3d"));
                    pix(gc, x, y, 4, 8, 3, 1);
                    pix(gc, x, y, 8, 7, 2, 1);
                } else if (theme == Theme.SNOW && extra < 0.12) {
                    // a little snow drift
                    gc.setFill(Color.web("#ffffff"));
                    pix(gc, x, y, 4, 10, 7, 2);
                    gc.setFill(Color.web(pal.groundDark()));
                    pix(gc, x, y, 4, 12, 7, 1);
                }
            }
        }
    }

    /**
     * A road of planks, basalt or packed snow: the base colour with specks, a dark rim on every
     * side that has no road next to it, and a light line inside the rim.
     */
    private static void drawPaintedRoad(GraphicsContext gc, Set<Long> road, Palette pal, Random random) {
        for (long k : road) {
            int c = (int) (k >> 32);
            int r = (int) k;
            if (c < 0 || r < 0 || c >= GameMap.COLUMNS || r >= GameMap.ROWS) {
                continue;
            }
            double x = c * T;
            double y = r * T;
            gc.setFill(Color.web(pal.road()));
            gc.fillRect(x, y, T, T);
            gc.setFill(Color.web(pal.roadDark(), 0.6));
            for (int i = 0; i < 5; i++) {
                pix(gc, x, y, 1 + random.nextInt(14), 1 + random.nextInt(14), 2, 1);
            }
            gc.setFill(Color.web(pal.roadLight(), 0.8));
            for (int i = 0; i < 3; i++) {
                pix(gc, x, y, 1 + random.nextInt(14), 1 + random.nextInt(14), 1, 1);
            }
            boolean n = road.contains(key(c, r - 1));
            boolean s = road.contains(key(c, r + 1));
            boolean w = road.contains(key(c - 1, r));
            boolean e = road.contains(key(c + 1, r));
            gc.setFill(Color.web(pal.roadDark()));
            if (!n) {
                pix(gc, x, y, 0, 0, 16, 1);
            }
            if (!s) {
                pix(gc, x, y, 0, 15, 16, 1);
            }
            if (!w) {
                pix(gc, x, y, 0, 0, 1, 16);
            }
            if (!e) {
                pix(gc, x, y, 15, 0, 1, 16);
            }
            gc.setFill(Color.web(pal.roadLight()));
            if (!n) {
                pix(gc, x, y, w ? 0 : 1, 1, w && e ? 16 : 15, 1);
            }
            if (!w) {
                pix(gc, x, y, 1, n ? 0 : 1, 1, 15);
            }
        }
    }

    /** A grey or dark boulder with a light top edge. */
    private static void drawBoulder(GraphicsContext gc, double x, double y, Random random,
                                    String body, String dark, String light) {
        int lean = random.nextInt(2);
        gc.setFill(Color.web("#000000", 0.2));
        pix(gc, x, y, 2, 13, 12, 2);
        gc.setFill(OUTLINE);
        pix(gc, x, y, 3 + lean, 4, 9, 10);
        pix(gc, x, y, 2, 7, 12, 7);
        gc.setFill(Color.web(body));
        pix(gc, x, y, 4 + lean, 5, 7, 8);
        pix(gc, x, y, 3, 8, 10, 5);
        gc.setFill(Color.web(dark));
        pix(gc, x, y, 3, 11, 10, 2);
        pix(gc, x, y, 9 + lean, 7, 2, 4);
        gc.setFill(Color.web(light));
        pix(gc, x, y, 5 + lean, 5, 4, 1);
        pix(gc, x, y, 4, 8, 2, 1);
    }

    /** A burnt, leafless tree. */
    private static void drawDeadTree(GraphicsContext gc, double x, double y) {
        gc.setFill(Color.web("#000000", 0.2));
        pix(gc, x, y, 4, 14, 8, 1);
        gc.setFill(Color.web("#2a1d1a"));
        pix(gc, x, y, 7, 3, 2, 12);
        pix(gc, x, y, 4, 4, 1, 4);
        pix(gc, x, y, 5, 7, 2, 1);
        pix(gc, x, y, 11, 5, 1, 3);
        pix(gc, x, y, 9, 8, 2, 1);
        pix(gc, x, y, 3, 3, 1, 1);
        pix(gc, x, y, 12, 4, 1, 1);
        gc.setFill(Color.web("#4a3530"));
        pix(gc, x, y, 7, 4, 1, 10);
        gc.setFill(Color.web("#ff7a33"));
        pix(gc, x, y, 8, 12, 1, 1);
    }

    /** A pine tree with snow on its branches. */
    private static void drawSnowPine(GraphicsContext gc, double x, double y) {
        gc.setFill(Color.web("#000000", 0.15));
        pix(gc, x, y, 3, 14, 10, 1);
        gc.setFill(Color.web("#5d3f2a"));
        pix(gc, x, y, 7, 12, 2, 3);
        int[][] layers = {{7, 1, 2}, {5, 4, 6}, {3, 7, 10}, {2, 10, 12}};
        for (int[] l : layers) {
            gc.setFill(OUTLINE);
            pix(gc, x, y, l[0] - 1, l[1], l[2] + 2, 3);
            gc.setFill(Color.web("#2f6b4a"));
            pix(gc, x, y, l[0], l[1], l[2], 3);
            gc.setFill(Color.web("#245a3c"));
            pix(gc, x, y, l[0] + l[2] / 2, l[1] + 1, l[2] - l[2] / 2, 2);
            gc.setFill(Color.web("#ffffff"));
            pix(gc, x, y, l[0], l[1], Math.max(2, l[2] - 2), 1);
        }
    }

    /** A palm tree: a bent trunk and a crown of fronds. */
    private static void drawPalm(GraphicsContext gc, double x, double y, Random random) {
        int bend = random.nextBoolean() ? 1 : -1;
        gc.setFill(Color.web("#000000", 0.18));
        pix(gc, x, y, 3, 14, 10, 1);
        for (int i = 0; i < 9; i++) {
            int tx = 7 + (i < 4 ? 0 : bend) + (i < 7 ? 0 : bend);
            gc.setFill(Color.web(i % 2 == 0 ? "#a0703f" : "#8a5c30"));
            pix(gc, x, y, tx, 14 - i, 2, 1);
        }
        int cx = 7 + 2 * bend;
        gc.setFill(Color.web("#2f7d32"));
        pix(gc, x, y, cx - 6, 4, 6, 2);
        pix(gc, x, y, cx + 2, 4, 6, 2);
        pix(gc, x, y, cx - 4, 2, 10, 2);
        pix(gc, x, y, cx - 7, 6, 2, 2);
        pix(gc, x, y, cx + 7, 6, 2, 2);
        gc.setFill(Color.web("#5cb85c"));
        pix(gc, x, y, cx - 3, 2, 4, 1);
        pix(gc, x, y, cx + 3, 4, 3, 1);
        gc.setFill(Color.web("#6d4c2a"));
        pix(gc, x, y, cx, 5, 2, 2);
    }

    /** One tile of sea, with sand and foam on the sides that touch land. */
    private static void drawSea(GraphicsContext gc, Decoration d) {
        double x = d.col() * T;
        double y = d.row() * T;
        gc.setFill(Color.web("#3b8fd4"));
        gc.fillRect(x, y, T, T);
        gc.setFill(Color.web("#2f7cc0"));
        pix(gc, x, y, (d.col() * 5 + d.row() * 3) % 10, 4, 5, 1);
        pix(gc, x, y, (d.col() * 3 + d.row() * 7) % 10 + 2, 11, 4, 1);
        gc.setFill(Color.web("#8fd0ff"));
        pix(gc, x, y, (d.col() * 7 + d.row()) % 11 + 1, 8, 3, 1);
    }

    /** Sand and foam where the sea meets land, drawn after every sea tile is down. */
    private static void drawShore(GraphicsContext gc, GameMap map) {
        Set<Long> sea = new HashSet<>();
        for (Decoration d : map.getDecorations()) {
            if (d.kind() == Decoration.Kind.WATER) {
                sea.add(key(d.col(), d.row()));
            }
        }
        for (long k : sea) {
            int c = (int) (k >> 32);
            int r = (int) k;
            double x = c * T;
            double y = r * T;
            int[][] sides = {{0, -1}, {0, 1}, {-1, 0}, {1, 0}};
            for (int[] s : sides) {
                int nc = c + s[0];
                int nr = r + s[1];
                if (nc < 0 || nr < 0 || nc >= GameMap.COLUMNS || nr >= GameMap.ROWS || sea.contains(key(nc, nr))) {
                    continue;
                }
                // sand band 3 px wide on this side of the sea tile, then a foam line
                int sx = s[0] == 1 ? 13 : 0;
                int sy = s[1] == 1 ? 13 : 0;
                int w = s[0] == 0 ? 16 : 3;
                int h = s[1] == 0 ? 16 : 3;
                gc.setFill(Color.web("#f3d9a1"));
                pix(gc, x, y, sx, sy, w, h);
                gc.setFill(Color.web("#e8f6ff"));
                pix(gc, x, y, s[0] == 1 ? 12 : s[0] == -1 ? 3 : 0, s[1] == 1 ? 12 : s[1] == -1 ? 3 : 0,
                        s[0] == 0 ? 16 : 1, s[1] == 0 ? 16 : 1);
            }
        }
    }

    /** Wooden planks where the road runs over the sea at the island's edge. */
    private static void drawBridges(GraphicsContext gc, Set<Long> road) {
        for (long k : road) {
            int c = (int) (k >> 32);
            int r = (int) k;
            boolean edge = c == 0 || r == 0 || c == GameMap.COLUMNS - 1 || r == GameMap.ROWS - 1;
            if (!edge || c < 0 || r < 0 || c >= GameMap.COLUMNS || r >= GameMap.ROWS) {
                continue;
            }
            double x = c * T;
            double y = r * T;
            boolean across = c == 0 || c == GameMap.COLUMNS - 1; // road runs left-right here
            gc.setFill(Color.web("#3b8fd4"));
            gc.fillRect(x, y, T, T);
            for (int i = 0; i < 8; i++) {
                gc.setFill(Color.web(i % 2 == 0 ? "#b07a45" : "#9a6638"));
                if (across) {
                    pix(gc, x, y, i * 2, 2, 2, 12);
                } else {
                    pix(gc, x, y, 2, i * 2, 12, 2);
                }
            }
            gc.setFill(OUTLINE);
            if (across) {
                pix(gc, x, y, 0, 2, 16, 1);
                pix(gc, x, y, 0, 13, 16, 1);
            } else {
                pix(gc, x, y, 2, 0, 1, 16);
                pix(gc, x, y, 13, 0, 1, 16);
            }
        }
    }

    /** White snow lying on a building's roof. */
    private static void drawSnowOnRoof(GraphicsContext gc, Decoration d) {
        double x = d.col() * T;
        double y = d.row() * T;
        gc.setFill(Color.web("#ffffff"));
        for (int c = 0; c < d.w(); c++) {
            pix(gc, x + c * T, y, 0, 1, 16, 3);
            pix(gc, x + c * T, y, 2 + c * 5 % 9, 4, 2, 1);
            pix(gc, x + c * T, y, 9 - c * 3 % 5, 4, 3, 2);
        }
    }

    /** A pool of lava with a dark crust around it. */
    private static void drawLava(GraphicsContext gc, double x, double y, double w, double h) {
        drawPool(gc, x, y, w, h, "#2a1f1e", "#d84315", "#ff7a1a");
        gc.setFill(Color.web("#ffd54f"));
        gc.fillRect(x + w * 0.3, y + h * 0.4, 9, 3);
        gc.fillRect(x + w * 0.6, y + h * 0.65, 6, 3);
    }

    /** A frozen pond with a few cracks. */
    private static void drawIce(GraphicsContext gc, double x, double y, double w, double h) {
        drawPool(gc, x, y, w, h, "#93a8bf", "#a8dcf0", "#d4f1fb");
        gc.setStroke(Color.web("#ffffff"));
        gc.setLineWidth(2);
        gc.strokeLine(x + 16, y + 18, x + w * 0.5, y + h * 0.45);
        gc.strokeLine(x + w * 0.5, y + h * 0.45, x + w - 18, y + h * 0.4);
        gc.strokeLine(x + w * 0.5, y + h * 0.45, x + w * 0.45, y + h - 16);
    }

    /** A rounded pool: an outlined rim, then deep and lighter liquid. */
    private static void drawPool(GraphicsContext gc, double x, double y, double w, double h,
                                 String rim, String deep, String light) {
        gc.setFill(OUTLINE);
        gc.fillRoundRect(x + 1, y + 1, w - 2, h - 2, 24, 24);
        gc.setFill(Color.web(rim));
        gc.fillRoundRect(x + 3, y + 3, w - 6, h - 6, 22, 22);
        gc.setFill(Color.web(deep));
        gc.fillRoundRect(x + 8, y + 8, w - 16, h - 16, 18, 18);
        gc.setFill(Color.web(light));
        gc.fillRoundRect(x + 12, y + 12, w - 24, h - 24, 14, 14);
    }

    /** A cluster of glowing crystals growing out of the cave floor. */
    private static void drawCrystals(GraphicsContext gc, double x, double y, Random random) {
        String[][] colors = {{"#7e57c2", "#b39ddb"}, {"#26a69a", "#80cbc4"}, {"#5c6bc0", "#9fa8da"}};
        String[] col = colors[random.nextInt(colors.length)];
        int[][] shards = {{5, 6, 2, 7}, {8, 3, 3, 10}, {11, 7, 2, 6}};
        gc.setFill(Color.web(col[1], 0.25));
        pix(gc, x, y, 3, 4, 11, 11);
        for (int[] s : shards) {
            gc.setFill(OUTLINE);
            pix(gc, x, y, s[0] - 1, s[1], s[2] + 2, s[3] + 1);
            gc.setFill(Color.web(col[0]));
            pix(gc, x, y, s[0], s[1] + 1, s[2], s[3] - 1);
            gc.setFill(Color.web(col[1]));
            pix(gc, x, y, s[0], s[1] + 1, 1, s[3] - 2);
        }
    }

    /** A small smoking vent in the volcano's ground. */
    private static void drawVent(GraphicsContext gc, double x, double y) {
        gc.setFill(Color.web("#2a1f1e"));
        pix(gc, x, y, 4, 9, 8, 4);
        gc.setFill(Color.web("#5e4b48"));
        pix(gc, x, y, 5, 8, 6, 1);
        gc.setFill(Color.web("#ff7a1a"));
        pix(gc, x, y, 6, 10, 4, 2);
        gc.setFill(Color.web("#ffd54f"));
        pix(gc, x, y, 7, 10, 2, 1);
    }

    /** Little ice shards sticking out of the snow. */
    private static void drawIceShards(GraphicsContext gc, double x, double y, Random random) {
        int off = random.nextInt(3);
        gc.setFill(Color.web("#93a8bf"));
        pix(gc, x, y, 4 + off, 7, 2, 6);
        pix(gc, x, y, 8 + off, 5, 2, 8);
        pix(gc, x, y, 11, 9, 2, 4);
        gc.setFill(Color.web("#bfe9fb"));
        pix(gc, x, y, 4 + off, 8, 1, 5);
        pix(gc, x, y, 8 + off, 6, 1, 7);
        pix(gc, x, y, 11, 10, 1, 3);
    }

    /** The pond: a sandy bank, deep and light water, lily pads (the tileset has no water). */
    private static void drawPond(GraphicsContext gc, double x, double y, double w, double h, Random random) {
        gc.setFill(OUTLINE);
        gc.fillRoundRect(x + 1, y + 1, w - 2, h - 2, 24, 24);
        gc.setFill(Color.web("#eaa56c"));
        gc.fillRoundRect(x + 3, y + 3, w - 6, h - 6, 22, 22);
        gc.setFill(Color.web("#3d7fc4"));
        gc.fillRoundRect(x + 8, y + 8, w - 16, h - 16, 18, 18);
        gc.setFill(Color.web("#5fb0ea"));
        gc.fillRoundRect(x + 11, y + 11, w - 22, h - 22, 14, 14);
        gc.setFill(Color.web("#4f9a45"));
        gc.fillOval(x + w - 28, y + h - 26, 13, 10);
        gc.fillOval(x + 15, y + 16, 11, 9);
        gc.setFill(Color.web("#f48fb1"));
        gc.fillRect(x + w - 23, y + h - 24, 3, 3);
    }
}
