package gui;

import effect.AttackEffect;
import javafx.animation.AnimationTimer;
import javafx.geometry.Rectangle2D;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.image.Image;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.text.TextAlignment;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.BorderPane;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.RadialGradient;
import javafx.scene.paint.Stop;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import logic.ball.Ball;
import logic.ball.BallType;
import logic.base.Enemy;
import logic.boss.Boss;
import logic.game.GameLogic;
import logic.game.FirePatch;
import logic.game.GameMap;
import logic.pokemon.Pokemon;
import logic.pokemon.PokemonSpecies;
import logic.pokemon.TankPokemon;
import logic.ultimate.Bird;
import logic.ultimate.UltimateSkill;
import sharedobject.ResourceLoader;
import sharedobject.SoundManager;

import java.util.List;

/**
 * The game screen: draws the map on a Canvas, runs the game loop and turns mouse clicks
 * into actions (place, select). All rules live in GameLogic.
 */
public class GameScreen extends BorderPane {

    public static final double HUD_WIDTH = 240;
    public static final double WIDTH = GameMap.WIDTH + HUD_WIDTH;
    public static final double HEIGHT = GameMap.HEIGHT;
    /** Where a Pokemon's feet touch the grass, below its spot. */
    private static final double GROUND_OFFSET = GameMap.TILE * 0.35;
    /** A sprite may be at most this many times wider than it is tall before it is shrunk. */
    private static final double MAX_WIDTH_RATIO = 1.6;
    /** Bosses are drawn this many tiles tall. */
    private static final double BOSS_SCALE = 2.2;
    /** Titans (every 10th wave) are drawn even bigger. */
    private static final double TITAN_SCALE = 3.2;

    private final GameLogic game;
    private final Canvas canvas = new Canvas(GameMap.WIDTH, GameMap.HEIGHT);
    private final Hud hud;
    /** The map's grass, road and town, painted once by MapRenderer. */
    private final Image background;
    private final Runnable onBackToMenu;
    private Pokemon selected;
    /** Seconds the "+coins" banner stays after START. */
    private static final double REWARD_FLASH_TIME = 2.0;
    private double rewardFlash;
    private AnimationTimer loop;
    private double mouseX = -1;
    private double mouseY = -1;
    /** Swaying grass, butterflies, falling leaves and cloud shadows on top of the background. */
    private final MapAmbience ambience;
    /** Wave number last frame, to play the fanfare when a new wave begins. */
    private int lastWave;
    /** Seconds since the screen opened; drives the idle bobbing. */
    private double time;

    public GameScreen(GameMap map, List<PokemonSpecies> team, Runnable onBackToMenu) {
        this(map, team, Bird.ARTICUNO, onBackToMenu);
    }

    /** A game screen whose ultimate gauge belongs to bird. */
    public GameScreen(GameMap map, List<PokemonSpecies> team, Bird bird, Runnable onBackToMenu) {
        this.game = new GameLogic(map, team, bird);
        this.hud = new Hud(game);
        this.background = MapRenderer.render(map, false); // tall grass is drawn by the ambience
        this.ambience = new MapAmbience(map);
        this.onBackToMenu = onBackToMenu;
        setCenter(canvas);
        setRight(hud);

        canvas.setOnMouseMoved(e -> {
            mouseX = e.getX();
            mouseY = e.getY();
        });
        canvas.setOnMouseClicked(e -> {
            if (e.getButton() == MouseButton.SECONDARY) {
                cancelPlacing(); // right click: stop placing
            } else if (Math.hypot(e.getX() - GAUGE_X, e.getY() - GAUGE_Y) <= GAUGE_R) {
                game.useUltimate(); // the legendary bird's gauge
            } else {
                handleClick(e.getX(), e.getY());
            }
        });
        // The evolve sound comes from the EvolveEffect the game adds (see playNewSounds).
        hud.getEvolveButton().setOnAction(e -> {
            if (selected != null) {
                game.evolvePokemon(selected);
            }
        });
        hud.setOnEvolveOption(option -> {
            if (selected != null) {
                game.evolvePokemon(selected, option);
            }
        });
        hud.setOnTargetMode(mode -> {
            if (selected != null) {
                game.setTargetMode(selected, mode);
            }
        });
        // Between waves START (or SPACE) starts the next wave and pays its coins - the only way to
        // earn coins. While a wave runs the same button pauses and resumes.
        hud.getStartWaveButton().setOnAction(e -> {
            if (game.canStartWave()) {
                if (game.startNextWave()) {
                    rewardFlash = REWARD_FLASH_TIME;
                    SoundManager.play("place");
                }
            } else {
                game.setPaused(!game.isPaused());
                SoundManager.setMusicPaused(game.isPaused());
            }
        });
        hud.getMenuButton().setOnAction(e -> backToMenu());
        hud.getSpeedButton().setOnAction(e -> game.cycleSpeed());
        hud.getSellButton().setOnAction(e -> {
            if (game.sellPokemon(selected) > 0) {
                SoundManager.play("pop");
                selected = null;
            }
        });
        hud.setOnBuyItem(item -> {
            if (game.buyItem(item)) {
                SoundManager.play("evolve");
            }
        });
        // Keyboard like an arena game: 1-3 shop, E evolve, S sell, F speed, Q / W items,
        // SPACE start / pause, M mute, ESC or right click cancel.
        sceneProperty().addListener((o, old, scene) -> {
            if (scene != null) {
                scene.addEventFilter(KeyEvent.KEY_PRESSED, this::handleKey);
            }
        });
    }

