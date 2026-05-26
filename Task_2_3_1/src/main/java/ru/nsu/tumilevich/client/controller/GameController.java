package ru.nsu.tumilevich.client.controller;

import ru.nsu.tumilevich.client.dto.BulletSnapshot;
import ru.nsu.tumilevich.client.dto.GameSnapshot;
import ru.nsu.tumilevich.client.dto.PowerUpSnapshot;
import ru.nsu.tumilevich.client.dto.ShipSnapshot;
import ru.nsu.tumilevich.model.Bullet;
import ru.nsu.tumilevich.model.PowerUp;
import ru.nsu.tumilevich.model.SpaceShip;
import ru.nsu.tumilevich.model.Vector2D;
import ru.nsu.tumilevich.config.Config;
import ru.nsu.tumilevich.model.GameState;
import ru.nsu.tumilevich.network.ConnectMessage;
import ru.nsu.tumilevich.network.InputMessage;
import ru.nsu.tumilevich.network.NetworkMessage;
import ru.nsu.tumilevich.network.PlayerInput;
import ru.nsu.tumilevich.network.StateUpdateMessage;

import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;
import java.util.ArrayList;
import java.util.List;

/**
 * Client-side controller that exchanges data with the game server.
 *
 * <p>This class does not depend on JavaFX. It receives input from the view and updates
 * the last known game state received from the server.</p>
 */
public class GameController {
    private volatile GameState gameState = new GameState();
    private ObjectOutputStream out;
    private boolean connected;

    /**
     * Opens a TCP connection to the server and sends the player name.
     *
     * @param playerName visible player name
     * @return true if the connection was established
     */
    public boolean connect(String playerName) {
        try {
            Socket socket = new Socket(Config.SERVER_IP, Config.SERVER_PORT);
            out = new ObjectOutputStream(socket.getOutputStream());
            out.flush();

            ObjectInputStream in = new ObjectInputStream(socket.getInputStream());
            sendConnect(playerName);
            connected = true;
            startReceiver(in);
            return true;
        } catch (Exception exception) {
            exception.printStackTrace();
            return false;
        }
    }

    /**
     * Returns a lightweight immutable snapshot for the view layer.
     *
     * @return render snapshot built from the latest server state
     */
    public GameSnapshot getSnapshot() {
        GameState state = gameState;
        List<ShipSnapshot> ships = new ArrayList<>();
        List<BulletSnapshot> bullets = new ArrayList<>();
        List<PowerUpSnapshot> powerUps = new ArrayList<>();

        for (SpaceShip ship : state.getPlayers().values()) {
            Vector2D position = ship.getPosition();
            ships.add(new ShipSnapshot(
                    position.getX(),
                    position.getY(),
                    ship.getRotation(),
                    ship.getHealth(),
                    ship.getMaxHealth(),
                    ship.getPlayerName(),
                    ship.getScore()
            ));
        }

        for (Bullet bullet : state.getBullets()) {
            Vector2D position = bullet.getPosition();
            bullets.add(new BulletSnapshot(position.getX(), position.getY(), bullet.getRadius()));
        }

        for (PowerUp powerUp : state.getPowerUps()) {
            Vector2D position = powerUp.getPosition();
            powerUps.add(new PowerUpSnapshot(
                    position.getX(),
                    position.getY(),
                    powerUp.getRadius(),
                    powerUp.getType().name()
            ));
        }

        return new GameSnapshot(ships, bullets, powerUps, state.getWorldWidth(), state.getWorldHeight());
    }

    /**
     * Sends current player input to the server.
     *
     * @param input keyboard, mouse and viewport state
     */
    public void sendInput(PlayerInput input) {
        sendMessage(new InputMessage(input));
    }

    private void sendConnect(String playerName) {
        sendMessage(new ConnectMessage(playerName));
    }

    private void sendMessage(NetworkMessage message) {
        if (out == null) {
            return;
        }

        try {
            out.reset();
            out.writeObject(message);
            out.flush();
        } catch (Exception exception) {
            connected = false;
        }
    }

    private void startReceiver(ObjectInputStream in) {
        Thread receiver = new Thread(() -> {
            try {
                while (connected) {
                    NetworkMessage message = (NetworkMessage) in.readObject();
                    if (message instanceof StateUpdateMessage stateUpdateMessage) {
                        gameState = stateUpdateMessage.getGameState();
                    }
                }
            } catch (Exception exception) {
                connected = false;
                System.err.println("Connection closed: " + exception.getMessage());
            }
        }, "server-listener");
        receiver.setDaemon(true);
        receiver.start();
    }
}
