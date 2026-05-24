package ru.nsu.tumilevich.client.dto;

/**
 * Render data for one spaceship.
 */
public class ShipSnapshot {
    private final double x;
    private final double y;
    private final double rotation;
    private final int health;
    private final int maxHealth;
    private final String playerName;
    private final int score;

    /**
     * Creates a ship snapshot.
     *
     * @param x x position
     * @param y y position
     * @param rotation ship rotation in degrees
     * @param health current health
     * @param maxHealth maximum health
     * @param playerName displayed player name
     * @param score player score
     */
    public ShipSnapshot(double x, double y, double rotation, int health, int maxHealth, String playerName, int score) {
        this.x = x;
        this.y = y;
        this.rotation = rotation;
        this.health = health;
        this.maxHealth = maxHealth;
        this.playerName = playerName;
        this.score = score;
    }

    public double getX() { return x; }
    public double getY() { return y; }
    public double getRotation() { return rotation; }
    public int getHealth() { return health; }
    public int getMaxHealth() { return maxHealth; }
    public String getPlayerName() { return playerName; }
    public int getScore() { return score; }
}
