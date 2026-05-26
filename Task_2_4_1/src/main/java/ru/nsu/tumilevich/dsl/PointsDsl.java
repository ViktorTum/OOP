package ru.nsu.tumilevich.dsl;

import ru.nsu.tumilevich.model.TaskPoints;
/**
 * Groovy DSL object for points of checking steps.
 */
public class PointsDsl {
    private final TaskPoints points;

    /**
     * Creates points DSL object.
     *
     * @param points mutable points model
     */
    public PointsDsl(TaskPoints points) {
        this.points = points;
    }

    public void build(Number value) {
        points.setBuild(value.doubleValue());
    }

    public void compile(Number value) {
        build(value);
    }

    public void javadoc(Number value) {
        points.setJavadoc(value.doubleValue());
    }

    public void docs(Number value) {
        javadoc(value);
    }

    public void style(Number value) {
        points.setStyle(value.doubleValue());
    }

    public void checkstyle(Number value) {
        style(value);
    }

    public void tests(Number value) {
        points.setTests(value.doubleValue());
    }

    public void test(Number value) {
        tests(value);
    }
}