    private void handleKey(KeyEvent e) {
        KeyCode k = e.getCode();
        if (k == KeyCode.DIGIT1 || k == KeyCode.DIGIT2 || k == KeyCode.DIGIT3) {
            hud.toggleShopSlot(k.ordinal() - KeyCode.DIGIT1.ordinal());
        } else if (k == KeyCode.E) {
            hud.getEvolveButton().fire();
        } else if (k == KeyCode.S || k == KeyCode.DELETE) {
            hud.getSellButton().fire();
        } else if (k == KeyCode.R) {
            game.useUltimate();
        } else if (k == KeyCode.F) {
            hud.getSpeedButton().fire();
        } else if (k == KeyCode.Q) {
            hud.buyItemByKey(logic.game.Item.X_ATTACK);
        } else if (k == KeyCode.W) {
            hud.buyItemByKey(logic.game.Item.X_SPEED);
        } else if (k == KeyCode.H) {
            hud.buyItemByKey(logic.game.Item.X_HP);
        } else if (k == KeyCode.SPACE) {
            hud.getStartWaveButton().fire();
        } else if (k == KeyCode.M) {
            SoundManager.toggleMute();
        } else if (k == KeyCode.ESCAPE) {
            hud.clearShopSelection();
            selected = null;
        } else {
            return;
        }
        e.consume();
    }

    /** Starts the game loop. */
    public void start() {
        loop = new AnimationTimer() {
            private long last = -1;

            @Override
            public void handle(long now) {
                double dt = last < 0 ? 0 : Math.min(0.05, (now - last) / 1e9);
                last = now;
                if (!game.isPaused()) {
                    time += dt * game.getSpeed();
                    rewardFlash = Math.max(0, rewardFlash - dt);
                }
                game.step(dt);
                playNewSounds();
                draw();
                hud.refresh(game, selected);
            }
        };
        loop.start();
    }

    /**
     * Plays the sound of every effect that appeared this frame (each effect class knows its own
     * sound), and keeps the boss music on while a legendary is on the road.
     */
    private void playNewSounds() {
        if (game.getWave() != lastWave) {
            lastWave = game.getWave();
            SoundManager.play("wavestart"); // the first wave and every wave that starts by itself
        }
        for (AttackEffect e : game.getEffects()) {
            if (e.takeSoundCue()) {
                SoundManager.play(e.getSoundKey());
            }
        }
        boolean bossOnRoad = game.getEnemies().stream().anyMatch(en -> en instanceof Boss);
        SoundManager.playMusic(bossOnRoad ? SoundManager.MUSIC_BOSS : SoundManager.MUSIC_NORMAL);
    }

    private void backToMenu() {
        if (loop != null) {
            loop.stop();
        }
        SoundManager.stopMusic();
        onBackToMenu.run();
    }

    private void handleClick(double x, double y) {
        if (game.isGameOver()) {
            return;
        }
        PokemonSpecies species = hud.getSelectedSpecies();
        if (species != null) {
            if (game.placePokemon(species, x, y)) {
                SoundManager.play("place");
                hud.clearShopSelection();
                return;
            }
            // Not a free spot (another Pokemon, the road, a house ...): stop placing and treat
            // it as a normal click, so the player is never stuck in placing mode.
            cancelPlacing();
        }
        selected = game.pokemonAt(x, y, GameMap.TILE / 2);
    }

    /** Leaves placing mode without placing anything. */
    private void cancelPlacing() {
        hud.clearShopSelection();
    }

