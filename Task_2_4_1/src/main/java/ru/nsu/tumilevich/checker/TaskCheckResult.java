package ru.nsu.tumilevich.checker;

import ru.nsu.tumilevich.model.CourseTask;

import java.nio.file.Path;

/**
 * Checker result for one student's task.
 */
public class TaskCheckResult {
    private final CourseTask task;
    private Path taskDirectory;
    private StepResult build = StepResult.skipped("build", "not started");
    private StepResult javadoc = StepResult.skipped("javadoc", "not started");
    private StepResult style = StepResult.skipped("style", "not started");
    private StepResult tests = StepResult.skipped("tests", "not started");
    private int testsPassed;
    private int testsFailed;
    private double score;

    /**
     * Creates task check result.
     *
     * @param task source task
     */
    public TaskCheckResult(CourseTask task) {
        this.task = task;
    }

    public CourseTask getTask() {
        return task;
    }

    public Path getTaskDirectory() {
        return taskDirectory;
    }

    public void setTaskDirectory(Path taskDirectory) {
        this.taskDirectory = taskDirectory;
    }

    public StepResult getBuild() {
        return build;
    }

    public void setBuild(StepResult build) {
        this.build = build;
    }

    public StepResult getJavadoc() {
        return javadoc;
    }

    public void setJavadoc(StepResult javadoc) {
        this.javadoc = javadoc;
    }

    public StepResult getStyle() {
        return style;
    }

    public void setStyle(StepResult style) {
        this.style = style;
    }

    public StepResult getTests() {
        return tests;
    }

    public void setTests(StepResult tests) {
        this.tests = tests;
    }

    public int getTestsPassed() {
        return testsPassed;
    }

    public void setTestsPassed(int testsPassed) {
        this.testsPassed = testsPassed;
    }

    public int getTestsFailed() {
        return testsFailed;
    }

    public void setTestsFailed(int testsFailed) {
        this.testsFailed = testsFailed;
    }

    public double getScore() {
        return score;
    }

    public void setScore(double score) {
        this.score = score;
    }
}
