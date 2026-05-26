package ru.nsu.tumilevich.report;

import ru.nsu.tumilevich.model.StudentGroup;

import java.util.ArrayList;
import java.util.List;

/**
 * Checker result for one group.
 */
public class GroupReport {
    private final StudentGroup group;
    private final List<StudentReport> students = new ArrayList<>();

    /**
     * Creates group report.
     *
     * @param group source group
     */
    public GroupReport(StudentGroup group) {
        this.group = group;
    }

    public StudentGroup getGroup() {
        return group;
    }

    public List<StudentReport> getStudents() {
        return students;
    }
}
