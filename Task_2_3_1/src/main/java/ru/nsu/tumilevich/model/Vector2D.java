package ru.nsu.tumilevich.model;

import java.io.Serializable;

/**
 * Mutable two-dimensional vector used for coordinates and velocity.
 */
public class Vector2D implements Serializable {
    private static final long serialVersionUID = 1L;

    private double x;
    private double y;

    /**
     * Creates a vector with the specified coordinates.
     *
     * @param x x coordinate
     * @param y y coordinate
     */
    public Vector2D(double x, double y) {
        this.x = x;
        this.y = y;
    }

    public double getX() {
        return x;
    }

    public double getY() {
        return y;
    }

    public void setX(double x) {
        this.x = x;
    }

    public void setY(double y) {
        this.y = y;
    }

    /**
     * Adds the specified delta to this vector.
     *
     * @param dx x delta
     * @param dy y delta
     */
    public void add(double dx, double dy) {
        x += dx;
        y += dy;
    }

    /**
     * Multiplies both vector coordinates by a scalar.
     *
     * @param scalar multiplier
     */
    public void multiply(double scalar) {
        x *= scalar;
        y *= scalar;
    }

    /**
     * Computes Euclidean distance to another vector.
     *
     * @param other second vector
     * @return distance between two vectors
     */
    public double distance(Vector2D other) {
        double dx = x - other.x;
        double dy = y - other.y;
        return Math.sqrt(dx * dx + dy * dy);
    }

    /**
     * Creates an independent copy of this vector.
     *
     * @return copied vector
     */
    public Vector2D copy() {
        return new Vector2D(x, y);
    }
}