    private void draw() {
        GraphicsContext gc = canvas.getGraphicsContext2D();
        double shake = game.getShake();
        gc.save();
        if (shake > 0) {
            gc.translate((Math.random() - 0.5) * 2 * shake, (Math.random() - 0.5) * 2 * shake);
        }
        gc.drawImage(background, 0, 0);
        ambience.drawGround(gc, time);
        for (FirePatch f : game.getFires()) {
            drawFire(gc, f);
        }

        if (selected != null) {
            drawRange(gc, selected.getX(), selected.getY(), selected.getRange(), Color.web("#ffffff", 0.25));
        }
        PokemonSpecies species = hud.getSelectedSpecies();
        if (species != null && mouseX >= 0) {
            Color ghost = game.canPlace(species, mouseX, mouseY) ? Color.web("#ffffff", 0.3) : Color.web("#ff0000", 0.3);
            double gx = mouseX;
            double gy = mouseY;
            if (species.getRole() == logic.pokemon.Role.TANK) {
                // tanks snap to the middle of the road
                var spot = game.getMap().getPath().pointAt(game.getMap().getPath().project(mouseX, mouseY));
                gx = spot.x();
                gy = spot.y();
            }
            drawRange(gc, gx, gy, species.create(gx, gy).getRange(), ghost);
        }

        for (Pokemon p : game.getPokemon()) {
            boolean fainted = p instanceof TankPokemon t && t.isDead();
            gc.setGlobalAlpha(fainted ? 0.45 : 1); // a fainted tank lies there faded
            drawPokemon(gc, p);
            gc.setGlobalAlpha(1);
        }
        for (Enemy e : game.getEnemies()) {
            if (e instanceof Ball ball) {
                drawBall(gc, ball);
            } else if (e instanceof Boss boss) {
                drawBoss(gc, boss);
            }
            if (e.isAsleep()) {
                // Asleep from Sleep Powder: little "z"s floating up beside it
                gc.setFont(Font.font("Consolas", FontWeight.BOLD, 12));
                for (int i = 0; i < 3; i++) {
                    double phase = (time * 0.8 + i / 3.0) % 1;
                    gc.setFill(Color.web("#e1bee7", 1 - phase));
                    gc.fillText(i == 2 ? "Z" : "z", e.getX() + 10 + i * 5 + phase * 6, e.getY() - 10 - phase * 22);
                }
            }
            if (e.isSlowed()) {
                // Frozen by Articuno: an icy ring and a frosty tint
                double r = e instanceof Boss ? 40 : 15;
                gc.setFill(Color.web("#b3e5fc", 0.35));
                gc.fillOval(e.getX() - r, e.getY() - r, 2 * r, 2 * r);
                gc.setStroke(Color.web("#e1f5fe", 0.9));
                gc.setLineWidth(2);
                gc.strokeOval(e.getX() - r, e.getY() - r, 2 * r, 2 * r);
            }
        }
        // Polymorphism: each effect draws itself in its own way.
        for (AttackEffect e : game.getEffects()) {
            e.render(gc);
        }
        // tank health on top of every sprite and move label, so it is never hidden
        for (Pokemon p : game.getPokemon()) {
            if (p instanceof TankPokemon tank) {
                drawTankStatus(gc, tank);
            }
        }
        ambience.drawSky(gc, time);
        drawWeather(gc);
        gc.restore();
        drawUltimateGauge(gc);
        if (rewardFlash > 0) {
            drawBanner(gc, "WAVE " + game.getWave() + "  +" + game.getLastReward() + " COINS", 26, 70);
        }
        if (game.canStartWave() && !game.isPaused()) {
            int next = game.getWave() + 1;
            drawBanner(gc, (next == GameLogic.FINAL_WAVE ? "FINAL WAVE" : "WAVE " + next + " / " + GameLogic.FINAL_WAVE)
                    + " - SPACE: START (+" + GameLogic.coinsForWave(next) + " COINS)", 20, GameMap.HEIGHT - 40);
        }
        if (game.isPaused()) {
            gc.setFill(Color.web("#000000", 0.35));
            gc.fillRect(0, 0, GameMap.WIDTH, GameMap.HEIGHT);
            drawBanner(gc, "PAUSED - press SPACE", 34, GameMap.HEIGHT / 2);
        }
        if (game.isVictory()) {
            gc.setFill(Color.web("#000000", 0.45));
            gc.fillRect(0, 0, GameMap.WIDTH, GameMap.HEIGHT);
            drawBanner(gc, "YOU WIN!", 48, GameMap.HEIGHT / 2 - 30);
            drawBanner(gc, "All " + GameLogic.FINAL_WAVE + " waves cleared with " + game.getLives()
                    + " HP left - MENU to play again", 18, GameMap.HEIGHT / 2 + 45);
        } else if (game.isGameOver()) {
            gc.setFill(Color.web("#000000", 0.6));
            gc.fillRect(0, 0, GameMap.WIDTH, GameMap.HEIGHT);
            drawBanner(gc, "GAME OVER", 48, GameMap.HEIGHT / 2 - 30);
            drawBanner(gc, "You reached wave " + game.getWave() + " of " + GameLogic.FINAL_WAVE
                    + " - MENU to try again", 18, GameMap.HEIGHT / 2 + 45);
        }
    }

    /** A cream FireRed-style box with dark text, centred at height y. */
    private static void drawBanner(GraphicsContext gc, String text, double size, double y) {
        gc.setFont(Font.font("Consolas", FontWeight.BOLD, size));
        double w = text.length() * size * 0.58 + 40;
        double h = size + 22;
        double x = (GameMap.WIDTH - w) / 2;
        gc.setFill(Color.web("#384058"));
        gc.fillRoundRect(x, y - h / 2, w, h, 12, 12);
        gc.setFill(Color.web("#d4553f"));
        gc.fillRoundRect(x + 3, y - h / 2 + 3, w - 6, h - 6, 10, 10);
        gc.setFill(Color.web("#fbf5e6"));
        gc.fillRoundRect(x + 7, y - h / 2 + 7, w - 14, h - 14, 6, 6);
        gc.setFill(Color.web("#383840"));
        gc.setTextAlign(TextAlignment.CENTER);
        gc.fillText(text, GameMap.WIDTH / 2, y + size * 0.35);
        gc.setTextAlign(TextAlignment.LEFT);
    }

    /**
     * The sprite if /sprites/<name> exists, otherwise a circle with the name.
     * Each form is drawn at a size based on its real height (Stage.sizeScale), with its feet on the
     * ground, so a Charizard stands taller than a Charmander. Like an arena game the Pokemon steps
     * toward its target, faces it (sprites face left, so they are mirrored for targets on the right)
     * and bounces and tilts while walking.
     */
    /** Centre and radius of the ultimate gauge (bottom-left corner, always on scenery, never on the road). */
    private static final double GAUGE_X = 52;
    private static final double GAUGE_Y = GameMap.HEIGHT - 52;
    private static final double GAUGE_R = 38;

