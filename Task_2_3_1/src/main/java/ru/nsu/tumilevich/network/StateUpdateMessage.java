package ru.nsu.tumilevich.network;

import ru.nsu.tumilevich.model.GameState;

/**
 * Message with a full game state snapshot sent from the server to clients.
 */
public class StateUpdateMessage implements NetworkMessage {
    private static final long serialVersionUID = 1L;

    private final GameState gameState;

    /**
     * Creates a state update message.
     *
     * @param gameState current server-side state snapshot
     */
    public StateUpdateMessage(GameState gameState) {
        this.gameState = gameState;
    }

    /**
     * Returns the game state stored in this message.
     *
     * @return game state snapshot
     */
    public GameState getGameState() {
        return gameState;
    }
}
