package ru.nsu.tumilevich.dsl;

import ru.nsu.tumilevich.model.Student;
import ru.nsu.tumilevich.model.StudentGroup;

import groovy.lang.Closure;

/**
 * Groovy DSL object for a group of students.
 */
public class GroupDsl {
    private final StudentGroup group;

    /**
     * Creates group DSL object.
     *
     * @param group mutable group model
     */
    public GroupDsl(StudentGroup group) {
        this.group = group;
    }

    public void tasks(Object... ids) {
        for (Object id : ids) {
            group.getTaskIds().add(id.toString());
        }
    }

    public void check(Object... ids) {
        tasks(ids);
    }

    public void student(String fullName, Closure<?> closure) {
        Student student = new Student(fullName);
        ConfigDsl.configure(closure, new StudentDsl(student));
        group.getStudents().add(student);
    }
}