    /**
     * The legendary bird's gauge: the bird sits faded inside a round window and becomes solid from
     * the bottom up as the gauge fills. When full the rim glows and pulses, waiting for R or a click.
     */
    private void drawUltimateGauge(GraphicsContext gc) {
        UltimateSkill ult = game.getUltimate();
        double fill = game.getUltimateFill();
        boolean ready = game.isUltimateReady();
        double x = GAUGE_X;
        double y = GAUGE_Y;
        double r = GAUGE_R;
        // Pokemon GO team colours of the bird (Mystic blue, Instinct yellow, Valor red): {name, light, dark}
        String[] team = TeamSelect.team(Bird.valueOf(ult.getName().toUpperCase()));
        Color glow = Color.web(team[1]);
        RadialGradient badge = new RadialGradient(0, 0, x - r * 0.2, y - r * 0.3, r * 1.5, false,
                CycleMethod.NO_CYCLE, new Stop(0, Color.WHITE), new Stop(0.25, Color.web(team[1])),
                new Stop(1, Color.web(team[2])));
        if (ready) {
            double pulse = 0.5 + 0.5 * Math.sin(time * 6);
            gc.setFill(Color.web(team[1], 0.3 + 0.35 * pulse));
            gc.fillOval(x - r - 10, y - r - 10, 2 * r + 20, 2 * r + 20);
        }
        gc.setFill(Color.web(Hud.OUTLINE));
        gc.fillOval(x - r - 4, y - r - 4, 2 * r + 8, 2 * r + 8);
        // The team badge: bright team colour with a darker middle so the bird stands out.
        gc.setFill(badge);
        gc.fillOval(x - r, y - r, 2 * r, 2 * r);
        gc.setFill(Color.web(team[2], 0.45));
        gc.fillOval(x - r * 0.78, y - r * 0.78, r * 1.56, r * 1.56);
        // The part of the gauge that is not filled yet (top) is dimmed: a circle cap above the level.
        double level = y + r - 2 * r * fill;
        if (fill < 1) {
            double a0 = Math.asin(Math.max(-1, Math.min(1, (level - y) / r)));
            int n = 24;
            double[] px = new double[n + 1];
            double[] py = new double[n + 1];
            for (int i = 0; i <= n; i++) {
                // from the left end of the level line, over the top, to its right end
                double a = Math.PI - a0 + (Math.PI + 2 * a0) * i / n;
                px[i] = x + r * Math.cos(a);
                py[i] = y + r * Math.sin(a);
            }
            gc.setFill(Color.web("#10141f", 0.7));
            gc.fillPolygon(px, py, n + 1);
        }

        Image img = ResourceLoader.getImage(ult.getSpriteKey());
        Rectangle2D body = ResourceLoader.getContentBounds(ult.getSpriteKey());
        if (img != null && body != null) {
            double scale = Math.min(2 * r * 0.86 / body.getWidth(), 2 * r * 0.86 / body.getHeight());
            double w = body.getWidth() * scale;
            double h = body.getHeight() * scale;
            double left = x - w / 2;
            double top = y - h / 2;
            gc.save();
            gc.setGlobalAlpha(0.3); // the faded bird
            gc.drawImage(img, body.getMinX(), body.getMinY(), body.getWidth(), body.getHeight(), left, top, w, h);
            gc.setGlobalAlpha(1);
            // The filled part of the bird, from the level down: a dark outline first, then the bird
            double from = Math.max(top, level);
            if (from < top + h) {
                double sy = body.getMinY() + (from - top) / scale;
                double sh = body.getMaxY() - sy;
                double dh = top + h - from;
                gc.setEffect(new javafx.scene.effect.ColorAdjust(0, 0, -1, 0)); // black silhouette
                for (double[] d : new double[][] {{-1.5, 0}, {1.5, 0}, {0, -1.5}, {0, 1.5}}) {
                    gc.drawImage(img, body.getMinX(), sy, body.getWidth(), sh, left + d[0], from + d[1], w, dh);
                }
                gc.setEffect(null);
                gc.drawImage(img, body.getMinX(), sy, body.getWidth(), sh, left, from, w, dh);
            }
            gc.restore();
        }
        // Rim: a ring that fills clockwise, gold when ready
        gc.setStroke(Color.web("#3a4256"));
        gc.setLineWidth(5);
        gc.strokeOval(x - r, y - r, 2 * r, 2 * r);
        gc.setStroke(ready ? Color.web("#ffd54f") : glow);
        gc.strokeArc(x - r, y - r, 2 * r, 2 * r, 90, -360 * fill, javafx.scene.shape.ArcType.OPEN);
        // Move name centred above the gauge; below it the percentage, or "PRESS R" once it is full
        gaugeLabel(gc, ult.getMoveName().toUpperCase(), x, y - r - 22, ready ? "#ffd54f" : "#ffffff");
        gaugeLabel(gc, ready ? "PRESS R" : (int) (fill * 100) + "%", x, y + r - 4,
                ready ? "#ffd54f" : "#ffffff");
    }

    /** A small dark label with centred text (used above and below the ultimate gauge). */
    private static void gaugeLabel(GraphicsContext gc, String text, double cx, double top, String color) {
        gc.setFont(Font.font("Consolas", FontWeight.BOLD, 11));
        double tw = text.length() * 6.6 + 12;
        double tx = Math.max(2, cx - tw / 2);
        gc.setFill(Color.web(Hud.OUTLINE));
        gc.fillRoundRect(tx, top, tw, 16, 6, 6);
        gc.setFill(Color.web(color));
        gc.setTextAlign(TextAlignment.CENTER);
        gc.fillText(text, tx + tw / 2, top + 12);
        gc.setTextAlign(TextAlignment.LEFT);
    }

