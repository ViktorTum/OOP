package ru.nsu.tumilevich.client.dto;

import java.util.List;

/**
 * Read-only data prepared by the controller for JavaFX rendering.
 */
public class GameSnapshot {
    private final List<ShipSnapshot> ships;
    private final List<BulletSnapshot> bullets;
    private final List<PowerUpSnapshot> powerUps;
    private final double worldWidth;
    private final double worldHeight;

    /**
     * Creates a render snapshot.
     *
     * @param ships ships to render
     * @param bullets bullets to render
     * @param powerUps power-ups to render
     * @param worldWidth world width
     * @param worldHeight world height
     */
    public GameSnapshot(List<ShipSnapshot> ships, List<BulletSnapshot> bullets,
                        List<PowerUpSnapshot> powerUps, double worldWidth, double worldHeight) {
        this.ships = List.copyOf(ships);
        this.bullets = List.copyOf(bullets);
        this.powerUps = List.copyOf(powerUps);
        this.worldWidth = worldWidth;
        this.worldHeight = worldHeight;
    }

    public List<ShipSnapshot> getShips() {
        return ships;
    }

    public List<BulletSnapshot> getBullets() {
        return bullets;
    }

    public List<PowerUpSnapshot> getPowerUps() {
        return powerUps;
    }

    public double getWorldWidth() {
        return worldWidth;
    }

    public double getWorldHeight() {
        return worldHeight;
    }
}
