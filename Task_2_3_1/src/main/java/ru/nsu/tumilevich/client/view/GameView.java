package ru.nsu.tumilevich.client.view;

import javafx.animation.AnimationTimer;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.image.Image;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.stage.Stage;
import ru.nsu.tumilevich.client.controller.GameController;
import ru.nsu.tumilevich.client.dto.BulletSnapshot;
import ru.nsu.tumilevich.client.dto.GameSnapshot;
import ru.nsu.tumilevich.client.dto.PowerUpSnapshot;
import ru.nsu.tumilevich.client.dto.ShipSnapshot;
import ru.nsu.tumilevich.config.Config;
import ru.nsu.tumilevich.network.PlayerInput;

import java.util.HashSet;
import java.util.Set;

/**
 * JavaFX view responsible for input processing and rendering the game canvas.
 */
public class GameView {
    private final GameController controller;
    private final Set<KeyCode> pressedKeys = new HashSet<>();

    private Image shipImage;
    private double mouseX;
    private double mouseY;
    private double canvasWidth = Config.DEFAULT_WINDOW_WIDTH;
    private double canvasHeight = Config.DEFAULT_WINDOW_HEIGHT;
    private boolean mouseShootPressed;

    /**
     * Creates the game view.
     *
     * @param controller controller used to send input and read server state
     */
    public GameView(GameController controller) {
        this.controller = controller;
    }

    /**
     * Builds the JavaFX scene, registers input handlers and starts the render loop.
     *
     * @param stage JavaFX stage where the game is displayed
     */
    public void show(Stage stage) {
        loadImages();

        Canvas canvas = new Canvas();
        GraphicsContext graphicsContext = canvas.getGraphicsContext2D();
        StackPane root = new StackPane(canvas);
        Scene scene = new Scene(root, Config.DEFAULT_WINDOW_WIDTH, Config.DEFAULT_WINDOW_HEIGHT);

        canvas.widthProperty().bind(root.widthProperty());
        canvas.heightProperty().bind(root.heightProperty());
        setupInputHandlers(scene);

        new AnimationTimer() {
            @Override
            public void handle(long now) {
                updateInput();
                render(graphicsContext);
            }
        }.start();

        stage.setScene(scene);
        stage.setTitle("Space Shooter Multiplayer");
        stage.setFullScreenExitHint("Нажмите ESC для выхода из полноэкранного режима");
        stage.setFullScreen(Config.FULLSCREEN);
        stage.setMaximized(true);
        stage.show();
    }

    private void loadImages() {
        try {
            var resource = getClass().getResourceAsStream("/sprites/spaceship.png");
            if (resource != null) {
                shipImage = new Image(resource);
            } else {
                System.err.println("Ship image NOT found at /sprites/spaceship.png");
            }
        } catch (Exception exception) {
            System.err.println("Error loading ship image: " + exception.getMessage());
        }
    }

    private void setupInputHandlers(Scene scene) {
        scene.setOnKeyPressed(event -> pressedKeys.add(event.getCode()));
        scene.setOnKeyReleased(event -> pressedKeys.remove(event.getCode()));
        scene.setOnMouseMoved(event -> {
            mouseX = event.getX();
            mouseY = event.getY();
        });
        scene.setOnMouseDragged(event -> {
            mouseX = event.getX();
            mouseY = event.getY();
        });
        scene.setOnMousePressed(event -> mouseShootPressed = true);
        scene.setOnMouseReleased(event -> mouseShootPressed = false);
    }

    private void updateInput() {
        GameSnapshot state = controller.getSnapshot();
        double worldWidth = Math.max(1, state.getWorldWidth());
        double worldHeight = Math.max(1, state.getWorldHeight());
        double scaleX = canvasWidth / worldWidth;
        double scaleY = canvasHeight / worldHeight;

        PlayerInput input = new PlayerInput();
        input.setUp(pressedKeys.contains(KeyCode.W) || pressedKeys.contains(KeyCode.UP));
        input.setDown(pressedKeys.contains(KeyCode.S) || pressedKeys.contains(KeyCode.DOWN));
        input.setLeft(pressedKeys.contains(KeyCode.A) || pressedKeys.contains(KeyCode.LEFT));
        input.setRight(pressedKeys.contains(KeyCode.D) || pressedKeys.contains(KeyCode.RIGHT));
        input.setShoot(mouseShootPressed || pressedKeys.contains(KeyCode.SPACE));
        input.setViewportWidth(Math.max(1, canvasWidth));
        input.setViewportHeight(Math.max(1, canvasHeight));
        input.setMouseX(mouseX / Math.max(0.0001, scaleX));
        input.setMouseY(mouseY / Math.max(0.0001, scaleY));

        controller.sendInput(input);
    }