    /** A Moltres fire: a few flickering flame tongues that shrink as it burns out. */
    private void drawFire(GraphicsContext gc, FirePatch f) {
        double s = 0.5 + 0.5 * f.getStrength();
        gc.setFill(Color.web("#ff5722", 0.25 * s));
        gc.fillOval(f.getX() - FirePatch.RADIUS, f.getY() - FirePatch.RADIUS * 0.6,
                2 * FirePatch.RADIUS, 1.2 * FirePatch.RADIUS);
        for (int i = 0; i < 5; i++) {
            double dx = (i - 2) * 8;
            double h = (18 + 8 * Math.sin(time * 12 + i * 1.7 + f.getX())) * s;
            double bx = f.getX() + dx;
            double by = f.getY() + 8;
            gc.setFill(Color.web("#ff7043", 0.9));
            gc.fillPolygon(new double[] {bx - 6, bx, bx + 6}, new double[] {by, by - h, by}, 3);
            gc.setFill(Color.web("#ffd54f", 0.95));
            gc.fillPolygon(new double[] {bx - 3, bx, bx + 3}, new double[] {by, by - h * 0.6, by}, 3);
        }
    }

    /** Glowing rings at the feet while X Attack (red) or X Speed (blue) is on. */
    private void drawBoostRings(GraphicsContext gc, Pokemon p, double cx, double groundY) {
        double pulse = 0.5 + 0.5 * Math.sin(time * 6 + p.getX());
        if (p.getDamageBoost() > 1) {
            gc.setStroke(Color.web("#ff5252", 0.5 + 0.4 * pulse));
            gc.setLineWidth(3);
            gc.strokeOval(cx - 22, groundY - 7, 44, 14);
        }
        if (p.getSpeedBoost() > 1) {
            gc.setStroke(Color.web("#64b5f6", 0.5 + 0.4 * (1 - pulse)));
            gc.setLineWidth(2);
            gc.strokeOval(cx - 27, groundY - 9, 54, 18);
        }
    }

    /** A tank's health bar above it, or a grey "FAINTED" plate with the seconds until it gets up. */
    /**
     * The weather over the map: slanted rain, warm sunlight with rays, or drifting snow,
     * with a label at the top saying what it does.
     */
    private void drawWeather(GraphicsContext gc) {
        logic.game.Weather weather = game.getWeather();
        if (weather == logic.game.Weather.CLEAR) {
            return;
        }
        double w = GameMap.WIDTH;
        double h = GameMap.HEIGHT;
        String label;
        switch (weather) {
            case RAIN -> {
                gc.setFill(Color.web("#1a3a6b", 0.18));
                gc.fillRect(0, 0, w, h);
                gc.setStroke(Color.web("#bbdefb", 0.55));
                gc.setLineWidth(1.5);
                for (int i = 0; i < 140; i++) {
                    double sx = (i * 73.13) % w;
                    double fall = ((i * 37.7) % h + time * 520) % (h + 40) - 20;
                    double dx = sx + fall * 0.25 - (time * 130) % w;
                    double px = ((dx % w) + w) % w;
                    gc.strokeLine(px, fall, px - 5, fall + 14);
                }
                label = "RAIN  -  WATER MOVES x1.5";
            }
            case SUN -> {
                gc.setFill(Color.web("#ff9800", 0.12));
                gc.fillRect(0, 0, w, h);
                gc.setFill(Color.web("#fff59d", 0.10));
                for (int i = 0; i < 6; i++) {
                    double a = Math.toRadians(20 + i * 12 + Math.sin(time * 0.6 + i) * 2);
                    double len = w * 1.4;
                    gc.fillPolygon(new double[]{0, Math.cos(a - 0.04) * len, Math.cos(a + 0.04) * len},
                            new double[]{0, Math.sin(a - 0.04) * len, Math.sin(a + 0.04) * len}, 3);
                }
                gc.setFill(Color.web("#fffde7", 0.35));
                gc.fillOval(-60, -60, 120, 120);
                label = "HARSH SUNLIGHT  -  FIRE MOVES x1.5";
            }
            default -> { // SNOW
                gc.setFill(Color.web("#e3f2fd", 0.16));
                gc.fillRect(0, 0, w, h);
                gc.setFill(Color.web("#ffffff", 0.85));
                for (int i = 0; i < 110; i++) {
                    double fall = ((i * 53.9) % h + time * 45 * (0.6 + (i % 5) * 0.12)) % (h + 10) - 5;
                    double px = ((i * 97.31) % w + Math.sin(time * 1.3 + i) * 12 + w) % w;
                    double r = 1.5 + (i % 3);
                    gc.fillOval(px - r, fall - r, 2 * r, 2 * r);
                }
                label = "SNOW  -  EVERY BALL SLOWER";
            }
        }
        gc.setFont(Font.font("Consolas", FontWeight.BOLD, 12));
        double tw = label.length() * 7.2 + 24;
        double lx = 8; // top-left, clear of the banners in the middle
        gc.setFill(Color.web(Hud.OUTLINE, 0.85));
        gc.fillRoundRect(lx, 6, tw, 22, 10, 10);
        gc.setStroke(Color.web(weather.getColor()));
        gc.setLineWidth(2);
        gc.strokeRoundRect(lx, 6, tw, 22, 10, 10);
        gc.setFill(Color.web(weather.getColor()));
        gc.setTextAlign(TextAlignment.CENTER);
        gc.fillText(label, lx + tw / 2, 21);
        gc.setTextAlign(TextAlignment.LEFT);
    }

