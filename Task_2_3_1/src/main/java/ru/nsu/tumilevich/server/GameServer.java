package ru.nsu.tumilevich.server;

import ru.nsu.tumilevich.config.Config;
import ru.nsu.tumilevich.model.Bullet;
import ru.nsu.tumilevich.model.GameState;
import ru.nsu.tumilevich.model.PowerUp;
import ru.nsu.tumilevich.model.SpaceShip;
import ru.nsu.tumilevich.model.Vector2D;
import ru.nsu.tumilevich.network.PlayerInput;
import ru.nsu.tumilevich.network.StateUpdateMessage;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Authoritative game server.
 *
 * <p>The server accepts clients, stores the world state, updates movement, bullets and
 * power-ups, then broadcasts state snapshots to every connected client.</p>
 */
public class GameServer {
    private final GameState gameState = new GameState();
    private final Map<String, ClientHandler> clients = new ConcurrentHashMap<>();
    private final Map<String, PlayerInput> latestInputs = new ConcurrentHashMap<>();
    private volatile boolean running = true;

    /**
     * Starts the server socket and the fixed-tick game loop.
     */
    public void start() {
        Thread gameThread = new Thread(this::gameLoop, "game-loop");
        gameThread.setDaemon(true);
        gameThread.start();

        try (ServerSocket serverSocket = new ServerSocket(Config.SERVER_PORT)) {
            System.out.println("Server started on port " + Config.SERVER_PORT);
            while (running) {
                Socket socket = serverSocket.accept();
                String clientId = UUID.randomUUID().toString();
                ClientHandler handler = new ClientHandler(socket, clientId, this);
                clients.put(clientId, handler);
                new Thread(handler, "client-" + clientId).start();
            }
        } catch (IOException exception) {
            System.err.println("Server stopped: " + exception.getMessage());
        }
    }

    /**
     * Returns true while the server main loop is active.
     *
     * @return server state
     */
    public boolean isRunning() {
        return running;
    }

    /**
     * Adds a new player to the world after a connection message.
     *
     * @param clientId internal client id
     * @param rawName player name received from the client
     */
    public void connectPlayer(String clientId, String rawName) {
        String name = normalizePlayerName(rawName);
        synchronized (gameState) {
            gameState.getPlayers().put(clientId, new SpaceShip(randomPosition(), name));
        }
    }

    /**
     * Stores the latest input snapshot from a connected client.
     *
     * @param clientId internal client id
     * @param input player input snapshot
     */
    public void updateInput(String clientId, PlayerInput input) {
        synchronized (gameState) {
            if (gameState.getPlayers().containsKey(clientId)) {
                latestInputs.put(clientId, input);
            }
        }
    }

    /**
     * Removes a disconnected client and its ship from the game.
     *
     * @param clientId internal client id
     */
    public void removeClient(String clientId) {
        clients.remove(clientId);
        latestInputs.remove(clientId);
        synchronized (gameState) {
            gameState.getPlayers().remove(clientId);
        }
    }

    private void gameLoop() {
        long lastTime = System.nanoTime();
        while (running) {
            long now = System.nanoTime();
            double deltaTime = Math.min((now - lastTime) / 1_000_000_000.0, 0.05);
            lastTime = now;

            synchronized (gameState) {
                update(deltaTime, now);
            }
            broadcastState();

            try {
                Thread.sleep(Config.SERVER_FRAME_DELAY_MS);
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
                running = false;
            }
        }
    }

    private void update(double deltaTime, long nowNanos) {
        for (Map.Entry<String, SpaceShip> entry : new HashMap<>(gameState.getPlayers()).entrySet()) {
            SpaceShip ship = entry.getValue();
            ship.updateBuffs(nowNanos);
            applyInput(entry.getKey(), ship, deltaTime, nowNanos);
        }

        updateBullets(deltaTime);
        spawnPowerUpIfNeeded();
        applyPowerUps(nowNanos);
    }

