package ru.nsu.tumilevich.model;

import java.util.ArrayList;
import java.util.List;

/**
 * Control point with the list of tasks that must be checked by a date.
 */
public class ControlPoint {
    private final String name;
    private final String date;
    private final List<String> taskIds = new ArrayList<>();

    /**
     * Creates control point model.
     *
     * @param name control point name
     * @param date control point date
     */
    public ControlPoint(String name, String date) {
        this.name = name;
        this.date = date;
    }

    public String getName() {
        return name;
    }

    public String getDate() {
        return date;
    }

    public List<String> getTaskIds() {
        return taskIds;
    }
}
