package ru.nsu.tumilevich.client.dto;

/**
 * Render data for one bullet.
 */
public class BulletSnapshot {
    private final double x;
    private final double y;
    private final double radius;

    /**
     * Creates a bullet snapshot.
     *
     * @param x x position
     * @param y y position
     * @param radius render radius
     */
    public BulletSnapshot(double x, double y, double radius) {
        this.x = x;
        this.y = y;
        this.radius = radius;
    }

    public double getX() { return x; }
    public double getY() { return y; }
    public double getRadius() { return radius; }
}
