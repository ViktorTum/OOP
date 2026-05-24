package ru.nsu.tumilevich.model;

import ru.nsu.tumilevich.config.Config;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Serializable state of the whole game world.
 */
public class GameState implements Serializable {
    private static final long serialVersionUID = 1L;

    private final Map<String, SpaceShip> players = new HashMap<>();
    private final List<Bullet> bullets = new ArrayList<>();
    private final List<PowerUp> powerUps = new ArrayList<>();
    private double worldWidth = Config.WORLD_WIDTH;
    private double worldHeight = Config.WORLD_HEIGHT;

    public Map<String, SpaceShip> getPlayers() {
        return players;
    }

    public List<Bullet> getBullets() {
        return bullets;
    }

    public List<PowerUp> getPowerUps() {
        return powerUps;
    }

    public double getWorldWidth() {
        return worldWidth;
    }

    public double getWorldHeight() {
        return worldHeight;
    }

    /**
     * Expands the world if a connected client has a larger viewport.
     *
     * @param width requested width
     * @param height requested height
     */
    public void expandWorldTo(double width, double height) {
        if (width > 0) {
            worldWidth = Math.max(worldWidth, width);
        }
        if (height > 0) {
            worldHeight = Math.max(worldHeight, height);
        }
    }
}