    private void drawTankStatus(GraphicsContext gc, TankPokemon tank) {
        double w = 44;
        double x = tank.getX() - w / 2;
        double y = tank.getY() + 22;
        gc.setFill(Color.web(Hud.OUTLINE));
        gc.fillRoundRect(x - 2, y - 2, w + 4, 9, 4, 4);
        if (tank.isDead()) {
            gc.setFill(Color.web("#9e9e9e"));
            gc.fillRoundRect(x, y, w * (1 - tank.getReviveIn() / TankPokemon.REVIVE_TIME), 5, 3, 3);
            gc.setFont(Font.font("Consolas", FontWeight.BOLD, 10));
            gc.setTextAlign(TextAlignment.CENTER);
            gc.setFill(Color.web("#eeeeee"));
            gc.fillText("FAINTED " + (int) Math.ceil(tank.getReviveIn()) + "s", tank.getX(), y + 17);
            gc.setTextAlign(TextAlignment.LEFT);
            return;
        }
        double share = (double) tank.getHp() / tank.getMaxHp();
        gc.setFill(Color.web(share > 0.5 ? "#4fb3ff" : share > 0.25 ? "#ffca28" : "#ef5350"));
        gc.fillRoundRect(x, y, w * share, 5, 3, 3);
    }

    private void drawPokemon(GraphicsContext gc, Pokemon p) {
        Image img = ResourceLoader.getImage(p.getSpriteKey());
        Rectangle2D body = ResourceLoader.getContentBounds(p.getSpriteKey());
        double box = GameMap.TILE * p.getStage().sizeScale();
        double footX = p.getX() + p.getWalkOffsetX() + p.getDrawOffsetX();
        double groundY = p.getY() + p.getWalkOffsetY() + GROUND_OFFSET;
        double bobY = p.isWalking()
                ? -Math.abs(Math.sin(time * 14 + p.getX())) * 4
                : Math.sin(time * 4 + p.getX() * 0.05) * 3;
        double feetY = groundY + bobY + p.getDrawOffsetY();
        double shadowW = box * 0.64;
        drawBoostRings(gc, p, p.getX() + p.getWalkOffsetX(), groundY);
        if (img != null && body != null) {
            // Scale so the Pokemon itself (not the file's empty margin) is box tall; a very wide
            // body (spread wings) is shrunk so it does not cover its neighbours.
            double scale = Math.min(box / body.getHeight(), box * MAX_WIDTH_RATIO / body.getWidth());
            shadowW = Math.min(shadowW, body.getWidth() * scale * 0.8);
            drawShadow(gc, p.getX() + p.getWalkOffsetX(), groundY, shadowW);
            // Dash trail: two faded copies behind the Pokemon while it lunges.
            double lx = p.getDrawOffsetX();
            double ly = p.getDrawOffsetY();
            if (Math.hypot(lx, ly) > 4) {
                for (int i = 1; i <= 2; i++) {
                    gc.setGlobalAlpha(0.35 / i);
                    drawSprite(gc, img, body, scale, p, footX - lx * 0.35 * i, feetY - ly * 0.35 * i, 0);
                }
                gc.setGlobalAlpha(1);
            }
            double tilt = p.isWalking() ? Math.sin(time * 14 + p.getX()) * 7 : 0;
            drawSprite(gc, img, body, scale, p, footX, feetY, tilt);
        } else {
            drawShadow(gc, p.getX() + p.getWalkOffsetX(), groundY, shadowW);
            double left = footX - box / 2;
            double top = feetY - box;
            gc.setFill(Color.web("#fafafa"));
            gc.fillOval(left, top, box, box);
            gc.setStroke(Color.BLACK);
            gc.setLineWidth(1.5);
            gc.strokeOval(left, top, box, box);
            gc.setFill(Color.BLACK);
            gc.fillText(p.getName().substring(0, Math.min(4, p.getName().length())), left + 6, top + box / 2 + 4);
        }
    }

    private static void drawShadow(GraphicsContext gc, double x, double groundY, double w) {
        gc.setFill(Color.web("#000000", 0.22));
        gc.fillOval(x - w / 2, groundY - 5, w, 10);
    }

    /**
     * Draws the whole sprite file scaled by scale, placed so the bottom middle of the Pokemon's
     * body sits on (feetX, feetY); mirrored when facing right and tilted by tilt degrees around
     * the feet. Nothing is cropped, so animation frames that move a little are never cut off.
     */
    private static void drawSprite(GraphicsContext gc, Image img, Rectangle2D body, double scale, Pokemon p,
                                   double feetX, double feetY, double tilt) {
        gc.save();
        gc.translate(feetX, feetY);
        gc.rotate(tilt);
        if (p.isFacingRight()) {
            gc.scale(-1, 1);
        }
        double centerX = body.getMinX() + body.getWidth() / 2;
        gc.drawImage(img, -centerX * scale, -body.getMaxY() * scale, img.getWidth() * scale, img.getHeight() * scale);
        gc.restore();
    }

