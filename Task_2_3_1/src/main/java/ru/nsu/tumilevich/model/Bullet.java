package ru.nsu.tumilevich.model;

/**
 * Projectile created by a ship after a shot.
 */
public class Bullet extends GameEntity {
    private static final long serialVersionUID = 1L;

    private final String ownerId;
    private final Vector2D velocity;
    private final int damage;

    /**
     * Creates a bullet.
     *
     * @param position initial bullet position
     * @param velocity bullet velocity
     * @param ownerId id of the player that fired the bullet
     * @param damage damage dealt on hit
     */
    public Bullet(Vector2D position, Vector2D velocity, String ownerId, int damage) {
        super(position, 5);
        this.velocity = velocity.copy();
        this.ownerId = ownerId;
        this.damage = damage;
    }

    public String getOwnerId() {
        return ownerId;
    }

    public Vector2D getVelocity() {
        return velocity.copy();
    }

    public int getDamage() {
        return damage;
    }

    /**
     * Moves the bullet according to its velocity.
     *
     * @param deltaTime elapsed time in seconds
     */
    public void update(double deltaTime) {
        moveBy(velocity.getX() * deltaTime, velocity.getY() * deltaTime);
    }
}
