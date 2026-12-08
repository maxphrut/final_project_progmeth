package gui;

import javafx.animation.AnimationTimer;
import javafx.animation.Interpolator;
import javafx.animation.RotateTransition;
import javafx.geometry.Pos;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.Text;
import javafx.util.Duration;
import sharedobject.ResourceLoader;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Random;

/**
 * "NOW (spinning Poke Ball) LOADING" between the team select and the game, in the style of the
 * Pokemon games: a dark tiled background, a black band across the middle and a red and white
 * Poke Ball turning between the two words.
 * <p>
 * While it shows, it really loads: every picture the chosen team can need is read once (one per
 * frame, so the ball keeps spinning), so the game does not stutter the first time a Pokemon
 * evolves. It stays at least {@link #MIN_SECONDS} so it does not just flash.
 */
public class LoadingScreen extends StackPane {

    /** Shortest time the screen stays up. */
    public static final double MIN_SECONDS = 1.2;

    private final Deque<String> toLoad;
    private final Runnable onDone;
    private final RotateTransition spin;
    private AnimationTimer loader;

    /** keys = sprite names to load; onDone runs once when everything is loaded. */
    public LoadingScreen(List<String> keys, Runnable onDone) {
        this.toLoad = new ArrayDeque<>(keys);
        this.onDone = onDone;
        setPrefSize(GameScreen.WIDTH, GameScreen.HEIGHT);

        Canvas background = new Canvas(GameScreen.WIDTH, GameScreen.HEIGHT);
        drawTiles(background.getGraphicsContext2D());

        Rectangle band = new Rectangle(GameScreen.WIDTH, 72, Color.BLACK);

        StackPane ball = TeamSelect.pokeBall(48, null);
        spin = new RotateTransition(Duration.seconds(1.1), ball);
        spin.setByAngle(360);
        spin.setCycleCount(RotateTransition.INDEFINITE);
        spin.setInterpolator(Interpolator.LINEAR);

        HBox row = new HBox(16, word("NOW"), ball, word("LOADING"));
        row.setAlignment(Pos.CENTER);
        getChildren().addAll(background, band, row);
    }

    private static Text word(String s) {
        Text t = new Text(s);
        t.setFont(Font.font("Arial", FontWeight.BLACK, 40));
        t.setFill(Color.web("#4a4a4a"));
        return t;
    }

    /** Dark grey tiles split into triangles of slightly different shades. */
    private static void drawTiles(GraphicsContext gc) {
        Random r = new Random(5);
        double size = 40;
        for (double y = 0; y < GameScreen.HEIGHT; y += size) {
            for (double x = 0; x < GameScreen.WIDTH; x += size) {
                gc.setFill(Color.gray(0.13 + r.nextDouble() * 0.03));
                gc.fillPolygon(new double[] {x, x + size, x}, new double[] {y, y, y + size}, 3);
                gc.setFill(Color.gray(0.13 + r.nextDouble() * 0.03));
                gc.fillPolygon(new double[] {x + size, x + size, x}, new double[] {y, y + size, y + size}, 3);
            }
        }
    }

    /** Starts spinning and loading; call once the screen is on the stage. */
    public void start() {
        spin.play();
        loader = new AnimationTimer() {
            private long first = -1;

            @Override
            public void handle(long now) {
                if (first < 0) {
                    first = now;
                }
                if (!toLoad.isEmpty()) {
                    String key = toLoad.poll();
                    ResourceLoader.getImage(key);
                    ResourceLoader.getContentBounds(key);
                } else if ((now - first) / 1e9 >= MIN_SECONDS) {
                    stop();
                    spin.stop();
                    onDone.run();
                }
            }
        };
        loader.start();
    }

    /** How many pictures are still waiting to be loaded. */
    public int getRemaining() {
        return toLoad.size();
    }
}
