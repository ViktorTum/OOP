package ru.nsu.tumilevich.model;

import java.util.ArrayList;
import java.util.List;

/**
 * Group of students and tasks assigned to the group.
 */
public class StudentGroup {
    private final String name;
    private final List<String> taskIds = new ArrayList<>();
    private final List<Student> students = new ArrayList<>();

    /**
     * Creates group model.
     *
     * @param name group name
     */
    public StudentGroup(String name) {
        this.name = name;
    }

    public String getName() {
        return name;
    }

    public List<String> getTaskIds() {
        return taskIds;
    }

    public List<Student> getStudents() {
        return students;
    }
}
