package gui;

import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import logic.game.Decoration;
import logic.game.GameMap;
import logic.game.Theme;

import java.util.ArrayList;
import java.util.List;

/**
 * Makes the map feel alive. Drawn every frame on top of the still background:
 * <ul>
 *   <li>ground layer (under the Pokemon): tall grass swaying in the wind, light sparkling on the
 *   pond, the Pokemon Center's door glowing;</li>
 *   <li>sky layer (over everything on the map): butterflies, leaves falling from trees and the
 *   soft shadows of clouds drifting by.</li>
 * </ul>
 * What drifts in the air depends on the map's {@link Theme}: butterflies and leaves in town,
 * dust and a dark edge in the cave, embers and ash on the volcano, snowflakes on the peak, waves
 * on the island's sea.
 * Everything is a pure function of the time, so it freezes when the game is paused and costs no
 * game logic.
 */
public class MapAmbience {

    private static final double T = GameMap.TILE;
    private static final int BUTTERFLIES = 4;
    private static final int LEAVES = 5;
    /** Seconds one leaf takes to fall. */
    private static final double LEAF_TIME = 4.0;

    private final List<Decoration> tallGrass = new ArrayList<>();
    private final List<Decoration> ponds = new ArrayList<>();
    private final List<Decoration> trees = new ArrayList<>();
    private final List<Decoration> centers = new ArrayList<>();
    private final List<Decoration> sea = new ArrayList<>();
    private final Theme theme;

    public MapAmbience(GameMap map) {
        this.theme = map.getTheme();
        for (Decoration d : map.getDecorations()) {
            switch (d.kind()) {
                case TALL_GRASS -> tallGrass.add(d);
                case POND -> ponds.add(d);
                case TREE -> trees.add(d);
                case POKEMON_CENTER -> centers.add(d);
                case WATER -> sea.add(d);
                default -> { }
            }
        }
    }

    /** Things on the ground; draw right after the background. */
    public void drawGround(GraphicsContext gc, double time) {
        for (Decoration d : tallGrass) {
            // neighbouring patches sway a little out of step, like wind passing over
            double sway = Math.sin(time * 2.2 + d.col() * 0.7 + d.row() * 0.4) * 3;
            drawTallGrass(gc, d.col() * T, d.row() * T, sway, theme);
        }
        for (Decoration d : ponds) {
            if (theme == Theme.VOLCANO) {
                drawLavaBubbles(gc, d, time);
            } else {
                drawSparkles(gc, d, time);
            }
        }
        for (Decoration d : sea) {
            double a = 0.25 + 0.25 * Math.sin(time * 2 + d.col() * 0.9 + d.row() * 1.3);
            double off = (time * 6 + d.row() * 9) % (T - 14);
            gc.setFill(Color.web("#e3f6ff", a));
            gc.fillRect(d.col() * T + 4 + off, d.row() * T + 20, 10, 3);
        }
        for (Decoration d : centers) {
            double glow = 0.25 + 0.2 * Math.sin(time * 3);
            double doorX = (d.col() + d.w() / 2) * T;
            double doorY = (d.row() + d.h() - 1) * T;
            gc.setFill(Color.web("#fff59d", glow));
            gc.fillRect(doorX + 12, doorY + 18, T - 24, T - 22);
        }
    }

    /** Things in the air; draw after the Pokemon, balls and attacks. */
    public void drawSky(GraphicsContext gc, double time) {
        switch (theme) {
            case CAVE -> {
                drawDust(gc, time);
                drawDarkEdges(gc);
            }
            case VOLCANO -> {
                drawEmbers(gc, time);
                gc.setFill(Color.web("#ff5722", 0.05 + 0.02 * Math.sin(time * 1.5)));
                gc.fillRect(0, 0, GameMap.WIDTH, GameMap.HEIGHT);
            }
            case SNOW -> {
                drawCloudShadows(gc, time);
                drawSnow(gc, time);
            }
            case ISLAND -> {
                drawCloudShadows(gc, time);
                drawButterflies(gc, time);
            }
            default -> {
                drawCloudShadows(gc, time);
                drawLeaves(gc, time);
                drawButterflies(gc, time);
            }
        }
    }

