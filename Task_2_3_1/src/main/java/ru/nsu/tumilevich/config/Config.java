package ru.nsu.tumilevich.config;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/**
 * Central game configuration.
 *
 * <p>The default values are loaded from the Groovy-like resource
 * {@code /ru/nsu/tumilevich/config/gameConfig.groovy}. The file is intentionally kept
 * outside the source code so network, gameplay and graphics parameters can be changed
 * without searching constants through the project.</p>
 */
public final class Config {
    private static final String CONFIG_RESOURCE = "/ru/nsu/tumilevich/config/gameConfig.groovy";
    private static final Map<String, String> VALUES = loadValues();

    /** Connects the client to this computer when enabled. */
    public static final boolean LOCALHOST_MODE = getBoolean("localhostMode", true);

    /** IP address used for local single-computer tests. */
    public static final String LOCAL_SERVER_IP = getString("localServerIp", "127.0.0.1");

    /** IP address used when players connect through LAN, VPN or Tailscale. */
    public static final String NETWORK_SERVER_IP = getString("networkServerIp", "100.100.154.104");

    /** Final server IP chosen from local or network mode. */
    public static final String SERVER_IP = LOCALHOST_MODE ? LOCAL_SERVER_IP : NETWORK_SERVER_IP;

    /** TCP port used by the game server. */
    public static final int SERVER_PORT = getInt("serverPort", 5555);

    /** Initial window width before full screen is enabled. */
    public static final double DEFAULT_WINDOW_WIDTH = getDouble("defaultWindowWidth", 1280);

    /** Initial window height before full screen is enabled. */
    public static final double DEFAULT_WINDOW_HEIGHT = getDouble("defaultWindowHeight", 720);

    /** Enables full-screen mode for the game view. */
    public static final boolean FULLSCREEN = getBoolean("fullscreen", true);

    /** Size of the ship sprite in world coordinates. */
    public static final double SHIP_DRAW_SIZE = getDouble("shipDrawSize", 48.0);

    /** Rotation offset needed because the source sprite points upward. */
    public static final double SHIP_SPRITE_ROTATION_OFFSET_DEGREES = getDouble("shipSpriteRotationOffsetDegrees", 90.0);

    /** Width of the player health bar. */
    public static final double HEALTH_BAR_WIDTH = getDouble("healthBarWidth", 56.0);

    /** Height of the player health bar. */
    public static final double HEALTH_BAR_HEIGHT = getDouble("healthBarHeight", 6.0);

    /** Vertical offset of the player health bar above a ship. */
    public static final double HEALTH_BAR_Y_OFFSET = getDouble("healthBarYOffset", 42.0);

    /** Vertical offset of the player name above a ship. */
    public static final double NAME_Y_OFFSET = getDouble("nameYOffset", 50.0);

    /** Coefficient reserved for camera smoothing. */
    public static final double CAMERA_SMOOTHING = getDouble("cameraSmoothing", 0.12);

    /** Width of the game world. */
    public static final int WORLD_WIDTH = getInt("worldWidth", 1920);

    /** Height of the game world. */
    public static final int WORLD_HEIGHT = getInt("worldHeight", 1080);

    /** Thickness of visual borders around the world. */
    public static final double WORLD_WALL_THICKNESS = getDouble("worldWallThickness", 14.0);

    /** Minimal distance from the border for spawning objects. */
    public static final double WORLD_SPAWN_MARGIN = getDouble("worldSpawnMargin", 80.0);

    /** Server update frequency. */
    public static final int SERVER_TICKRATE = getInt("serverTickrate", 60);

    /** Delay between server frames in milliseconds. */
    public static final long SERVER_FRAME_DELAY_MS = 1000L / SERVER_TICKRATE;

    /** Collision radius of a player ship. */
    public static final double PLAYER_RADIUS = getDouble("playerRadius", 24.0);

    /** Player acceleration in world units per second squared. */
    public static final double PLAYER_ACCELERATION = getDouble("playerAcceleration", 700.0);

    /** Base maximum player speed. */
    public static final double PLAYER_BASE_SPEED = getDouble("playerBaseSpeed", 600.0);

    /** Current maximum player speed before temporary multipliers. */
    public static final double PLAYER_MAX_SPEED = PLAYER_BASE_SPEED;

    /** Rotation speed kept for compatibility with keyboard rotation. */
    public static final double PLAYER_ROTATION_SPEED = getDouble("playerRotationSpeed", 240.0);