    private void updateBullets(double deltaTime) {
        Iterator<Bullet> bulletIterator = gameState.getBullets().iterator();
        while (bulletIterator.hasNext()) {
            Bullet bullet = bulletIterator.next();
            bullet.update(deltaTime);

            if (isOutsideWorld(bullet.getPosition())) {
                bulletIterator.remove();
                continue;
            }

            for (Map.Entry<String, SpaceShip> entry : gameState.getPlayers().entrySet()) {
                SpaceShip ship = entry.getValue();
                if (!entry.getKey().equals(bullet.getOwnerId()) && bullet.collidesWith(ship)) {
                    ship.takeDamage(bullet.getDamage());
                    bulletIterator.remove();
                    if (ship.isDead()) {
                        SpaceShip killer = gameState.getPlayers().get(bullet.getOwnerId());
                        if (killer != null) {
                            killer.addScore(Config.KILL_SCORE);
                        }
                        respawnPlayer(ship);
                    }
                    break;
                }
            }
        }
    }

    private void spawnPowerUpIfNeeded() {
        if (gameState.getPowerUps().size() < Config.MAX_POWER_UPS
                && Math.random() < Config.POWER_UP_SPAWN_CHANCE_PER_TICK) {
            gameState.getPowerUps().add(new PowerUp(randomPosition(), randomPowerUpType()));
        }
    }

    private void applyPowerUps(long nowNanos) {
        for (SpaceShip ship : gameState.getPlayers().values()) {
            Iterator<PowerUp> powerUpIterator = gameState.getPowerUps().iterator();
            while (powerUpIterator.hasNext()) {
                PowerUp powerUp = powerUpIterator.next();
                if (ship.collidesWith(powerUp)) {
                    applyPowerUp(ship, powerUp, nowNanos);
                    powerUpIterator.remove();
                }
            }
        }
    }

    private boolean isOutsideWorld(Vector2D position) {
        return position.getX() < 0 || position.getX() > gameState.getWorldWidth()
                || position.getY() < 0 || position.getY() > gameState.getWorldHeight();
    }

    private Vector2D randomPosition() {
        double margin = Config.WORLD_SPAWN_MARGIN;
        return new Vector2D(
                margin + Math.random() * (gameState.getWorldWidth() - 2 * margin),
                margin + Math.random() * (gameState.getWorldHeight() - 2 * margin)
        );
    }

    private PowerUp.Type randomPowerUpType() {
        PowerUp.Type[] values = PowerUp.Type.values();
        return values[(int) (Math.random() * values.length)];
    }

    private void applyPowerUp(SpaceShip ship, PowerUp powerUp, long nowNanos) {
        switch (powerUp.getType()) {
            case HEALTH -> ship.setHealth(ship.getHealth() + Config.HEALTH_POWER_UP_AMOUNT);
            case SPEED -> ship.activateSpeedBuff(nowNanos);
            case DAMAGE -> ship.activateDamageBuff(nowNanos);
        }
    }

    private void respawnPlayer(SpaceShip ship) {
        ship.setHealth(ship.getMaxHealth());
        ship.setPosition(randomPosition());
    }

    private void broadcastState() {
        StateUpdateMessage message;
        synchronized (gameState) {
            message = new StateUpdateMessage(gameState);
        }
        for (ClientHandler client : new ArrayList<>(clients.values())) {
            client.sendMessage(message);
        }
    }