    /**
     * A legendary boss: its sprite drawn big (2.2 tiles of real body height) facing the way it
     * walks, a red glow under it, and a health bar with its name above.
     */
    private void drawBoss(GraphicsContext gc, Boss boss) {
        String key = boss.getLegendary().getSpriteKey();
        Image img = ResourceLoader.getImage(key);
        Rectangle2D body = ResourceLoader.getContentBounds(key);
        boolean titan = boss.getLegendary().isTitan();
        double box = GameMap.TILE * (titan ? TITAN_SCALE : BOSS_SCALE);
        double feetY = boss.getY() + GROUND_OFFSET + Math.sin(time * 3) * 2;
        double pulse = 0.25 + 0.1 * Math.sin(time * 6);
        gc.setFill(Color.web(titan ? "#d500f9" : "#ff1744", pulse));
        gc.fillOval(boss.getX() - box * 0.5, feetY - 10, box, 20);
        double topY = feetY - box;
        if (img != null && body != null) {
            double scale = Math.min(box / body.getHeight(), box * MAX_WIDTH_RATIO / body.getWidth());
            gc.save();
            gc.translate(boss.getX(), feetY);
            if (!boss.isMovingLeft()) {
                gc.scale(-1, 1); // sprites face left
            }
            double centerX = body.getMinX() + body.getWidth() / 2;
            gc.drawImage(img, -centerX * scale, -body.getMaxY() * scale, img.getWidth() * scale, img.getHeight() * scale);
            gc.restore();
            topY = feetY - body.getHeight() * scale;
        } else {
            gc.setFill(Color.web("#7b1fa2"));
            gc.fillOval(boss.getX() - box / 2, feetY - box, box, box);
        }
        if (boss.isFlashing()) {
            gc.setFill(Color.web("#ffffff", 0.35));
            gc.fillOval(boss.getX() - box * 0.4, feetY - box * 0.9, box * 0.8, box * 0.8);
        }
        double barW = titan ? 140 : 90;
        // Keep the name and bar on screen while the boss is still walking in from the edge.
        double labelX = Math.max(barW / 2 + 4, Math.min(GameMap.WIDTH - barW / 2 - 4, boss.getX()));
        double barY = Math.max(22, topY - 16);
        gc.setFill(Color.web("#141414"));
        gc.fillRect(labelX - barW / 2 - 2, barY - 2, barW + 4, 10);
        gc.setFill(Color.web("#3a4470"));
        gc.fillRect(labelX - barW / 2, barY, barW, 6);
        gc.setFill(Color.web("#e53935"));
        gc.fillRect(labelX - barW / 2, barY, barW * boss.getHp() / boss.getMaxHp(), 6);
        gc.setFont(Font.font("Consolas", FontWeight.BOLD, 12));
        gc.setTextAlign(javafx.scene.text.TextAlignment.CENTER);
        gc.setFill(Color.web("#141414"));
        gc.fillText(boss.getLegendary().getDisplayName().toUpperCase(), labelX + 1, barY - 4);
        gc.setFill(Color.web("#ffcb05"));
        gc.fillText(boss.getLegendary().getDisplayName().toUpperCase(), labelX, barY - 5);
        gc.setTextAlign(javafx.scene.text.TextAlignment.LEFT);
    }

    /**
     * A Poke Ball floating along the road: it bobs and wobbles, has a soft shadow on the ground,
     * and is drawn in the colours and pattern of its kind. Stronger kinds are drawn bigger.
     */
    private void drawBall(GraphicsContext gc, Ball b) {
        BallType type = b.getType();
        double r = ballRadius(type);
        double phase = b.getDistanceTravelled() * 0.03;
        double cx = b.getX();
        double cy = b.getY() - 6 + Math.sin(time * 4 + phase) * 3;
        gc.setFill(Color.web("#000000", 0.2));
        gc.fillOval(b.getX() - r * 0.8, b.getY() + r * 0.55, r * 1.6, r * 0.5);
        gc.save();
        gc.translate(cx, cy);
        gc.rotate(Math.sin(time * 3 + phase) * 12);
        drawBallBody(gc, type, r);
        if (b.isFlashing()) {
            gc.setFill(Color.web("#ffffff", 0.75));
            gc.fillOval(-r, -r, r * 2, r * 2);
        }
        gc.restore();
    }

    /** Radius in pixels: a Poke Ball is 11, growing to 18 for a Master Ball. */
    private static double ballRadius(BallType type) {
        return 11 + type.ordinal() * 0.85;
    }