    private void render(GraphicsContext graphicsContext) {
        double width = graphicsContext.getCanvas().getWidth();
        double height = graphicsContext.getCanvas().getHeight();
        canvasWidth = width;
        canvasHeight = height;

        graphicsContext.setTransform(1, 0, 0, 1, 0, 0);
        graphicsContext.setFill(Color.BLACK);
        graphicsContext.fillRect(0, 0, width, height);

        GameSnapshot state = controller.getSnapshot();
        double worldWidth = Math.max(1, state.getWorldWidth());
        double worldHeight = Math.max(1, state.getWorldHeight());
        double scaleX = width / worldWidth;
        double scaleY = height / worldHeight;

        graphicsContext.save();
        graphicsContext.scale(scaleX, scaleY);

        drawWorldBounds(graphicsContext, worldWidth, worldHeight);
        drawPowerUps(graphicsContext, state);
        drawBullets(graphicsContext, state);
        drawShips(graphicsContext, state);

        graphicsContext.restore();
    }

    private void drawPowerUps(GraphicsContext graphicsContext, GameSnapshot state) {
        for (PowerUpSnapshot powerUp : state.getPowerUps()) {
            graphicsContext.setFill(powerUpColor(powerUp));
            graphicsContext.fillOval(
                    powerUp.getX() - powerUp.getRadius(),
                    powerUp.getY() - powerUp.getRadius(),
                    powerUp.getRadius() * 2,
                    powerUp.getRadius() * 2
            );
            graphicsContext.setFill(Color.BLACK);
            graphicsContext.fillText(
                    powerUp.getType().substring(0, 1),
                    powerUp.getX() - 4,
                    powerUp.getY() + 4
            );
        }
    }

    private void drawBullets(GraphicsContext graphicsContext, GameSnapshot state) {
        graphicsContext.setFill(Color.WHITE);
        for (BulletSnapshot bullet : state.getBullets()) {
            graphicsContext.fillOval(
                    bullet.getX() - bullet.getRadius(),
                    bullet.getY() - bullet.getRadius(),
                    bullet.getRadius() * 2,
                    bullet.getRadius() * 2
            );
        }
    }

    private void drawShips(GraphicsContext graphicsContext, GameSnapshot state) {
        for (ShipSnapshot ship : state.getShips()) {
            drawShip(graphicsContext, ship);
            drawPlayerInfo(graphicsContext, ship);
        }
    }

    private void drawShip(GraphicsContext graphicsContext, ShipSnapshot ship) {
        graphicsContext.save();
        graphicsContext.translate(ship.getX(), ship.getY());
        graphicsContext.rotate(ship.getRotation() + Config.SHIP_SPRITE_ROTATION_OFFSET_DEGREES);

        if (shipImage != null) {
            graphicsContext.drawImage(
                    shipImage,
                    -Config.SHIP_DRAW_SIZE / 2,
                    -Config.SHIP_DRAW_SIZE / 2,
                    Config.SHIP_DRAW_SIZE,
                    Config.SHIP_DRAW_SIZE
            );
        } else {
            graphicsContext.setFill(Color.BLUE);
            graphicsContext.fillPolygon(new double[]{-15, 20, -15}, new double[]{-15, 0, 15}, 3);
        }

        graphicsContext.restore();
    }

    private void drawPlayerInfo(GraphicsContext graphicsContext, ShipSnapshot ship) {
        double x = ship.getX();
        double y = ship.getY();

        graphicsContext.setFill(Color.RED);
        graphicsContext.fillRect(
                x - Config.HEALTH_BAR_WIDTH / 2,
                y - Config.HEALTH_BAR_Y_OFFSET,
                Config.HEALTH_BAR_WIDTH,
                Config.HEALTH_BAR_HEIGHT
        );
        graphicsContext.setFill(Color.LIME);
        graphicsContext.fillRect(
                x - Config.HEALTH_BAR_WIDTH / 2,
                y - Config.HEALTH_BAR_Y_OFFSET,
                Config.HEALTH_BAR_WIDTH * (ship.getHealth() / (double) ship.getMaxHealth()),
                Config.HEALTH_BAR_HEIGHT
        );
        graphicsContext.setFill(Color.WHITE);
        graphicsContext.fillText(
                ship.getPlayerName() + " (" + ship.getScore() + ")",
                x - Config.HEALTH_BAR_WIDTH / 2,
                y - Config.NAME_Y_OFFSET
        );
    }

    private void drawWorldBounds(GraphicsContext graphicsContext, double worldWidth, double worldHeight) {
        double wall = Config.WORLD_WALL_THICKNESS;
        graphicsContext.setFill(Color.rgb(55, 55, 75));
        graphicsContext.fillRect(0, 0, worldWidth, wall);
        graphicsContext.fillRect(0, worldHeight - wall, worldWidth, wall);
        graphicsContext.fillRect(0, 0, wall, worldHeight);
        graphicsContext.fillRect(worldWidth - wall, 0, wall, worldHeight);

        graphicsContext.setStroke(Color.rgb(125, 125, 170));
        graphicsContext.setLineWidth(3);
        graphicsContext.strokeRect(wall / 2.0, wall / 2.0, worldWidth - wall, worldHeight - wall);
    }

    private Color powerUpColor(PowerUpSnapshot powerUp) {
        return switch (powerUp.getType()) {
            case "HEALTH" -> Color.LIMEGREEN;
            case "SPEED" -> Color.DEEPSKYBLUE;
            case "DAMAGE" -> Color.ORANGE;
            default -> Color.WHITE;
        };
    }
}
