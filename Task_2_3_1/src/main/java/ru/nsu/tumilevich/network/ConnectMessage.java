package ru.nsu.tumilevich.network;

/**
 * Message sent by a client immediately after connection.
 */
public class ConnectMessage implements NetworkMessage {
    private static final long serialVersionUID = 1L;

    private final String playerName;

    /**
     * Creates a connection message with the selected player name.
     *
     * @param playerName name displayed above the player's ship
     */
    public ConnectMessage(String playerName) {
        this.playerName = playerName;
    }

    /**
     * Returns the name selected by the player.
     *
     * @return player name
     */
    public String getPlayerName() {
        return playerName;
    }
}
