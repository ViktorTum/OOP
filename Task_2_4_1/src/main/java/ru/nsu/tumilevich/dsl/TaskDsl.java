package ru.nsu.tumilevich.dsl;

import ru.nsu.tumilevich.model.CourseTask;

import groovy.lang.Closure;

/**
 * Groovy DSL object for one OOP task.
 */
public class TaskDsl {
    private final CourseTask task;

    /**
     * Creates task DSL object.
     *
     * @param task mutable task model
     */
    public TaskDsl(CourseTask task) {
        this.task = task;
    }

    public void title(String value) {
        task.setTitle(value);
    }

    public void name(String value) {
        title(value);
    }

    public void maxScore(Number value) {
        task.setMaxScore(value.doubleValue());
    }

    public void deadline(String value) {
        task.setDeadline(value);
    }

    public void dir(String value) {
        task.setDirectory(value);
    }

    public void path(String value) {
        dir(value);
    }

    public void buildCommand(String value) {
        task.setBuildCommand(value);
    }

    public void compileCommand(String value) {
        buildCommand(value);
    }

    public void javadocCommand(String value) {
        task.setJavadocCommand(value);
    }

    public void docsCommand(String value) {
        javadocCommand(value);
    }

    public void styleCommand(String value) {
        task.setStyleCommand(value);
    }

    public void checkstyleCommand(String value) {
        styleCommand(value);
    }

    public void testCommand(String value) {
        task.setTestCommand(value);
    }

    public void points(Closure<?> closure) {
        ConfigDsl.configure(closure, new PointsDsl(task.getPoints()));
    }
}
