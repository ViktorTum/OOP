package ru.nsu.tumilevich.model;

import org.junit.jupiter.api.Test;
import ru.nsu.tumilevich.config.Config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SpaceShipTest {
    @Test
    void healthIsLimitedByMaxHealth() {
        SpaceShip ship = new SpaceShip(new Vector2D(0, 0), "Player");

        ship.setHealth(Config.PLAYER_MAX_HEALTH + 100);

        assertEquals(Config.PLAYER_MAX_HEALTH, ship.getHealth());
    }

    @Test
    void damageCanKillShip() {
        SpaceShip ship = new SpaceShip(new Vector2D(0, 0), "Player");

        ship.takeDamage(Config.PLAYER_MAX_HEALTH);

        assertTrue(ship.isDead());
    }

    @Test
    void shootingUsesCooldown() {
        SpaceShip ship = new SpaceShip(new Vector2D(0, 0), "Player");
        long now = Config.SHOOT_COOLDOWN_NANOS;

        assertTrue(ship.canShoot(now));
        ship.markShot(now);

        assertFalse(ship.canShoot(now + Config.SHOOT_COOLDOWN_NANOS / 2));
        assertTrue(ship.canShoot(now + Config.SHOOT_COOLDOWN_NANOS));
    }
}
