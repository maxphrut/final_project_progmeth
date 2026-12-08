package gui;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.Text;

/**
 * Title screen in the style of the GBA Pokemon games: a big outlined title on the striped navy
 * page, and a cream menu box whose rows show a red "▶" cursor under the mouse.
 */
public class MainMenu extends VBox {

    public MainMenu(Runnable onPlay, Runnable onHowTo, Runnable onExit) {
        setAlignment(Pos.CENTER);
        setSpacing(14);
        setPrefSize(GameScreen.WIDTH, GameScreen.HEIGHT);
        setStyle(TeamSelect.stripes());

        StackPane ball = TeamSelect.pokeBall(30, null);
        TeamSelect.bob(ball, 0);
        Text title = TeamSelect.outlinedTitle("POKEMON", 72, "#ffcb05", "#2a5ab0");
        Text sub = TeamSelect.outlinedTitle("TOWER DEFENSE", 32, "#ffffff", TeamSelect.RED);
        VBox.setMargin(sub, new Insets(0, 0, 10, 0));

        Button play = menuRow("PLAY");
        play.setOnAction(e -> onPlay.run());
        Button howTo = menuRow("HOW TO PLAY");
        howTo.setOnAction(e -> onHowTo.run()); // its own screen with pictures (HowToPlay)
        Button exit = menuRow("EXIT");
        exit.setOnAction(e -> onExit.run());

        VBox menu = new VBox(2, play, howTo, exit);
        menu.setPadding(new Insets(12, 14, 12, 14));
        menu.setMaxWidth(300);
        menu.setStyle(TeamSelect.panel());

        getChildren().addAll(ball, title, sub, menu);
    }

    /** One menu row: dark text on cream, a red ▶ cursor and a soft highlight under the mouse. */
    static Button menuRow(String text) {
        Label arrow = new Label("▶");
        arrow.setTextFill(Color.web(TeamSelect.RED));
        arrow.setOpacity(0);
        Button b = new Button(text, arrow);
        b.setMaxWidth(Double.MAX_VALUE);
        b.setAlignment(Pos.CENTER_LEFT);
        b.setGraphicTextGap(10);
        b.setFont(Font.font("Consolas", FontWeight.BOLD, 20));
        b.setTextFill(Color.web(TeamSelect.INK));
        b.setEffect(TeamSelect.shadow("#d8d8c8", 1));
        String base = "-fx-cursor: hand; -fx-padding: 6 12 6 12; -fx-background-radius: 5;";
        b.setStyle(base + "-fx-background-color: transparent;");
        b.hoverProperty().addListener((o, was, now) -> {
            arrow.setOpacity(now ? 1 : 0);
            b.setStyle(base + "-fx-background-color: " + (now ? "rgba(104,120,168,0.18)" : "transparent") + ";");
        });
        UiFx.pressable(b);
        return b;
    }
}
