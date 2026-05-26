package ru.nsu.tumilevich.dsl;

import ru.nsu.tumilevich.config.Configuration;
import ru.nsu.tumilevich.model.ControlPoint;
import ru.nsu.tumilevich.model.CourseTask;
import ru.nsu.tumilevich.model.StudentGroup;

import groovy.lang.Closure;

import java.nio.file.Path;

/**
 * Root object of Groovy DSL. The configuration starts with checker { ... }.
 */
public class ConfigDsl {
    private final Configuration configuration;

    /**
     * Creates DSL root.
     *
     * @param baseDirectory directory of the configuration file
     */
    public ConfigDsl(Path baseDirectory) {
        this.configuration = new Configuration(baseDirectory);
    }

    /**
     * Groovy entry point for checker { ... }.
     *
     * @param closure configuration body
     * @return parsed configuration
     */
    public Configuration call(Closure<?> closure) {
        configure(closure, this);
        return configuration;
    }

    /**
     * Adds global checker settings.
     *
     * @param closure settings DSL body
     */
    public void settings(Closure<?> closure) {
        configure(closure, new SettingsDsl(configuration.getSettings()));
    }

    /**
     * Adds a task definition.
     *
     * @param id task identifier, for example 2_4_1
     * @param closure task DSL body
     */
    public void task(String id, Closure<?> closure) {
        CourseTask task = configuration.getOrCreateTask(id);
        configure(closure, new TaskDsl(task));
    }

    /**
     * Adds a student group.
     *
     * @param name group name
     * @param closure group DSL body
     */
    public void group(String name, Closure<?> closure) {
        StudentGroup group = new StudentGroup(name);
        configure(closure, new GroupDsl(group));
        configuration.getGroups().add(group);
    }

    /**
     * Adds a control point.
     *
     * @param name control point name
     * @param date date in free text or ISO format
     * @param closure control point DSL body
     */
    public void controlPoint(String name, String date, Closure<?> closure) {
        ControlPoint point = new ControlPoint(name, date);
        configure(closure, new ControlPointDsl(point));
        configuration.getControlPoints().add(point);
    }

    /**
     * Alias for controlPoint.
     *
     * @param name control point name
     * @param date control point date
     * @param closure control point DSL body
     */
    public void checkpoint(String name, String date, Closure<?> closure) {
        controlPoint(name, date, closure);
    }

    /**
     * @return collected configuration
     */
    public Configuration getConfiguration() {
        return configuration;
    }

    static void configure(Closure<?> closure, Object delegate) {
        closure.setDelegate(delegate);
        closure.setResolveStrategy(Closure.DELEGATE_FIRST);
        closure.call();
    }
}