    private void applyInput(String playerId, SpaceShip ship, double deltaTime, long nowNanos) {
        PlayerInput input = latestInputs.get(playerId);
        if (input == null) {
            slowDown(ship, deltaTime);
            clampToWorld(ship);
            return;
        }

        gameState.expandWorldTo(input.getViewportWidth(), input.getViewportHeight());

        Vector2D position = ship.getPosition();
        double dx = input.getMouseX() - position.getX();
        double dy = input.getMouseY() - position.getY();
        if (Math.hypot(dx, dy) > 0.001) {
            ship.setRotation(Math.toDegrees(Math.atan2(dy, dx)));
        }

        double angle = Math.toRadians(ship.getRotation());
        double forwardX = Math.cos(angle);
        double forwardY = Math.sin(angle);
        double rightX = -forwardY;
        double rightY = forwardX;

        double inputX = 0;
        double inputY = 0;
        if (input.isUp()) {
            inputX += forwardX;
            inputY += forwardY;
        }
        if (input.isDown()) {
            inputX -= forwardX;
            inputY -= forwardY;
        }
        if (input.isRight()) {
            inputX += rightX;
            inputY += rightY;
        }
        if (input.isLeft()) {
            inputX -= rightX;
            inputY -= rightY;
        }

        Vector2D velocity = ship.getVelocity();
        double inputLength = Math.hypot(inputX, inputY);
        if (inputLength > 0.001) {
            inputX /= inputLength;
            inputY /= inputLength;
            double acceleration = Config.PLAYER_ACCELERATION * ship.getSpeedMultiplier();
            velocity.add(inputX * acceleration * deltaTime, inputY * acceleration * deltaTime);
        } else {
            slowDown(ship, deltaTime);
        }

        limitVelocity(ship);
        ship.moveBy(velocity.getX() * deltaTime, velocity.getY() * deltaTime);
        clampToWorld(ship);

        if (input.isShoot() && ship.canShoot(nowNanos)) {
            shoot(playerId, ship, forwardX, forwardY, velocity, nowNanos);
        }
    }

    private void shoot(String playerId, SpaceShip ship, double forwardX, double forwardY, Vector2D velocity, long nowNanos) {
        double bulletStartOffset = ship.getRadius() + Config.BULLET_SPAWN_OFFSET;
        Vector2D position = ship.getPosition();
        Vector2D bulletPosition = new Vector2D(
                position.getX() + forwardX * bulletStartOffset,
                position.getY() + forwardY * bulletStartOffset
        );
        Vector2D bulletVelocity = new Vector2D(
                forwardX * Config.BULLET_SPEED + velocity.getX() * Config.BULLET_INHERIT_SHIP_VELOCITY,
                forwardY * Config.BULLET_SPEED + velocity.getY() * Config.BULLET_INHERIT_SHIP_VELOCITY
        );
        int damage = (int) Math.round(Config.BULLET_BASE_DAMAGE * ship.getDamageMultiplier());
        gameState.getBullets().add(new Bullet(bulletPosition, bulletVelocity, playerId, damage));
        ship.markShot(nowNanos);
    }

    private void limitVelocity(SpaceShip ship) {
        Vector2D velocity = ship.getVelocity();
        double maxSpeed = Config.PLAYER_BASE_SPEED * ship.getSpeedMultiplier();
        double currentSpeed = Math.hypot(velocity.getX(), velocity.getY());
        if (currentSpeed > maxSpeed) {
            velocity.setX(velocity.getX() / currentSpeed * maxSpeed);
            velocity.setY(velocity.getY() / currentSpeed * maxSpeed);
        }
    }

    private void slowDown(SpaceShip ship, double deltaTime) {
        Vector2D velocity = ship.getVelocity();
        double factor = Math.max(0, 1.0 - Config.PLAYER_DRAG * deltaTime);
        velocity.multiply(factor);
        if (Math.hypot(velocity.getX(), velocity.getY()) < Config.PLAYER_STOP_EPSILON) {
            velocity.setX(0);
            velocity.setY(0);
        }
    }

    private void clampToWorld(SpaceShip ship) {
        Vector2D position = ship.getPosition();
        double radius = ship.getRadius();
        double clampedX = Math.max(radius, Math.min(gameState.getWorldWidth() - radius, position.getX()));
        double clampedY = Math.max(radius, Math.min(gameState.getWorldHeight() - radius, position.getY()));
        if (clampedX != position.getX()) {
            ship.getVelocity().setX(0);
        }
        if (clampedY != position.getY()) {
            ship.getVelocity().setY(0);
        }
        ship.setPosition(new Vector2D(clampedX, clampedY));
    }

    private String normalizePlayerName(String rawName) {
        if (rawName == null || rawName.trim().isEmpty()) {
            return "Player";
        }
        return rawName.trim();
    }

    /**
     * Starts the standalone server application.
     *
     * @param args command line arguments
     */
    public static void main(String[] args) {
        new GameServer().start();
    }
}
