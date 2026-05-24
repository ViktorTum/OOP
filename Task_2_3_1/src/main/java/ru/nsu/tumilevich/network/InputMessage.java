package ru.nsu.tumilevich.network;

/**
 * Message with the current keyboard and mouse state of a player.
 */
public class InputMessage implements NetworkMessage {
    private static final long serialVersionUID = 1L;

    private final PlayerInput input;

    /**
     * Creates an input message.
     *
     * @param input current player input snapshot
     */
    public InputMessage(PlayerInput input) {
        this.input = input;
    }

    /**
     * Returns the input snapshot stored in this message.
     *
     * @return player input
     */
    public PlayerInput getInput() {
        return input;
    }
}
