package application;

import gui.GameScreen;
import gui.MainMenu;
import gui.LoadingScreen;
import gui.TeamSelect;
import gui.UiFx;
import javafx.application.Application;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;
import logic.game.GameMap;
import logic.ultimate.Bird;
import logic.pokemon.Pokemon;
import logic.pokemon.PokemonSpecies;

import java.util.ArrayList;
import java.util.List;

/**
 * JavaFX application: owns the window and moves between
 * main menu -> team and map select -> game.
 */
public class Main extends Application {

    private Stage stage;

    public static void main(String[] args) {
        launch(args);
    }

    @Override
    public void start(Stage primaryStage) {
        this.stage = primaryStage;
        stage.setTitle("Pokemon Tower Defense");
        stage.setResizable(false);
        showMenu();
        stage.show();
    }

    /** Shows the main menu. */
    public void showMenu() {
        show(new MainMenu(this::showTeamSelect, this::showHowTo, stage::close));
    }

    /** Shows the screen where the player picks 3 Pokemon and a map. */
    /** The How to Play screen (pictures of the game with labels). */
    public void showHowTo() {
        show(new gui.HowToPlay(this::showMenu));
    }

    public void showTeamSelect() {
        show(new TeamSelect(this::startGame, this::showMenu));
    }

    /**
     * Shows the NOW LOADING screen while every picture the team can need is loaded, then starts a
     * game with the chosen team, map and legendary bird.
     */
    public void startGame(List<PokemonSpecies> team, GameMap map, Bird bird) {
        List<String> keys = new ArrayList<>(List.of("coin", bird.create().getSpriteKey()));
        for (PokemonSpecies s : team) {
            for (String form : s.create(0, 0).getAllFormNames()) {
                keys.add(Pokemon.spriteKeyOf(form));
            }
        }
        LoadingScreen loading = new LoadingScreen(keys, () -> {
            GameScreen screen = new GameScreen(map, team, bird, this::showMenu);
            show(screen);
            screen.start();
        });
        show(loading);
        loading.start();
    }

    /** Puts a screen on the window; it fades and slides in so changing screens feels smooth. */
    private void show(Parent root) {
        stage.setScene(new Scene(root));
        UiFx.screenIn(root);
    }
}
