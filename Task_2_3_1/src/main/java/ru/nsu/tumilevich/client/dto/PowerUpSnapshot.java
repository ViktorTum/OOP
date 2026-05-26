package ru.nsu.tumilevich.client.dto;

/**
 * Render data for one power-up.
 */
public class PowerUpSnapshot {
    private final double x;
    private final double y;
    private final double radius;
    private final String type;

    /**
     * Creates a power-up snapshot.
     *
     * @param x x position
     * @param y y position
     * @param radius render radius
     * @param type power-up type name
     */
    public PowerUpSnapshot(double x, double y, double radius, String type) {
        this.x = x;
        this.y = y;
        this.radius = radius;
        this.type = type;
    }

    public double getX() { return x; }
    public double getY() { return y; }
    public double getRadius() { return radius; }
    public String getType() { return type; }
}
