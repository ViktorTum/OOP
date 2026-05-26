package ru.nsu.tumilevich.dsl;

import ru.nsu.tumilevich.model.Student;
/**
 * Groovy DSL object for one student.
 */
public class StudentDsl {
    private final Student student;

    /**
     * Creates student DSL object.
     *
     * @param student mutable student model
     */
    public StudentDsl(Student student) {
        this.student = student;
    }

    public void github(String value) {
        student.setGithub(value);
    }

    public void repo(String value) {
        student.setRepositoryUrl(value);
    }

    public void repository(String value) {
        repo(value);
    }

    public void tasks(Object... ids) {
        for (Object id : ids) {
            student.getTaskIds().add(id.toString());
        }
    }

    public void task(String id) {
        student.getTaskIds().add(id);
    }
}
