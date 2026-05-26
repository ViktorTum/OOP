package ru.nsu.tumilevich.model;

/**
 * Collectable object that temporarily improves or restores a ship.
 */
public class PowerUp extends GameEntity {
    private static final long serialVersionUID = 1L;

    private final Type type;

    /**
     * Creates a power-up.
     *
     * @param position power-up position
     * @param type power-up type
     */
    public PowerUp(Vector2D position, Type type) {
        super(position, 15);
        this.type = type;
    }

    public Type getType() {
        return type;
    }

    /**
     * Available power-up effects.
     */
    public enum Type {
        HEALTH,
        SPEED,
        DAMAGE
    }
}
