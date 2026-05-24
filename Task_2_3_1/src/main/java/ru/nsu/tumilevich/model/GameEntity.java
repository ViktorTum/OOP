package ru.nsu.tumilevich.model;

import java.io.Serializable;
import java.util.UUID;

/**
 * Base class for all game objects that have an id, position, rotation and collision radius.
 */
public abstract class GameEntity implements Serializable {
    private final String id;
    private Vector2D position;
    private double rotation;
    private final double radius;

    /**
     * Creates a game entity.
     *
     * @param position initial position
     * @param radius collision radius
     */
    protected GameEntity(Vector2D position, double radius) {
        this.id = UUID.randomUUID().toString();
        this.position = position.copy();
        this.radius = radius;
    }

    public String getId() {
        return id;
    }

    /**
     * Returns a copy of entity position to keep the internal state private.
     *
     * @return copied position vector
     */
    public Vector2D getPosition() {
        return position.copy();
    }

    /**
     * Gives subclasses controlled access to the mutable position.
     *
     * @return internal position vector
     */
    protected Vector2D getMutablePosition() {
        return position;
    }

    public double getRotation() {
        return rotation;
    }

    public double getRadius() {
        return radius;
    }

    /**
     * Replaces current position with a copied value.
     *
     * @param position new position
     */
    public void setPosition(Vector2D position) {
        this.position = position.copy();
    }

    public void setRotation(double rotation) {
        this.rotation = rotation;
    }

    /**
     * Moves the entity by the specified delta.
     *
     * @param dx x delta
     * @param dy y delta
     */
    public void moveBy(double dx, double dy) {
        position.add(dx, dy);
    }

    /**
     * Checks circular collision with another entity.
     *
     * @param other another game entity
     * @return true if radii overlap
     */
    public boolean collidesWith(GameEntity other) {
        return position.distance(other.position) <= radius + other.radius;
    }
}
