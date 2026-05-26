package ru.nsu.tumilevich.model;

import ru.nsu.tumilevich.config.Config;

/**
 * Player-controlled spaceship with health, score, velocity and temporary buffs.
 */
public class SpaceShip extends GameEntity {
    private static final long serialVersionUID = 1L;

    private int health;
    private final String playerName;
    private int score;
    private double speedMultiplier = 1.0;
    private double damageMultiplier = 1.0;
    private long speedBuffUntilNanos;
    private long damageBuffUntilNanos;
    private long lastShotNanos;
    private final Vector2D velocity = new Vector2D(0, 0);

    /**
     * Creates a player ship.
     *
     * @param position initial ship position
     * @param playerName visible player name
     */
    public SpaceShip(Vector2D position, String playerName) {
        super(position, Config.PLAYER_RADIUS);
        this.health = Config.PLAYER_MAX_HEALTH;
        this.playerName = playerName;
    }

    public int getHealth() { return health; }
    public int getMaxHealth() { return Config.PLAYER_MAX_HEALTH; }
    public String getPlayerName() { return playerName; }
    public int getScore() { return score; }
    public double getSpeedMultiplier() { return speedMultiplier; }
    public double getDamageMultiplier() { return damageMultiplier; }
    public Vector2D getVelocity() { return velocity; }
    public boolean isDead() { return health <= 0; }

    /**
     * Sets health and keeps it inside the valid range.
     *
     * @param health new health value
     */
    public void setHealth(int health) {
        this.health = Math.min(Config.PLAYER_MAX_HEALTH, Math.max(0, health));
    }

    /**
     * Adds points to this player's score.
     *
     * @param points score delta
     */
    public void addScore(int points) {
        score += points;
    }

    /**
     * Applies damage to the ship.
     *
     * @param damage amount of damage
     */
    public void takeDamage(int damage) {
        setHealth(health - damage);
    }

    /**
     * Activates a temporary speed buff.
     *
     * @param nowNanos current server time in nanoseconds
     */
    public void activateSpeedBuff(long nowNanos) {
        speedMultiplier = Config.PLAYER_SPEED_BUFF_MULTIPLIER;
        speedBuffUntilNanos = nowNanos + Config.PLAYER_BUFF_DURATION_NANOS;
    }

    /**
     * Activates a temporary damage buff.
     *
     * @param nowNanos current server time in nanoseconds
     */
    public void activateDamageBuff(long nowNanos) {
        damageMultiplier = Config.PLAYER_DAMAGE_BUFF_MULTIPLIER;
        damageBuffUntilNanos = nowNanos + Config.PLAYER_BUFF_DURATION_NANOS;
    }

    /**
     * Disables expired buffs.
     *
     * @param nowNanos current server time in nanoseconds
     */
    public void updateBuffs(long nowNanos) {
        if (speedBuffUntilNanos > 0 && nowNanos >= speedBuffUntilNanos) {
            speedMultiplier = 1.0;
            speedBuffUntilNanos = 0;
        }
        if (damageBuffUntilNanos > 0 && nowNanos >= damageBuffUntilNanos) {
            damageMultiplier = 1.0;
            damageBuffUntilNanos = 0;
        }
    }

    /**
     * Checks whether the ship may shoot now.
     *
     * @param nowNanos current server time in nanoseconds
     * @return true when cooldown has expired
     */
    public boolean canShoot(long nowNanos) {
        return nowNanos - lastShotNanos >= Config.SHOOT_COOLDOWN_NANOS;
    }

    /**
     * Saves the time of the latest shot.
     *
     * @param nowNanos current server time in nanoseconds
     */
    public void markShot(long nowNanos) {
        lastShotNanos = nowNanos;
    }
}
