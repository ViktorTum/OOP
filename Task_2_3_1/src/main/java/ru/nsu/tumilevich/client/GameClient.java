package ru.nsu.tumilevich.client;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;
import ru.nsu.tumilevich.client.controller.GameController;
import ru.nsu.tumilevich.client.view.GameView;

/**
 * JavaFX application entry for the client part of the game.
 */
public class GameClient extends Application {
    private static GameClient instance;

    private String playerName = "Player";

    /**
     * Returns the active JavaFX client instance used by FXML controllers.
     *
     * @return current client instance
     */
    public static GameClient getInstance() {
        return instance;
    }

    /**
     * Starts JavaFX and shows the main menu.
     *
     * @param primaryStage primary JavaFX stage
     * @throws Exception when the menu FXML cannot be loaded
     */
    @Override
    public void start(Stage primaryStage) throws Exception {
        instance = this;
        showMenu(primaryStage);
    }

    /**
     * Sets the visible player name. Empty names are replaced by a default value.
     *
     * @param name name entered by the user
     */
    public void setPlayerName(String name) {
        playerName = normalizeName(name);
    }

    /**
     * Loads and displays the start menu scene.
     *
     * @param stage current JavaFX stage
     * @throws Exception when the FXML file cannot be loaded
     */
    public void showMenu(Stage stage) throws Exception {
        FXMLLoader loader = new FXMLLoader(getClass().getResource("/ru/nsu/tumilevich/menu.fxml"));
        Parent root = loader.load();
        stage.setScene(new Scene(root));
        stage.setTitle("Space Shooter Menu");
        stage.show();
    }

    /**
     * Connects to the server and switches the stage to the game view.
     *
     * @param stage current JavaFX stage
     */
    public void startGame(Stage stage) {
        GameController controller = new GameController();
        if (controller.connect(playerName)) {
            new GameView(controller).show(stage);
        } else {
            System.err.println("Failed to connect to server. Is it running?");
        }
    }

    private String normalizeName(String name) {
        if (name == null || name.trim().isEmpty()) {
            return "Player";
        }
        return name.trim();
    }

    /**
     * Starts the JavaFX client application.
     *
     * @param args command line arguments
     */
    public static void main(String[] args) {
        launch(args);
    }
}
