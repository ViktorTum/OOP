package ru.nsu.tumilevich.network;

import java.io.Serializable;

/**
 * Serializable snapshot of keyboard, mouse and viewport data sent from client to server.
 */
public class PlayerInput implements Serializable {
    private static final long serialVersionUID = 1L;

    private boolean up;
    private boolean down;
    private boolean left;
    private boolean right;
    private boolean shoot;
    private double mouseX;
    private double mouseY;
    private double viewportWidth;
    private double viewportHeight;

    public boolean isUp() { return up; }
    public void setUp(boolean up) { this.up = up; }
    public boolean isDown() { return down; }
    public void setDown(boolean down) { this.down = down; }
    public boolean isLeft() { return left; }
    public void setLeft(boolean left) { this.left = left; }
    public boolean isRight() { return right; }
    public void setRight(boolean right) { this.right = right; }
    public boolean isShoot() { return shoot; }
    public void setShoot(boolean shoot) { this.shoot = shoot; }
    public double getMouseX() { return mouseX; }
    public void setMouseX(double mouseX) { this.mouseX = mouseX; }
    public double getMouseY() { return mouseY; }
    public void setMouseY(double mouseY) { this.mouseY = mouseY; }
    public double getViewportWidth() { return viewportWidth; }
    public void setViewportWidth(double viewportWidth) { this.viewportWidth = viewportWidth; }
    public double getViewportHeight() { return viewportHeight; }
    public void setViewportHeight(double viewportHeight) { this.viewportHeight = viewportHeight; }
}
