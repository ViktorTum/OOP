package ru.nsu.tumilevich;

import javafx.application.Application;
import ru.nsu.tumilevich.client.GameClient;

/**
 * Main launcher for the JavaFX client application.
 */
public final class Main {

    private Main() {
        throw new UnsupportedOperationException("Main is a utility class");
    }

    /**
     * Starts the game client.
     *
     * @param args command line arguments
     */
    public static void main(String[] args) {
        Application.launch(GameClient.class, args);
    }
}
