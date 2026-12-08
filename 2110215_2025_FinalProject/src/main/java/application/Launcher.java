package application;

/**
 * Entry point for the runnable jar.
 * A class that does not extend {@link javafx.application.Application} must start the app,
 * otherwise a single fat jar refuses to launch JavaFX from the classpath.
 */
public class Launcher {
    public static void main(String[] args) {
        Main.main(args);
    }
}
