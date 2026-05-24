package ru.nsu.tumilevich.client.view;

import javafx.fxml.FXML;
import javafx.scene.control.TextField;
import javafx.stage.Stage;
import ru.nsu.tumilevich.client.GameClient;
import ru.nsu.tumilevich.server.GameServer;

/**
 * JavaFX controller for the start menu view.
 */
public class MenuController {
    @FXML
    private TextField nameField;

    /**
     * Starts the client part of the game after pressing the menu button.
     */
    @FXML
    private void onStartGame() {
        GameClient client = GameClient.getInstance();
        if (client == null) {
            client = new GameClient();
        }
        client.setPlayerName(nameField.getText());
        client.startGame((Stage) nameField.getScene().getWindow());
    }

    /**
     * Starts a server in a background daemon thread.
     */
    @FXML
    private void onStartServer() {
        Thread serverThread = new Thread(() -> new GameServer().start(), "local-game-server");
        serverThread.setDaemon(true);
        serverThread.start();
        System.out.println("Server started in background...");
    }
}