    /** Light specks floating slowly in the cave air. */
    private static void drawDust(GraphicsContext gc, double time) {
        for (int i = 0; i < 24; i++) {
            double x = (i * 97 + time * (4 + i % 5)) % GameMap.WIDTH;
            double y = (i * 61 + Math.sin(time * 0.6 + i) * 20 + GameMap.HEIGHT) % GameMap.HEIGHT;
            gc.setFill(Color.web("#fff3c4", 0.25 + 0.2 * Math.sin(time * 2 + i)));
            gc.fillRect(x, y, 3, 3);
        }
    }

    /** Darkness creeping in from the cave's edges, so the middle feels lit by lanterns. */
    private static void drawDarkEdges(GraphicsContext gc) {
        javafx.scene.paint.RadialGradient dark = new javafx.scene.paint.RadialGradient(0, 0,
                GameMap.WIDTH / 2, GameMap.HEIGHT / 2, GameMap.WIDTH * 0.62, false,
                javafx.scene.paint.CycleMethod.NO_CYCLE,
                new javafx.scene.paint.Stop(0.55, Color.web("#0d0a14", 0)),
                new javafx.scene.paint.Stop(1, Color.web("#0d0a14", 0.55)));
        gc.setFill(dark);
        gc.fillRect(0, 0, GameMap.WIDTH, GameMap.HEIGHT);
    }

    /** Embers rising and fading, plus a little grey ash drifting down. */
    private static void drawEmbers(GraphicsContext gc, double time) {
        for (int i = 0; i < 26; i++) {
            double life = 5 + i % 4;
            double phase = (time + i * 0.73) % life / life;
            double x = (i * 113) % GameMap.WIDTH + Math.sin(time * 1.5 + i) * 12;
            double y = GameMap.HEIGHT - phase * (GameMap.HEIGHT + 40);
            gc.setFill(Color.web(i % 3 == 0 ? "#ffd54f" : "#ff7a1a", (1 - phase) * 0.8));
            gc.fillRect(x, y, 3, 3);
        }
        for (int i = 0; i < 10; i++) {
            double x = (i * 151 + time * 9) % GameMap.WIDTH;
            double y = (i * 83 + time * 18) % GameMap.HEIGHT;
            gc.setFill(Color.web("#bdb3ad", 0.5));
            gc.fillRect(x, y, 3, 2);
        }
    }

    /** Snowflakes falling at different speeds and swaying. */
    private static void drawSnow(GraphicsContext gc, double time) {
        for (int i = 0; i < 40; i++) {
            double speed = 25 + (i % 5) * 9;
            double x = (i * 73 + Math.sin(time + i) * 14 + GameMap.WIDTH) % GameMap.WIDTH;
            double y = (i * 47 + time * speed) % (GameMap.HEIGHT + 10) - 5;
            double size = i % 3 == 0 ? 4 : 3;
            gc.setFill(Color.web("#ffffff", 0.85));
            gc.fillRect(x, y, size, size);
        }
    }

    /** Bright bubbles swelling and popping on lava. */
    private static void drawLavaBubbles(GraphicsContext gc, Decoration d, double time) {
        double x = d.col() * T + 14;
        double y = d.row() * T + 14;
        double w = d.w() * T - 28;
        double h = d.h() * T - 28;
        for (int i = 0; i < 4; i++) {
            double phase = (time * 0.8 + i * 0.37) % 1;
            double r = 2 + phase * 5;
            double bx = x + (i * 31 % (int) w);
            double by = y + (i * 19 % (int) h);
            gc.setFill(Color.web("#ffd54f", 1 - phase));
            gc.fillOval(bx - r, by - r, 2 * r, 2 * r);
        }
    }

