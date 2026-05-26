package ru.nsu.tumilevich.model;

/**
 * Points assigned to successful checking steps.
 */
public class TaskPoints {
    private double build = 1.0;
    private double javadoc = 1.0;
    private double style = 1.0;
    private double tests = 1.0;

    public double getBuild() {
        return build;
    }

    public void setBuild(double build) {
        this.build = build;
    }

    public double getJavadoc() {
        return javadoc;
    }

    public void setJavadoc(double javadoc) {
        this.javadoc = javadoc;
    }

    public double getStyle() {
        return style;
    }

    public void setStyle(double style) {
        this.style = style;
    }

    public double getTests() {
        return tests;
    }

    public void setTests(double tests) {
        this.tests = tests;
    }
}