    /** Drag coefficient used to simulate inertia. */
    public static final double PLAYER_DRAG = getDouble("playerDrag", 2.2);

    /** Velocity value below which the ship is considered stopped. */
    public static final double PLAYER_STOP_EPSILON = getDouble("playerStopEpsilon", 4.0);

    /** Maximum player health. */
    public static final int PLAYER_MAX_HEALTH = getInt("playerMaxHealth", 100);

    /** Speed multiplier applied by a speed power-up. */
    public static final double PLAYER_SPEED_BUFF_MULTIPLIER = getDouble("playerSpeedBuffMultiplier", 1.6);

    /** Damage multiplier applied by a damage power-up. */
    public static final double PLAYER_DAMAGE_BUFF_MULTIPLIER = getDouble("playerDamageBuffMultiplier", 2.0);

    /** Power-up duration in nanoseconds. */
    public static final long PLAYER_BUFF_DURATION_NANOS = getLong("playerBuffDurationNanos", 7_000_000_000L);

    /** Health restored by a health power-up. */
    public static final int HEALTH_POWER_UP_AMOUNT = getInt("healthPowerUpAmount", 30);

    /** Bullet speed in world units per second. */
    public static final double BULLET_SPEED = getDouble("bulletSpeed", 900.0);

    /** Base bullet damage. */
    public static final int BULLET_BASE_DAMAGE = getInt("bulletBaseDamage", 10);

    /** Current bullet damage before temporary multipliers. */
    public static final int BULLET_DAMAGE = BULLET_BASE_DAMAGE;

    /** Distance from the ship center where a bullet appears. */
    public static final double BULLET_SPAWN_OFFSET = getDouble("bulletSpawnOffset", 8.0);

    /** Part of ship velocity inherited by a fired bullet. */
    public static final double BULLET_INHERIT_SHIP_VELOCITY = getDouble("bulletInheritShipVelocity", 0.25);

    /** Cooldown between shots in seconds. */
    public static final double SHOOT_COOLDOWN = getDouble("shootCooldown", 0.15);

    /** Cooldown between shots in nanoseconds. */
    public static final long SHOOT_COOLDOWN_NANOS = (long) (SHOOT_COOLDOWN * 1_000_000_000L);

    /** Maximum amount of power-ups on the map. */
    public static final int MAX_POWER_UPS = getInt("maxPowerUps", 8);

    /** Chance to spawn a power-up on each server tick. */
    public static final double POWER_UP_SPAWN_CHANCE_PER_TICK = getDouble("powerUpSpawnChancePerTick", 0.015);

    /** Score added to a player after destroying another ship. */
    public static final int KILL_SCORE = getInt("killScore", 1);

    private Config() {
        throw new UnsupportedOperationException("Config is a utility class");
    }

    private static Map<String, String> loadValues() {
        Map<String, String> values = new HashMap<>();
        try (InputStream inputStream = Config.class.getResourceAsStream(CONFIG_RESOURCE)) {
            if (inputStream == null) {
                return values;
            }
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(inputStream, StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    parseLine(values, line);
                }
            }
        } catch (Exception exception) {
            System.err.println("Cannot load game config: " + exception.getMessage());
        }
        return values;
    }

    private static void parseLine(Map<String, String> values, String line) {
        String trimmedLine = line.trim();
        if (trimmedLine.isEmpty() || trimmedLine.startsWith("//") || !trimmedLine.contains("=")) {
            return;
        }

        String[] parts = trimmedLine.split("=", 2);
        String key = parts[0].trim();
        String value = parts[1].trim();
        int commentIndex = value.indexOf("//");
        if (commentIndex >= 0) {
            value = value.substring(0, commentIndex).trim();
        }
        value = value.replace("\'", "").replace("\"", "").trim();
        values.put(key, value);
    }

    private static String getString(String key, String defaultValue) {
        return VALUES.getOrDefault(key, defaultValue);
    }

    private static boolean getBoolean(String key, boolean defaultValue) {
        return Boolean.parseBoolean(VALUES.getOrDefault(key, Boolean.toString(defaultValue)));
    }

    private static int getInt(String key, int defaultValue) {
        return Integer.parseInt(VALUES.getOrDefault(key, Integer.toString(defaultValue)));
    }

    private static long getLong(String key, long defaultValue) {
        return Long.parseLong(VALUES.getOrDefault(key, Long.toString(defaultValue)));
    }

    private static double getDouble(String key, double defaultValue) {
        return Double.parseDouble(VALUES.getOrDefault(key, Double.toString(defaultValue)));
    }
}
