package ru.nsu.tumilevich.server;

import ru.nsu.tumilevich.network.ConnectMessage;
import ru.nsu.tumilevich.network.DisconnectMessage;
import ru.nsu.tumilevich.network.InputMessage;
import ru.nsu.tumilevich.network.NetworkMessage;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;

/**
 * Handles one connected client socket.
 */
public class ClientHandler implements Runnable {
    private final Socket socket;
    private final String clientId;
    private final GameServer server;
    private ObjectOutputStream out;

    /**
     * Creates a client handler.
     *
     * @param socket client TCP socket
     * @param clientId generated internal client id
     * @param server owner game server
     */
    public ClientHandler(Socket socket, String clientId, GameServer server) {
        this.socket = socket;
        this.clientId = clientId;
        this.server = server;
    }

    /**
     * Reads incoming messages until the client disconnects.
     */
    @Override
    public void run() {
        try {
            out = new ObjectOutputStream(socket.getOutputStream());
            out.flush();

            ObjectInputStream in = new ObjectInputStream(socket.getInputStream());
            while (server.isRunning() && !socket.isClosed()) {
                NetworkMessage message = (NetworkMessage) in.readObject();
                handleMessage(message);
            }
        } catch (Exception exception) {
            System.out.println("Client disconnected: " + clientId);
        } finally {
            server.removeClient(clientId);
            closeSocket();
        }
    }

    /**
     * Sends a message to this client.
     *
     * @param message message to send
     */
    public void sendMessage(NetworkMessage message) {
        try {
            if (out != null) {
                out.reset();
                out.writeObject(message);
                out.flush();
            }
        } catch (IOException exception) {
            server.removeClient(clientId);
            closeSocket();
        }
    }

    private void handleMessage(NetworkMessage message) {
        if (message instanceof ConnectMessage connectMessage) {
            server.connectPlayer(clientId, connectMessage.getPlayerName());
        } else if (message instanceof InputMessage inputMessage) {
            server.updateInput(clientId, inputMessage.getInput());
        } else if (message instanceof DisconnectMessage) {
            server.removeClient(clientId);
            closeSocket();
        }
    }

    private void closeSocket() {
        try {
            socket.close();
        } catch (IOException ignored) {
            System.err.println("Socket close failed: " + ignored.getMessage());
        }
    }
}
