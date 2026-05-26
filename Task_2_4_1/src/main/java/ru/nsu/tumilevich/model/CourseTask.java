package ru.nsu.tumilevich.model;

/**
 * Course task description from the checker configuration.
 */
public class CourseTask {
    private final String id;
    private String title = "";
    private double maxScore = 4.0;
    private String deadline = "";
    private String directory = "";
    private String buildCommand = "./gradlew compileJava";
    private String javadocCommand = "./gradlew javadoc";
    private String styleCommand = "./gradlew checkstyleMain";
    private String testCommand = "./gradlew test";
    private final TaskPoints points = new TaskPoints();

    /**
     * Creates task model.
     *
     * @param id task identifier
     */
    public CourseTask(String id) {
        this.id = id;
    }

    public String getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public double getMaxScore() {
        return maxScore;
    }

    public void setMaxScore(double maxScore) {
        this.maxScore = maxScore;
    }

    public String getDeadline() {
        return deadline;
    }

    public void setDeadline(String deadline) {
        this.deadline = deadline;
    }

    public String getDirectory() {
        return directory;
    }

    public void setDirectory(String directory) {
        this.directory = directory == null ? "" : directory;
    }

    public String getBuildCommand() {
        return buildCommand;
    }

    public void setBuildCommand(String buildCommand) {
        this.buildCommand = buildCommand;
    }

    public String getJavadocCommand() {
        return javadocCommand;
    }

    public void setJavadocCommand(String javadocCommand) {
        this.javadocCommand = javadocCommand;
    }

    public String getStyleCommand() {
        return styleCommand;
    }

    public void setStyleCommand(String styleCommand) {
        this.styleCommand = styleCommand;
    }

    public String getTestCommand() {
        return testCommand;
    }

    public void setTestCommand(String testCommand) {
        this.testCommand = testCommand;
    }

    public TaskPoints getPoints() {
        return points;
    }

    public String getDisplayName() {
        if (title == null || title.isBlank()) {
            return id;
        }
        return id + " (" + title + ")";
    }
}
