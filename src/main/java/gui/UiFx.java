package gui;

import javafx.animation.FadeTransition;
import javafx.animation.Interpolator;
import javafx.animation.ParallelTransition;
import javafx.animation.ScaleTransition;
import javafx.animation.SequentialTransition;
import javafx.animation.TranslateTransition;
import javafx.scene.Node;
import javafx.util.Duration;

/**
 * Small animations that make the menus feel smooth, like the menus in the Pokemon games:
 * buttons sink when pressed and spring back, screens fade and slide in, new things pop in.
 * Every method is safe to call more than once on the same node.
 */
public final class UiFx {

    private static final String PRESSABLE = "uifx.pressable";

    private UiFx() {
    }

    /** The node shrinks a little while the mouse is down and springs back (with a tiny bounce). */
    public static void pressable(Node node) {
        if (node.getProperties().containsKey(PRESSABLE)) {
            return;
        }
        node.getProperties().put(PRESSABLE, Boolean.TRUE);
        node.addEventHandler(javafx.scene.input.MouseEvent.MOUSE_PRESSED, e -> {
            if (!node.isDisabled()) {
                scale(node, 0.92, 70, Interpolator.EASE_OUT).play();
            }
        });
        node.addEventHandler(javafx.scene.input.MouseEvent.MOUSE_RELEASED, e -> {
            SequentialTransition spring = new SequentialTransition(
                    scale(node, 1.05, 90, Interpolator.EASE_OUT),
                    scale(node, 1.0, 110, Interpolator.EASE_BOTH));
            spring.play();
        });
    }

    /** A whole screen fades in while sliding up a few pixels. */
    public static void screenIn(Node root) {
        root.setOpacity(0);
        root.setTranslateY(14);
        FadeTransition fade = new FadeTransition(Duration.millis(260), root);
        fade.setToValue(1);
        TranslateTransition slide = new TranslateTransition(Duration.millis(260), root);
        slide.setToY(0);
        slide.setInterpolator(Interpolator.EASE_OUT);
        new ParallelTransition(fade, slide).play();
    }

    /** Something that just appeared grows from a little smaller to full size and fades in. */
    public static void popIn(Node node) {
        node.setScaleX(0.85);
        node.setScaleY(0.85);
        node.setOpacity(0);
        FadeTransition fade = new FadeTransition(Duration.millis(160), node);
        fade.setToValue(1);
        // grow a bit past full size, then settle: a small bounce
        SequentialTransition grow = new SequentialTransition(
                scale(node, 1.06, 150, Interpolator.EASE_OUT),
                scale(node, 1.0, 90, Interpolator.EASE_BOTH));
        new ParallelTransition(fade, grow).play();
    }

    private static ScaleTransition scale(Node node, double to, double ms, Interpolator how) {
        ScaleTransition s = new ScaleTransition(Duration.millis(ms), node);
        s.setToX(to);
        s.setToY(to);
        s.setInterpolator(how);
        return s;
    }
}
