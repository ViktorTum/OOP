package ru.nsu.tumilevich.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class Vector2DTest {
    @Test
    void distanceUsesEuclideanMetric() {
        Vector2D first = new Vector2D(0, 0);
        Vector2D second = new Vector2D(3, 4);

        assertEquals(5.0, first.distance(second));
    }

    @Test
    void addChangesCoordinatesByDelta() {
        Vector2D vector = new Vector2D(10, 20);

        vector.add(5, -3);

        assertEquals(15.0, vector.getX());
        assertEquals(17.0, vector.getY());
    }

    @Test
    void multiplyScalesBothCoordinates() {
        Vector2D vector = new Vector2D(2, -4);

        vector.multiply(3);

        assertEquals(6.0, vector.getX());
        assertEquals(-12.0, vector.getY());
    }
}