    /**
     * A patch of tall grass: dark base and rows of blades whose tips lean by sway pixels.
     * Also used for the still background of the map previews (sway 0).
     */
    static void drawTallGrass(GraphicsContext gc, double x, double y, double sway, Theme theme) {
        String[] c = switch (theme) {
            case CAVE -> new String[] {"#4a4a5a", "#34303f", "#7e8f6a"};
            case VOLCANO -> new String[] {"#5a4636", "#3b2c22", "#c08a4a"};
            case SNOW -> new String[] {"#c9d8e4", "#7f9aa8", "#ffffff"};
            default -> new String[] {"#4f8f42", "#2f6a2a", "#7cc867"};
        };
        gc.setFill(Color.web(c[0]));
        gc.fillRoundRect(x + 3, y + 10, T - 6, T - 13, 8, 8);
        for (int row = 0; row < 3; row++) {
            double by = y + 19 + row * 11;
            double lean = sway * (1 - row * 0.25);
            for (double bx = x + 5; bx < x + T - 10; bx += 9) {
                gc.setFill(Color.web(c[1]));
                gc.fillPolygon(new double[] {bx, bx + 4 + lean, bx + 8}, new double[] {by, by - 11, by}, 3);
                gc.setFill(Color.web(c[2]));
                gc.fillPolygon(new double[] {bx + 2, bx + 4 + lean * 0.8, bx + 6}, new double[] {by - 1, by - 8, by - 1}, 3);
            }
        }
    }

    /** Short bright strokes gliding across the water. */
    private static void drawSparkles(GraphicsContext gc, Decoration d, double time) {
        double x = d.col() * T + 14;
        double y = d.row() * T + 14;
        double w = d.w() * T - 40;
        double h = d.h() * T - 30;
        for (int i = 0; i < 5; i++) {
            double px = x + ((time * 14 + i * 37) % w);
            double py = y + (i * 23 % (int) h);
            double a = 0.35 + 0.35 * Math.sin(time * 4 + i * 1.7);
            gc.setFill(Color.web("#e3f6ff", a));
            gc.fillRect(px, py, 10, 2);
        }
    }

    /** Big soft shadows sliding slowly over the whole map. */
    private static void drawCloudShadows(GraphicsContext gc, double time) {
        for (int i = 0; i < 2; i++) {
            double span = GameMap.WIDTH + 500;
            double x = (time * (10 + i * 4) + i * 520) % span - 250;
            double y = 90 + i * 260;
            gc.setFill(Color.web("#1b2a3a", 0.07));
            gc.fillOval(x, y, 260, 110);
            gc.fillOval(x + 90, y - 30, 200, 100);
        }
    }

    /** Leaves drifting down from some trees, each on its own clock. */
    private void drawLeaves(GraphicsContext gc, double time) {
        if (trees.isEmpty()) {
            return;
        }
        for (int i = 0; i < LEAVES; i++) {
            Decoration tree = trees.get((i * 7 + 3) % trees.size());
            double phase = (time + i * LEAF_TIME / LEAVES) % LEAF_TIME / LEAF_TIME;
            double x = tree.col() * T + T / 2 + Math.sin(phase * Math.PI * 4 + i) * 10;
            double y = tree.row() * T + 14 + phase * 40;
            double alpha = phase < 0.8 ? 1 : (1 - phase) / 0.2;
            gc.setFill(Color.web(i % 2 == 0 ? "#f2b13d" : "#7cc867", alpha));
            gc.fillRect(x, y, 4, 3);
            gc.fillRect(x + 1, y - 1, 2, 1);
        }
    }

    /** Small butterflies wandering in loops, wings flapping. */
    private static void drawButterflies(GraphicsContext gc, double time) {
        String[] colors = {"#ffffff", "#ffd54f", "#f48fb1", "#81d4fa"};
        for (int i = 0; i < BUTTERFLIES; i++) {
            double t = time * (0.35 + i * 0.05) + i * 2.1;
            double x = GameMap.WIDTH * (0.2 + 0.6 * (0.5 + 0.5 * Math.sin(t * 0.7 + i)));
            double y = GameMap.HEIGHT * (0.2 + 0.6 * (0.5 + 0.5 * Math.sin(t * 1.1 + i * 2)));
            double wing = 3 + 2.5 * Math.abs(Math.sin(time * 14 + i));
            gc.setFill(Color.web("#000000", 0.15));
            gc.fillOval(x - 3, y + 14, 6, 2);
            gc.setFill(Color.web(colors[i % colors.length]));
            gc.fillOval(x - wing - 1, y - 3, wing, 5);
            gc.fillOval(x + 1, y - 3, wing, 5);
            gc.setFill(Color.web("#3e2731"));
            gc.fillRect(x - 0.5, y - 3, 1.5, 5);
        }
    }
}