    /**
     * Draws one ball centred on (0, 0) in the look of its kind (matching the reference sprite
     * sheet): top half, bottom half, the band, the pattern and the button. Pixel style: hard
     * black outline and flat colours with one shine spot.
     */
    private static void drawBallBody(GraphicsContext gc, BallType type, double r) {
        Color black = Color.web("#141414");
        Color white = Color.web("#f4f4f4");
        Color yellow = Color.web("#fcc934");
        Color top = Color.web(type.getColor());
        Color bottom = switch (type) {
            case DUSK, LUXURY -> Color.web("#1c1c1c");
            case QUICK -> Color.web("#1e88e5");
            case BEAST -> Color.web("#283593");
            default -> white;
        };
        Color band = switch (type) {
            case PREMIER -> Color.web("#d32f2f");
            case LUXURY -> Color.web("#c62828");
            case QUICK -> Color.web("#0d47a1");
            default -> black;
        };
        Color button = switch (type) {
            case QUICK, LUXURY -> yellow;
            case BEAST -> Color.web("#b3e5fc");
            default -> Color.web("#dfe6ee");
        };

        // Beast Ball: yellow spikes in an X that stick out past the ball (drawn behind it).
        if (type == BallType.BEAST) {
            gc.setFill(black);
            for (int i = 0; i < 4; i++) {
                double ang = Math.toRadians(45 + 90 * i);
                spike(gc, ang, r * 1.45, r * 0.42);
            }
            gc.setFill(yellow);
            for (int i = 0; i < 4; i++) {
                double ang = Math.toRadians(45 + 90 * i);
                spike(gc, ang, r * 1.3, r * 0.28);
            }
        }
        // Master Ball: pink bumps on the sides of the top half (behind the outline).
        if (type == BallType.MASTER) {
            gc.setFill(black);
            gc.fillOval(-r * 1.15, -r * 0.95, r * 0.85, r * 0.8);
            gc.fillOval(r * 0.3, -r * 0.95, r * 0.85, r * 0.8);
            gc.setFill(Color.web("#f06292"));
            gc.fillOval(-r * 1.05, -r * 0.85, r * 0.65, r * 0.6);
            gc.fillOval(r * 0.4, -r * 0.85, r * 0.65, r * 0.6);
        }

        gc.setFill(black);
        gc.fillOval(-r - 1.5, -r - 1.5, r * 2 + 3, r * 2 + 3);
        gc.setFill(bottom);
        gc.fillOval(-r, -r, r * 2, r * 2);
        gc.setFill(top);
        gc.fillArc(-r, -r, r * 2, r * 2, 0, 180, javafx.scene.shape.ArcType.ROUND);

        switch (type) {
            case GREAT -> {
                // two red fins on the blue top
                gc.setFill(Color.web("#e53935"));
                gc.fillPolygon(new double[]{-r * 0.85, -r * 0.35, -r * 0.2, -r * 0.65},
                        new double[]{-r * 0.45, -r * 0.95, -r * 0.75, -r * 0.3}, 4);
                gc.fillPolygon(new double[]{r * 0.85, r * 0.35, r * 0.2, r * 0.65},
                        new double[]{-r * 0.45, -r * 0.95, -r * 0.75, -r * 0.3}, 4);
            }
            case ULTRA -> {
                // a yellow upside-down U on the black top
                gc.setStroke(yellow);
                gc.setLineWidth(r * 0.28);
                gc.setLineCap(javafx.scene.shape.StrokeLineCap.BUTT);
                gc.strokeArc(-r * 0.62, -r * 0.82, r * 1.24, r * 1.3, 0, 180, javafx.scene.shape.ArcType.OPEN);
                gc.strokeLine(-r * 0.62, -r * 0.17, -r * 0.62, -r * 0.05);
                gc.strokeLine(r * 0.62, -r * 0.17, r * 0.62, -r * 0.05);
            }
            case QUICK -> {
                // yellow rays from the middle on both halves
                gc.setStroke(yellow);
                gc.setLineWidth(r * 0.2);
                for (int i = 0; i < 4; i++) {
                    double ang = Math.toRadians(35 + 110 * (i % 2) + 180 * (i / 2));
                    gc.strokeLine(Math.cos(ang) * r * 0.45, -Math.sin(ang) * r * 0.45,
                            Math.cos(ang) * r * 0.92, -Math.sin(ang) * r * 0.92);
                }
            }
            case DUSK -> {
                gc.setFill(Color.web("#ff9800"));
                double[][] dots = {{-0.6, -0.55}, {-0.15, -0.8}, {0.35, -0.65}, {-0.3, -0.35}, {0.15, -0.38}, {0.6, -0.3}};
                for (double[] d : dots) {
                    gc.fillOval(d[0] * r - r * 0.11, d[1] * r - r * 0.11, r * 0.22, r * 0.22);
                }
            }
            case MASTER -> {
                gc.setFill(Color.WHITE);
                gc.setFont(javafx.scene.text.Font.font("Consolas", FontWeight.BOLD, r * 0.75));
                gc.setTextAlign(javafx.scene.text.TextAlignment.CENTER);
                gc.fillText("M", 0, -r * 0.32);
            }
            default -> { }
        }

        // The band across the middle (red with gold edges on a Luxury Ball).
        if (type == BallType.LUXURY) {
            gc.setFill(Color.web("#f9a825"));
            gc.fillRect(-r, -r * 0.2, r * 2, r * 0.4);
        }
        gc.setFill(band);
        gc.fillRect(-r, -r * 0.12, r * 2, r * 0.24);
        // Button: black ring, then its colour, with a tiny highlight.
        gc.setFill(black);
        gc.fillOval(-r * 0.42, -r * 0.42, r * 0.84, r * 0.84);
        gc.setFill(button);
        gc.fillOval(-r * 0.27, -r * 0.27, r * 0.54, r * 0.54);
        gc.setFill(Color.web("#ffffff", 0.7));
        gc.fillOval(-r * 0.16, -r * 0.18, r * 0.16, r * 0.14);
        // Shine on the top half
        gc.setFill(Color.web("#ffffff", 0.4));
        gc.fillOval(-r * 0.62, -r * 0.8, r * 0.38, r * 0.24);
    }

    /** A long thin diamond pointing out from the centre at angle ang (used for Beast Ball spikes). */
    private static void spike(GraphicsContext gc, double ang, double len, double width) {
        double cx = Math.cos(ang);
        double cy = Math.sin(ang);
        double px = -cy * width / 2;
        double py = cx * width / 2;
        gc.fillPolygon(new double[]{cx * len, cx * len * 0.45 + px, cx * len * 0.3, cx * len * 0.45 - px},
                new double[]{cy * len, cy * len * 0.45 + py, cy * len * 0.3, cy * len * 0.45 - py}, 4);
    }

    private static void drawRange(GraphicsContext gc, double x, double y, double r, Color c) {
        gc.setFill(c);
        gc.fillOval(x - r, y - r, r * 2, r * 2);
    }
}
